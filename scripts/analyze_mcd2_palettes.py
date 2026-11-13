#!/usr/bin/env python3
"""Measure broad color palettes from publicly shown gameplay screenshots.

For REFERENCE ONLY. No source pixels are copied into mod textures.
Only aggregate palette values and written source URLs enter docs.
"""
from pathlib import Path
from PIL import Image
import os,csv
root=Path(os.environ["TEMP"])/"thefict_mcd2_visual_refs"
sources=[
 ("singers_meadow","meadow.jpg","https://kotaku.com/app/uploads/2026/09/dungeons4.jpg",(.08,.15,.88,.78)),
 ("humbler_huskland","huskland.jpg","https://xboxwire.thesourcemediaassets.com/sites/3/Wellspring_01-5d0d7fe5f08f989d2da0-1900x1080.jpg",(.03,.05,.94,.85)),
 ("lullaby_hills","hills.jpg","https://cdn.mobalytics.gg/uploads/images/gamebase/20261001132716_1-ab00ac8e-d351-43ea-9c54-68fb7d71164e.jpg",(.05,.05,.94,.73))
]
out=[]
for name,filename,url,crop in sources:
 p=root/filename
 if not p.exists(): continue
 im=Image.open(p).convert("RGB")
 w,h=im.size
 im=im.crop((int(crop[0]*w),int(crop[1]*h),int(crop[2]*w),int(crop[3]*h)))
 im.thumbnail((180,180))
 q=im.quantize(colors=14,method=Image.Quantize.MEDIANCUT).convert("RGB")
 values=q.getcolors(q.width*q.height) or []
 pal=sorted(values,reverse=True)[:12]
 colors=["#%02x%02x%02x"%c for n,c in pal]
 for rank,(cnt,color) in enumerate(pal,1):
  out.append((name,filename,url,rank,cnt,"#%02x%02x%02x"%color))
 print(name,"COLORS",",".join(colors))
with open("docs/assets_reference_color_palettes.csv","w",encoding="utf-8",newline="") as f:
 wr=csv.writer(f)
 wr.writerow(["region","source_image","source_url","rank","sample_pixels","approx_rgb"])
 wr.writerows(out)
