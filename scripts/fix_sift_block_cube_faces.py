#!/usr/bin/env python3
"""Fix full-cube models to use their already-existing top/side/bottom art.

No Java changes; confirm source models are simple cube_all before rewriting.
"""
from pathlib import Path
import json,shutil,csv,hashlib
ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_nov11_cube_face_models")
OUT=Path("docs/assets_nov11_cube_face_models.csv")
D={
 "meadow_teal_grass":("meadow_teal_grass","meadow_teal_grass_side","meadow_pink_soil"),
 "lullaby_green_grass":("lullaby_green_grass","lullaby_green_grass_side","lullaby_soil"),
 "meadow_red_sculk":("meadow_red_sculk","meadow_red_sculk_side","meadow_red_sculk")
}
rows=[]
for block,(top,side,bottom) in D.items():
 path=ROOT/"models/block"/f"{block}.json"
 if not path.exists():raise FileNotFoundError(path)
 old=json.loads(path.read_text(encoding="utf8"))
 if old.get("parent")!="minecraft:block/cube_all":
  raise ValueError(f"{block} was not cube_all; stop to avoid stomping Codex work")
 for name in (top,side,bottom):
  if not (ROOT/"textures/block"/(name+".png")).is_file():
   raise FileNotFoundError(name)
 backup=BACK/path.relative_to(ROOT)
 backup.parent.mkdir(parents=True,exist_ok=True)
 if not backup.exists():shutil.copy2(path,backup)
 oldhash=hashlib.sha256(path.read_bytes()).hexdigest()
 obj={"parent":"minecraft:block/cube_bottom_top","textures":{
  "top":f"thefict:block/{top}",
  "side":f"thefict:block/{side}",
  "bottom":f"thefict:block/{bottom}",
  "particle":f"thefict:block/{side}"
 }}
 path.write_text(json.dumps(obj,indent=2)+"\n",encoding="utf8")
 rows.append((block,top,side,bottom,oldhash,hashlib.sha256(path.read_bytes()).hexdigest()))
with OUT.open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f);w.writerow(["block","top","side","bottom","old_sha256","new_sha256"]);w.writerows(rows)
print("CUBE_FACE_MODELS_FIXED",len(rows))
