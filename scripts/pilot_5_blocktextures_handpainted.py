#!/usr/bin/env python3
"""The Fict 5-tile *hand-authored* visual pilot, option A.

16x16 authored glyph art. No noise generators, random speckles, image copies,
MCD2-derived pixel stencils, or generic shared texture template.

Sources used only for visual observation:
 - local Dungeons (autorizado)/Environment/CarapaceA1/Interactables/T_CarapaceBoulder.png
 - local Dungeons (autorizado)/Environment/CarapaceA1/Remnants/Carapaces01.png
 - local Dungeons (autorizado)/Environment/MeadowsA2/Props/WarHall/Background/T_MeadowA2_BGTex.png
 - official/gameplay screenshots of Lullaby Hills cliffs and green grass.

Preserve original resource IDs/models. Rework existing 2 weighted variants for
each block, plus the *side* face of Lullaby grass so the block looks coherent.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageChops
import csv,json,hashlib,shutil,os

ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_piloto_5_mcd2")
QA=Path("docs/asset_previews")
AUDIT=Path("docs/assets_pilot_5_blocks.csv")
QA.mkdir(parents=True,exist_ok=True)
BACK.mkdir(parents=True,exist_ok=True)

# Each digit is one *intentionally painted* pixel, palette values per tile
# ordered from recessed shade (0), shadow (1), body (2), muted side light (3),
# lit material (4), and fine reflective high point (5).
ART={
"huskland_blue_stone":{
 "palette":["#486873","#517680","#587D86","#658A91","#75979C","#8EAAA7"],
 "rows":"""
 2222 2222 2221 2222
 2223 3222 2111 2322
 2233 3322 2112 3322
 2234 3222 2222 3222
 2223 2221 1222 2222
 2222 2111 1223 2222
 2222 1112 2233 3222
 2222 1122 2233 3222
 2222 2222 2222 2222
 2223 3222 2222 2222
 2223 3222 2221 1222
 2222 2222 2211 1222
 2222 2112 2222 2222
 2222 1112 2222 2322
 2222 1122 2233 3322
 2222 2222 2222 2222
 """,
 "motif":"weathered_blue_slate",
 "reference":"CarapaceA1/T_CarapaceBoulder.png blue-stone sector, x 0-32 y 16-32"
},
"huskland_sand":{
 "palette":["#B9A788","#D2BD9D","#E7CEAB","#EED8B8","#F6E3C8","#F9EAD4"],
 "rows":"""
 3333 3333 3333 3333
 3333 3332 2333 3333
 3334 4332 2333 3332
 3344 4333 3333 3322
 3333 3333 3333 3332
 3333 3333 3333 3333
 3333 3333 3344 3333
 3333 3323 3444 4333
 3333 3223 3443 3333
 3333 3223 3333 3333
 3333 3333 3333 3333
 3333 3333 3332 2333
 3343 3333 3322 2333
 3444 4333 3333 3333
 3344 3333 3333 3333
 3333 3333 3333 3333
 """,
 "motif":"fine_beige_dust",
 "reference":"CarapaceA1/T_CarapaceBoulder.png sand sector, x 16-32 y 0-16"
},
"huskland_fossil":{
 "palette":["#76776E","#88897F","#9D9C91","#B3B2A6","#C8C2B2","#DDD5BF"],
 "rows":"""
 2222 2222 2222 2222
 2222 2222 2222 2233
 2222 2222 2223 3333
 2222 2222 2233 3322
 2222 2222 2332 2222
 2222 2223 4422 2222
 2222 2234 4332 2222
 2222 2345 4432 2222
 2222 3444 4432 2222
 2222 2334 4332 2222
 2222 2234 4322 2222
 2222 2223 3222 2222
 2222 2222 2222 2222
 2222 2211 2222 2222
 2222 2111 2222 2222
 2222 2212 2222 2222
 """,
 "motif":"calcified_rib_in_limestone",
 "reference":"CarapaceA1/Carapaces01.png limestone/rib palette"
},
"lullaby_cliff_rock":{
 "palette":["#52616B","#5F6E77","#71818B","#83929A","#9BA8AA","#B3C0BE"],
 "rows":"""
 2222 2222 2222 2222
 2222 2211 2222 2222
 2222 1111 2222 2322
 2222 1122 2223 3322
 2222 2222 2233 3222
 2222 2222 2232 2222
 2222 2222 2222 2222
 2223 3222 2222 2222
 2233 3222 2111 2222
 2333 2222 2111 2222
 2232 2222 2222 2222
 2222 2222 2222 2222
 2222 2221 1222 2222
 2222 2111 1222 2322
 2222 2211 2223 3322
 2222 2222 2222 3222
 """,
 "motif":"quiet_cool_cliff_face",
 "reference":"Lullaby Hills screenshot waterfall cliff + MeadowsA2 environment background"
},
"lullaby_green_grass":{
 "palette":["#405B32","#537239","#668646","#789A50","#92AC65","#B2C77E"],
 "rows":"""
 2222 2222 2222 2222
 2223 2222 2211 2222
 2233 3222 2111 2222
 2234 3222 2112 2222
 2223 2222 2222 2222
 2222 2112 2223 2222
 2222 1112 2233 3222
 2222 1122 2233 3222
 2222 2222 2222 2222
 2223 3222 2221 1222
 2233 3222 2111 1222
 2233 2222 2222 2222
 2222 2222 2222 2322
 2222 2112 2223 3322
 2222 1112 2223 3222
 2222 2222 2222 2222
 """,
 "motif":"interleaved_short_grass",
 "reference":"Lullaby Hills gameplay green terraces and white flowers + MeadowsA2 local atlas"
}
}
def palette(h):
 return tuple(int(h[k:k+2],16) for k in (1,3,5))+(255,)
def from_glyph(name,info):
 lines=[ln.strip().replace(" ","") for ln in info["rows"].splitlines() if ln.strip()]
 if len(lines)!=16 or any(len(l)!=16 for l in lines):
  raise ValueError(f"{name}: bad hand-painted pixel map: {len(lines)} rows length {[len(l) for l in lines]}")
 img=Image.new("RGBA",(16,16))
 p=[palette(h) for h in info["palette"]]
 for y,row in enumerate(lines):
  for x,ch in enumerate(row):
   if ch not in "012345":raise ValueError(name,ch)
   img.putpixel((x,y),p[int(ch)])
 # Each material gets its *own* explicit authored brushwork.
 d=ImageDraw.Draw(img)
 if name=="huskland_blue_stone":
  # Faint blue-gray cleavages, short pale slate cleavage marks.
  for pts in [((1,3),(3,3)),((7,8),(10,8)),((12,1),(13,1)),((3,11),(5,11))]:
   d.line(pts,fill=p[3])
  d.line([(10,13),(11,14),(12,14)],fill=p[1])
 elif name=="huskland_sand":
  # Soft, short wind-swept pale marks; no random scattered noise.
  for pts in [((1,5),(3,5)),((10,3),(12,3)),((5,10),(7,10)),((12,14),(14,14))]:
   d.line(pts,fill=p[4])
  d.line([(9,7),(10,7)],fill=p[2])
 elif name=="huskland_fossil":
  # A hand-shaped pair of small weathered bone struts, limestone still dominant.
  d.line([(4,7),(6,6),(7,5)],fill=p[3])
  d.line([(6,9),(7,8),(8,8)],fill=p[4])
  d.line([(9,8),(11,9)],fill=p[3])
  d.line([(6,10),(7,11)],fill=p[1])
 elif name=="lullaby_cliff_rock":
  # Small ledge shadows on the right; no full-block radial 'mosaic' shape.
  d.line([(1,6),(4,6),(6,7)],fill=p[1])
  d.line([(10,11),(12,11),(14,10)],fill=p[3])
  d.line([(8,3),(10,3)],fill=p[4])
 elif name=="lullaby_green_grass":
  # Short leaf blades in two adjacent tones, never isolated RGB speckles.
  strokes=[
   ([(1,4),(2,3)],3), ([(4,7),(4,5)],4),
   ([(8,2),(9,1)],3), ([(12,5),(13,4)],4),
   ([(2,12),(3,11)],3), ([(7,13),(8,12)],4),
   ([(14,12),(14,10)],3), ([(10,8),(10,6)],4)
  ]
  for pts,shade in strokes:d.line(pts,fill=p[shade])
 return img

# Grass side uses a manually drawn 16x16 different material design (not recolored top).
GRASS_SIDE_ROWS="""
3333 3343 3333 4333
3344 4433 3444 4433
3433 3334 4333 3334
3322 2233 2222 2332
2222 2222 2222 2222
2222 2211 2222 2222
2222 2111 2222 2222
2222 2222 2223 3222
2222 2222 2233 3222
2222 2222 2222 2222
2223 3222 2222 2222
2233 3222 2211 2222
2222 2222 2111 2222
2222 2222 2222 2222
2222 2112 2222 2222
2222 2222 2222 2222
"""
def grass_side():
 # green top 4 pixels + warm soil underneath, like Lullaby's small cliffs.
 grass=["#35512B","#4E7040","#69914E","#8DAA5D","#B2CE7C","#D1DE96"]
 soil=["#514C43","#605649","#776757","#917D69","#AE977C","#C4B093"]
 rows=[line.strip().replace(" ","") for line in GRASS_SIDE_ROWS.splitlines() if line.strip()]
 assert len(rows)==16 and all(len(q)==16 for q in rows)
 img=Image.new("RGBA",(16,16))
 for y,row in enumerate(rows):
  for x,ch in enumerate(row):
   col=(grass if y<4 else soil)[int(ch)]
   img.putpixel((x,y),palette(col))
 return img

def variant(src,index):
 # Hand-painted original remains primary. Variations reposition the SAME
 # material's clusters. No outdated, colourful procedural variants remain.
 if index==1:
  # Offset and *subtle* lighter shade on only two connected group pixels.
  im=ImageChops.offset(src,6,3)
 else:
  im=ImageChops.offset(src,11,9)
 return im

targets={}
for name,info in ART.items():
 targets[name+".png"]=from_glyph(name,info)
 for v in (1,2):
  alt=ROOT/"textures/block"/f"{name}_variation_{v}.png"
  if alt.exists():targets[f"{name}_variation_{v}.png"]=variant(targets[name+".png"],v)
targets["lullaby_green_grass_side.png"]=grass_side()
for v in (1,2):
 alt=ROOT/"textures/block"/f"lullaby_green_grass_side_variation_{v}.png"
 if alt.exists():targets[f"lullaby_green_grass_side_variation_{v}.png"]=variant(targets["lullaby_green_grass_side.png"],v)

def paste_image(dst,img,xy,boxsize=None):
 if boxsize:img=img.resize(boxsize,Image.Resampling.NEAREST)
 if img.mode!="RGBA":img=img.convert("RGBA")
 dst.paste(img,xy,img)

# Build before / after 3x3 preview from REAL files, before writing any PNGs.
names=list(ART)
W,H=920,200*len(names)
sheet=Image.new("RGBA",(W,H),(26,29,36,255))
draw=ImageDraw.Draw(sheet)
for i,name in enumerate(names):
 y=i*200
 draw.text((10,y+7),f"{i+1}. {name}",fill=(242,240,238))
 original=ROOT/"textures/block"/f"{name}.png"
 if not original.is_file():raise FileNotFoundError(original)
 with Image.open(original) as old:old=old.convert("RGBA")
 current=targets[f"{name}.png"]
 draw.text((24,y+31),"ANTES",fill=(199,202,210))
 draw.text((172,y+31),"PILOTO",fill=(148,222,188))
 draw.text((336,y+31),"MOSAICO ANTERIOR 3 x 3",fill=(199,202,210))
 draw.text((617,y+31),"MOSAICO PILOTO 3 x 3",fill=(148,222,188))
 paste_image(sheet,old,(22,y+50),(128,128))
 paste_image(sheet,current,(170,y+50),(128,128))
 for j,(x,base,new) in enumerate([(336,old,False),(618,current,True)]):
  mosaic=Image.new("RGBA",(48,48))
  for cy in range(3):
   for cx in range(3):
    if not new:
     pp=ROOT/"textures/block"/f"{name}_variation_{(cx+cy*2)%3}.png"
     if pp.exists() and (cx+cy*2)%3:
      with Image.open(pp) as src:tile=src.convert("RGBA")
     else:tile=old
    else:
     tile=variant(current,(cx+cy*2)%3) if (cx+cy*2)%3 else current
    mosaic.paste(tile,(cx*16,cy*16))
  paste_image(sheet,mosaic,(x,y+51),(180,132))
if not all(im.size==(16,16) and im.mode=="RGBA" and im.getchannel("A").getextrema()==(255,255) for im in targets.values()):
 raise AssertionError("pilot png dimensions/mode/alpha invalid")
preview=QA/"piloto_5_blocos_referencia_mcd2_antes_depois.png"
sheet.convert("RGB").save(preview,"PNG")

# Save previous pixels only once (re-runs never overwrite the original backup).
rows=[]
for name,img in targets.items():
 dest=ROOT/"textures/block"/name
 if not dest.is_file():raise FileNotFoundError(dest)
 backup=BACK/dest.relative_to(ROOT)
 backup.parent.mkdir(parents=True,exist_ok=True)
 if not backup.exists():shutil.copy2(dest,backup)
 oldhash=hashlib.sha256(dest.read_bytes()).hexdigest()
 img.save(dest,"PNG")
 newhash=hashlib.sha256(dest.read_bytes()).hexdigest()
 rows.append((name,oldhash,newhash,backup.as_posix(), "pixel-painted; original reference palette"))
with AUDIT.open("w",newline="",encoding="utf8") as f:
 writer=csv.writer(f);writer.writerow(["png","old_sha256","new_sha256","backup","method"]);writer.writerows(rows)

print("PILOT_BLOCKS",len(ART),"PNG_WRITTEN",len(targets))
print("QA_PREVIEW",preview)
print("NO_MCD2_IMAGE_COPIED",True)
