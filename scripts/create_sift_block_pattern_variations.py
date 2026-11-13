#!/usr/bin/env python3
"""Data-only random alternative patterns for selected generic cube_all blocks.

Minecraft Java 1.21.1 supports a weighted list for a single blockstate variant.
Create 2 alternative PNGs and block model JSONs for 7 source-original blocks.
No Java changes, no MCD2 pixels copied, preserve IDs and original models.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import json,csv,shutil,hashlib

ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_nov11_variant_blockstates")
REPORT=Path("docs/assets_nov11_block_variants.csv")
PREVIEW=Path("docs/asset_previews/nov11_block_variants_preview.png")
def sha256(p):return hashlib.sha256(p.read_bytes()).hexdigest()
BLOCKS=(
 "meadow_red_sculk",
 "meadow_pink_soil",
 "huskland_blue_stone",
 "huskland_orange_stone",
 "huskland_red_stone",
 "lullaby_pale_stone",
 "lullaby_sculk"
)
BACK.mkdir(parents=True,exist_ok=True)
rows=[]
preview=Image.new("RGB",(7*146,98),(28,30,38));d=ImageDraw.Draw(preview)
for i,name in enumerate(BLOCKS):
 source=ROOT/"textures/block"/(name+".png")
 base_model=ROOT/"models/block"/(name+".json")
 state=ROOT/"blockstates"/(name+".json")
 if not (source.is_file() and base_model.is_file() and state.is_file()):
  raise FileNotFoundError(name)
 model_data=json.loads(base_model.read_text(encoding="utf8"))
 state_data=json.loads(state.read_text(encoding="utf8"))
 expect={"variants":{"":{"model":f"thefict:block/{name}"}}}
 if state_data!=expect or model_data.get("parent")!="minecraft:block/cube_all":
  raise ValueError(f"unsafe blockstate variant/parent: {name}. Not overwriting.")
 # Back up only existing JSON. All original source texture backups made by previous script.
 backup=BACK/state.relative_to(ROOT)
 backup.parent.mkdir(parents=True,exist_ok=True)
 if not backup.exists():shutil.copy2(state,backup)
 with Image.open(source) as src:base=src.convert("RGBA")
 alt=[
  base.transpose(Image.Transpose.TRANSPOSE),  # moves clumps and fissures in natural pattern
  base.transpose(Image.Transpose.FLIP_LEFT_RIGHT).transpose(Image.Transpose.ROTATE_180)
 ]
 for ix,img in enumerate(alt,1):
  path=ROOT/"textures/block"/f"{name}_variation_{ix}.png"
  img.save(path,"PNG")
  model=ROOT/"models/block"/f"{name}_variation_{ix}.json"
  obj={"parent":"minecraft:block/cube_all","textures":{"all":f"thefict:block/{name}_variation_{ix}"}}
  model.write_text(json.dumps(obj,indent=2)+"\n",encoding="utf8")
  rows.append((name,ix,sha256(path),sha256(model)))
 choices=[{"model":f"thefict:block/{name}"},{"model":f"thefict:block/{name}_variation_1"},{"model":f"thefict:block/{name}_variation_2"}]
 state.write_text(json.dumps({"variants":{"":choices}},indent=2)+"\n",encoding="utf8")
 # Display a deterministic but mixed 3x3, rather than a fake all-same tile preview
 d.text((i*146+4,2),name[:22],fill=(233,231,230))
 for cy in range(3):
  for cx in range(3):
   which=(cx+cy*2+(i%3))%3
   selected=(base,alt[0],alt[1])[which]
   enlarged=selected.resize((24,24),Image.Resampling.NEAREST)
   preview.paste(enlarged,(i*146+10+cx*24,20+cy*24),enlarged)
PREVIEW.parent.mkdir(parents=True,exist_ok=True)
preview.save(PREVIEW,"PNG")
with REPORT.open("w",encoding="utf8",newline="") as f:
 writer=csv.writer(f)
 writer.writerow(["block","variation","texture_sha256","block_model_sha256"])
 writer.writerows(rows)
print("CUBE_ALL_BLOCKSTATES_WEIGHTED",len(BLOCKS),"ALT_PNG",len(rows),"ALT_MODELS",len(rows))
print("PREVIEW",PREVIEW)

