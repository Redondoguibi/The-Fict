#!/usr/bin/env python3
"""Check source-pixel-exact installation of the 11 previously missing block types.

The pixels are original MCD2; a source being original does not establish
the exact block-to-asset mapping. Distinguish pixel provenance from fidelity.
"""
from pathlib import Path
from PIL import Image
import csv,hashlib,json

ROOT=Path("src/main/resources/assets/thefict")
MAIN=("huskland_blue_stone_cracked","huskland_sediment","lullaby_green_grass",
      "lullaby_luminous_stone","lullaby_moss","lullaby_pale_stone",
      "lullaby_pink_grass","lullaby_sculk","lullaby_sculk_vein",
      "lullaby_soil","lullaby_white_flower")
MAN=Path("docs/assets_mcd2_pending11_exact_import.csv")
REPORT=Path("docs/assets_mcd2_pending11_validation.csv")
rows=list(csv.DictReader(MAN.open(encoding="utf-8-sig")))
problems=[]
if len(rows)!=37:problems.append(("manifest",f"expected 37 PNG records, found {len(rows)}"))
if len({r["block"] for r in rows})!=13:problems.append(("manifest","expected 13 PNG resource families"))
if not all(name in {r["block"] for r in rows} for name in MAIN):
 problems.append(("coverage","missing one of 11 required base resource IDs"))
for row in rows:
 id=row["block"]
 source=Path(row["original_source"])
 installed=ROOT/row["destination"]
 backup=Path("docs/asset_backups/pre_mcd2_pending11_exact_import")/installed.name
 if not source.is_file():problems.append((id,"source missing"));continue
 if not installed.is_file():problems.append((id,"destination missing"));continue
 if not backup.is_file():problems.append((id,"backup missing"))
 if hashlib.sha256(source.read_bytes()).hexdigest()!=row["source_file_sha256"]:
  problems.append((id,"source changed after import"))
 if hashlib.sha256(installed.read_bytes()).hexdigest()!=row["installed_sha256"]:
  problems.append((id,"installed PNG differs from recorded hash"))
 x,y,w,h=tuple(int(v) for v in row["crop_xywh"].split(","))
 with Image.open(source) as src:
  original=src.convert("RGBA").crop((x,y,x+w,y+h))
 with Image.open(installed) as output:
  actual=output.convert("RGBA")
 if actual.size!=(16,16) or original.tobytes()!=actual.tobytes():
  problems.append((id,"pixels not identical to original crop"))
 a=actual.getchannel("A").getextrema()
 if id=="lullaby_white_flower":
  if a!=(0,255):problems.append((id,"cutout foliage missing transparency"))
 elif a!=(255,255):
  problems.append((id,"opaque cube contains transparent source pixels"))
for name in MAIN:
 state=ROOT/"blockstates"/f"{name}.json"
 if not state.is_file():problems.append((name,"missing registered blockstate"));continue
 obj=json.loads(state.read_text(encoding="utf-8"))
 choices=obj.get("variants",{}).get("")
 if name=="lullaby_white_flower":
  if not isinstance(choices,dict):
   problems.append((name,"expected cutout plant blockstate object"))
 else:
  if not isinstance(choices,list) or len(choices)!=3:
   problems.append((name,"expected three weighted model variants"))
   continue
  for v,item in enumerate(choices):
   mid=f"{name}"+(f"_variation_{v}" if v else "")
   if item.get("model")!=f"thefict:block/{mid}":
    problems.append((name,"wrong variant resource reference "+str(item)))
   model=ROOT/"models/block"/(mid+".json")
   if not model.is_file():problems.append((name,"missing model "+mid))
for name in ("lullaby_green_grass","lullaby_pink_grass"):
 for v in (0,1,2):
  mid=name+(f"_variation_{v}" if v else "")
  model=ROOT/"models/block"/(mid+".json")
  obj=json.loads(model.read_text(encoding="utf-8"))
  if obj.get("parent")!="minecraft:block/cube_bottom_top":
   problems.append((name,"grass model wrong parent "+mid))
  expected=f"thefict:block/{name}_side"+(f"_variation_{v}" if v else "")
  if obj.get("textures",{}).get("side")!=expected:
   problems.append((name,"grass side not linked to original crop "+mid))
with REPORT.open("w",encoding="utf-8",newline="") as f:
 writer=csv.writer(f)
 writer.writerow(["resource","problem"])
 writer.writerows(problems)
print("MAIN_RESOURCE_IDS",len(MAIN),"PNG_CHECKED",len(rows),
      "SOURCE_PIXELS_IDENTICAL",len(rows)-sum(p[1]=="pixels not identical to original crop" for p in problems),
      "ISSUES",len(problems))
for r in problems[:30]:print("PROBLEM",r)
if problems:raise SystemExit(1)
