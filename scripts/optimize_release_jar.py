"""Shrink the release jar without touching src/ (whose audio is SHA-256 checked against the originals).

Run by Gradle right after `jar` (see build.gradle). Dev runs keep using the untouched resources.

* .fanim FAN1 (float32) -> FAN2 (16-bit quantized, delta + byte-plane, deflated); see
  Mcd2ExactMeshRenderer.decodeClip. Every clip is decoded back and checked against the original.
* .ogg -> Vorbis q5 when smaller (same channels/rate, duration checked). Cached by SHA-256 so
  rebuilds are fast; jars that were already optimized are detected and not re-encoded.
* Every entry is re-zipped at deflate level 9 (stored when deflate does not help).

usage: optimize_release_jar.py <jar> <cache_dir> [--ogg-quality 5]
"""
import hashlib, json, os, shutil, struct, subprocess, sys, tempfile, zipfile, zlib
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

jar = Path(sys.argv[1]); cache = Path(sys.argv[2])
quality = int(sys.argv[sys.argv.index("--ogg-quality") + 1]) if "--ogg-quality" in sys.argv else 5
ogg_cache = cache / f"ogg_q{quality}"; ogg_cache.mkdir(parents=True, exist_ok=True)
produced = ogg_cache / "produced.txt"   # SHA-256 of every file this script emitted
known_outputs = set(produced.read_text().split()) if produced.exists() else set()

try:
    import numpy as np
except ImportError:
    np = None
    print("optimize_release_jar: numpy missing, animations left as FAN1", file=sys.stderr)
ffmpeg = shutil.which("ffmpeg"); ffprobe = shutil.which("ffprobe")
if not (ffmpeg and ffprobe):
    print("optimize_release_jar: ffmpeg/ffprobe missing, audio left as-is", file=sys.stderr)


def fan2(data, name):
    if data[:4] != b"FAN1" or np is None:
        return data
    count, frames = struct.unpack(">ii", data[4:12])
    a = np.frombuffer(zlib.decompress(data[16:]), ">f4").reshape(frames, count, 3).astype(np.float64)
    lo = a.min(axis=(0, 1)); hi = a.max(axis=(0, 1))
    step = np.where(hi > lo, (hi - lo) / 65535.0, 1.0).astype(np.float32).astype(np.float64)
    lo32 = lo.astype(np.float32).astype(np.float64)
    q = np.clip(np.round((a - lo32) / step), 0, 65535).astype(np.int64)
    d = q.copy(); d[1:] = q[1:] - q[:-1]
    planar = (d.transpose(2, 1, 0) & 0xFFFF).astype(">u2").tobytes()      # axis, vertex, frame
    split = np.frombuffer(planar, np.uint8).reshape(-1, 2).T.tobytes()     # high bytes, then low bytes
    out = b"FAN2" + data[4:16] + struct.pack(">3f3f", *lo32, *step) + zlib.compress(split, 9)
    # Decode exactly like Mcd2ExactMeshRenderer.decodeClip and compare.
    raw = np.frombuffer(zlib.decompress(out[40:]), np.uint8)
    n = raw.size // 2
    delta = ((raw[:n].astype(np.int64) << 8) | raw[n:]).reshape(3, count, frames)
    pos = np.cumsum(delta, axis=2) & 0xFFFF
    o = np.frombuffer(out[16:28], ">f4").astype(np.float32); s = np.frombuffer(out[28:40], ">f4").astype(np.float32)
    back = (o[:, None, None] + pos.astype(np.float32) * s[:, None, None]).transpose(2, 1, 0)
    err = float(np.abs(back - a).max()); limit = float(step.max()) * 0.51 + 1e-5
    if err > limit:
        raise SystemExit(f"FAN2 round trip failed for {name}: error {err} > {limit}")
    return out


def probe(path):
    r = subprocess.run([ffprobe, "-v", "error", "-show_entries", "stream=channels,sample_rate:format=duration",
                        "-of", "json", str(path)], capture_output=True, text=True, check=True)
    j = json.loads(r.stdout); s = j["streams"][0]
    return s["channels"], s["sample_rate"], float(j["format"]["duration"])


def ogg(data, name):
    if not ffmpeg:
        return data
    sha = hashlib.sha256(data).hexdigest()
    if sha in known_outputs:
        return data                      # already one of our encodes: never re-encode
    hit = ogg_cache / f"{sha}.ogg"
    if not hit.exists():
        with tempfile.TemporaryDirectory() as tmp:
            src = Path(tmp, "in.ogg"); dst = Path(tmp, "out.ogg"); src.write_bytes(data)
            subprocess.run([ffmpeg, "-v", "error", "-y", "-i", str(src), "-map_metadata", "-1",
                            "-c:a", "libvorbis", "-q:a", str(quality), str(dst)], check=True)
            a, b = probe(src), probe(dst)
            ok = a[:2] == b[:2] and abs(a[2] - b[2]) < 0.06 and dst.stat().st_size < len(data)
            shutil.copyfile(dst if ok else src, hit)
    return hit.read_bytes()


with zipfile.ZipFile(jar) as zin:
    infos = zin.infolist(); blobs = [zin.read(i) for i in infos]


def transform(k):
    name = infos[k].filename
    if name.endswith(".fanim"):
        return fan2(blobs[k], name)
    if name.endswith(".ogg"):
        return ogg(blobs[k], name)
    return blobs[k]


with ThreadPoolExecutor(max(2, os.cpu_count() or 2)) as pool:
    results = list(pool.map(transform, range(len(infos))))

outputs = {hashlib.sha256(r).hexdigest() for i, r in zip(infos, results) if i.filename.endswith(".ogg")}
produced.write_text("\n".join(sorted(known_outputs | outputs)))

tmp = jar.with_suffix(".jar.tmp")
with zipfile.ZipFile(tmp, "w") as zout:
    for info, data in zip(infos, results):
        out = zipfile.ZipInfo(info.filename, info.date_time)
        out.external_attr = info.external_attr
        if info.is_dir():
            zout.writestr(out, b"", zipfile.ZIP_STORED); continue
        packed = len(zlib.compress(data, 9)) if data else 0
        method = zipfile.ZIP_DEFLATED if data and packed < len(data) * 0.97 else zipfile.ZIP_STORED
        zout.writestr(out, data, method, compresslevel=9 if method == zipfile.ZIP_DEFLATED else None)
with zipfile.ZipFile(tmp) as check:
    bad = check.testzip()
    if bad or len(check.infolist()) != len(infos):
        raise SystemExit(f"optimize_release_jar: rewritten jar is invalid ({bad})")
before = jar.stat().st_size
os.replace(tmp, jar)
print(f"optimize_release_jar: {jar.name} {before / 1048576:.1f} MB -> {jar.stat().st_size / 1048576:.1f} MB")
