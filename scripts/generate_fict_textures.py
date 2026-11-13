#!/usr/bin/env python3
"""Create real, individual PNGs/JSON resource files for The Fict.
These are original candidate reconstructions (NOT ripped MCD2 art).
Does not alter any Java sources or overwrite previously imported art.
"""
from pathlib import Path
from PIL import Image, ImageDraw
from hashlib import sha256
import json,csv,random,math,zlib

root=Path.cwd()/"src/main/resources/assets/thefict"
manifest=Path("docs/assets_original_generated.csv")
outputs=[]
def rng(name):return random.Random(zlib.crc32(name.encode("utf-8")))
def rgb(h):return tuple(int(h[i:i+2],16) for i in (1,3,5))
def save_img(path,img,category):
 p=root/path
 if p.exists():return
 p.parent.mkdir(parents=True,exist_ok=True)
 img.save(p,format="PNG")
 outputs.append((str(path).replace("\\","/"),category,sha256(p.read_bytes()).hexdigest()))

stone_defs={
 "meadow_red_sculk":("#392b43","#613643","#934c58","#ba7880"),
 "meadow_red_sculk_side":("#402b41","#6f3d4d","#925967","#bc7a87"),
 "meadow_teal_grass":("#123a48","#236b7e","#398c99","#62b0b9"),
 "meadow_teal_grass_side":("#1a3c43","#327381","#5ea4a2","#84c4c9"),
 "meadow_pink_soil":("#754b65","#a36776","#c38193","#d59ea8"),
 "meadow_blue_foliage":("#144f6a","#267d95","#49a1be","#8acbd7"),
 "meadow_coral_ground":("#633542","#a45b6b","#cd8088","#e4b0a0"),
 "meadow_ochre_stone":("#665058","#927165","#b28b63","#d0a36c"),
 "meadow_blue_log":("#223b59","#355f6d","#4b8096","#6798ac"),
 "meadow_blue_log_top":("#273652","#427184","#6698a9","#8cc0ca"),
 "huskland_blue_stone":("#273f49","#3b6574","#527f86","#779aa0"),
 "huskland_blue_stone_cracked":("#263d4b","#476573","#698995","#90b4aa"),
 "huskland_sand":("#746c62","#9d9981","#c6b48c","#e0d4ad"),
 "huskland_orange_stone":("#723e35","#995942","#bb794e","#d5a371"),
 "huskland_red_stone":("#672f38","#963e45","#b75e5b","#da8f70"),
 "huskland_husk_bone":("#6e615b","#a59b84","#c9bea4","#e4d9bf"),
 "huskland_sediment":("#5d4a47","#927163","#ba8970","#d9ad87"),
 "huskland_fossil":("#75685e","#a09378","#d1c0a1","#ece2c8"),
 "lullaby_pink_grass":("#5e456c","#955f95","#bf89b1","#e2b7cc"),
 "lullaby_pink_grass_side":("#624c68","#946780","#c58fa7","#dfaeba"),
 "lullaby_soil":("#4a3e52","#6b4e61","#8a6780","#b58ba0"),
 "lullaby_pale_stone":("#59646b","#839098","#adb5b5","#d4d0ce"),
 "lullaby_sculk":("#1c2544","#393267","#694b87","#bc8fc2"),
 "lullaby_sculk_vein":("#171a34","#342546","#6e337d","#b765b0"),
 "lullaby_luminous_stone":("#334e65","#517f96","#81b7c2","#bae5e8"),
 "lullaby_hill_rock":("#414250","#696777","#9995a6","#c4becc"),
 "lullaby_green_grass":("#35523a","#588744","#82b15e","#b6d582"),
 "lullaby_green_grass_side":("#425c4a","#77906d","#a0b98d","#c3d3ac"),
 "lullaby_cliff_rock":("#556b75","#7b9aa4","#adbdc1","#d7ded9"),
 "lullaby_moss":("#264f45","#467c65","#75a885","#a1c797"),
 "ichor_reaction_stone":("#3c1729","#71283c","#af423f","#dc6d45"),
 "sift_gold_ore":("#4a3c45","#755962","#b48864","#dbad67"),
 "sift_gold_ore_deepslate":("#272b3c","#434158","#776171","#a9816b"),
 "sift_gold_block":("#5b382a","#985737","#cf8d39","#f2cb79"),
 "sift_gold_raw_block":("#4e393b","#92505b","#d98b3f","#f6d286")
}
def tile(name,palette):
 r=rng(name); colors=list(map(rgb,palette));im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
 # Coherent low-frequency mosaic with fine 16x16 grain; wrapped periodicity.
 seed=[[r.random() for _ in range(4)] for __ in range(4)]
 for y in range(16):
  for x in range(16):
   val=0.48*seed[y//4][x//4]+0.26*seed[y//4][(x//4-1)%4]+0.26*r.random()
   idx=0 if val<.30 else (1 if val<.52 else (2 if val<.70 else 3))
   c=colors[idx]
   d.point((x,y),fill=c+(255,))
 if "log" in name:
  for x in range(2,16,4):
   for y in range(0,16,3):
    tint=colors[0] if x%3 else colors[2]
    d.line([(x,y),(x+(y%2),min(15,y+2))],fill=tint+(255,),width=1)
 if "grass_side" in name or "sculk_side" in name:
  top=colors[2]
  for x in range(16):
   for y in range(r.randint(2,5)):
    d.point((x,y),fill=top+(255,))
 if "sculk" in name:
  accent=rgb("#b58ee2") if "lullaby" in name else rgb("#f9a0bb")
  for _ in range(5):
   x=r.randrange(16);y=r.randrange(16)
   d.line((x,y,min(15,x+2),max(0,y-1)),fill=accent+(255,),width=1)
 if "reaction" in name:
  for _ in range(4):
   x=r.randrange(16);y=r.randrange(16)
   d.line((x,y,min(15,x+r.randrange(2,5)),min(15,y+r.randrange(1,4))),fill=rgb("#e87c43")+(255,),width=1)
 if "ore" in name and "unidentified" in name:
  for i in range(7):
   x=r.randrange(14);y=r.randrange(14)
   d.polygon([(x,y),(x+1,y),(x+2,y+1),(x+1,y+2)],fill=rgb("#ffcc74")+(255,))
 if "metal_block" in name:
  d.rectangle((1,1,14,14),outline=rgb("#f5bd68")+(255,))
  d.line((2,13,13,2),fill=rgb("#8c4b38")+(255,),width=1)
 return im
for name,palette in stone_defs.items():
 save_img(Path("textures/block")/(name+".png"),tile(name,palette),"block_texture")
 # standalone block model/state metadata for Codex
 model_path=root/"models/block"/(name+".json")
 state_path=root/"blockstates"/(name+".json")
 for p,obj,cat in (
  (model_path,{"parent":"minecraft:block/cube_all","textures":{"all":f"thefict:block/{name}"}},"block_model"),
  (state_path,{"variants":{"":{"model":f"thefict:block/{name}"}}},"blockstate")):
  if not p.exists():
   p.parent.mkdir(parents=True,exist_ok=True)
   p.write_text(json.dumps(obj,indent=2)+"\n",encoding="utf-8")
   outputs.append((str(p.relative_to(root)).replace("\\","/"),cat,sha256(p.read_bytes()).hexdigest()))

flora={
 "sift_blue_grass":("#0b445c","#4bb8d0",1),
 "sift_tall_blue_grass":("#15506a","#88c9da",2),
 "sift_pale_blue_flower":("#315a7b","#b5e6ef",3),
 "sift_green_flower":("#247c73","#a2e5aa",3),
 "sift_yellow_flower":("#648047","#f2df79",3),
 "sift_pink_flower":("#855875","#f1acd9",3),
 "sift_hanging_blue_vines":("#23536d","#96c4d8",4),
 "sift_coral_sprout":("#5c4454","#de9ca6",2),
 "sift_hills_fungus":("#494068","#dda4da",3),
 "sift_hills_sculk_sprouts":("#322852","#9b68c3",2),
 "sift_glow_grass":("#26576b","#a3f3ee",1),
 "sift_orange_reed":("#5a6050","#f0b66f",2),
 "lullaby_white_flower":("#659274","#ffffff",3)
}
def draw_flora(name,stem,flower,style):
 r=rng(name); im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
 s=rgb(stem);f=rgb(flower)
 if style==4:
  for x in (2,6,10,14):
   d.line((x,0,x+((x//2)%2),r.randint(8,15)),fill=s+(255,),width=2)
   for y in range(3,12,4):
    d.line((x,y,x-2,y-2),fill=f+(225,),width=1)
 else:
  for x in (3,6,8,11,13):
   h=r.randint(6,14) if style!=1 else r.randint(4,8)
   d.line((x,15,x+r.choice((-2,0,1)),15-h),fill=s+(255,),width=1)
   if style==3:
    d.ellipse((x-2,15-h-2,x+2,15-h+2),fill=f+(255,))
   else:
    for y in range(15-h,15,3):
     d.line((x,y,x+r.choice((-2,2)),y-1),fill=f+(255,),width=1)
 return im
for name,(s,f,style) in flora.items():
 save_img(Path("textures/block")/(name+".png"),draw_flora(name,s,f,style),"flora_texture")
# Creatable resource metadata for cutout flowers/grass
for name in flora:
 p=root/"models/block"/(name+".json")
 if not p.exists():
  p.parent.mkdir(parents=True,exist_ok=True)
  p.write_text(json.dumps({"parent":"minecraft:block/cross","textures":{"cross":f"thefict:block/{name}"}},indent=2)+"\n",encoding="utf-8")
  outputs.append((str(p.relative_to(root)).replace("\\","/"),"cross_model",sha256(p.read_bytes()).hexdigest()))
 p=root/"blockstates"/(name+".json")
 if not p.exists():
  p.parent.mkdir(parents=True,exist_ok=True)
  p.write_text(json.dumps({"variants":{"":{"model":f"thefict:block/{name}"}}},indent=2)+"\n",encoding="utf-8")
  outputs.append((str(p.relative_to(root)).replace("\\","/"),"blockstate",sha256(p.read_bytes()).hexdigest()))

def draw_item(name):
 r=rng(name); im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
 metal=rgb("#b98a51"); edge=rgb("#674959"); shine=rgb("#f1d38e")
 if name.endswith("_raw_nugget"):
  d.polygon([(4,8),(6,4),(10,3),(13,7),(11,12),(6,13),(3,10)],fill=edge+(255,))
  d.polygon([(5,8),(8,4),(12,7),(9,11),(5,11)],fill=metal+(255,))
  d.line((6,6,9,5),fill=shine+(255,),width=1)
 elif name.endswith("_ingot"):
  d.polygon([(2,11),(4,5),(12,4),(14,10),(11,13),(4,13)],fill=edge+(255,))
  d.polygon([(4,5),(12,5),(13,9),(3,9)],fill=metal+(255,))
  d.line((5,6,11,6),fill=shine+(255,),width=1)
 elif name.endswith("_helmet"):
  d.rectangle((4,3,12,6),fill=shine+(255,))
  d.rectangle((3,6,13,11),fill=edge+(255,))
  d.rectangle((5,6,11,10),fill=metal+(255,))
  d.rectangle((5,8,11,9),fill=edge+(255,))
 elif name.endswith("_chestplate"):
  d.polygon([(5,2),(10,2),(14,5),(12,13),(4,13),(2,5)],fill=edge+(255,))
  d.rectangle((5,4,11,12),fill=metal+(255,))
  d.line((8,4,8,11),fill=shine+(255,))
 elif name.endswith("_leggings"):
  d.rectangle((4,2,12,8),fill=metal+(255,))
  d.rectangle((4,8,7,13),fill=edge+(255,))
  d.rectangle((9,8,12,13),fill=edge+(255,))
 elif name.endswith("_boots"):
  d.rectangle((4,3,7,11),fill=metal+(255,))
  d.rectangle((9,3,12,11),fill=metal+(255,))
  d.rectangle((2,11,7,13),fill=edge+(255,))
  d.rectangle((9,11,14,13),fill=edge+(255,))
 elif name.endswith("_pickaxe"):
  d.line((5,14,11,5),fill=edge+(255,),width=2)
  d.polygon([(3,5),(8,2),(13,4),(14,7),(12,6),(9,4),(6,6)],fill=metal+(255,))
  d.line((3,5,9,3),fill=shine+(255,))
 elif name.endswith("_hoe"):
  d.line((5,14,11,4),fill=edge+(255,),width=2)
  d.polygon([(7,3),(14,3),(13,6),(9,5)],fill=metal+(255,))
 elif name.endswith("_shovel"):
  d.line((5,14,9,7),fill=edge+(255,),width=2)
  d.polygon([(7,2),(12,3),(13,6),(10,9),(7,7)],fill=metal+(255,))
 elif name.endswith("_axe"):
  d.line((5,14,9,5),fill=edge+(255,),width=2)
  d.polygon([(6,2),(12,3),(14,7),(10,10),(7,7)],fill=metal+(255,))
 else:
  d.ellipse((4,4,12,12),fill=metal+(255,),outline=edge+(255,))
 return im
items=("sift_gold_raw_nugget","sift_gold_ingot",
"sift_gold_helmet","sift_gold_chestplate",
"sift_gold_leggings","sift_gold_boots",
"sift_gold_pickaxe","sift_gold_axe",
"sift_gold_shovel","sift_gold_hoe")
for name in items:
 save_img(Path("textures/item")/(name+".png"),draw_item(name),"item_texture")
 p=root/"models/item"/(name+".json")
 if not p.exists():
  p.parent.mkdir(parents=True,exist_ok=True)
  p.write_text(json.dumps({"parent":"minecraft:item/generated","textures":{"layer0":f"thefict:item/{name}"}},indent=2)+"\n",encoding="utf-8")
  outputs.append((str(p.relative_to(root)).replace("\\","/"),"item_model",sha256(p.read_bytes()).hexdigest()))

# Original equip texture in standard resource path, approximate netherite-level Sift material.
for i,(w,h) in enumerate(((64,32),(64,32)),start=1):
 r=rng(f"metal_layer_{i}");im=Image.new("RGBA",(w,h));d=ImageDraw.Draw(im)
 c=[rgb(v) for v in ("#412a32","#754a45","#ae7453","#e4b66a")]
 for y in range(h):
  for x in range(w):
   val=(x*3+y*5+r.randrange(15))%19
   idx=0 if val<2 else 1 if val<10 else 2 if val<16 else 3
   d.point((x,y),fill=c[idx]+(255,))
 save_img(Path("textures/models/armor")/(f"sift_gold_layer_{i}.png"),im,"armor_texture")

# Atmospheric backdrop art for client visual tests; not a finished sky renderer.
for region,top,bottom in (
 ("singers_meadow","#1f395a","#b36c94"),
 ("humbler_huskland","#29445a","#a57d65"),
 ("lullaby_hills","#302d57","#ba91c5")
):
 top=rgb(top);bot=rgb(bottom)
 im=Image.new("RGB",(256,128))
 d=ImageDraw.Draw(im)
 for y in range(128):
  t=y/127
  color=tuple(round((1-t)*top[i]+t*bot[i]) for i in range(3))
  d.line((0,y,255,y),fill=color)
 save_img(Path("textures/environment")/(f"sift_sky_{region}.png"),im,"sky_reference")

manifest.parent.mkdir(parents=True,exist_ok=True)
existing={}
if manifest.exists():
 with manifest.open("r",encoding="utf-8",newline="") as src:
  for row in csv.DictReader(src):
   if row.get("path"):existing[row["path"]]=row
for path,kind,digest in outputs:
 existing[path]={"path":path,"type":kind,"sha256":digest,"licensing":"The Fict MIT original","fidelity":"candidate—not a copied MCD2 texture"}
with manifest.open("w",newline="",encoding="utf-8") as f:
 writer=csv.DictWriter(f,fieldnames=["path","type","sha256","licensing","fidelity"]);writer.writeheader();writer.writerows(existing[k] for k in sorted(existing))
from collections import Counter
print("GENERATED",len(outputs),dict(Counter(t for _,t,_ in outputs)))
