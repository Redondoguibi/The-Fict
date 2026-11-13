#!/usr/bin/env python3
"""Redraw ONLY The Fict-created 16x16 block textures using a visual reference palette.
Never copies MCD2 pixels, never overwrites third-party Mielon textures.
Source reference evidence is in docs/18_visual_references.md.
"""
from PIL import Image,ImageDraw
from pathlib import Path
import random,math,zlib,csv,hashlib
R=Path('src/main/resources/assets/thefict')
M=Path('docs/assets_original_generated.csv')
owned={r['path'] for r in csv.DictReader(M.open(encoding='utf-8-sig'))}
styles={
 # Singer's Meadow: bluish-cyan tall grass above magenta/red sculk, pink soil
 'meadow_red_sculk':('#302b48','#62364e','#9b5363','#cd7e83','sculk'),
 'meadow_red_sculk_side':('#302b48','#62364e','#9b5363','#cd7e83','sculk'),
 'meadow_teal_grass':('#075268','#057b8d','#13b1bd','#5fe0df','grass'),
 'meadow_teal_grass_side':('#633e56','#84506b','#13889b','#3bced1','side'),
 'meadow_pink_soil':('#532c48','#8e536c','#bf7186','#df9dab','soil'),
 'meadow_blue_foliage':('#12465f','#127b96','#37bac4','#a0e6ea','leaf'),
 'meadow_coral_ground':('#63333d','#99445a','#c25a68','#e18b87','soil'),
 'meadow_ochre_stone':('#66424a','#98525c','#c57c66','#dea783','stone'),
 'meadow_blue_log':('#174050','#286e7b','#449ea6','#7bd0ca','bark'),
 'meadow_blue_log_top':('#25495e','#457e8c','#75b2b2','#bee2d9','end'),
 # Humbler Huskland: dark blue siftslate, golden sand/dust and fossils
 'huskland_blue_stone':('#1e3447','#345466','#5a7889','#869da7','stone'),
 'huskland_blue_stone_cracked':('#1c3141','#3e5d70','#617e90','#94adab','crack'),
 'huskland_sand':('#796355','#ae855f','#d4aa7d','#e9c99c','sand'),
 'huskland_orange_stone':('#773a33','#b65d41','#d78c61','#edbc83','stone'),
 'huskland_red_stone':('#642836','#a33e42','#c7605b','#e99672','stone'),
 'huskland_husk_bone':('#6e625a','#a99c81','#d7c9a4','#efe5cb','bone'),
 'huskland_sediment':('#655051','#9d7968','#bd9274','#e5b58b','sand'),
 'huskland_fossil':('#7e6961','#a68b77','#d3bb9b','#eee4c5','bone'),
 # Lullaby Hills: green hilltops, pale gray cliff, dark bluish skulk
 'lullaby_green_grass':('#3a6140','#57894a','#87b96c','#bad89a','grass'),
 'lullaby_green_grass_side':('#4f6760','#748780','#93ab8e','#bed2a8','side'),
 'lullaby_soil':('#414d4e','#68716f','#89928c','#b5aba2','soil'),
 'lullaby_pale_stone':('#485b65','#74858b','#a1adb2','#d1d3ca','stone'),
 'lullaby_cliff_rock':('#385465','#5f7a88','#91a6ae','#c8cec8','strata'),
 'lullaby_hill_rock':('#414959','#647386','#959baa','#c4c9cc','stone'),
 'lullaby_moss':('#2b4a44','#54846a','#81af7d','#b8d9a1','leaf'),
 'lullaby_luminous_stone':('#24445c','#3a748d','#73b9c6','#c1e8e6','stone'),
 'lullaby_sculk':('#172a40','#293f61','#426c88','#86a4ba','sculk'),
 'lullaby_sculk_vein':('#152438','#284363','#476789','#91b6c2','vein'),
 'lullaby_pink_grass':('#4e6664','#759a7d','#a0c09e','#d5e3c3','grass'),
 'lullaby_pink_grass_side':('#525867','#727f85','#8cae9d','#c9dac4','side'),
 # Ichor interactions and unconfirmed new ore, drawing original candidates only
 'ichor_reaction_stone':('#521f35','#933a42','#c2594d','#eb8a62','crack'),
 'sift_gold_ore':('#5a5261','#827b75','#d49d62','#f1c67f','ore'),
 'sift_gold_ore_deepslate':('#313b4c','#536274','#ca9160','#f0cb89','ore'),
 'sift_gold_block':('#644636','#a47945','#d6a456','#f9d78d','metal'),
 'sift_gold_raw_block':('#62434a','#995f5d','#d49369','#f3cb87','ore')
}
def col(h):return tuple(bytes.fromhex(h.lstrip('#')))
def seed(name):return random.Random(zlib.crc32(name.encode()))
def texture(name,pal,style):
 r=seed(name+'-original-v2')
 a,b,c,d=(col(x) for x in pal)
 sw=[a,b,c,d]
 im=Image.new('RGBA',(16,16),(0,0,0,255));draw=ImageDraw.Draw(im)
 # Coarse coherent 4x4 patches, with a little local variation:
 grid=[[r.random() for _ in range(5)] for __ in range(5)]
 for y in range(16):
  for x in range(16):
   gx=x//4;gy=y//4;fx=(x%4)/4;fy=(y%4)/4
   v=(grid[gy][gx]*(1-fx)*(1-fy)+grid[gy][gx+1]*fx*(1-fy)+grid[gy+1][gx]*(1-fx)*fy+grid[gy+1][gx+1]*fx*fy)
   jitter=(r.random()-.5)*.24
   z=v+jitter
   idx=0 if z<.27 else 1 if z<.48 else 2 if z<.74 else 3
   draw.point((x,y),fill=sw[idx]+(255,))
 if style in ('stone','strata','crack','bone'):
  for _ in range(3 if style!='strata' else 5):
   x=r.randrange(2,15);y=r.randrange(2,14)
   dx=r.choice([-4,-3,2,3,4])
   color=a if style in ('crack','strata') else b
   draw.line([(x,y),(max(0,min(15,x+dx)),y+r.choice([-1,0,1]))],fill=color+(255,),width=1)
 if style in ('sand','soil'):
  for _ in range(20):
   x=r.randrange(16);y=r.randrange(16)
   draw.point((x,y),fill=r.choice((b,c,d))+(255,))
 if style=='grass':
  for _ in range(15):
   x=r.randrange(16);y=r.randrange(16)
   draw.line([(x,min(15,y+1)),(x,y)],fill=r.choice((a,c,d))+(255,),width=1)
 if style=='side':
  for x in range(16):
   h=2+r.randrange(0,3)
   draw.line((x,0,x,h),fill=r.choice((c,d))+(255,),width=1)
  for _ in range(4):
   x=r.randrange(16);y=r.randrange(5,16)
   draw.point((x,y),fill=a+(255,))
 if style in ('bark','end'):
  if style=='bark':
   for x in (2,5,9,13):
    for y in range(0,16,3):
     draw.line([(x,y),(x+r.choice([-1,0,0,1]),min(15,y+2))],fill=r.choice((a,b))+(255,))
  else:
   draw.rectangle((2,2,13,13),outline=b+(255,))
   draw.rectangle((5,5,10,10),outline=a+(255,))
   draw.rectangle((7,7,8,8),fill=c+(255,))
 if style=='leaf':
  for _ in range(12):
   x=r.randrange(16);y=r.randrange(16)
   draw.line([(x,y),(min(15,x+1),y)],fill=r.choice((a,d))+(255,))
 if style in ('sculk','vein'):
  for i in range(3 if style=='sculk' else 5):
   x=r.randrange(16);y=r.randrange(16)
   l=r.randrange(3,8)
   glow=d if i%3==0 else c
   for j in range(l):
    draw.point((x,y),fill=glow+(255,))
    x=max(0,min(15,x+r.choice([-1,0,1])))
    y=max(0,min(15,y+r.choice([-1,0,1])))
 if style=='ore':
  for _ in range(5):
   x=r.randrange(13);y=r.randrange(13)
   draw.polygon([(x,y),(x+2,y),(x+3,y+1),(x+2,y+3),(x,y+2)],fill=c+(255,))
   draw.point((x+1,y),fill=d+(255,))
 if style=='metal':
  draw.rectangle((1,1,14,14),outline=d+(255,))
  draw.line((3,13,12,4),fill=b+(255,),width=1)
 return im
updated=[]
for name,(a,b,c,d,kind) in styles.items():
 rel=f'textures/block/{name}.png'
 p=R/rel
 if rel not in owned or not p.exists():continue
 im=texture(name,(a,b,c,d),kind)
 before=hashlib.sha256(p.read_bytes()).hexdigest()
 im.save(p)
 after=hashlib.sha256(p.read_bytes()).hexdigest()
 updated.append((name,kind,before,after))
with Path('docs/assets_reference_refinement.csv').open('w',newline='',encoding='utf8') as f:
 w=csv.writer(f);w.writerow(['asset','material_style','sha256_before','sha256_after']);w.writerows(updated)
print('ORIGINAL_TEXTURES_REFINED',len(updated))
