#!/usr/bin/env python3
"""Original 16x16 tile artwork informed by local Dungeons visual reference.
Only touches 35 The Fict candidate textures. Explicit connected pixel clusters
and material-specific shading: NO pixel noise, NO screenshots in final assets.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import csv,hashlib,shutil

ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_dungeons_material_pass")
REPORT=Path("docs/assets_dungeons_material_pass.csv")
# This palette is informed by the source references in Dungeons (autorizado)
# and public screenshots, not copied from their pixel arrays.
T={
"meadow_red_sculk":("#40253e","#6c3a52","#a65568","#d67e84","#f4b9ac","sculk"),
"meadow_red_sculk_side":("#42263e","#6a3c54","#ae6573","#d88189","#f8b7a4","sculk"),
"meadow_teal_grass":("#164456","#16677b","#1d9bad","#68c9ca","#a7e8dd","grass"),
"meadow_teal_grass_side":("#56435d","#8a4c68","#b76d7e","#44b1b6","#9be6dd","side"),
"meadow_pink_soil":("#633848","#865061","#b5787d","#d79c96","#f2bdac","soil"),
"meadow_blue_foliage":("#16475b","#19687a","#369a9d","#79c7c5","#c5ede1","foliage"),
"meadow_coral_ground":("#642e44","#924054","#c46f71","#e6a18b","#f0cfac","coral"),
"meadow_ochre_stone":("#65464b","#94645b","#c38868","#dcb189","#f3d8b2","stone"),
"meadow_blue_log":("#143f50","#24647a","#438ba2","#84b8bf","#d0e4dd","bark"),
"meadow_blue_log_top":("#1f4559","#396d83","#68a2ae","#acd4d3","#e0ebe0","end"),
"huskland_blue_stone":("#253746","#385466","#587488","#8ca7b0","#c4c6bd","stone"),
"huskland_blue_stone_cracked":("#263a4e","#40586b","#5a7a8a","#88a9b0","#b9d2cd","cracked"),
"huskland_sand":("#7a6156","#a58a68","#c8ae81","#e4d1a8","#f8e5c5","sand"),
"huskland_orange_stone":("#653e3f","#965d4c","#c9855d","#e6ae78","#f9d5a2","stone"),
"huskland_red_stone":("#572d43","#884254","#b85e63","#e3917a","#f1bf9c","stone"),
"huskland_husk_bone":("#68605a","#958979","#c5b399","#e8d9bb","#fff0d0","fossil"),
"huskland_sediment":("#68545c","#997565","#bd967b","#e0b891","#f7d2ad","sediment"),
"huskland_fossil":("#67605c","#8f8074","#bba78c","#e2d2ae","#f8e8c8","fossil"),
"lullaby_green_grass":("#344c43","#4c754f","#77a774","#a6d49c","#dce9c7","grass"),
"lullaby_green_grass_side":("#3e5552","#6a7865","#97ae83","#bcd6a6","#e3eacf","side"),
"lullaby_soil":("#434951","#62676c","#83888a","#aaa8a1","#d0cbb4","soil"),
"lullaby_pale_stone":("#405766","#647a86","#97adb4","#ccd7d5","#eaf0e6","stone"),
"lullaby_cliff_rock":("#3c5665","#5c7b8a","#86a5b0","#b5ccd2","#e0e8e2","strata"),
"lullaby_hill_rock":("#434858","#676c81","#919aab","#bec4cb","#e4e7dd","stone"),
"lullaby_moss":("#294c48","#3f7663","#68a384","#a0c69b","#d6e8bc","foliage"),
"lullaby_luminous_stone":("#264552","#3c7486","#5d9dae","#91c7cf","#d8eff0","luminous"),
"lullaby_sculk":("#12293f","#244866","#366d85","#6ca1ad","#b7e4d7","sculk"),
"lullaby_sculk_vein":("#182a48","#2c4b65","#4b7b97","#83b9b5","#d1e9d5","vein"),
"lullaby_pink_grass":("#3d554a","#5c8362","#86b78a","#bcdbb1","#e1eed2","grass"),
"lullaby_pink_grass_side":("#465952","#6d856e","#93b69c","#bed9ad","#e8f1d7","side"),
"ichor_reaction_stone":("#491c38","#75263a","#a53b49","#d65d4e","#f28c60","reaction")
}
def rgb(hex):return tuple(bytes.fromhex(hex[1:]))+(255,)
def poly(d,vertices,color):d.polygon(vertices,fill=color)
def stroke(d,points,color,width=1):d.line(points,fill=color,width=width)
def tile(name,shades,kind):
 dark,base,mid,light,glow=tuple(rgb(v) for v in shades)
 img=Image.new("RGBA",(16,16),base); d=ImageDraw.Draw(img)
 if kind in ("stone","cracked","strata","sediment","soil","sand","fossil"):
  # Each stone has FOUR coherent plate/clast clusters, 1-5px in width;
  # no random individual RGB noise.
  poly(d,[(0,1),(5,0),(9,1),(8,4),(3,5),(0,4)],mid)
  poly(d,[(10,0),(15,1),(15,4),(12,7),(9,5)],dark)
  poly(d,[(1,6),(5,5),(9,6),(11,9),(7,11),(2,10)],light)
  poly(d,[(11,10),(15,8),(15,14),(9,15),(7,12)],mid)
  poly(d,[(0,12),(4,11),(6,14),(3,15),(0,15)],dark)
  stroke(d,[(1,3),(5,4),(9,3)],light)
  stroke(d,[(9,6),(11,8),(15,8)],dark)
  stroke(d,[(2,11),(6,12),(8,12)],dark)
  if kind=="soil":
   # compact earth plates: dark cracks and pale detritus, not random speckles
   poly(d,[(2,7),(4,6),(5,7),(4,9)],dark)
   poly(d,[(12,12),(15,11),(15,13),(13,14)],glow)
  if kind=="sand":
   stroke(d,[(0,5),(4,4),(7,5)],glow)
   stroke(d,[(9,12),(12,12),(15,11)],glow)
   poly(d,[(1,10),(4,8),(6,9),(4,11)],light)
  if kind in ("cracked","strata"):
   stroke(d,[(1,4),(5,5),(9,3),(13,4),(15,3)],dark)
   stroke(d,[(0,12),(4,10),(8,11),(11,9),(15,10)],dark)
   if kind=="strata":
    stroke(d,[(0,2),(4,2),(9,1),(13,2),(15,1)],light)
  if kind=="sediment":
   stroke(d,[(0,4),(4,5),(8,5),(11,3),(15,4)],glow)
   stroke(d,[(0,10),(4,10),(8,11),(12,10),(15,10)],dark)
  if kind=="fossil":
   # Large pale rib/bone imprints across slate and dusty sand
   stroke(d,[(1,14),(5,10),(8,7),(13,1)],glow,2)
   stroke(d,[(5,12),(3,10)],light,2)
   stroke(d,[(8,9),(11,10)],light,2)
   stroke(d,[(10,5),(13,7)],light,2)
 if kind in ("grass","foliage"):
  img=Image.new("RGBA",(16,16),base);d=ImageDraw.Draw(img)
  # connected overlapping leaf mats, with purposeful negative space
  poly(d,[(0,1),(4,0),(7,3),(5,5),(0,6)],dark)
  poly(d,[(6,0),(12,0),(14,3),(11,7),(7,6),(4,4)],mid)
  poly(d,[(13,1),(15,0),(15,7),(12,9),(9,7)],light)
  poly(d,[(0,7),(5,5),(7,9),(5,13),(0,12)],mid)
  poly(d,[(7,7),(11,6),(15,10),(14,14),(9,15),(6,12)],dark)
  poly(d,[(1,13),(5,13),(8,15),(0,15)],light)
  stroke(d,[(2,2),(4,1),(6,2)],light)
  stroke(d,[(7,4),(9,3),(11,4)],glow)
  stroke(d,[(3,10),(5,9),(7,11)],light)
  if kind=="foliage":
   # cyan foliage in Singer's Meadow is broad, waxy, with pale tips
   poly(d,[(8,3),(11,2),(13,5),(11,7)],glow)
   poly(d,[(1,12),(3,10),(5,12)],glow)
 if kind=="side":
  # soil base + turquoise/green grass crown dropping over the soil
  poly(d,[(0,4),(4,5),(9,4),(14,6),(15,16),(0,16)],dark)
  poly(d,[(1,7),(5,6),(8,9),(5,11),(1,10)],base)
  poly(d,[(9,10),(15,8),(15,13),(11,15)],mid)
  poly(d,[(0,0),(4,0),(6,2),(9,1),(12,3),(15,1),(15,4),(12,5),(7,4),(3,5),(0,4)],light)
  stroke(d,[(2,2),(4,3),(5,5)],glow)
  stroke(d,[(10,1),(12,3),(13,6)],glow)
  stroke(d,[(7,6),(5,8),(4,10)],base)
 if kind=="sculk":
  # fungal red/cyan mats, pale veins and recessed ringed sockets
  img=Image.new("RGBA",(16,16),dark);d=ImageDraw.Draw(img)
  poly(d,[(0,2),(4,0),(7,2),(8,6),(4,8),(0,6)],base)
  poly(d,[(10,0),(15,1),(15,6),(11,8),(8,5)],mid)
  poly(d,[(0,9),(4,7),(8,10),(7,15),(0,15)],mid)
  poly(d,[(10,10),(15,8),(15,15),(9,15)],base)
  stroke(d,[(1,4),(5,4),(8,8),(12,8),(15,11)],light)
  stroke(d,[(3,15),(5,11),(8,9),(11,4),(14,4)],glow)
  for x,y in [(5,3),(11,11)]:
   d.rectangle((x,y,x+2,y+2),fill=dark)
   d.point((x+1,y),fill=light)
 if kind=="vein":
  img=Image.new("RGBA",(16,16),dark);d=ImageDraw.Draw(img)
  stroke(d,[(1,0),(3,5),(7,6),(11,10),(15,11)],mid,2)
  stroke(d,[(0,10),(3,8),(7,6),(9,3),(11,0)],light)
  stroke(d,[(5,15),(6,11),(10,9),(12,5),(15,4)],mid,2)
  stroke(d,[(7,6),(8,8),(9,9)],glow)
  for x,y in [(3,5),(11,10),(9,3)]:d.rectangle((x,y,x+1,y+1),fill=glow)
 if kind=="bark":
  # vertical wood fibrous striation, curved not uniformly striped
  img=Image.new("RGBA",(16,16),base);d=ImageDraw.Draw(img)
  poly(d,[(0,0),(4,0),(3,6),(5,9),(3,15),(0,15)],dark)
  poly(d,[(6,0),(11,0),(9,4),(11,8),(10,15),(7,15),(8,10)],mid)
  poly(d,[(12,0),(15,0),(15,15),(13,15),(13,9),(14,3)],light)
  stroke(d,[(2,0),(4,4),(3,7),(5,11),(4,15)],light)
  stroke(d,[(7,0),(8,3),(7,7),(9,11),(8,15)],dark)
  stroke(d,[(12,0),(11,4),(12,7),(11,12),(12,15)],glow)
 if kind=="end":
  img=Image.new("RGBA",(16,16),dark);d=ImageDraw.Draw(img)
  poly(d,[(1,2),(5,0),(11,1),(15,4),(14,12),(10,15),(3,14),(0,9)],base)
  stroke(d,[(3,4),(7,3),(11,5),(12,10),(9,12),(4,11),(3,8),(3,4)],mid)
  stroke(d,[(5,6),(8,5),(10,7),(9,10),(6,10),(5,8)],light)
  d.rectangle((7,7,8,8),fill=glow)
 if kind=="coral":
  img=Image.new("RGBA",(16,16),dark);d=ImageDraw.Draw(img)
  poly(d,[(0,0),(8,0),(10,5),(6,8),(0,7)],base)
  poly(d,[(7,7),(15,3),(15,13),(9,15),(5,12)],mid)
  stroke(d,[(0,9),(4,8),(7,11),(10,9),(13,6)],glow)
  stroke(d,[(3,1),(5,4),(7,5),(10,5)],light)
  stroke(d,[(2,13),(5,12),(7,15)],light)
 if kind=="luminous":
  img=Image.new("RGBA",(16,16),dark);d=ImageDraw.Draw(img)
  poly(d,[(0,1),(6,0),(9,3),(6,6),(0,7)],base)
  poly(d,[(9,0),(15,0),(15,7),(12,9),(8,6)],mid)
  poly(d,[(0,9),(6,7),(11,12),(8,15),(0,15)],base)
  poly(d,[(12,10),(15,9),(15,15),(10,15)],light)
  stroke(d,[(0,5),(4,7),(7,6),(10,9),(15,9)],glow)
  stroke(d,[(6,0),(7,4),(6,7),(9,10)],light)
 if kind=="reaction":
  img=Image.new("RGBA",(16,16),base);d=ImageDraw.Draw(img)
  poly(d,[(0,0),(6,0),(9,5),(5,7),(0,5)],dark)
  poly(d,[(8,0),(15,1),(15,9),(10,11),(7,6)],mid)
  poly(d,[(0,9),(7,7),(10,14),(8,15),(0,15)],mid)
  stroke(d,[(1,3),(4,5),(7,6),(10,7),(12,10),(15,12)],glow,2)
  stroke(d,[(3,15),(5,12),(7,11),(8,7),(11,5)],light)
 return img
assert "sift_gold_ore" not in T # keep last vanilla-based recolour untouched
BACK.mkdir(parents=True,exist_ok=True)
rows=[]
for name,settings in T.items():
 p=ROOT/"textures/block"/(name+".png")
 if not p.exists():continue
 b=BACK/p.relative_to(ROOT)
 b.parent.mkdir(parents=True,exist_ok=True)
 if not b.exists():shutil.copy2(p,b)
 oldhash=hashlib.sha256(p.read_bytes()).hexdigest()
 img=tile(name,settings[:5],settings[5])
 assert img.size==(16,16)
 assert img.getextrema()[-1]==(255,255)
 img.save(p,format="PNG")
 rows.append((name,settings[5],oldhash,hashlib.sha256(p.read_bytes()).hexdigest()))
with REPORT.open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f);w.writerow(["block","material_type","sha256_before","sha256_after"]);w.writerows(rows)
print("MATERIAL_TEXTURES_REPAINTED",len(rows))
