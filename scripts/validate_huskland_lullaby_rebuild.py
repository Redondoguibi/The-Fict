#!/usr/bin/env python3
"""Check authored MCD2-reference rebuild assets for 1.21.1 resource model integrity."""
from pathlib import Path
from PIL import Image
import csv,json,hashlib
R=Path("src/main/resources/assets/thefict")
A=Path("docs/assets_huskland_lullaby_rebuild_manifest.csv")
V=Path("docs/assets_huskland_lullaby_model_variations.csv")
problems=[]
if not A.is_file():raise SystemExit("manifest missing")
items=list(csv.DictReader(A.open(encoding="utf-8-sig")))
vars=list(csv.DictReader(V.open(encoding="utf-8-sig")))
# Historical 11/11 SHA-256 entries remain in the original manifest. A later
# authorized 15/11 texture pass records the installed bytes separately.
ACTIVE=Path("docs/assets_nov15_huskland_lullaby_active_sha256.csv")
current={r["path"]:r["sha256"] for r in csv.DictReader(ACTIVE.open(encoding="utf8"))} if ACTIVE.is_file() else {}
if len(items)!=61:problems.append(("rebuild","expected_61_png_found_"+str(len(items))))
if current and set(current)!={row["path"] for row in items}:problems.append(("current_baseline","incomplete_path_coverage"))
for row in items:
 p=R/row["path"]
 if not p.is_file():problems.append((str(p),"missing_file"));continue
 if hashlib.sha256(p.read_bytes()).hexdigest()!=current.get(row["path"],row["after_sha256"]):
  problems.append((str(p),"hash_mismatch"))
 try:
  with Image.open(p) as src:
   rgba=src.convert("RGBA")
   if src.size!=(16,16):problems.append((str(p),"wrong_dimensions"))
   lo,hi=rgba.getchannel("A").getextrema()
   if p.name=="lullaby_white_flower.png":
    if (lo,hi)!=(0,255):problems.append((str(p),"flower_alpha"))
   elif (lo,hi)!=(255,255):problems.append((str(p),"opaque_alpha"))
 except Exception as e:problems.append((str(p),"png_invalid:"+str(e)))
for row in vars:
 p=R/row["texture"]
 m=R/row["model"]
 if not p.is_file() or not m.is_file():problems.append((row["block"],"missing_model_or_texture"))
cube_names=(
 "huskland_blue_stone","huskland_orange_stone","huskland_red_stone",
 "lullaby_pale_stone","lullaby_sculk",
 "huskland_blue_stone_cracked","huskland_sand","huskland_sediment",
 "huskland_husk_bone","huskland_fossil","lullaby_cliff_rock","lullaby_hill_rock",
 "lullaby_soil","lullaby_moss","lullaby_sculk_vein","lullaby_luminous_stone",
 "lullaby_green_grass","lullaby_pink_grass"
)
for name in cube_names:
 path=R/"blockstates"/(name+".json")
 if not path.is_file():problems.append((name,"missing_blockstate"));continue
 try:
  variants=json.loads(path.read_text(encoding="utf8"))["variants"][""]
  if not isinstance(variants,list) or len(variants)!=3:problems.append((name,"expected_3_weighted_models"));continue
  for variant in variants:
   modelname=variant["model"]
   if not modelname.startswith("thefict:block/"):problems.append((name,"wrong_namespace"))
   p=R/"models"/(modelname.split(":",1)[1]+".json")
   if not p.is_file():problems.append((name,"missing_weighted_model_"+str(p)))
 except Exception as e:problems.append((name,"blockstate_invalid:"+str(e)))
for name in ("lullaby_green_grass","lullaby_pink_grass"):
 for suff in ("","_variation_1","_variation_2"):
  path=R/"models/block"/(name+suff+".json")
  if not path.is_file():problems.append((name+suff,"grass_model_missing"));continue
  obj=json.loads(path.read_text(encoding="utf8"))
  if obj.get("parent")!="minecraft:block/cube_bottom_top":problems.append((name+suff,"grass_wrong_parent"))
  for field in ("top","side","bottom"):
   loc=obj.get("textures",{}).get(field,"")
   if not loc.startswith("thefict:block/"):problems.append((name+suff,"grass_missing_"+field))
   else:
    target=R/"textures"/(loc.split(":",1)[1]+".png")
    if not target.exists():problems.append((name+suff,"grass_reference_missing_"+field))
with Path("docs/assets_huskland_lullaby_qa_report.csv").open("w",encoding="utf8",newline="") as f:
 w=csv.writer(f);w.writerow(["path","problem"]);w.writerows(problems)
print("REBUILT_PNG",len(items),"NEW_VARIATIONS",len(vars),
 "WEIGHTED_BLOCKS",len(cube_names),"VALIDATION_ISSUES",len(problems))
for row in problems[:25]:print(*row)
if problems:raise SystemExit(1)
