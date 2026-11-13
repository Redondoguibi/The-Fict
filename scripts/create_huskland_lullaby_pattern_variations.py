#!/usr/bin/env python3
"""Minecraft 1.21.1 weighted model variations for hand-rebuilt Carapace/MeadowA2 blocks.
Goes through existing cube_all, prevents adding variants to unknown blockstates.
No resource files from MCD2 copied. Each PNG generated from an authored material
function with another arrangement of hand-placed details.
"""
from pathlib import Path
from PIL import Image
import runpy, json, shutil, csv, hashlib

ROOT=Path("src/main/resources/assets/thefict")
BACKUP=Path("docs/asset_backups/pre_mcd2_huskland_lullaby_variants")
MANIFEST=Path("docs/assets_huskland_lullaby_model_variations.csv")
BACKUP.mkdir(parents=True,exist_ok=True)
# This also regenerates all 21 source tiles deterministically and preserves their backups.
r=runpy.run_path("scripts/rebuild_huskland_lullaby_mcd2.py")
render=r["render"]

CUBE_ALL=(
 "huskland_blue_stone_cracked","huskland_sand","huskland_sediment",
 "huskland_husk_bone","huskland_fossil",
 "lullaby_cliff_rock","lullaby_hill_rock","lullaby_soil",
 "lullaby_moss","lullaby_sculk_vein","lullaby_luminous_stone"
)
GRASSES=(
 ("lullaby_green_grass","lullaby_green_grass_side"),
 ("lullaby_pink_grass","lullaby_pink_grass_side")
)

def guard_state(name):
 p=ROOT/"blockstates"/f"{name}.json"
 if not p.is_file():raise FileNotFoundError(p)
 obj=json.loads(p.read_text(encoding="utf8"))
 if obj!={"variants":{"":{"model":f"thefict:block/{name}"}}}:
  raise ValueError(f"Unsafe unknown blockstate {name}: {obj}")
 b=BACKUP/p.relative_to(ROOT)
 b.parent.mkdir(parents=True,exist_ok=True)
 if not b.exists():shutil.copy2(p,b)
 return p
def backup_model(path):
 b=BACKUP/path.relative_to(ROOT)
 b.parent.mkdir(parents=True,exist_ok=True)
 if not b.exists():shutil.copy2(path,b)
def save_variant(name,v):
 p=ROOT/"textures/block"/f"{name}_variation_{v}.png"
 if p.exists():raise FileExistsError(f"variant already exists unexpectedly: {p}")
 img=render(name,v)
 if img.size!=(16,16):raise ValueError("bad pixels")
 img.save(p,"PNG")
 return p
def make_model(name,v,top,side=None,bottom=None):
 model=ROOT/"models/block"/f"{name}_variation_{v}.json"
 if model.exists():raise FileExistsError(model)
 if side is None:
  obj={"parent":"minecraft:block/cube_all","textures":{"all":f"thefict:block/{top}"}}
 else:
  obj={"parent":"minecraft:block/cube_bottom_top","textures":{
   "top":f"thefict:block/{top}","side":f"thefict:block/{side}",
   "bottom":f"thefict:block/{bottom}","particle":f"thefict:block/{side}"}}
 model.write_text(json.dumps(obj,indent=2)+"\n",encoding="utf8")
 return model

rows=[]
for name in CUBE_ALL:
 state=guard_state(name)
 model=ROOT/"models/block"/f"{name}.json"
 if json.loads(model.read_text(encoding="utf8")).get("parent")!="minecraft:block/cube_all":
  raise ValueError(f"not cube_all: {name}")
 options=[{"model":f"thefict:block/{name}"}]
 for v in (1,2):
  img=save_variant(name,v)
  alt_model=make_model(name,v,f"{name}_variation_{v}")
  options.append({"model":f"thefict:block/{name}_variation_{v}"})
  rows.append((name,v,"cube_all",img.relative_to(ROOT).as_posix(),alt_model.relative_to(ROOT).as_posix()))
 state.write_text(json.dumps({"variants":{"":options}},indent=2)+"\n",encoding="utf8")
for name,side in GRASSES:
 state=guard_state(name)
 base=ROOT/"models/block"/f"{name}.json"
 original=json.loads(base.read_text(encoding="utf8"))
 if original.get("parent") not in ("minecraft:block/cube_all","minecraft:block/cube_bottom_top"):
  raise ValueError(f"unexpected grass model: {name}")
 bottom="lullaby_soil"
 backup_model(base)
 parent={"parent":"minecraft:block/cube_bottom_top","textures":{
  "top":f"thefict:block/{name}","side":f"thefict:block/{side}",
  "bottom":f"thefict:block/{bottom}","particle":f"thefict:block/{side}"}}
 base.write_text(json.dumps(parent,indent=2)+"\n",encoding="utf8")
 choices=[{"model":f"thefict:block/{name}"}]
 for v in (1,2):
  top_img=save_variant(name,v)
  side_img=save_variant(side,v)
  alt_model=make_model(name,v,f"{name}_variation_{v}",f"{side}_variation_{v}",bottom)
  choices.append({"model":f"thefict:block/{name}_variation_{v}"})
  rows.append((name,v,"cube_bottom_top",top_img.relative_to(ROOT).as_posix(),alt_model.relative_to(ROOT).as_posix()))
  rows.append((side,v,"cube_side_texture",side_img.relative_to(ROOT).as_posix(),alt_model.relative_to(ROOT).as_posix()))
 state.write_text(json.dumps({"variants":{"":choices}},indent=2)+"\n",encoding="utf8")
with MANIFEST.open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f)
 w.writerow(["block","variation","kind","texture","model"])
 w.writerows(rows)
print("NEW_VARIATION_PNG",len(rows),"BLOCKSTATE_ALTERNATIVES",len(CUBE_ALL)+len(GRASSES),
      "ADDITIONAL_MODELS",2*(len(CUBE_ALL)+len(GRASSES)))
