#!/usr/bin/env python3
"""Produce one sword sprite matching the existing Sift Gold tools.
Uses the vanilla sword silhouette/alpha and existing gold palette.
No other mod textures are replaced.
"""
from pathlib import Path
import os,zipfile,io,hashlib,csv
from PIL import Image,ImageDraw
ROOT=Path("src/main/resources/assets/thefict")
CLIENT=Path(os.environ["APPDATA"])/".minecraft"/"versions"/"1.21.1"/"1.21.1.jar"
OUT=ROOT/"textures/item/sift_gold_sword.png"
PREVIEW=Path("docs/asset_previews/sift_gold_sword_preview.png")
AUDIT=Path("docs/assets_sift_gold_sword_source.csv")
BACK=Path("docs/asset_backups/pre_sift_gold_sword/sift_gold_sword.png")
RAMP=[
 (0.00,(35,26,31)),(0.15,(73,44,39)),(0.30,(111,64,42)),
 (0.48,(150,97,47)),(0.63,(188,133,57)),(0.78,(216,168,77)),
 (0.90,(241,199,111)),(1.00,(255,228,161))]
def lerp(a,b,t):
 return tuple(int(round(a[i]*(1-t)+b[i]*t)) for i in range(3))
def ramp(t):
 t=max(0.,min(1.,t))
 for (p,a),(q,b) in zip(RAMP,RAMP[1:]):
  if t<=q:return lerp(a,b,(t-p)/(q-p))
 return RAMP[-1][1]
def luma(c):return .2126*c[0]+.7152*c[1]+.0722*c[2]
if not CLIENT.is_file():raise FileNotFoundError(f"Expected local 1.21.1 game install: {CLIENT}")
with zipfile.ZipFile(CLIENT) as z:
 raw=z.read("assets/minecraft/textures/item/netherite_sword.png")
 src=Image.open(io.BytesIO(raw)).convert("RGBA")
if src.size!=(16,16):raise ValueError(f"Incorrect vanilla source size {src.size}")
res=Image.new("RGBA",src.size,(0,0,0,0))
for y in range(16):
 for x in range(16):
  r,g,b,a=src.getpixel((x,y))
  if a==0:continue
  if r-g>16 or g-b>10 or r-b>18:
   res.putpixel((x,y),(r,g,b,a))
  else:
   q=max(0.,min(1.,(luma((r,g,b))-10)/129))
   res.putpixel((x,y),ramp(q)+(a,))
if res.getchannel("A").tobytes()!=src.getchannel("A").tobytes():
 raise AssertionError("Sword silhouette/alpha mismatch")
if OUT.exists():
 BACK.parent.mkdir(parents=True,exist_ok=True)
 if not BACK.exists():BACK.write_bytes(OUT.read_bytes())
OUT.parent.mkdir(parents=True,exist_ok=True)
res.save(OUT,"PNG")
PREVIEW.parent.mkdir(parents=True,exist_ok=True)
preview=Image.new("RGBA",(400,210),(30,31,38,255))
draw=ImageDraw.Draw(preview)
others=[("Sift Gold Sword",res),("Sift Gold Pickaxe",Image.open(ROOT/"textures/item/sift_gold_pickaxe.png").convert("RGBA")),
        ("Sift Gold Axe",Image.open(ROOT/"textures/item/sift_gold_axe.png").convert("RGBA"))]
for i,(name,img) in enumerate(others):
 preview.alpha_composite(img.resize((112,112),Image.Resampling.NEAREST),(16+i*130,17))
 draw.text((14+i*130,143),name,fill=(239,235,225))
 draw.text((14+i*130,161),"16 x 16 PNG",fill=(190,194,204))
preview.save(PREVIEW)
AUDIT.parent.mkdir(parents=True,exist_ok=True)
with AUDIT.open("w",newline="",encoding="utf-8") as f:
 writer=csv.writer(f);writer.writerow(["output","vanilla_reference","size","alpha_equal","output_sha256","status"])
 writer.writerow([str(OUT),"vanilla 1.21.1 assets/minecraft/textures/item/netherite_sword.png",
                 "16x16","yes",hashlib.sha256(OUT.read_bytes()).hexdigest(),
                 "Mojang-derived recolour, review asset rights before public distribution"])
print("SWORD_PNG",OUT,"SIZE",res.size,"ALPHA_IDENTICAL",True,"PREVIEW",PREVIEW)
