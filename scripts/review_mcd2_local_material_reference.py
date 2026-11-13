#!/usr/bin/env python3
"""Display-only comparison of user-provided MCD2 material atlases; not distributable assets."""
from pathlib import Path
from PIL import Image,ImageDraw
import os
root=Path("Dungeons (autorizado)")
names=["T_MeadowAtlas.png","T_CarapaceBoulder.png","FoliageRedAtlas.png","Carapaces01.png","T_Sculk_Catalyst.png","T_LushBoulder.png","T_MeadowA2_BGTex.png","T_MA2_fallingblocksAtlas.png","T_SringyMoss_02_D.png","T_TreeAtlas_Wellspring.png","T_WSP_Meshfades.png","T_MA1_IllagerSetdressing.png"]
out=Image.new("RGB",(4*220,3*210),(31,32,40));d=ImageDraw.Draw(out)
for i,name in enumerate(names):
 p=next(root.rglob(name),None)
 x=(i%4)*220;y=(i//4)*210
 d.rectangle((x+2,y+2,x+218,y+208),outline=(77,80,90))
 if p and p.is_file():
  with Image.open(p) as src:
   im=src.convert("RGBA")
  width,height=im.size
  im.thumbnail((176,170),Image.Resampling.NEAREST)
  fac=max(1,min(176//im.width,170//im.height))
  im=im.resize((im.width*fac,im.height*fac),Image.Resampling.NEAREST)
  out.paste(im,(x+(220-im.width)//2,y+5+(170-im.height)//2),im)
  d.text((x+8,y+180),f"{name[:28]}  {width}x{height}",fill=(244,243,239))
 else:
  d.text((x+8,y+180),"NOT FOUND "+name[:16],fill=(240,97,97))
p=Path(os.environ["TEMP"])/"thefict_local_mcd2_material_reference.jpg"
out.save(p,quality=82)
print("REFERENCE_SHEET",p,p.stat().st_size)
