#!/usr/bin/env python3
"""Render QA previews using installed textures, not concepts.
Outputs are REVIEW artifacts only under docs/asset_previews; no game runtime dependency.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
ROOT=Path("src/main/resources/assets/thefict")
OUT=Path("docs/asset_previews");OUT.mkdir(exist_ok=True,parents=True)
font=ImageFont.load_default()
def make(items,out,columns=5,cell=(146,160)):
 items=[(name,path) for name,path in items if path.exists()]
 if not items:return
 rows=(len(items)+columns-1)//columns
 sheet=Image.new("RGB",(columns*cell[0],rows*cell[1]),(23,27,34))
 draw=ImageDraw.Draw(sheet)
 for i,(label,p) in enumerate(items):
  x=(i%columns)*cell[0];y=(i//columns)*cell[1]
  draw.rectangle((x+3,y+3,x+cell[0]-3,y+cell[1]-3),fill=(45,47,59),outline=(85,85,90))
  try:
   im=Image.open(p).convert("RGBA")
   if im.height>im.width*3:im=im.crop((0,0,im.width,im.width))
   im.thumbnail((112,112),resample=Image.Resampling.NEAREST)
   im=im.resize((min(112,im.width*4),min(112,im.height*4)),Image.Resampling.NEAREST)
   ox=x+(cell[0]-im.width)//2;oy=y+10+(114-im.height)//2
   sheet.paste(im,(ox,oy),im)
  except Exception:pass
  caption=label[:24]
  draw.text((x+7,y+128),caption,fill=(225,225,225),font=font)
 sheet.save(OUT/out)
 print("PREVIEW",out,len(items),sheet.size)
samples={
 "meadow_block_preview.png":[ "meadow_red_sculk","meadow_teal_grass","meadow_teal_grass_side","meadow_blue_foliage","meadow_blue_log","meadow_blue_log_top","meadow_pink_soil","meadow_coral_ground","meadow_ochre_stone","ichor_reaction_stone","sift_blue_grass","sift_tall_blue_grass","sift_pale_blue_flower","sift_green_flower","sift_yellow_flower","sift_hanging_blue_vines","sift_coral_sprout"],
 "huskland_block_preview.png":[ "huskland_blue_stone","huskland_blue_stone_cracked","huskland_sand","huskland_orange_stone","huskland_red_stone","huskland_husk_bone","huskland_sediment","huskland_fossil","sift_orange_reed"],
 "lullaby_block_preview.png":[ "lullaby_green_grass","lullaby_green_grass_side","lullaby_cliff_rock","lullaby_hill_rock","lullaby_pale_stone","lullaby_moss","lullaby_sculk","lullaby_sculk_vein","lullaby_luminous_stone","lullaby_white_flower","sift_hills_sculk_sprouts"],
 "sift_mineral_preview.png":[ "sift_gold_ore","sift_gold_ore_deepslate","sift_gold_block","sift_gold_raw_block","ichor_reaction_stone","echo_golem_statue"]
}
for out,ls in samples.items():
 make([(n,ROOT/"textures/block"/(n+".png")) for n in ls],out)
entities=[]
for name in ("singer","echo_golem","blub","sifter","nester","nuzzle","pollinator","scavenger","seedling","slabber","stalker","lootkin","prickle","wobble","sentinel","sprout","bloombud","fusefly","hurler","roamroot"):
 p=ROOT/"textures/entity"/name/(name+".png")
 if not p.exists():p=ROOT/"textures/entity"/(name+".png")
 entities.append((name,p))
make(entities,"entity_uv_sheet_preview.png",4,(162,172))
make([(name,ROOT/"textures/particle"/f"trill_{name}.png") for name in ("blue","yellow","purple")],"trill_particles_preview.png",3)
