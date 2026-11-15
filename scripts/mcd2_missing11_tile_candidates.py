#!/usr/bin/env python3
"""Inspect every possible 16x16 tile from original MCD2 atlases, no installation."""
from pathlib import Path
from PIL import Image,ImageDraw
import os,math,json
ROOT=Path("Dungeons (autorizado)")
candidates=[
 ("CarapaceA1","T_CarapaceBoulder.png",[(16,16),(0,32),(16,32),(0,0),(32,32)]),
 ("MeadowsA2","T_MA2_fallingblocksAtlas.png",[(0,0),(16,0),(32,0),(48,0),(0,16),(16,16),(48,16)]),
 ("MeadowsA2","T_MA2_Folaige.png",[(0,16),(0,32),(16,16),(16,32),(32,16),(48,16)]),
 ("MeadowsA2","T_MA2_YellowBush-ThornFlower.png",[(32,16),(48,16),(0,16),(16,16),(32,0),(48,0)]),
 ("LushT1","T_LushBoulder.png",[(32,0),(48,0),(32,16),(48,16),(0,0),(16,0)]),
 ("PeaksA1","T_PeaksA1_Moss_D.png",[(0,0),(16,0),(32,0),(48,0),(0,16),(32,16)]),
 ("ForestA1","T_Stone_FA1.png",[(0,0)]),
 ("PlainsA1","T_MuddyPatch.png",[(0,0),(16,0),(0,16),(16,16)]),
 ("WellspringPlains","T_MeadowAtlas.png",[(32,32),(48,32),(48,48)]),
 ("Generic","T_SculkTendrils.png",[(0,0),(16,0),(0,16),(16,16)]),
 ("DeepDark","T_SculkVieinMask.png",[(0,0)]),
 ("","T_Sculk_Noise.png",[(0,0),(16,16),(64,64),(100,120),(256,256)]),
]
items=[]
for reg,n,positions in candidates:
 base=ROOT/"Environment"/reg if reg else ROOT
 src=next(base.rglob(n),None)
 if src is None:continue
 im=Image.open(src).convert('RGBA')
 for x,y in positions:
  if x+16<=im.width and y+16<=im.height:
   part=im.crop((x,y,x+16,y+16))
   a=part.getchannel('A').getextrema()
   items.append((reg,n,src,x,y,part,a))
cols=8;cw=130;ch=131
out=Image.new('RGB',(cw*cols,ch*math.ceil(len(items)/cols)),(29,31,40))
d=ImageDraw.Draw(out)
for i,(reg,n,src,x,y,im,alpha) in enumerate(items):
 X=i%cols*cw;Y=i//cols*ch
 d.rectangle((X+2,Y+2,X+cw-2,Y+ch-2),outline=(91,93,101))
 # checkerboard to reveal alpha
 bg=Image.new('RGBA',(16,16))
 px=bg.load()
 for yy in range(16):
  for xx in range(16):px[xx,yy]=(105,107,117,255) if (xx//4+yy//4)%2 else (57,59,69,255)
 bg.alpha_composite(im)
 out.paste(bg.resize((80,80),Image.Resampling.NEAREST).convert('RGB'),(X+24,Y+4))
 d.text((X+5,Y+85),n.replace('T_','')[:20],fill=(231,231,226))
 d.text((X+5,Y+99),f'{x},{y} {reg[:10]}',fill=(187,196,201))
 d.text((X+5,Y+112),f'alpha={alpha}',fill=(187,196,201))
target=Path(os.environ['TEMP'])/'thefict_candidates_for_missing_11_small.jpg'
out.save(target,quality=72,optimize=True)
print('CANDIDATE_COUNT',len(items),'SHEET',target,'SIZE',target.stat().st_size)
