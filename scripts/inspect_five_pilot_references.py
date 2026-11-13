from pathlib import Path
from PIL import Image,ImageDraw
import os
base=Path('Dungeons (autorizado)/Environment')
ref=[
 ('Huskland · blue stone',next((base/'CarapaceA1').rglob('T_CarapaceBoulder.png')),(0,16,32,32)),
 ('Huskland · sand',next((base/'CarapaceA1').rglob('T_CarapaceBoulder.png')),(16,0,32,16)),
 ('Huskland · fossil stone',next((base/'CarapaceA1').rglob('Carapaces01.png')),(0,0,32,16)),
 ('Lullaby · background',next((base/'MeadowsA2').rglob('T_MeadowA2_BGTex.png')),(0,0,16,16)),
]
w=350;h=235
out=Image.new('RGB',(w*2,h*2),(24,25,32));d=ImageDraw.Draw(out)
for i,(name,p,bbox) in enumerate(ref):
 im=Image.open(p).convert('RGBA').crop(bbox)
 im=im.resize((im.width*6,im.height*6),Image.Resampling.NEAREST)
 x=i%2*w;y=i//2*h
 out.paste(im,(x+15,y+30),im)
 d.text((x+12,y+8),name,fill=(238,236,231))
 d.text((x+12,y+150),p.name,fill=(190,192,202))
out.save(Path(os.environ['TEMP'])/'thefict_pilot_5_references_zoom.png')
print('SAVED zoom in TEMP')
