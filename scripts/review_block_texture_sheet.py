#!/usr/bin/env python3
"""Visual QA only: build contact sheet of current block PNGs for targeted refinements."""
from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
import json,csv
R=Path("src/main/resources/assets/thefict")
out=Path("docs/asset_previews/block_review_current.jpg")
out.parent.mkdir(parents=True,exist_ok=True)
paths=[p for p in (R/"textures/block").glob("*.png")]
items=[]
for p in paths:
 try:
  with Image.open(p) as im:
   sz=im.size
  # Don't show huge animated sprites as one stretched tile
  if sz!=(16,16):continue
  items.append((p,sz))
 except:pass
cols=10;cw,ch=118,122
sheet=Image.new("RGB",(cw*cols,ch*((len(items)+cols-1)//cols)),(24,26,33))
d=ImageDraw.Draw(sheet)
for i,(p,sz) in enumerate(items):
 x=i%cols*cw;y=i//cols*ch
 d.rectangle((x+3,y+2,x+cw-4,y+ch-3),outline=(64,67,78),fill=(37,39,49))
 with Image.open(p) as im:src=im.convert("RGBA")
 large=src.resize((80,80),Image.Resampling.NEAREST)
 sheet.paste(large,(x+19,y+3),large)
 name=p.stem
 # break name for scan
 for line,s in enumerate([name[:18],name[18:36]]):
  d.text((x+6,y+88+10*line),s,fill=(239,237,229))
sheet.save(out,quality=84)
print("TILES_16x16",len(items),"ALL_PNG",len(paths),"SHEET",out.as_posix(),out.stat().st_size)
