#!/usr/bin/env python3
"""Reproducible integrity check for imported Dungeons audio in The Fict."""
from pathlib import Path
import csv, hashlib, json, zipfile
import soundfile as sf

root=Path(__file__).resolve().parent.parent
assets=root/"src/main/resources/assets/thefict"
sound_dir=assets/"sounds"
manifest=root/"docs/assets_dungeons_audio_import.csv"
with manifest.open(newline="",encoding="utf-8") as f:
    rows=list(csv.DictReader(f))
assert rows, "No authorized sound imports found"
registered=json.loads((assets/"sounds.json").read_text(encoding="utf-8"))
errors=[]
checked=set()
event_ids=set()
for row in rows:
    src=root/row["source"]
    dst=root/row["destination"]
    event_ids.add(row["event"])
    checked.add(dst)
    if not src.is_file() or not dst.is_file():
        errors.append("Missing source/destination "+row["destination"])
        continue
    digest=lambda path:hashlib.sha256(path.read_bytes()).hexdigest()
    if digest(src)!=digest(dst) or digest(dst)!=row["sha256"]:
        errors.append("Incorrect binary/sha256 "+row["destination"])
    info=sf.info(str(dst))
    if info.format!="OGG" or info.subtype!="VORBIS":
        errors.append("Not Vorbis "+row["destination"])
    # Inspect all encoded frames, not just container headers.
    try:
        samples, rate=sf.read(str(dst),dtype="float32",always_2d=True)
        if len(samples)!=info.frames or rate!=info.samplerate:
            errors.append("Frame/sample-rate mismatch "+row["destination"])
    except Exception as exc:
        errors.append("Decode failure "+row["destination"]+": "+str(exc))
    built=root/"build/resources/main"/dst.relative_to(root/"src/main/resources")
    if not built.is_file() or digest(built)!=digest(dst):
        errors.append("Packaged resource missing or changed "+row["destination"])
for key,value in registered.items():
    for item in value.get("sounds",[]):
        name=item.get("name") if isinstance(item,dict) else item
        if name.startswith("thefict:"):
            path=sound_dir/(name[len("thefict:"):]+".ogg")
            if not path.is_file():
                errors.append(f"Broken sounds.json entry {key}: {name}")
for key in event_ids:
    if key not in registered:
        errors.append("Missing event registration "+key)
backup=root/"docs/backups/sounds_before_dungeons_2026-11-12.zip"
if not backup.is_file() or not zipfile.is_zipfile(backup):
    errors.append("Missing rollback archive")
else:
    with zipfile.ZipFile(backup) as z:
        if not any(s.endswith("/sounds/entity/prickle/hurt.ogg") for s in z.namelist()):
            errors.append("Rollback archive missing expected placeholder")
mob_java=(root/"src/main/java/com/redondoguibi/fict/SiftMob.java").read_text(encoding="utf-8")
impact_java=(root/"src/main/java/com/redondoguibi/fict/SiftCombatEffects.java").read_text(encoding="utf-8")
for species in ("scavenger","sentinel"):
    for action in ("projectile_windup","projectile_launch"):
        if f"entity.{species}.{action}" not in mob_java:
            errors.append(f"Missing Java action hook {species}/{action}")
    if f"entity.{species}.projectile_impact" not in impact_java:
        errors.append(f"Missing Java impact hook {species}")
# The remaining authored audio is ambient/world music, not synthetic mobs.
with (root/"docs/assets_original_audio.csv").open(newline="",encoding="utf-8") as f:
    authored=list(csv.DictReader(f))
generated=[r["path"] for r in authored if r["origin"].startswith("generated_")]
if generated:
    errors.append("Generated placeholders still active: "+", ".join(generated))
# Silence must be explicit and must not load the now-deleted fake recordings.
silent={
    "entity.singer.hurt","entity.singer.death","entity.singer.step",
    "entity.blub.hurt","entity.blub.death",
    "entity.scavenger.ambient","entity.slabber.death",
    "entity.tuner.hurt","entity.tuner.death"}
for key in sorted(silent):
    if key not in registered or registered[key].get("sounds",[]):
        errors.append("Expected silent event still plays synthetic audio: "+key)
if any(key.startswith("entity.sifter.") for key in registered):
    errors.append("Unregistered generic Sifter still has sound entries")
engine=(root/"src/main/java/com/redondoguibi/fict/SiftAudioAvailability.java").read_text(encoding="utf-8")
for key in silent:
    if '"'+key+'"' not in engine:
        errors.append("Missing silence predicate: "+key)
packed_json=root/"build/resources/main/assets/thefict/sounds.json"
if not packed_json.exists() or hashlib.sha256(packed_json.read_bytes()).digest()!=hashlib.sha256((assets/"sounds.json").read_bytes()).digest():
    errors.append("Packaged sounds.json differs from source")
print(json.dumps({
    "generated_mob_placeholders":len(generated),
    "silent_unavailable_events":len(silent),
    "world_authored_cues_remaining":len(authored),
    "verified_source_and_destination_hashes":len(rows),
    "fully_decoded_vorbis_clips":len(rows),
    "resources_matched_packaged_hash":len(rows),
    "sound_events_checked":len(registered),
    "authorized_events_used":len(event_ids),
    "rollback_valid":backup.is_file(),
    "errors":errors
},ensure_ascii=False,indent=2))
if errors:
    raise SystemExit(1)
