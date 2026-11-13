#!/usr/bin/env python3
"""Survey source material atlases for exact UV-safe block region mapping.
Pure QA, writes no original pixels into The Fict assets."""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import csv,json,os
source=Path("Dungeons (autorizado)")/"Environment"
candidates=[
 ("CarapaceA1","T_CarapaceBoulder.png"),
 ("CarapaceA1","Carapaces01.png"),
 ("CarapaceA1","FoliageRedAtlas.png"),
 ("MeadowsA2","T_MA2_fallingblocksAtlas.png"),
 ("MeadowsA2","T_MA2_Folaige.png"),
 ("MeadowsA2","T_MeadowA2_BGTex.png"),
 ("MeadowsA2","T_RavBGAtlas.png"),
 ("WellspringPlains","T_MeadowAtlas.png"),
 ("WellspringPlains","T_TreeAtlas_Wellspring.png"),
 ("WellspringPlains","T_FoliageGrass_Wellspring.png"),
 ("WellspringPlains","T_WSP_Vines01.png"),
 ("WellspringPlains","T_WSP_YellowBush-ThornFlower.png"),
 ("WellspringPlains","T_WSP_Foliage02.png"),
 ("DeepDark","T_Deepslate.png"),
 ("DeepDark","T_Sculk_Catalyst.png"),
 ("DeepDark","T_DeepslateBrick.png"),
]
cols=4;cellw=252;cellh=274
rows=(len(candidates)+cols-1)//cols
out=Image.new("RGBA",(cols*cellw,rows*cellh),(21,24,30,255));d=ImageDraw.Draw(out)
for idx,(region,filename) in enumerate(candidates):
 p=next((source/region).rglob(filename),None)
 x=idx%cols*cellw;y=idx//cols*cellh
 d.rectangle((x+2,y+2,x+cellw-4,y+cellh-3),outline=(81,84,95),width=1)
 d.text((x+8,y+4),region+"/"+filename[:26],fill=(231,231,227))
 if not p:continue
 img=Image.open(p).convert("RGBA")
 # show upper-left quadrant for huge texture
 if img.width>128 or img.height>128:
  img=img.crop((0,0,min(img.width,128),min(img.height,128)))
 m=max(img.width,img.height)
 zoom=min(6,max(1,208//m))
 disp=img.resize((img.width*zoom,img.height*zoom),Image.Resampling.NEAREST)
 out.alpha_composite(disp,(x+10,y+35))
 if img.width<=64 and img.height<=64 and zoom>=2:
  for i in range(16,img.width,16):
   px=x+10+i*zoom
   d.line((px,y+35,px,y+35+img.height*zoom),fill=(245,245,125,140),width=1)
  for i in range(16,img.height,16):
   py=y+35+i*zoom
   d.line((x+10,py,x+10+img.width*zoom,py),fill=(245,245,125,140),width=1)
 d.text((x+10,y+248),f"source {Image.open(p).size}  display {img.size}  x{zoom}",fill=(170,184,203))
target=Path(os.environ["TEMP"])/"thefict_exact_source_atlas_qa.jpg"
out.convert("RGB").save(target,quality=83)
print("PREVIEW",target,"BYTES",target.stat().st_size,"ITEMS",len(candidates))
