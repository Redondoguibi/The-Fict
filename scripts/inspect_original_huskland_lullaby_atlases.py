#!/usr/bin/env python3
"""Temp-only reference viewer for original MCD2 atlases; no redistribution in mod."""
from pathlib import Path
from PIL import Image, ImageDraw
import os
root=Path("Dungeons (autorizado)")/"Environment"
candidates=[
 "CarapaceA1/T_CarapaceBoulder.png",
 "CarapaceA1/Carapaces01.png",
 "CarapaceA1/FoliageRedAtlas.png",
 "CarapaceA1/NacreHueMask.png",
 "MeadowsA2/T_MA2_Folaige.png",
 "MeadowsA2/T_MA2_YellowBush-ThornFlower.png",
 "MeadowsA2/T_MA2_fallingblocksAtlas.png",
 "MeadowsA2/T_MeadowA2_BGTex.png",
 "MeadowsA2/T_MA2_DarkFlagstone.png",
 "MeadowsA2/T_DarkFlagstone.png",
 "MeadowsA2/T_RavBGAtlas.png"
]
W,H=1024,((len(candidates)+3)//4)*275
canvas=Image.new("RGB",(W,H),(26,28,35));d=ImageDraw.Draw(canvas)
for i,relative in enumerate(candidates):
 region,filename=relative.split("/",1)
 p=next((root/region).rglob(filename),None)
 x=(i%4)*256;y=(i//4)*275
 d.rectangle((x+4,y+4,x+252,y+271),outline=(78,82,94))
 if p is None or not p.is_file():
  d.text((x+10,y+240),"Missing: "+relative[:32],fill=(240,80,80));continue
 with Image.open(p) as im:
  original=im.size
  src=im.convert("RGBA")
 src.thumbnail((232,230),Image.Resampling.NEAREST)
 scale=max(1,min(4,232//src.width,230//src.height))
 src=src.resize((src.width*scale,src.height*scale),Image.Resampling.NEAREST)
 canvas.paste(src,(x+(256-src.width)//2,y+(235-src.height)//2),src)
 d.text((x+8,y+240),p.name[:34],fill=(230,230,225))
 d.text((x+8,y+254),str(original),fill=(184,194,205))
out=Path(os.environ["TEMP"])/"thefict_carapace_meadowa2_original_atlases.jpg"
canvas.save(out,quality=90)
print(out,os.path.getsize(out))
