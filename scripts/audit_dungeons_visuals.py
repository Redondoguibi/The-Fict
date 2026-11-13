#!/usr/bin/env python3
"""Local-only QA contact sheet: user-provided Dungeons reference art.
Never copies reference PNGs into the mod assets.
"""
from pathlib import Path
import os
from PIL import Image,ImageDraw,ImageFont
root=Path("Dungeons (autorizado)")
patterns=[
 ("Singer","**/NPCs/Singer/T_Singer.png"),
 ("Echo Golem","**/CaretakerGolem/T_caretakerGolem.png"),
 ("Wobble","**/PogoFrog/T_Wobble.png"),
 ("Prickle","**/Puke/T_Prickle.png"),
 ("Melee Sifter","**/Wellspring_Melee/T_Wellspring_Melee.png"),
 ("Ranged Sifter","**/WellspringRangedFella/T_Wellspring_Ranged.png"),
 ("Blub Carapace","**/T_JellyBunny_Carapace.png"),
 ("Meadow Atlas","**/T_MeadowAtlas.png"),
 ("Tree Atlas","**/T_TreeAtlas_Wellspring.png"),
 ("Sift Grass","**/T_FoliageGrass_Wellspring.png"),
 ("Sentinels Atlas","**/T_Sentinels_Packed.png"),
 ("Sift Flower","**/T_WSP_LargeFlowerPlant.png"),
 ("Thorn Flower","**/T_WSP_YellowBush-ThornFlower.png")
]
cols=4;cw=218;ch=230
out=Image.new("RGB",(cols*cw,((len(patterns)+cols-1)//cols)*ch),(24,27,35))
draw=ImageDraw.Draw(out)
for i,(label,pat) in enumerate(patterns):
 p=next(root.glob(pat),None)
 x=(i%cols)*cw;y=(i//cols)*ch
 draw.rounded_rectangle((x+4,y+3,x+cw-4,y+ch-3),radius=6,fill=(43,47,60))
 if p:
  with Image.open(p) as src:im=src.convert("RGBA")
  # Uniform nearest-neighbor enlargement and neutral backdrop.
  im.thumbnail((185,185),Image.Resampling.NEAREST)
  target=im.resize((im.width*max(1,185//max(1,im.width)),im.height*max(1,185//max(1,im.height))),Image.Resampling.NEAREST)
  target.thumbnail((185,185),Image.Resampling.NEAREST)
  bx=x+(cw-target.width)//2;by=y+10+(186-target.height)//2
  out.paste(target,(bx,by),target)
  draw.text((x+12,y+199),f"{label}: {src.size[0]}x{src.size[1]}",fill=(240,238,238))
 else:
  draw.text((x+12,y+199),label+" MISSING",fill=(255,108,108))
p=Path(os.environ["TEMP"])/"thefict_dungeons_authorized_reference_only.jpg"
p.parent.mkdir(parents=True,exist_ok=True)
out.save(p,quality=78)
print("REFERENCE_CONTACT_SHEET",p.as_posix(),p.stat().st_size)
