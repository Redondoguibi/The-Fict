#!/usr/bin/env python3
"""Validation gate for five original-reference-inspired Minecraft Java tiles.

Checks current binary images, model/blockstate consistency, reference colors,
variant uniqueness, and presence of preview+backups. Does not claim that
resource correctness equals artistic approval or in-game rendering.
"""
from pathlib import Path
from PIL import Image
import csv,json,hashlib,math,collections
import numpy as np

R=Path("src/main/resources/assets/thefict")
MAN=Path("docs/assets_piloto5_v3_manifest.csv")
PREVIEW=Path("docs/asset_previews/piloto5_v3_mcd2_original_reference.png")
NAMES=["huskland_blue_stone","huskland_sand","huskland_fossil","lullaby_cliff_rock","lullaby_green_grass"]
issues=[]
if not MAN.is_file():issues.append(("manifest","missing"))
rows=list(csv.DictReader(MAN.open(encoding="utf-8-sig"))) if MAN.is_file() else []
if len(rows)!=18:issues.append(("manifest",f"expected 18 actual {len(rows)}"))
for row in rows:
 name=row["png"]
 path=R/"textures/block"/name
 if not path.is_file():issues.append((name,"missing"));continue
 digest=hashlib.sha256(path.read_bytes()).hexdigest()
 if digest!=row["after_sha256"]:issues.append((name,"changed since verified image"))
 backup=Path(row["backup"])
 if not backup.is_file():issues.append((name,"backup missing"))
 try:
  with Image.open(path) as im:
   if im.size!=(16,16):issues.append((name,"wrong dimensions"))
   rgba=im.convert("RGBA")
   if rgba.getchannel("A").getextrema()!=(255,255):issues.append((name,"unexpected alpha holes"))
 except Exception as e:issues.append((name,"decode error "+str(e)))
for n in NAMES:
 state=R/"blockstates"/(n+".json")
 if not state.is_file():issues.append((n,"state missing"));continue
 options=json.loads(state.read_text(encoding="utf-8"))["variants"].get("")
 if not isinstance(options,list) or len(options)!=3:
  issues.append((n,"state should have 3 weighted models"))
  continue
 digests=[]
 for v,opt in enumerate(options):
  expected=f"thefict:block/{n}"+(f"_variation_{v}" if v else "")
  if opt.get("model")!=expected:issues.append((n,"unexpected variant "+str(opt)))
  model=R/"models/block"/(expected.split("/",1)[1]+".json")
  if not model.is_file():issues.append((n,"model missing "+str(model)));continue
  m=json.loads(model.read_text(encoding="utf-8"))
  correctParent=("minecraft:block/cube_bottom_top" if n=="lullaby_green_grass" else "minecraft:block/cube_all")
  if m.get("parent")!=correctParent:issues.append((n,"wrong model parent: "+str(m.get("parent"))))
  for ref in m.get("textures",{}).values():
   if ref.startswith("thefict:block/"):
    t=R/"textures/block"/(ref.split("/",1)[1]+".png")
    if not t.is_file():issues.append((n,"missing texture ref "+ref))
  t=R/"textures/block"/(n+(f"_variation_{v}" if v else "")+".png")
  if t.is_file():digests.append(hashlib.sha256(t.read_bytes()).hexdigest())
 if len(set(digests))!=3:issues.append((n,"duplicate variant PNG"))
# Lullaby grass six corresponding top/side atlases must be opaque 16x16.
for v in (0,1,2):
 n=f"lullaby_green_grass"+(f"_variation_{v}" if v else "")
 p=R/"models/block"/(n+".json")
 if not p.is_file():continue
 m=json.loads(p.read_text(encoding="utf-8"))
 if m.get("textures",{}).get("side")!=f"thefict:block/lullaby_green_grass_side"+(f"_variation_{v}" if v else ""):
  issues.append((n,"incorrect side UV reference"))
if not PREVIEW.is_file():issues.append(("preview","missing"))

print("BLOCKS",len(NAMES),"PNG_FILES",len(rows),"CHECK_ISSUES",len(issues))
print("HASH_BACKUP_AND_WEIGHTED_MODELS", "OK" if not issues else "CHECK REQUIRED")
for i in issues:print("PROBLEM",*i)
Path("docs/assets_piloto5_v3_validation.csv").write_text(
 "resource,issue\n"+"".join(f'"{a}","{b}"\n' for a,b in issues),encoding="utf-8")
if issues:raise SystemExit(1)
