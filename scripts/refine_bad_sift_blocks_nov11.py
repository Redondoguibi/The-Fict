#!/usr/bin/env python3
"""Hand-authored selective refinement of The Fict's weakest block textures.

Research: local, user-authorized MCD2 atlases in 'Dungeons (autorizado)'
(e.g. T_MeadowAtlas, T_CarapaceBoulder, T_LushBoulder) and cited wiki
environment references.  No pixels copied from MCD2/Mojang source.

Pixel art: connected 1-4 px clusters, 5-6 tone ramps, explicit authored
material patterns, no random noise, nearest-neighbor QA at 1x / tiled 3x3.
Never modifies Mielon's preexisting artwork or Java sources.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from hashlib import sha256
import csv, shutil

ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_nov11_block_selective")
OUT=Path("docs/asset_previews")
AUDIT=Path("docs/assets_nov11_selective_block_refinement.csv")
OUT.mkdir(parents=True, exist_ok=True)
BACK.mkdir(parents=True,exist_ok=True)

# Material-specific ramps: recess, shadow, body, main highlight,
# bright highlight, tiny emissive/accent. Palettes are observations
# of subject colours only (not pixel sampling or direct pixel transfer).
DESIGNS={
 "meadow_red_sculk":("sculk",["#301d38","#51304b","#8c4b62","#b46576","#d68b96","#f1bbab"]),
 "meadow_red_sculk_side":("sculk_side",["#311e3b","#604058","#85475e","#b86979","#d28b9b","#eeb4ae"]),
 "meadow_pink_soil":("soil",["#4d303e","#704555","#a06671","#bd7c81","#d79e9f","#f1b4ac"]),
 "meadow_teal_grass":("grass",["#12495d","#125b70","#197f8a","#32a9ad","#6dcdcb","#b7e8d7"]),
 "meadow_teal_grass_side":("grass_side",["#483648","#754a59","#a56972","#1e9299","#57c7bd","#a5dfd0"]),
 "huskland_blue_stone":("stone",["#1e3243","#32485b","#446277","#597f91","#85a1a5","#bbc2b5"]),
 "huskland_blue_stone_cracked":("cracked",["#172b3b","#294558","#416578","#5c8291","#84a2a7","#bdc7b9"]),
 "huskland_orange_stone":("stone",["#583242","#8a4e4c","#ac6e58","#cc9266","#e9b582","#f4d6a1"]),
 "huskland_red_stone":("stone",["#4b283c","#783b4b","#a14e54","#c57165","#dd9b7a","#efc3a2"]),
 "huskland_sand":("sand",["#786156","#9e8069","#c5a484","#d7b896","#efd2a5","#f8e2bd"]),
 "huskland_sediment":("sediment",["#58474b","#80605b","#a17e69","#bf9980","#dbb492","#f1d2aa"]),
 "huskland_fossil":("fossil",["#4b5360","#607282","#8b8e83","#a7a79a","#cfc5ac","#f1e5c9"]),
 "lullaby_cliff_rock":("strata",["#334857","#4a6373","#63818e","#89a4ab","#bbccd0","#dbe5df"]),
 "lullaby_pale_stone":("stone",["#4b626b","#677d88","#8ca0a6","#abbcc0","#d5dbd5","#eef2e5"]),
 "lullaby_green_grass":("grass",["#2d5044","#426f4c","#589262","#79b17c","#a8d49c","#daebc2"]),
 "lullaby_green_grass_side":("grass_side",["#3e4a4a","#5d6660","#7f9275","#7eaa7b","#b0d2a0","#e1e8c8"]),
 "lullaby_sculk":("sculk",["#132738","#19354d","#29556a","#39778b","#71b7bc","#afe6d5"]),
 "lullaby_sculk_vein":("veins",["#112437","#1f3b52","#2e5f76","#52889c","#91c7c8","#d3e9d6"]),
 "lullaby_luminous_stone":("luminous",["#1e4053","#315b71","#477e91","#71abb9","#a4d6d7","#e7efda"]),
 "lullaby_moss":("moss",["#21483d","#376950","#4b8b64","#77b185","#acdaa5","#dcecc1"]),
 "ichor_reaction_stone":("ichor",["#411f31","#622d3b","#923d45","#bc5355","#ec826b","#ffd5a0"]),
 "echo_golem_statue":("statue",["#283d4a","#39535a","#53777a","#759b94","#a5c0a4","#cde9c7"]),
 "meadow_blue_log_top":("wood_end",["#143f52","#265b6f","#377d86","#64a3a5","#95c6c2","#d3e2d4"]),
}

def c(hexval):return tuple(bytes.fromhex(hexval[1:]))+(255,)
def line(d, points, color):
 d.line(points, fill=color, width=1)
def area(d, points, color):
 d.polygon(points,fill=color)

# Drawing routines contain fixed, authored shapes, never random per-pixel noise.
def stone(draw,p,variant=0):
 D,S,B,H,L,A=p
 # 1-4px connected stone clasts; different material families shift the
 # group shape but preserve almost-identical values across tile borders.
 if variant%3==0:
  clasts=[
   ([(0,2),(2,1),(5,2),(4,4),(1,5)],S),
   ([(7,0),(10,0),(12,2),(10,4),(7,3)],H),
   ([(13,1),(15,1),(15,4),(12,5),(11,4)],S),
   ([(0,8),(2,7),(4,9),(3,11),(0,11)],H),
   ([(5,6),(8,5),(10,7),(9,9),(6,9)],S),
   ([(12,8),(15,7),(15,11),(12,12),(10,11)],H),
   ([(1,13),(4,12),(6,13),(5,15),(1,15)],S),
   ([(8,12),(11,13),(13,15),(9,15)],S)
  ]
 elif variant%3==1:
  clasts=[
   ([(1,0),(4,0),(5,2),(3,4),(1,3)],H),
   ([(9,0),(11,0),(12,3),(9,4),(8,2)],S),
   ([(13,4),(15,3),(15,7),(12,8),(11,6)],H),
   ([(0,5),(3,6),(5,8),(3,9),(0,9)],S),
   ([(6,5),(9,6),(10,9),(8,10),(5,8)],H),
   ([(1,11),(4,11),(5,14),(3,15),(0,14)],H),
   ([(7,12),(10,11),(11,14),(10,15),(7,15)],S),
   ([(12,11),(15,10),(15,14),(13,15)],H)
  ]
 else:
  clasts=[
   ([(0,0),(3,0),(5,2),(4,3),(1,4),(0,3)],H),
   ([(7,1),(9,0),(12,2),(11,4),(8,5),(6,4)],S),
   ([(13,0),(15,0),(15,4),(13,5),(12,3)],H),
   ([(1,6),(4,5),(6,8),(4,10),(1,9)],S),
   ([(9,6),(12,6),(14,8),(12,10),(9,9)],H),
   ([(0,11),(2,12),(3,14),(1,15),(0,15)],H),
   ([(5,11),(8,10),(10,13),(8,15),(5,14)],S),
   ([(12,12),(15,11),(15,15),(12,15),(11,14)],S)
  ]
 for shape,tint in clasts:area(draw,shape,tint)
 # small shadow and highlights on stone edges are cluster-connected
 for pos in ((2,2),(7,7),(13,11),(4,13)):
  x,y=pos
  draw.rectangle((x,y,x+1,y),fill=D)
 for x,y in ((4,1),(9,3),(14,5),(2,9),(11,8),(5,14)):
  draw.rectangle((x,y,x+1,y),fill=L if (x+y)%2==0 else H)
 for x,y in ((1,6),(6,3),(13,13)):
  draw.point((x,y),fill=A)
def soil(draw,p,variant=0):
 D,S,B,H,L,A=p
 # compact irregular earth aggregates, not 16x16 polygon mass
 for shape,tint in [
  ([(0,0),(4,0),(5,2),(3,3),(0,3)],S),
  ([(7,1),(11,0),(12,2),(10,4),(7,3)],H),
  ([(14,0),(15,0),(15,5),(12,5),(13,2)],S),
  ([(0,7),(3,6),(5,8),(3,10),(0,10)],H),
  ([(6,5),(9,5),(11,7),(9,9),(6,8)],S),
  ([(12,9),(15,8),(15,11),(13,12)],S),
  ([(2,12),(5,11),(7,13),(6,15),(2,15)],H),
  ([(9,11),(12,12),(13,15),(9,15)],S)
 ]:area(draw,shape,tint)
 for x,y in [(1,5),(5,4),(12,3),(3,11),(9,10),(14,13)]:
  line(draw,[(x,y),(min(x+2,15),y)],L)
 for x,y in [(3,1),(8,6),(11,10),(5,13)]:line(draw,[(x,y),(x+1,y+1)],D)
def grass(draw,p):
 D,S,B,H,L,A=p
 # original grass leaf clumps: disconnected leaf pairs interleave.
 for shape,tint in [
 ([(0,2),(3,1),(5,2),(4,4),(1,5)],S),
 ([(7,0),(10,1),(12,3),(10,4),(7,3)],H),
 ([(13,3),(15,2),(15,5),(12,6)],B),
 ([(1,8),(4,6),(6,8),(4,10),(1,10)],H),
 ([(8,6),(11,6),(13,8),(11,10),(8,9)],S),
 ([(0,13),(2,11),(5,12),(5,15),(0,15)],B),
 ([(6,11),(9,12),(10,15),(6,15)],H),
 ([(12,12),(15,11),(15,15),(12,15)],S)
 ]:area(draw,shape,tint)
 # fine blades and small bright crown, no row of identical full-size dots
 for x,y in [(1,3),(4,0),(8,1),(13,2),(3,7),(6,5),(9,7),(14,8),(2,12),(8,11),(13,14)]:
  line(draw,[(x,y),(x,min(y+1,15))],L)
 for x,y in [(2,5),(10,2),(12,10),(5,15)]:draw.point((x,y),fill=A)
def grass_side(draw,p):
 D,S,B,H,L,A=p
 # earth texture bottom 75%, fringe on top 3-5px
 soil(draw,[D,S,B,S,B,H])
 for shape,tint in [
  ([(0,0),(4,0),(6,1),(6,3),(2,4),(0,3)],H),
  ([(7,0),(11,0),(12,2),(9,4),(7,3)],L),
  ([(13,0),(15,0),(15,5),(14,5),(12,3)],H),
  ([(2,2),(4,3),(3,5),(2,5)],L)
 ]:area(draw,shape,tint)
 for x,y in [(1,2),(5,3),(10,1),(14,4)]:draw.point((x,y),fill=A)
def sand(draw,p):
 D,S,B,H,L,A=p
 # Dunes/sediment: parallel *broken* short horizontal strata
 for pts,tint in [
  ([(1,2),(5,2),(7,3)],H),
  ([(9,1),(13,1),(15,2)],L),
  ([(0,5),(4,5),(6,6)],S),
  ([(8,7),(12,7),(15,6)],H),
  ([(1,10),(3,9),(6,10)],L),
  ([(9,12),(12,12),(15,11)],S),
  ([(0,15),(4,14),(7,15)],H)
 ]:line(draw,pts,tint)
 for shape,tint in [
   ([(3,1),(5,0),(8,0),(8,1),(6,2)],L),
   ([(11,3),(13,3),(14,5),(12,6),(10,5)],S),
   ([(2,7),(4,6),(6,7),(5,8)],H),
   ([(8,10),(10,9),(12,10),(11,11)],H),
   ([(4,12),(6,12),(7,14),(4,14)],S)
 ]:area(draw,shape,tint)
 for x,y in [(1,3),(8,4),(13,8),(2,12),(8,15)]:draw.point((x,y),fill=D)
def sculk(draw,p,side=False):
 D,S,B,H,L,A=p
 # Nonparallel, winding organic networks with small peripheral pores.
 for shape,tint in [
  ([(0,1),(3,0),(5,2),(3,4),(0,4)],S),
  ([(8,0),(11,1),(13,3),(11,4),(8,3)],B),
  ([(14,6),(15,5),(15,10),(13,10),(12,8)],S),
  ([(0,11),(3,9),(5,11),(4,14),(0,15)],B),
  ([(7,8),(10,7),(12,10),(10,12),(7,11)],S)
 ]:area(draw,shape,tint)
 for pts in [
   [(2,1),(3,3),(6,4),(7,6)],
   [(8,1),(9,3),(7,6),(5,8),(6,10)],
   [(6,10),(8,12),(11,13),(12,15)],
   [(12,4),(11,6),(12,8),(15,8)],
   [(0,9),(3,8),(5,8)]
 ]:line(draw,pts,H)
 for x,y in [(3,3),(7,6),(6,10),(12,8),(11,13)]:
  draw.point((x,y),fill=L)
 for x,y in [(1,7),(9,4),(14,11),(4,15)]:draw.point((x,y),fill=A)
 for x,y in [(0,5),(4,2),(10,9)]:
  draw.rectangle((x,y,x+1,y),fill=D)
 if side:
  for x,y in [(2,0),(5,1),(9,0),(12,1),(15,0)]:
   line(draw,[(x,y),(x,min(3,y+2))],H)
def veins(draw,p):
 D,S,B,H,L,A=p
 for pts,tint in [
  ([(0,5),(3,5),(5,7),(9,7),(11,10),(15,9)],H),
  ([(6,0),(6,3),(5,5),(5,7)],L),
  ([(11,0),(10,4),(9,7),(7,10),(6,12),(7,15)],B),
  ([(0,12),(3,11),(6,12),(10,12),(12,15)],H)
 ]:line(draw,pts,tint)
 for x,y in [(5,7),(9,7),(11,10),(6,12),(6,3)]:draw.point((x,y),fill=A)
 for x,y in [(2,2),(13,5),(4,13),(13,12)]:
  draw.rectangle((x,y,x+1,y+1),fill=S)
def luminous(draw,p):
 stone(draw,p,2)
 D,S,B,H,L,A=p
 for pts in [[(2,4),(3,5),(5,5)],[(9,1),(10,3),(11,3)],[(5,11),(7,10),(8,12)],[(12,12),(13,12),(14,14)]]:
  line(draw,pts,L)
 for x,y in [(3,5),(10,3),(7,10),(14,14)]:draw.point((x,y),fill=A)
def fossil(draw,p):
 D,S,B,H,L,A=p
 stone(draw,p,1)
 # Subtle pale bones in branching arrays rather than one gigantic diagonal bar.
 for pts in [
  [(1,6),(4,7),(7,7),(10,6)],
  [(6,4),(7,7),(6,10),(4,12)],
  [(7,7),(10,10),(13,11)]
 ]:line(draw,pts,L)
 for x,y in [(4,7),(8,7),(6,10),(10,10)]:
  line(draw,[(x,y),(x+1,min(15,y+1))],A)
 for x,y in [(2,6),(12,11),(3,13)]:
  draw.point((x,y),fill=S)
def moss(draw,p):
 grass(draw,p)
 D,S,B,H,L,A=p
 for pts in [[(1,7),(3,6),(4,7)],[(7,4),(9,5)],[(10,12),(12,10),(14,12)]]:
  line(draw,pts,L)
 for x,y in [(4,7),(9,5),(13,11)]:draw.point((x,y),fill=A)
def ichor(draw,p):
 D,S,B,H,L,A=p
 stone(draw,p,0)
 # Cracked ichor-formed red rock with intermittent amber fissures,
 # not an oversized lightning strike.
 for pts in [[(0,5),(3,6),(5,6)],[(6,6),(8,8),(10,8)],[(10,8),(12,10),(15,9)],[(5,13),(7,11),(8,9)]]:
  line(draw,pts,S)
 for x,y in [(3,6),(8,8),(11,10),(7,11)]:
  draw.point((x,y),fill=L)
 for x,y in [(4,5),(9,7),(12,9)]:
  draw.point((x,y),fill=A)
def statue(draw,p):
 D,S,B,H,L,A=p
 stone(draw,p,1)
 # Embedded dormant Soul Block slot/stone ribs; small ring not a dark 8x8 hole.
 for pts in [[(5,3),(9,3),(12,5)],[(12,5),(12,9),(10,12)],[(10,12),(6,12),(4,10)],[(4,10),(4,6),(5,3)]]:
  line(draw,pts,H)
 draw.rectangle((6,6,9,9),fill=S)
 draw.rectangle((7,7,8,8),fill=D)
 for x,y in [(5,3),(11,6),(8,12)]:draw.point((x,y),fill=A)
def wood_end(draw,p):
 D,S,B,H,L,A=p
 # asymmetric growth rings and interrupted pale borders; no concentric circles
 for pts,tint in [
 ([(3,2),(7,1),(12,2),(14,5),(13,10),(10,13),(4,13),(2,10),(2,6),(3,2)],H),
 ([(4,4),(7,3),(11,4),(12,7),(11,10),(8,12),(5,10),(4,7)],S),
 ([(6,6),(9,5),(10,8),(8,9),(6,8)],L)
 ]:line(draw,pts,tint)
 for x,y in [(8,7),(5,3),(11,10),(4,11)]:draw.point((x,y),fill=D if x==8 else A)
def render(name,mode,colors):
 p=list(map(c,colors))
 im=Image.new("RGBA",(16,16),p[2]);d=ImageDraw.Draw(im)
 variant=sum((i+1)*ord(k) for i,k in enumerate(name))%3
 if mode=="stone":stone(d,p,variant)
 elif mode=="cracked":
  stone(d,p,variant)
  for pts in [[(2,0),(3,3),(5,5)],[(5,5),(8,6),(8,9)],[(8,9),(11,12),(12,15)]]:
   line(d,pts,p[0])
  for x,y in [(4,4),(8,6),(11,12)]:d.point((x,y),fill=p[4])
 elif mode=="strata":
  stone(d,p,variant)
  for pts in [[(0,4),(4,4),(6,5)],[(8,4),(12,3),(15,4)],[(0,12),(4,11),(7,12)],[(9,11),(12,12),(15,11)]]:
   line(d,pts,p[1])
 elif mode in ("soil","sediment"):soil(d,p,variant)
 elif mode=="sand":sand(d,p)
 elif mode=="grass":grass(d,p)
 elif mode=="grass_side":grass_side(d,p)
 elif mode=="sculk":sculk(d,p,False)
 elif mode=="sculk_side":sculk(d,p,True)
 elif mode=="veins":veins(d,p)
 elif mode=="luminous":luminous(d,p)
 elif mode=="moss":moss(d,p)
 elif mode=="fossil":fossil(d,p)
 elif mode=="ichor":ichor(d,p)
 elif mode=="statue":statue(d,p)
 elif mode=="wood_end":wood_end(d,p)
 else:raise ValueError("unexpected material mode")
 return im

images=[]
for name,(mode,colors) in DESIGNS.items():
 dest=ROOT/"textures/block"/(name+".png")
 if not dest.exists():raise FileNotFoundError(dest)
 with Image.open(dest) as im:
  if im.size!=(16,16):raise ValueError(f"unexpected size for {name}: {im.size}")
 img=render(name,mode,colors)
 assert img.mode=="RGBA" and img.size==(16,16)
 assert img.getchannel("A").getextrema()==(255,255)
 images.append((name,mode,dest,img))

# Visual QA montage saved before writing, old/new/3x3 in a single row per material.
w,h=180*3,128*len(images)
contact=Image.new("RGB",(w,h),(26,29,37));d=ImageDraw.Draw(contact)
for i,(name,mode,src,img) in enumerate(images):
 with Image.open(src) as existing:old=existing.convert("RGBA")
 y=i*128
 d.text((6,y+3),name,fill=(239,240,233))
 d.text((8,y+19),"ANTERIOR",fill=(197,190,193))
 d.text((181,y+19),"NOVO",fill=(193,230,217))
 d.text((361,y+19),"3 x 3",fill=(191,230,217))
 for x,texture in [(5,old),(180,img)]:
  scaled=texture.resize((80,80),Image.Resampling.NEAREST)
  contact.paste(scaled,(x+17,y+37),scaled)
 tile=Image.new("RGBA",(48,48))
 for yy in range(3):
  for xx in range(3):tile.paste(img,(xx*16,yy*16))
 scaled=tile.resize((144,144),Image.Resampling.NEAREST)
 scaled.thumbnail((91,91),Image.Resampling.NEAREST)
 contact.paste(scaled,(381,y+33),scaled)
preview=OUT/"nov11_block_refinement_compare.jpg"
contact.save(preview,quality=85)
# Only after constructing preview do we back up and write the real PNG files.
BACK.mkdir(parents=True,exist_ok=True)
rows=[]
for name,mode,src,img in images:
 backup=BACK/src.relative_to(ROOT)
 backup.parent.mkdir(parents=True,exist_ok=True)
 if not backup.exists():shutil.copy2(src,backup)
 old_hash=sha256(src.read_bytes()).hexdigest()
 img.save(src,"PNG")
 rows.append((name,mode,old_hash,sha256(src.read_bytes()).hexdigest(),backup.as_posix()))
with AUDIT.open("w",encoding="utf8",newline="") as f:
 writer=csv.writer(f)
 writer.writerow(["block","method","sha256_before","sha256_after","backup"])
 writer.writerows(rows)
print("BLOCK_TEXTURES_REVISED",len(rows),"REPORT",AUDIT.as_posix(),"QA",preview.as_posix())
