#!/usr/bin/env python3
"""Hand-designed 16px cutout vegetation for The Fict's three Sift biomes.

Foliage shapes researched against local Dungeons/WellspringPlains sprite
atlases; no game pixel data is copied. No randomized dots or smears.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import shutil,csv,hashlib

ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_dungeons_flora_pass")
REPORT=Path("docs/assets_dungeons_flora_pass.csv")
P={
"sift_blue_grass":        ("#194e64","#278da4","#63ccce","#c0f2e4","grass"),
"sift_tall_blue_grass":   ("#174a67","#2e95a5","#7ed4d1","#daf6e6","tall"),
"sift_pale_blue_flower":  ("#205c74","#4fb9ba","#9be5df","#e4fcf1","flower"),
"sift_green_flower":      ("#35684e","#5ba47e","#94dab1","#eddf9b","flower"),
"sift_yellow_flower":     ("#506b46","#81ab68","#edbb5b","#ffeb9b","flower"),
"sift_pink_flower":       ("#794e70","#b9749d","#eab0c2","#ffe0c3","flower"),
"sift_hanging_blue_vines":("#19506b","#4f9aa8","#9fcecc","#e4f1e6","vines"),
"sift_coral_sprout":      ("#704457","#b5677e","#ec9d8d","#f3d0a9","coral"),
"sift_hills_fungus":     ("#41545d","#7e9094","#c9b7b5","#f0d7cf","fungus"),
"sift_hills_sculk_sprouts":("#213c50","#397b89","#75b9b7","#bff7e8","sculk"),
"sift_glow_grass":       ("#244f62","#548d9c","#a3ddd4","#e2fff0","grass"),
"sift_orange_reed":      ("#674456","#ac6b65","#e1a66e","#f7ddb0","reed"),
"lullaby_white_flower":  ("#3c634f","#6a9d72","#c9dfbd","#f9fff0","flower")
}
def rgba(h):return tuple(bytes.fromhex(h[1:]))+(255,)
def line(d,xy,c,w=1):d.line(xy,fill=c,width=w)
def px(d,x,y,c):d.point((x,y),fill=c)
def shape(d,coords,c):d.polygon(coords,fill=c)
def draw(name,colors,kind):
 deep,base,light,glow=[rgba(c) for c in colors]
 im=Image.new("RGBA",(16,16),(0,0,0,0));d=ImageDraw.Draw(im)
 if kind in ("grass","tall"):
  stems=[(3,10),(6,7),(9,10),(12,8)] if kind=="grass" else [(2,5),(6,2),(9,6),(13,3)]
  for i,(x,top) in enumerate(stems):
   dx=-1 if i%2==0 else 1
   shape(d,[(x-1,15),(x,15),(x+dx,top+3),(x+dx,top)],deep)
   line(d,[(x,15),(x+dx,top+2)],base)
   line(d,[(x+dx,top+3),(x+dx,top)],light)
   if i%2==0:
    line(d,[(x,11),(x-2,9)],light)
    px(d,x-2,9,glow)
   else:
    line(d,[(x,12),(x+2,10)],light)
    px(d,x+2,10,glow)
  shape(d,[(4,15),(7,13),(10,15)],base)
  if kind=="tall":
   # grass fronds crossed, without isolated square artifacts
   line(d,[(6,7),(3,5),(2,5)],glow)
   line(d,[(9,8),(12,6),(14,6)],light)
 elif kind=="flower":
  def bloom(cx,cy,warm=False):
   if cx<2 or cx>13 or cy<2 or cy>11:return
   petals=glow if not warm else light
   shape(d,[(cx,cy-2),(cx+1,cy-1),(cx+2,cy),(cx+1,cy+1),(cx,cy+2),(cx-1,cy+1),(cx-2,cy)],petals)
   px(d,cx,cy,deep)
   px(d,cx+1,cy-1,light)
  for x,y in ((4,6),(11,4)):
   line(d,[(x,15),(x, y+1)],deep)
   line(d,[(x-1,13),(x-3,11)],base)
   shape(d,[(x-2,11),(x-3,10),(x-1,11)],light)
   line(d,[(x,10),(x+2,8)],base)
   px(d,x+2,8,light)
   bloom(x,y,warm=(name=="sift_yellow_flower"))
 elif kind=="vines":
  for i,(x,ext) in enumerate(((2,10),(6,15),(11,12),(14,9))):
   d.rectangle((x,0,x+1,2),fill=base)
   line(d,[(x+1,2),(x+(1 if i%2 else 0),ext)],base)
   line(d,[(x,4),(x-2,5)],light)
   line(d,[(x,7),(x+2,8)],light)
   if ext>=10:line(d,[(x,9),(x-2,11)],glow)
   px(d,x,ext,glow)
 elif kind=="coral":
  line(d,[(7,15),(7,10),(5,7),(5,4)],base,2)
  line(d,[(8,12),(11,9),(11,5)],light,2)
  line(d,[(5,9),(2,7),(2,4)],deep)
  line(d,[(11,8),(13,6),(14,3)],light)
  shape(d,[(3,5),(5,3),(6,5),(5,7)],glow)
  shape(d,[(10,4),(12,2),(13,4),(12,6)],glow)
  px(d,7,11,deep)
 elif kind=="fungus":
  for x,y,w in ((4,8,7),(11,10,5)):
   line(d,[(x,y),(x,15)],base,2)
   shape(d,[(x-w//2,y),(x-w//2+1,y-3),(x+1,y-4),(x+w//2,y-2),(x+w//2,y)],deep)
   line(d,[(x-w//2+1,y-2),(x+1,y-3),(x+w//2-1,y-1)],light)
   px(d,x,y-2,glow)
 elif kind=="sculk":
  for x,top in ((3,8),(7,3),(12,7)):
   line(d,[(x,15),(x+1,top+2),(x,top)],deep,2)
   line(d,[(x+1,top+2),(x,top)],base)
   shape(d,[(x-2,top),(x,top-2),(x+2,top),(x,top+2)],light)
   px(d,x,top,glow)
  line(d,[(7,13),(10,11),(12,10)],base)
 elif kind=="reed":
  for x,top in ((3,7),(6,4),(10,3),(13,6)):
   line(d,[(x,15),(x,top)],deep,2)
   line(d,[(x,top+5),(x,top+1)],base)
   shape(d,[(x-1,top+2),(x,top),(x+1,top),(x+2,top+2),(x+1,top+4)],light)
   px(d,x,top+1,glow)
  line(d,[(6,12),(3,10)],base)
 return im
BACK.mkdir(parents=True,exist_ok=True)
rows=[]
for name,(*colors,kind) in P.items():
 p=ROOT/"textures/block"/(name+".png")
 if not p.exists():continue
 target=BACK/p.relative_to(ROOT)
 target.parent.mkdir(parents=True,exist_ok=True)
 if not target.exists():shutil.copy2(p,target)
 old=hashlib.sha256(p.read_bytes()).hexdigest()
 im=draw(name,colors,kind)
 assert im.size==(16,16)
 assert len({im.getpixel((x,y))[3] for x in range(16) for y in range(16)})>1
 im.save(p)
 rows.append((name,kind,old,hashlib.sha256(p.read_bytes()).hexdigest()))
with REPORT.open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f);w.writerow(["block","flora_type","sha256_before","sha256_after"]);w.writerows(rows)
print("FLORA_TEXTURES_REPAINTED",len(rows))
