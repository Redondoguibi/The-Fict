#!/usr/bin/env python3
"""Validate current authorized-terrain asset replacements and model references."""
from pathlib import Path
from PIL import Image
import csv, hashlib, json

ROOT=Path(__file__).resolve().parents[1]
R=ROOT/"src/main/resources/assets/thefict"
MANIFEST=ROOT/"docs/assets_nov15_authorized_terrain_provenance.csv"
OUT=ROOT/"docs/assets_nov15_authorized_terrain_qa.csv"
rows=list(csv.DictReader(MANIFEST.open(encoding="utf8")))
issues=[]
verified=0
changed=0
for row in rows:
    name=row["block"]
    p=R/"textures/block"/(name+".png")
    b=ROOT/row["original_backup"]
    source=ROOT/"Dungeons (autorizado)/Environment"/row["source"]
    if not p.exists() or not b.exists() or not source.exists():
        issues.append((name,"missing_target_backup_or_source"))
        continue
    digest=lambda x:hashlib.sha256(x.read_bytes()).hexdigest()
    if digest(p)!=row["sha256_after"]:
        issues.append((name,"hash_mismatch"))
    if digest(b)!=row["sha256_before"]:
        issues.append((name,"incorrect_original_backup"))
    changed+=(digest(p)!=digest(b))
    with Image.open(p) as img:
        if img.size != (16,16) or img.mode != "RGBA" or img.getchannel("A").getextrema() != (255,255):
            issues.append((name,"invalid_opaque_block_image"))
    verified+=1

# Ensure all block models tied to these textures still resolve.
for name in sorted({r["block"].split("_variation_")[0] for r in rows}):
    state=R/"blockstates"/(name+".json")
    if not state.exists():
        issues.append((name,"missing_blockstate"))
        continue
    data=json.loads(state.read_text(encoding="utf-8"))
    variants=data.get("variants",{}).get("")
    if variants is None:
        issues.append((name,"missing_empty_variant"))
        continue
    for v in variants if isinstance(variants,list) else [variants]:
        ref=v.get("model","")
        if not ref.startswith("thefict:block/"):
            issues.append((name,"unexpected_model_reference"))
            continue
        mp=R/"models/block"/(ref.split("/",1)[1]+".json")
        if not mp.exists():
            issues.append((name,"missing_model"))
            continue
        model=json.loads(mp.read_text(encoding="utf8"))
        for key,tex in model.get("textures",{}).items():
            if tex.startswith("thefict:block/"):
                texture=R/"textures/block"/(tex.split("/",1)[1]+".png")
                if not texture.exists():
                    issues.append((name,"missing_texture_"+key))
with OUT.open("w",encoding="utf8",newline="") as f:
    writer=csv.writer(f);writer.writerow(("resource","issue"));writer.writerows(issues)
print("VALIDATED",verified,"ACTUALLY_DIFFERENT_FROM_BACKUP",changed,
      "ISSUES",len(issues))
for i in issues[:20]: print(*i)
if issues: raise SystemExit(1)
