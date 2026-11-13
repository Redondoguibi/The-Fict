from pathlib import Path
from PIL import Image,ImageDraw
r=Path('Dungeons (autorizado)/Environment/CarapaceA1')
img=Image.open(next(r.rglob('Carapaces01.png'))).convert('RGBA')
out=Image.new('RGBA',(512,512),(26,27,33,255))
big=img.resize((512,512),Image.Resampling.NEAREST);out.alpha_composite(big)
d=ImageDraw.Draw(out)
for i in range(1,4):
 d.line((i*128,0,i*128,511),fill=(255,240,110),width=1)
 d.line((0,i*128,511,i*128),fill=(255,240,110),width=1)
out.convert('RGB').save('docs/asset_previews/pilot5_carapace_fossil_atlas_qa.jpg',quality=91)
print('atlas grid created')
