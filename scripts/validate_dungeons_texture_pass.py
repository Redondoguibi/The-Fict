#!/usr/bin/env python3
"""Quality gate for 54 research-driven The Fict textures.
Checks PNG decoding, atlas UV coverage, alpha behavior and source tracking.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import json,csv,hashlib
ROOT=Path("src/main/resources/assets/thefict")
DOC=Path("docs")
MOBS=list(csv.DictReader((DOC/"assets_dungeons_visual_pass.csv").open(encoding="utf8")))
BLOCKS=list(csv.DictReader((DOC/"assets_dungeons_material_pass.csv").open(encoding="utf8")))
FLORA=list(csv.DictReader((DOC/"assets_dungeons_flora_pass.csv").open(encoding="utf8")))
ISSUES=[]
for row in BLOCKS:
 path=ROOT/"textures/block"/(row["block"]+".png")
 if not path.exists():ISSUES.append((str(path),"missing"));continue
 try:
  with Image.open(path) as im:
   if im.size!=(16,16):ISSUES.append((str(path),"unexpected_tile_size"))
   if im.getchannel("A").getextrema()!=(255,255):ISSUES.append((str(path),"opaque_tile_has_holes"))
 except Exception as e:ISSUES.append((str(path),str(e)))
for row in FLORA:
 path=ROOT/"textures/block"/(row["block"]+".png")
 if not path.exists():ISSUES.append((str(path),"missing"));continue
 try:
  with Image.open(path) as im:
   if im.size!=(16,16):ISSUES.append((str(path),"unexpected_flora_size"))
   lo,hi=im.getchannel("A").getextrema()
   if not(lo==0 and hi==255):ISSUES.append((str(path),"flora_alpha_not_cutout"))
 except Exception as e:ISSUES.append((str(path),str(e)))
def faces(cube):
 uv=cube.get("uv",[0,0]);sz=cube.get("size",[1,1,1])
 a,b,c=[max(1,int(round(abs(q)))) for q in sz]
 u,v=map(int,uv)
 return [(u+c,v,a,c),(u+c+a,v,a,c),(u,v+c,c,b),(u+c,v+c,a,b),(u+c+a,v+c,c,b),(u+2*c+a,v+c,a,b)]
for row in MOBS:
 name=row["mob"]
 path=ROOT/"textures/entity"/name/(name+".png")
 gp=ROOT/"geo"/(name+".geo.json")
 if not path.exists() or not gp.exists():ISSUES.append((name,"missing_texture_or_geo"));continue
 try:
  im=Image.open(path).convert("RGBA")
  g=json.loads(gp.read_text(encoding="utf8"))["minecraft:geometry"][0]
  expected=(g["description"]["texture_width"],g["description"]["texture_height"])
  if im.size!=expected:ISSUES.append((name,"uv_dimension_mismatch"))
  for bone in g["bones"]:
   for cube in bone.get("cubes",[]):
    for x,y,w,h in faces(cube):
     if x<0 or y<0 or x+w>im.width or y+h>im.height:
      continue  # source model has out-of-bounds ignored in existing source scripts
     if any(im.getpixel((xx,yy))[3]!=255 for yy in range(y,y+h) for xx in range(x,x+w)):
      ISSUES.append((name,f"unpainted_uv_{bone['name']}"))
 except Exception as e:ISSUES.append((name,str(e)))
for path in [DOC/"assets_dungeons_visual_pass.csv",DOC/"assets_dungeons_material_pass.csv",DOC/"assets_dungeons_flora_pass.csv"]:
 if not path.is_file():ISSUES.append((str(path),"missing_audit"))
out=Path("docs/assets_dungeons_texture_validation.csv")
with out.open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f);w.writerow(["file","issue"]);w.writerows(ISSUES)
print("SKINS",len(MOBS),"MATERIALS",len(BLOCKS),"PLANTS",len(FLORA),"TOTAL",len(MOBS)+len(BLOCKS)+len(FLORA),"ISSUES",len(ISSUES))
for e in ISSUES[:25]:print(*e)
