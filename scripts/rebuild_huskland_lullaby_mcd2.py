#!/usr/bin/env python3
"""Humbler Huskland & Lullaby Hills block art repair -- 2026-11-11.
Hand-authored 16x16 sprites drawn using MCD2 visual references, not copied pixels.
Source regions: local Environment/CarapaceA1 (Humbler) and Environment/MeadowsA2 (Lullaby).
Lullaby gameplay references: grey cliff, brown earth, green grass, white flowers;
MeadowA2 asset atlas additionally documents muted mauve foliage.
No Java source edits; keeps names and UVs. Backups always saved.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import json,csv,shutil,hashlib

R=Path("src/main/resources/assets/thefict")
B=Path("docs/asset_backups/pre_mcd2_huskland_lullaby_rebuild")
QA=Path("docs/asset_previews")
AUDIT=Path("docs/assets_huskland_lullaby_rebuild_manifest.csv")
QA.mkdir(parents=True,exist_ok=True)
B.mkdir(parents=True,exist_ok=True)

# Palettes based on sampled visual ranges of MCD2 atlas:
# CarapaceA1/T_CarapaceBoulder: cyan grey ~ #587D86; sand ~ #EFD3AD;
# coral rock ~ #B24955; Carapaces01: limestone/bone #9D9B92.
# MeadowA2/T_MeadowA2_BGTex #605968, natural gameplay cliffs grey
# and grass green; foliage atlas lavender and violet accents.
PALETTES={
"huskland_blue_stone":            ("blue",("#38535F","#4A6D79","#587D86","#6D8B93","#8FA5A5","#B7BEAF")),
"huskland_blue_stone_cracked":    ("blue_cracks",("#364D5B","#4B6875","#587D86","#719098","#94AAA9","#BCC5B8")),
"huskland_orange_stone":          ("coral",("#6A3743","#954851","#B25055","#C76B66","#DD9182","#E9B298")),
"huskland_red_stone":             ("coral_dark",("#4A293C","#753545","#A14451","#B64A58","#CE6970","#E38B87")),
"huskland_sand":                  ("sand",("#AA9278","#C4AB8D","#E8CEA9","#F1D8B5","#F9E4C8","#FFF0DC")),
"huskland_sediment":              ("sediment",("#6A5360","#9B6F6F","#BA8A7D","#CEAA92","#E8C5A1","#F1DDC3")),
"huskland_husk_bone":             ("bone",("#666762","#89897E","#9D9B92","#B8B5A7","#D0CBBB","#E9E0CB")),
"huskland_fossil":                ("fossil",("#3C5462","#587D86","#78969A","#A4A59A","#D0C7AD","#E9DBC3")),
"lullaby_cliff_rock":             ("cliff",("#657176","#858F90","#9EA7A4","#B2B8B1","#C9CEC5","#DBDCD1")),
"lullaby_pale_stone":             ("chalk",("#839596","#9DAAA6","#B4BCB7","#C6C9BF","#D7DAD0","#E7E9E0")),
"lullaby_hill_rock":              ("hill",("#4F4A57","#655D6B","#78747C","#949092","#B1A9A4","#CFCEC3")),
"lullaby_soil":                   ("soil",("#5A504A","#73665C","#92816C","#AA977F","#C0AA8C","#DDC7A7")),
"lullaby_green_grass":            ("grass",("#345A35","#4E7E45","#6E9B50","#8DBB62","#A9D384","#C8E6A4")),
"lullaby_green_grass_side":       ("grass_side",("#524C43","#806C57","#A48A6E","#65994E","#92BC69","#C2DF92")),
"lullaby_pink_grass":             ("mauve",("#4D584E","#65735C","#87936F","#ABAC85","#BEB3A1","#D5B1C8")),
"lullaby_pink_grass_side":        ("mauve_side",("#524F4A","#786A62","#A08D78","#927B78","#BBA19B","#D9B5C5")),
"lullaby_moss":                   ("moss",("#314A35","#486847","#638F59","#8DAA78","#B4C99A","#DCE5BF")),
"lullaby_sculk":                  ("sculk",("#1C323D","#294954","#376370","#487F83","#6AA9A0","#ADD4C4")),
"lullaby_sculk_vein":             ("sculk_vein",("#192D3A","#264652","#346372","#487C81","#7CACAD","#B2D5C7")),
"lullaby_luminous_stone":         ("glow",("#4C666F","#718A8D","#97A9A5","#B0BFBA","#D7DCCE","#DAF6DF")),
"lullaby_white_flower":           ("flower",("#3C583B","#5C804E","#9AB67C","#D3DCC1","#F2F3E9","#E5D18A")),
}
def hexrgba(h):return tuple(bytes.fromhex(h.lstrip("#")))+(255,)
def L(draw,pts,color,w=1):draw.line(pts,fill=color,width=w)
def P(draw,pts,color):draw.polygon(pts,fill=color)
def dot(draw,x,y,c):draw.point((x,y),fill=c)
def patch(draw,xy,colors,idx):
 # small authored 2-4 pixel rock cluster at a coordinate
 x,y=xy;c=colors
 if idx%3==0:P(draw,[(x,y),(x+2,y),(x+3,y+1),(x+1,y+2),(x,y+1)],c[3])
 if idx%3==1:P(draw,[(x,y),(x+1,y-1),(x+3,y),(x+2,y+2),(x,y+1)],c[1])
 if idx%3==2:P(draw,[(x,y),(x+2,y-1),(x+3,y+1),(x+2,y+2),(x,y+2)],c[4])
def clasts(d,c,v=0,pale=False):
 # twenty edited mini-clusters rather than the old single massive polygon.
 points=[
 (1,1),(6,0),(11,1),(3,4),(8,4),(13,5),(0,8),(5,8),
 (10,8),(14,9),(2,12),(7,12),(12,13),(5,15),(10,2),
 (1,5),(8,15),(12,11)
 ]
 if v==1:
  points=[((x+5+((i%3)*2))%16,(y+7+((i%2)*3))%16) for i,(x,y) in enumerate(points)]
 if v==2:
  points=[((x+9+((i%4)*3))%16,(y+3+((i%3)*2))%16) for i,(x,y) in enumerate(points)]
 for i,(x,y) in enumerate(points):
  if x>12 or y>13:continue
  patch(d,(x,y),c,(i+v)%3)
 # Short, isolated geometric edges emulate stone's broken planes.
 edges=[
 (0,3,2,3),(7,3,9,3),(12,7,14,7),(3,10,5,10),
 (8,13,10,13),(13,15,15,15),(1,14,2,14)
 ]
 for i,(x,y,xx,yy) in enumerate(edges):
  sh= c[4] if (i+v)%2==0 else c[0]
  L(d,[(x,y),(xx,yy)],sh)
 if pale:
  for x,y in [(2,3),(8,6),(12,12)]:dot(d,x,y,c[5])
def stone(d,c,v=0):clasts(d,c,v)
def blue_cracks(d,c,v=0):
 clasts(d,c,v)
 veins=[
  [(1,5),(3,6),(4,8),(6,8)],
  [(8,1),(9,4),(11,5)],
  [(11,10),(13,11),(13,14)],
 ]
 for i,pts in enumerate(veins):
  if v==1:pts=[((x+3)%16,y) for x,y in pts]
  if v==2:pts=[(x,(y+4)%16) for x,y in pts]
  L(d,pts,c[0])
  x,y=pts[-1];dot(d,x,y,c[3])
def coral(d,c,v=0):
 # carapace original has organic/scalloped rock, not flat orange cuboids
 clasts(d,c,v)
 wavy=[
  [(0,5),(2,4),(4,5),(6,4)],
  [(9,2),(11,3),(12,5),(15,5)],
  [(3,11),(5,10),(7,11),(8,13)],
  [(12,9),(11,11),(13,13),(15,12)]
 ]
 for i,coords in enumerate(wavy):
  if v==1:coords=[((x+4)%16,y) for x,y in coords]
  if v==2:coords=[(x,(y+4)%16) for x,y in coords]
  L(d,coords,c[1] if i%2==0 else c[4])
 for x,y in [(6,6),(12,2),(3,14)]:dot(d,x,y,c[5])
def coral_dark(d,c,v=0):
 coral(d,c,v)
 for x,y in [(1,9),(10,4),(14,13),(5,3)]:
  d.rectangle((x,y,x+1,y+1),fill=c[0])
def sand(d,c,v=0):
 # fine beige dust with broken horizontal drift lines, not stone patches
 layers=[[(0,2),(4,2),(6,3)],[(9,1),(13,1),(15,2)],
         [(1,6),(5,6),(7,7)],[(10,5),(13,5),(15,6)],
         [(0,10),(4,9),(7,10)],[(8,12),(12,12),(15,13)],
         [(2,15),(5,14),(8,15)]]
 for i,coords in enumerate(layers):
  if v==1:coords=[((x+3)%16,y) for x,y in coords]
  if v==2:coords=[(x,(y+5)%16) for x,y in coords]
  L(d,coords,c[1] if i%3==0 else c[4])
 # irregular little sediment flakes, each a 2px cluster
 for i,(x,y) in enumerate([(3,0),(12,3),(2,5),(7,9),(13,9),(5,12),(10,14)]):
  d.rectangle((x,y,x+1,y),fill=c[2] if i%2 else c[5])
 for x,y in [(5,3),(0,12),(11,7),(7,14)]:dot(d,x,y,c[0])
def sediment(d,c,v=0):
 sand(d,c,v)
 for coords in [[(1,3),(4,4),(6,4)],[(10,7),(13,7),(15,8)],[(2,11),(5,10),(7,11)]]:
  L(d,coords,c[0])
 for x,y in [(3,4),(6,10),(12,12)]:dot(d,x,y,c[1])
def bone(d,c,v=0):
 # pale solid fossil with mineral pores; source Carapaces01 is grey-beige
 stone(d,c,v)
 for a,b in [((1,5),(4,5)),((9,3),(12,4)),((4,11),(7,11)),((10,14),(13,13))]:
  L(d,[a,b],c[5])
 for x,y in [(2,4),(6,3),(12,8),(7,13)]:dot(d,x,y,c[0])
def fossil(d,c,v=0):
 # Carapace embedded ribs: pale pieces, not one giant white diagonal crack.
 clasts(d,c,v)
 ribs=[
  [(1,5),(4,5),(6,4)],
  [(5,5),(6,7),(5,9)],
  [(10,10),(12,9),(14,9)],
  [(12,9),(12,12),(13,13)]
 ]
 for pts in ribs:L(d,pts,c[4])
 for x,y in [(4,4),(5,8),(12,10),(13,12)]:dot(d,x,y,c[5])
def cliff(d,c,v=0):
 # Lullaby gameplay: quiet light gray cliff with larger low contrast planes
 clasts(d,c,v,pale=True)
 for pts in [[(0,6),(3,6),(5,7)],[(8,11),(12,11),(15,10)],[(4,2),(6,2)]]:
  L(d,pts,c[1])
def chalk(d,c,v=0):
 clasts(d,c,v,pale=True)
 for x,y in [(1,4),(5,7),(10,10),(14,14)]:dot(d,x,y,c[5])
def hill(d,c,v=0):
 clasts(d,c,v)
 # MA2 background has mauve slate/stone as an accent in caves
 for pts in [[(2,9),(4,9),(5,10)],[(10,3),(13,3)],[(8,14),(12,15)]]:
  L(d,pts,c[1])
def soil(d,c,v=0):
 # warm gray-brown dirt exposed on underside of grassy cliff
 clasts(d,c,v)
 for x,y in [(2,4),(9,8),(5,13),(14,11)]:dot(d,x,y,c[5])
def grass(d,c,v=0):
 # game grass: coherent clover/short-blade mats, not olive stone.
 groups=[
  ([(0,1),(3,0),(5,2),(4,4),(1,4)],3),
  ([(7,0),(11,1),(12,4),(9,5),(6,3)],4),
  ([(12,6),(15,5),(15,9),(12,10),(10,8)],3),
  ([(1,7),(4,6),(6,8),(5,11),(1,10)],4),
  ([(7,9),(10,8),(12,11),(10,13),(7,12)],1),
  ([(0,13),(3,12),(5,15),(0,15)],1),
  ([(13,13),(15,12),(15,15),(12,15)],4)
 ]
 for pts,idx in groups:
  if v==1:pts=[((x+4)%16,y) for x,y in pts]
  if v==2:pts=[(x,(y+4)%16) for x,y in pts]
  P(d,pts,c[idx])
 for coords in [[(2,2),(3,1)],[(9,2),(10,0)],[(3,9),(4,7)],[(11,12),(12,10)]]:
  L(d,coords,c[5])
 for x,y in [(4,5),(7,7),(13,3),(2,13),(14,11)]:dot(d,x,y,c[0])
def side(d,c,v=0,mauve=False):
 # base = earth, green grass or mauve foliage crown with dangling blades
 clasts(d,[c[0],c[1],c[2],c[1],c[2],c[2]],v)
 top=c[4];accent=c[5]
 P(d,[(0,0),(15,0),(15,3),(13,4),(10,2),(7,5),(4,3),(1,5),(0,4)],c[3])
 for coords in [[(2,1),(3,5)],[(9,2),(10,5)],[(14,1),(14,4)]]:
  L(d,coords,top)
 for x,y in [(5,1),(12,2),(8,0)]:dot(d,x,y,accent)
def mauve(d,c,v=0):
 # use MeadowA2 foliage lavender accents in scattered pockets, not every hill.
 grass(d,c,v)
 for coords in [[(1,6),(3,5)],[(9,10),(12,9)]]:
  L(d,coords,c[5])
def moss(d,c,v=0):
 grass(d,c,v)
 for coords in [[(1,8),(3,7),(4,7)],[(8,5),(9,3)],[(11,14),(13,12)]]:
  L(d,coords,c[1])
def sculk(d,c,v=0):
 # dark sculk network with small blue-green spores; user verified Lullaby has sculk.
 clasts(d,c,v)
 branches=[
  [(0,7),(3,7),(5,9)],
  [(5,9),(7,8),(9,9)],
  [(9,9),(11,11),(14,10)],
  [(10,0),(10,3),(9,5)],
  [(2,13),(4,11),(5,9)]
 ]
 for pts in branches:
  L(d,pts,c[4])
 for x,y in [(5,9),(10,3),(11,11),(4,11)]:dot(d,x,y,c[5])
def sculk_vein(d,c,v=0):
 sculk(d,c,v)
 # webbing: thin small strands rather than 3px plus sign
 for pts in [[(3,4),(5,5),(7,4)],[(11,7),(13,6)],[(4,14),(5,12)]]:
  L(d,pts,c[3])
def glow(d,c,v=0):
 cliff(d,c,v)
 # few crystal pores glint, not full neon cyan
 for pts in [[(2,4),(4,4)],[(10,5),(12,6)],[(6,12),(8,11)]]:
  L(d,pts,c[5])
def flower(d,c,v=0):
 # two fine green stems and tiny ivory flowers as screenshot Lullaby
 for x,y in ((5,4),(12,6)):
  L(d,[(x,15),(x,y+2)],c[0])
  L(d,[(x,12),(x-2,11)],c[2])
  # four off-white petals and ochre center
  for dx,dy in [(-2,0),(-1,0),(1,0),(2,0),(0,-2),(0,-1),(0,1),(0,2)]:
   dot(d,x+dx,y+dy,c[4])
  # small connected 5x5 star/cross of petals as seen in Lullaby meadow
  for dx,dy in [(-1,-1),(1,1)]:
   dot(d,x+dx,y+dy,c[3])
  dot(d,x,y,c[5])
  dot(d,x-1,y+1,c[3])

PAINTERS={
"blue":stone,"blue_cracks":blue_cracks,"coral":coral,
"coral_dark":coral_dark,"sand":sand,"sediment":sediment,
"bone":bone,"fossil":fossil,"cliff":cliff,"chalk":chalk,
"hill":hill,"soil":soil,"grass":grass,"grass_side":side,
"mauve":mauve,"mauve_side":side,"moss":moss,"sculk":sculk,
"sculk_vein":sculk_vein,"glow":glow,"flower":flower
}
def render(name,variation=0):
 kind,palette=PALETTES[name]
 c=list(map(hexrgba,palette))
 im=Image.new("RGBA",(16,16),(0,0,0,0) if kind=="flower" else c[2])
 d=ImageDraw.Draw(im)
 PAINTERS[kind](d,c,variation)
 return im

written=[];backup=[]
for name in PALETTES:
 p=R/"textures/block"/f"{name}.png"
 if not p.is_file():raise FileNotFoundError(p)
 with Image.open(p) as old:
  if old.size!=(16,16):raise ValueError(f"Expected 16px {p}: {old.size}")
 # Existing items with _variation_1/2 from last pass: regenerate them as well.
 paths=[(p,0)]
 for v in (1,2):
  q=R/"textures/block"/f"{name}_variation_{v}.png"
  if q.is_file():paths.append((q,v))
 for dst,v in paths:
  backup_path=B/dst.relative_to(R)
  backup_path.parent.mkdir(parents=True,exist_ok=True)
  if not backup_path.is_file():shutil.copy2(dst,backup_path)
  old_digest=hashlib.sha256(dst.read_bytes()).hexdigest()
  im=render(name,v)
  if im.size!=(16,16):raise ValueError("bad dimensions")
  lo,hi=im.getchannel("A").getextrema()
  if name=="lullaby_white_flower":
   if (lo,hi)!=(0,255):raise ValueError("Flower must be cutout")
  elif lo!=255:raise ValueError("Opaque block must not have transparency")
  im.save(dst,"PNG")
  written.append((dst.relative_to(R).as_posix(),PALETTES[name][0],v,old_digest,hashlib.sha256(dst.read_bytes()).hexdigest(),backup_path.as_posix()))

AUDIT.parent.mkdir(parents=True,exist_ok=True)
with AUDIT.open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f);w.writerow(["path","material","variation","before_sha256","after_sha256","backup"])
 w.writerows(written)
# quality preview from actual mod PNGs, no original MCD2 pixels.
from PIL import ImageFont
w,h=840,74*len(PALETTES)
preview=Image.new("RGB",(w,h),(29,30,35));dr=ImageDraw.Draw(preview)
for i,name in enumerate(PALETTES):
 dst=R/"textures/block"/f"{name}.png"
 before=B/"textures/block"/f"{name}.png"
 with Image.open(dst) as im:im=im.convert("RGBA")
 with Image.open(before) as old:old=old.convert("RGBA")
 y=i*74
 dr.text((6,y+8),name,fill=(238,239,234))
 for x,t in ((287,old),(365,im)):
  pix=t.resize((64,64),Image.Resampling.NEAREST)
  preview.paste(pix,(x,y+4),pix)
  dr.text((x,y+68),"old" if x==287 else "new",fill=(221,221,220))
 # 3x3 tiles: variants when they exist
 tiled=Image.new("RGBA",(48,48))
 for yy in range(3):
  for xx in range(3):
   variant=(xx+yy*2)%3
   candidate=R/"textures/block"/f"{name}_variation_{variant}.png"
   if variant==0 or not candidate.exists():candidate=dst
   with Image.open(candidate) as asset:tile=asset.convert("RGBA")
   tiled.paste(tile,(xx*16,yy*16),tile)
 prev=tiled.resize((66,66),Image.Resampling.NEAREST)
 preview.paste(prev,(450,y+3),prev)
 dr.text((540,y+9),PALETTES[name][0],fill=(177,207,208))
 dr.text((540,y+26),"orig. CarapaceA1" if name.startswith("huskland") else "orig. MeadowsA2",fill=(174,175,179))
qa=QA/"huskland_lullaby_mcd2_rebuild_compare.jpg"
preview.save(qa,quality=89)
print("BIOMES",len(PALETTES),"PNG_REBUILT",len(written),"QA",qa.as_posix())
