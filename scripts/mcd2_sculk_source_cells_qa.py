from pathlib import Path
from PIL import Image,ImageDraw
import os
R=Path('Dungeons (autorizado)')
arr=[('sculk',next(R.rglob('T_Monstrosity_Sculk.png'))),('moss',next(R.rglob('T_Monstrosity_Moss.png')))]
cells=[(0,0),(16,0),(32,0),(96,0),(96,16),(96,32),(96,48),(160,48),(176,48),(192,48),(208,48),(224,48),(0,80),(16,80),(64,80),(96,80),(112,80),(192,80),(64,112),(96,112),(192,112),(208,112),(224,112)]
out=Image.new('RGBA',(23*66,2*90),(35,36,41,255));d=ImageDraw.Draw(out)
for row,(n,p) in enumerate(arr):
 im=Image.open(p).convert('RGBA')
 for i,(x,y) in enumerate(cells):
  region=im.crop((x,y,x+16,y+16))
  a=region.getchannel('A').getextrema()
  pos=(i*66,row*90+5)
  if a==(255,255):
   out.alpha_composite(region.resize((56,56),Image.Resampling.NEAREST),(pos[0]+5,pos[1]))
  d.text((pos[0]+7,pos[1]+62),f'{x},{y}',fill=(240,236,230))
  d.text((pos[0]+7,pos[1]+73),'O' if a==(255,255) else 'alpha',fill=(150,209,190) if a==(255,255) else (214,155,154))
p=Path(os.environ['TEMP'])/'mcd2_sculk_moss_tiles.jpg'
out.convert('RGB').save(p,quality=77,optimize=True)
print(p,p.stat().st_size)
