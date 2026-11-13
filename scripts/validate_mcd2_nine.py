#!/usr/bin/env python3
"""Regression checks for the nine original MCD2 mesh imports (no game process)."""
from pathlib import Path
import re
import json
import struct
import zlib
import numpy as np

from bake_mcd2_nine import CASES, SRC, DEST, GLB

assets = DEST / "mcd2_mesh"
species_source = Path("src/main/java/com/redondoguibi/fict/SiftSpecies.java").read_text(encoding="utf-8")
total = 0
for name, (folder, model_file, tex_file, roles) in CASES.items():
    source = SRC / folder
    texture = DEST / "textures" / "entity" / name / (name + ".png")
    assert texture.read_bytes() == (source / tex_file).read_bytes(), name + ": non-exact texture"
    meta = json.loads((assets / (name + ".json")).read_text(encoding="utf-8"))
    model = GLB(source / model_file)
    n = next(x for x in model.doc["nodes"] if "mesh" in x and "skin" in x)
    primitive = model.doc["meshes"][n["mesh"]]["primitives"][0]
    indices = model.accessor(primitive["indices"]).ravel().astype(np.int32)
    uv = model.accessor(primitive["attributes"]["TEXCOORD_0"]).astype(np.float32)
    # Expect the original GLB atlas coordinates unchanged (no V inversion).
    mesh = (assets / (name + ".fmesh")).read_bytes()
    assert mesh[:4] == b"FMB1", name
    vertices, nindices = struct.unpack_from(">II", mesh, 4)
    assert nindices == len(indices) and vertices == len(uv), name
    actual_uv = np.frombuffer(mesh, dtype=">f4", count=vertices * 2, offset=12).reshape(-1, 2)
    actual_indices = np.frombuffer(mesh, dtype=">i4", count=nindices, offset=12 + vertices * 8)
    assert np.allclose(actual_uv, uv, atol=0), name + ": UV mismatch"
    assert np.array_equal(actual_indices, indices), name + ": topology mismatch"
    assert set(meta["roles"]) == set(roles), name + ": missing animation roles"
    for key, info in meta["clips"].items():
        clip = (assets / (name + "__" + key + ".fanim")).read_bytes()
        assert clip[:4] == b"FAN1", (name, key)
        clipverts, frames, duration = struct.unpack_from(">IIf", clip, 4)
        raw = zlib.decompress(clip[16:])
        assert clipverts == vertices and frames >= 2 and len(raw) == frames * vertices * 12, (name, key)
        assert 0 <= duration <= 180 and key in meta["clips"]
        total += 1
    # EntityType dimensions must match the imported mesh, not the old placeholder.
    # Verify idle/walk silhouettes against the fixed Minecraft AABB. Sprout's
    # long sweeping tentacles are intentionally not part of its body collision.
    match = re.search(
        r"\b" + name.upper() + r"\(Behavior\.\w+,\s*([\d.]+)F,\s*([\d.]+)F,",
        species_source,
    )
    assert match, name + ": missing EntityType size"
    hit_width, hit_height = map(float, match.groups())
    samples = []
    for role in ("idle", "walk"):
        clip_id = meta["roles"][role]
        raw_clip = (assets / (name + "__" + clip_id + ".fanim")).read_bytes()
        sample_vertices, frame_count, _ = struct.unpack_from(">IIf", raw_clip, 4)
        coords = np.frombuffer(zlib.decompress(raw_clip[16:]), dtype=">f4")
        samples.append(coords.reshape(frame_count * sample_vertices, 3))
    xyz = np.concatenate(samples)
    lo, hi = xyz.min(axis=0), xyz.max(axis=0)
    horizontal_radius_x = max(abs(float(lo[0])), abs(float(hi[0])))
    horizontal_radius_z = max(abs(float(lo[2])), abs(float(hi[2])))
    needed_width = 2 * (horizontal_radius_x if name == "sprout" else max(horizontal_radius_x, horizontal_radius_z))
    needed_height = float(hi[1])
    assert hit_width >= needed_width - 0.002, (name, "AABB too narrow", hit_width, needed_width)
    assert hit_height >= needed_height - 0.002, (name, "AABB too low", hit_height, needed_height)
    print(f"PASS {name}: {nindices // 3} original triangles, exact UVs & PNG, "
          f"{len(meta['clips'])} GLB clips, hitbox {hit_width:.2f}x{hit_height:.2f}")

assert total == 71, total
print(f"SUCCESS: 9 original meshes + 9 byte-identical textures + {total} animations")
