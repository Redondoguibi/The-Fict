#!/usr/bin/env python3
"""Import verified/closely matched, user-authorized Dungeons Vorbis cues into The Fict.

Never fabricate audio or silently substitute an unrelated mob. Conservatively
retains placeholders for events without a suitable source. Repeatable.
"""
from __future__ import annotations

import csv
import hashlib
import json
import re
import shutil
import sys
import zipfile
from collections import Counter
from datetime import date
from pathlib import Path

import soundfile as sf

ROOT = Path(__file__).resolve().parent.parent
ASSET_ROOT = ROOT / "src/main/resources/assets/thefict"
SOUNDS = ASSET_ROOT / "sounds"
DOCS = ROOT / "docs"
DUNGEONS = ROOT / "Dungeons (autorizado)"
SOURCES = next((p for p in DUNGEONS.iterdir()
                if p.is_dir() and p.name.lower().startswith("mobs")), None)
if SOURCES is None:
    raise SystemExit("Missing explicitly authorized Dungeons Mobs audio directory")

# Species selected from the mod's SiftSpecies behavior and actual Dungeons
# source-filename families. DDGolem != established Echo Golem: do not assume.
# Each rule: mod species, sound event, original Dungeons folder, filename regex,
# maximum variants, footstep duration ceiling (None for nonsteps), certainty.
SENT = "Mob_Hostile/MobType1/CrestedSentinel"
SCAV = "Mob_Hostile/MobType1/ScavengerRanged"
PRICKLE = "Mob_Companion/Prickle"
WOBBLE = "Mob_Companion/Wobble"
BLUB = "Mob_Companion/Blub"
RULES = [
    ("prickle","ambient",PRICKLE,r"mob_prickle_idle_\d+\.ogg",4,None,"exact_species"),
    ("prickle","hurt",PRICKLE,r"mob_prickle_hurt_\d+\.ogg",4,None,"exact_species"),
    ("prickle","death",PRICKLE,r"mob_prickle_death_\d+\.ogg",4,None,"exact_species"),
    ("prickle","step",PRICKLE,r"mob_prickle_movement\.ogg",1,0.85,"exact_species_movement"),
    ("wobble","ambient",WOBBLE,r"mob_wobble_idle_\d+\.ogg",4,None,"exact_species"),
    ("wobble","hurt",WOBBLE,r"mob_wobble_hurt_\d+\.ogg",4,None,"exact_species"),
    ("wobble","death",WOBBLE,r"mob_wobble_death_\d+\.ogg",4,None,"exact_species"),
    ("wobble","step",WOBBLE,r"mob_wobble_movement_land_\d+\.ogg",4,0.85,"exact_species_landing"),
    ("blub","step",BLUB,r"sfx_mob_pet_blub_run_\d+\.ogg",4,0.85,"exact_species_run"),
    ("scavenger","hurt",SCAV,r"sfx_Mob_ScavengerRanged_hurt_\d+\.ogg",4,None,"matched_ranged_variant"),
    ("scavenger","death",SCAV,r"sfx_Mob_ScavengerRanged_death_\d+\.ogg",4,None,"matched_ranged_variant"),
    ("scavenger","step",SCAV,r"sfx_Mob_ScavengerRanged_movement_\d+\.ogg",4,0.85,"matched_ranged_movement"),
    ("sentinel","ambient",SENT,r"sfx_mob_crestedSentinel_idle_\d+\.ogg",4,None,"matched_crested_variant"),
    ("sentinel","hurt",SENT,r"sfx_mob_crestedSentinel_hurt_\d+\.ogg",4,None,"matched_crested_variant"),
    ("sentinel","death",SENT,r"sfx_mob_crestedSentinel_death_\d+\.ogg",4,None,"matched_crested_variant"),
    ("sentinel","step",SENT,r"sfx_mob_crestedSentinel_run_\d+\.ogg",4,0.85,"matched_crested_movement"),
    ("scavenger","projectile_windup",SCAV,r"sfx_Mob_ScavengerRanged_attack_projectileTelegraph_\d+\.ogg",3,None,"matched_ranged_action"),
    ("scavenger","projectile_launch",SCAV,r"sfx_Mob_ScavengerRanged_attack_projectileLaunch_\d+\.ogg",4,None,"matched_ranged_action"),
    ("scavenger","projectile_impact",SCAV,r"sfx_Mob_ScavengerRanged_attack_projectileExplode_\d+\.ogg",3,None,"matched_ranged_action"),
    ("sentinel","projectile_windup",SENT,r"sfx_mob_crestedSentinel_attack_telegraph_\d+\.ogg",3,None,"matched_crested_action"),
    ("sentinel","projectile_launch",SENT,r"sfx_mob_crestedSentinel_quillStorm_launch_\d+\.ogg",4,None,"matched_crested_action"),
    ("sentinel","projectile_impact",SENT,r"sfx_mob_crestedSentinel_quillStorm_hit_\d+\.ogg",4,None,"matched_crested_action"),
]
ACTIVE = [
    "src/main/java/com/redondoguibi/fict/SiftMob.java",
    "src/main/java/com/redondoguibi/fict/SiftCombatEffects.java",
    "src/main/resources/assets/thefict/sounds.json",
    "src/main/resources/assets/thefict/lang/en_us.json",
    "src/main/resources/assets/thefict/lang/pt_br.json",
]
TRANSLATIONS = {
    "scavenger": {"en_us":"Scavenger", "pt_br":"Catador"},
    "sentinel": {"en_us":"Sentinel", "pt_br":"Sentinela"},
}
EVENTS = {
    "projectile_windup": {"en_us":"prepares an attack", "pt_br":"prepara um ataque"},
    "projectile_launch": {"en_us":"fires a projectile", "pt_br":"dispara um projétil"},
    "projectile_impact": {"en_us":"projectile impacts", "pt_br":"projétil atinge o alvo"},
}
def digest(path: Path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def selected(rule):
    mob, event, folder, pattern, max_variants, max_seconds, confidence = rule
    source_folder = SOURCES / Path(folder)
    if not source_folder.is_dir():
        return []
    matches = [f for f in source_folder.iterdir()
               if f.is_file() and re.fullmatch(pattern, f.name, re.I)]
    matches.sort(key=lambda p: p.name.lower())
    valid = []
    for file in matches:
        if not file.read_bytes()[:80].startswith(b"OggS"):
            continue
        info = sf.info(str(file))
        if info.format != "OGG" or info.subtype != "VORBIS" or info.frames < 100:
            continue
        if max_seconds is not None and info.duration > max_seconds:
            continue
        valid.append(file)
    return valid[:max_variants]

def write_json(path: Path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def write_csv(path: Path, fields, rows):
    with path.open("w", newline="", encoding="utf-8") as file:
        w = csv.DictWriter(file, fieldnames=fields)
        w.writeheader()
        w.writerows(rows)

def patch_java():
    path = ROOT / ACTIVE[0]
    text = path.read_text(encoding="utf-8")
    old = """        triggerAction();
        pendingRangedTarget = target.getUUID();"""
    new = """        triggerAction();
        if (species == SiftSpecies.SCAVENGER) {
            playSound(SiftSounds.get("entity.scavenger.projectile_windup"), 0.75F, 1.0F);
        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_windup"), 0.75F, 1.0F);
        }
        pendingRangedTarget = target.getUUID();"""
    if old in text:
        text = text.replace(old, new, 1)
    elif new not in text:
        raise RuntimeError("SiftMob.performRangedAttack changed; refusing unsafe edit")
    old = """        server.addFreshEntity(spit);
    }

    @Override
    public void die"""
    new = """        server.addFreshEntity(spit);
        // Trigger the original launch cue on the projectile's actual release frame.
        if (species == SiftSpecies.SCAVENGER) {
            playSound(SiftSounds.get("entity.scavenger.projectile_launch"), 0.9F, 1.0F);
        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_launch"), 0.9F, 1.0F);
        }
    }

    @Override
    public void die"""
    if old in text:
        text = text.replace(old, new, 1)
    elif new not in text:
        raise RuntimeError("SiftMob.releaseScheduledProjectile changed; refusing unsafe edit")
    path.write_text(text, encoding="utf-8")

    path = ROOT / ACTIVE[1]
    text = path.read_text(encoding="utf-8")
    old = 'case SCULK_DART -> SoundEvents.AMETHYST_CLUSTER_HIT;'
    new = 'case SCULK_DART -> SiftSounds.get("entity.scavenger.projectile_impact");'
    if old in text:
        text = text.replace(old, new, 1)
    elif new not in text:
        raise RuntimeError("SCULK_DART impact mapping changed; refusing unsafe edit")
    old = 'case SENTINEL_ROTOR -> SoundEvents.COPPER_HIT;'
    new = 'case SENTINEL_ROTOR -> SiftSounds.get("entity.sentinel.projectile_impact");'
    if old in text:
        text = text.replace(old, new, 1)
    elif new not in text:
        raise RuntimeError("SENTINEL_ROTOR impact mapping changed; refusing unsafe edit")
    path.write_text(text, encoding="utf-8")

def main():
    dry_run = "--dry-run" in sys.argv
    sound_json = ASSET_ROOT / "sounds.json"
    events = json.loads(sound_json.read_text(encoding="utf-8"))
    entries = []
    skipped = []
    core_replaced = set()
    event_added = set()
    all_sources = set()
    for rule in RULES:
        mob, event, folder, pattern, limit, ceiling, confidence = rule
        sources = selected(rule)
        key = f"entity.{mob}.{event}"
        if not sources:
            skipped.append((key, "no suitable Vorbis clip, or movement longer than 0.85 s"))
            continue
        if key not in events and event not in EVENTS:
            skipped.append((key, "event absent in current sounds.json"))
            continue
        names = []
        for i, source in enumerate(sources):
            suffix = "" if i == 0 else f"_{i+1}"
            dest = SOUNDS / "entity" / mob / f"{event}{suffix}.ogg"
            names.append("thefict:entity/" + mob + "/" + event + suffix)
            entries.append((key, source, dest, confidence))
            all_sources.add(source)
        if event in EVENTS:
            event_added.add(key)
            events[key] = {"sounds": names,
                           "subtitle":f"subtitles.thefict.{key}"}
        else:
            core_replaced.add(key)
            events[key]["sounds"] = names

    # Only enable action hooks when every referenced cue has verified source files.
    action_keys = {f"entity.{mob}.{event}" for mob in ("sentinel","scavenger")
                   for event in EVENTS}
    if not action_keys.issubset(event_added):
        raise RuntimeError(f"Cannot install incomplete action cues: {sorted(action_keys-event_added)}")

    if dry_run:
        print(json.dumps({
            "dry_run": True, "core_events": sorted(core_replaced),
            "action_events": sorted(event_added), "source_files":len(all_sources),
            "replaced_and_added_audio_files":len(entries), "skipped":skipped,
        }, ensure_ascii=False, indent=2))
        return

    backup = DOCS / "backups" / "sounds_before_dungeons_2026-11-12.zip"
    backup.parent.mkdir(parents=True, exist_ok=True)
    if not backup.exists():
        with zipfile.ZipFile(backup, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            for src in sorted(SOUNDS.rglob("*.ogg")):
                archive.write(src, src.relative_to(ROOT).as_posix())
            for p in ACTIVE:
                file = ROOT / p
                if file.exists():
                    archive.write(file, p)
    updates = {}
    for key, src, dst, confidence in entries:
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(src, dst)
        if digest(src) != digest(dst):
            raise RuntimeError(f"Incorrect copy: {dst}")
        rel = dst.relative_to(ASSET_ROOT).as_posix()
        updates[rel] = {"source":src.relative_to(ROOT).as_posix(),
                        "confidence": confidence,
                        "sha256": digest(dst)}
    write_json(sound_json, events)
    for locale in ("en_us", "pt_br"):
        path = ASSET_ROOT / "lang" / f"{locale}.json"
        translations = json.loads(path.read_text(encoding="utf-8"))
        for key in event_added:
            _, mob, event = key.split(".")
            translations[f"subtitles.thefict.{key}"] = (
                TRANSLATIONS[mob][locale] + " " + EVENTS[event][locale])
        write_json(path, translations)
    patch_java()
    # Keep provenance and media manifests truthful, including new variant files.
    manifest = DOCS / "assets_complete_provenance.csv"
    with manifest.open(newline="", encoding="utf-8") as f:
        provenance_rows = {r["path"].replace("\\","/"):r
                           for r in csv.DictReader(f)}
    for rel, info in updates.items():
        path = ASSET_ROOT / rel
        provenance_rows[rel] = {
            "path":rel, "ext":".ogg", "bytes":path.stat().st_size,
            "sha256":info["sha256"],
            "provenance":"dungeons_authorized:" + info["source"]}
    write_csv(manifest, ["path","ext","bytes","sha256","provenance"],
              [provenance_rows[key] for key in sorted(provenance_rows)])
    orig_manifest = DOCS / "assets_original_audio.csv"
    with orig_manifest.open(newline="", encoding="utf-8") as f:
        previous = list(csv.DictReader(f))
    remaining = [r for r in previous if r["path"].replace("\\","/") not in updates]
    write_csv(orig_manifest, ["path","sha256","origin","rights"], remaining)
    coverage = []
    for path in sorted(SOUNDS.rglob("*.ogg")):
        info = sf.info(str(path))
        coverage.append({
            "path":str(path.relative_to(ASSET_ROOT)).replace("/","\\"),
            "frames":info.frames, "sample_rate":info.samplerate,
            "duration_seconds":round(info.duration, 3)})
    write_csv(DOCS / "assets_audio_coverage.csv",
              ["path","frames","sample_rate","duration_seconds"], coverage)
    report = []
    for key, source, dest, confidence in entries:
        info = sf.info(str(dest))
        report.append({
            "event":key, "destination":dest.relative_to(ROOT).as_posix(),
            "source":source.relative_to(ROOT).as_posix(),
            "sha256":digest(dest), "duration_seconds":round(info.duration,3),
            "confidence":confidence})
    write_csv(DOCS / "assets_dungeons_audio_import.csv",
              ["event","destination","source","sha256","duration_seconds","confidence"], report)
    registered = set(events)
    for key, event in events.items():
        for item in event.get("sounds", []):
            name = item["name"] if isinstance(item,dict) else item
            if name.startswith("thefict:"):
                target = SOUNDS / (name.removeprefix("thefict:") + ".ogg")
                if not target.exists():
                    raise RuntimeError(f"Broken sound reference {key}: {target}")
    assert registered.issuperset(core_replaced | event_added)
    print(json.dumps({
        "applied":True, "backup":str(backup.relative_to(ROOT)),
        "core_events_replaced":len(core_replaced),
        "new_action_events":len(event_added),
        "authorized_clips_imported":len(entries),
        "source_files":len(all_sources),
        "placeholder_events_unresolved":len([
            key for key in registered if key not in core_replaced and key not in event_added
            and key in json.loads((ROOT / "src/main/resources/assets/thefict/sounds.json").read_text(encoding="utf-8"))
        ]),
        "skipped":skipped,
        "sound_refs_checked":len(registered),
        "total_ogg_files":len(coverage)
    }, ensure_ascii=False, indent=2))
if __name__ == "__main__":
    main()
