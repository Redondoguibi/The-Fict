#!/usr/bin/env python3
"""Improve The Fict-created cutout plants; each file remains a 16x16 PNG with alpha.
Do not touch licensed Mielon resources.
"""
from PIL import Image,ImageDraw
from pathlib import Path
import csv,hashlib,random,zlib
R=Path("src/main/resources/assets/thefict")
owned={x["path"] for x in csv.DictReader(Path("docs/assets_original_generated.csv").open(encoding="utf-8-sig"))}
colors={
 'sift_blue_grass':("#0c536a","#189bb5","#52dee1","grass"),
 'sift_tall_blue_grass':("#0d6376","#39bcd0","#95f4ea","tall"),
 'sift_pale_blue_flower':("#26666d","#8ed4e3","#e5ffff","flower"),
 'sift_green_flower':("#296e53","#63c09b","#c4f4ac","flower"),
 'sift_yellow_flower':("#496342","#c8b66b","#ffe7a4","flower"),
 'sift_pink_flower':("#6f4971","#b778a2","#efc7dc","flower"),
 'sift_hanging_blue_vines':("#124b64","#5aa8bb","#c1f5f0","vines"),
 'sift_coral_sprout':("#7a3b54","#ce788e","#efc3aa","sprout"),
 'sift_hills_fungus':("#58637c","#a8a4c6","#e5d8eb","mushroom"),
 'sift_hills_sculk_sprouts':("#1c3345","#4f7f9b","#9bd3dd","sprout"),
 'sift_glow_grass':("#245f6c","#4bb5ac","#c2fff4","grass"),
 'sift_orange_reed':("#655042","#c38554","#ffda91","tall"),
 'lullaby_white_flower':("#436f5d","#aecab9","#f7fcf0","flower")
}
def rgb(h):return tuple(bytes.fromhex(h.lstrip("#")))
def draw_one(name,shade,accent,highlight,kind):
 r=random.Random(zlib.crc32((name+'-v2').encode()))
 c0,c1,c2=[rgb(c) for c in (shade,accent,highlight)]
 im=Image.new("RGBA",(16,16),(0,0,0,0));d=ImageDraw.Draw(im)
 if kind in ("grass","tall","sprout"):
  count=4 if kind=="grass" else 5 if kind=="tall" else 3
  for i in range(count):
   x=2+i*3+r.choice((0,0,1)); h=(6 if kind=='grass' else 11 if kind=='tall' else 8)+r.randint(-2,2)
   y0=max(1,15-h)
   d.line([(x,15),(x+r.choice((-1,0,0,1)),y0)],fill=c0+(255,),width=1)
   if kind!='sprout':
    for dy in range(2,h,3):
     y=15-dy
     d.line([(x,y),(max(0,x-2),max(0,y-2))],fill=c1+(255,),width=1)
   d.point((x,y0),fill=c2+(230,))
 if kind=="flower":
  for x, y, col in ((5,6,c1),(10,4,c2)):
   d.line([(x,15),(x,y+1)],fill=c0+(255,),width=1)
   for direction in (-1,1):
    d.line([(x,11),(x+direction*2,10)],fill=c1+(255,))
   d.rectangle((x-1,y-1,x+1,y+1),fill=col+(255,))
   d.point((x,y),fill=c0+(255,))
 if kind=="vines":
  for x in (2,6,11,14):
   y=8+r.randrange(4,8)
   d.line((x,0,x,y),fill=c0+(255,),width=1)
   for yy in range(2,y-1,3):
    d.point((max(0,x-2),yy),fill=c1+(255,))
    d.point((min(15,x+1),yy+1),fill=c2+(240,))
 if kind=="mushroom":
  for x in (4,11):
   d.rectangle((x,8,x+1,15),fill=c0+(255,))
   d.polygon([(x-3,8),(x-2,5),(x+3,5),(x+4,8)],fill=c1+(255,))
   d.point((x+1,6),fill=c2+(255,))
 return im
rows=[]
for name,(a,b,c,style) in colors.items():
 rel=f"textures/block/{name}.png";p=R/rel
 if not p.exists() or rel not in owned:continue
 before=hashlib.sha256(p.read_bytes()).hexdigest()
 draw_one(name,a,b,c,style).save(p)
 after=hashlib.sha256(p.read_bytes()).hexdigest()
 rows.append((rel,before,after,style))
with Path("docs/assets_flora_refinement.csv").open("w",newline="",encoding="utf8") as f:
 writer=csv.writer(f);writer.writerow(["path","sha256_before","sha256_after","type"]);writer.writerows(rows)
print("FLORA_REFINED",len(rows))
