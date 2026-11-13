from PIL import Image,ImageDraw,ImageEnhance
import os
from pathlib import Path
im=Image.open(Path(os.environ['TEMP'])/'thefict_lullaby_gameplay_reference.jpg').convert('RGB')
regions=[('grass_center',(1110,485,1180,545)),('grass_upper_right',(1245,80,1340,170)),('cliff_blue',(970,595,1060,700)),('cliff_shade',(170,540,275,685)),('soil_ledge',(1230,265,1360,330))]
out=Image.new('RGB',(5*230,260),(25,28,34));d=ImageDraw.Draw(out)
for i,(name,box) in enumerate(regions):
 sub=im.crop(box)
 sub.thumbnail((205,220))
 sub=sub.resize((min(205,sub.width*2),min(220,sub.height*2)))
 out.paste(sub,(i*230+12,12))
 d.text((i*230+8,233),name,fill=(245,244,236))
out.save(Path(os.environ['TEMP'])/'thefict_lullaby_material_zoom.jpg',quality=86)
print(regions)
