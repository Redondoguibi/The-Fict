#!/usr/bin/env python3
"""Five MCD2-guided original tile redesigns v3. Read original game references
for color statistics ONLY; new pixel positions are synthesized independently.
No source UV atlas, crop, or old The Fict pixel pattern is pasted into outputs.

Target: Minecraft Java 1.21.1 / NeoForge 21.1.x / 16x16 RGBA block PNG.
Generate distinct original 3 weighted choices per block and 3 grass side choices.

Usage:
 python scripts/mcd2_reference_5_tiles_v3.py --preview
 python scripts/mcd2_reference_5_tiles_v3.py --install
"""
from pathlib import Path
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter
import numpy as np
import math,os,json,csv,hashlib,shutil,sys

ROOT=Path("src/main/resources/assets/thefict")
SOURCE=Path("Dungeons (autorizado)")/"Environment"
PREVIEW=Path("docs/asset_previews/piloto5_v3_mcd2_original_reference.png")
STAGE=Path("docs/asset_previews/piloto5_v3_candidate")
BACK=Path("docs/asset_backups/pre_piloto5_v3_mcd2")
MANIFEST=Path("docs/assets_piloto5_v3_manifest.csv")
NAMES=["huskland_blue_stone","huskland_sand","huskland_fossil","lullaby_cliff_rock","lullaby_green_grass"]
GRASS="lullaby_green_grass_side"
PREVIEW.parent.mkdir(parents=True,exist_ok=True)
STAGE.mkdir(parents=True,exist_ok=True)
BACK.mkdir(parents=True,exist_ok=True)
assets={}
RNG=np.random.default_rng

def loadref(region,filename):
 p=next((SOURCE/region).rglob(filename),None)
 if p is None:raise FileNotFoundError(f"reference {region}/{filename}")
 return Image.open(p).convert("RGBA"),p

atlas_carapace,src_carapace=loadref("CarapaceA1","T_CarapaceBoulder.png")
atlas_fossil,src_fossil=loadref("CarapaceA1","Carapaces01.png")
atlas_ma2,src_ma2=loadref("MeadowsA2","T_MeadowA2_BGTex.png")
lullaby_screenshot=Path(os.environ["TEMP"])/"thefict_lullaby_gameplay_reference.jpg"
# No source pixels reused as output positions. Crop supplies only RGB distribution.
reference={
 "huskland_blue_stone":atlas_carapace.crop((0,16,16,32)),
 "huskland_sand":atlas_carapace.crop((16,0,32,16)),
 "huskland_fossil":atlas_fossil.crop((0,16,16,32)),
 "lullaby_cliff_rock":atlas_ma2.copy(),
}
if lullaby_screenshot.exists():
 screenshot=Image.open(lullaby_screenshot).convert("RGBA")
 # Screen is lit/shadowed, thus used for non-copying direction only.
 reference["lullaby_green_grass"]=screenshot.crop((1245,80,1345,180))
 reference["lullaby_cliff_rock"]=screenshot.crop((380,610,560,820))
else:
 # local MCD2 foliage is limited and purple; green crop is only a palette surrogate.
 ref,_=loadref("WellspringPlains","T_WSP_Foliage02.png")
 reference["lullaby_green_grass"]=ref.crop((0,0,16,16))
reference[GRASS]=reference["lullaby_green_grass"]

def clippedfield(seed,scales,weights,shape=(16,16)):
 rng=RNG(seed)
 y=0
 for (sy,sx),w in zip(scales,weights):
  field=gaussian_filter(rng.normal(0,1,shape),sigma=(sy,sx),mode="wrap")
  field=field/(np.std(field)+1e-8)
  y=y+field*w
 return (y-np.mean(y))/(np.std(y)+1e-8)

def palette_from_reference(ref,n=10,filtered=None):
 a=np.asarray(ref.convert("RGB"),dtype=np.int16).reshape(-1,3)
 if filtered is not None:a=a[filtered(a)]
 lum=a @ np.array([.2126,.7152,.0722])
 # Instead of copying pixel placements, use independently measured luminance ranks
 order=a[np.argsort(lum)]
 qs=np.linspace(0.015,0.985,n)
 palette=[]
 for q in qs:
  idx=int(q*(len(order)-1))
  low=max(0,idx-6);high=min(len(order),idx+7)
  palette.append(tuple(int(round(v)) for v in np.median(order[low:high],axis=0)))
 return palette

def material_texture(name,variation):
 # 3 different spatial arrangements per resource, no shift/rotate of old artwork.
 seed=20261211+variation*587+sum(ord(x)*3 for x in name)
 src=reference[name]
 if name=="huskland_blue_stone":
  pal=palette_from_reference(src,12)
  # Source is almost uniform blue-gray. Do NOT exaggerate its highlights.
  v=clippedfield(seed,[(1.2,2.0),(0.55,1.05)],[0.78,0.22])
  thresholds=np.quantile(v,np.linspace(0,1,len(pal)+1)[1:-1])
  ix=np.searchsorted(thresholds,v).astype(int)
  arr=np.asarray(pal,dtype=np.uint8)[ix]
  im=Image.fromarray(arr,"RGB").convert("RGBA")
  d=ImageDraw.Draw(im)
  # Very restrained, horizontal, 1px cleavage strips like MCD2 atlas.
  cracks=[[(1,3),(4,3)],[(8,10),(11,10)],[(3,13),(5,13)]] if variation==0 else (
   [[(2,7),(5,7)],[(11,2),(14,2)],[(8,13),(10,13)]] if variation==1 else
   [[(0,10),(3,10)],[(7,4),(9,4)],[(12,14),(14,14)]])
  for i,pts in enumerate(cracks):
   d.line(pts,fill=pal[min(4+i,len(pal)-1)]+(255,))
 elif name=="huskland_sand":
  pal=palette_from_reference(src,12)
  v=clippedfield(seed,[(0.62,1.12),(1.7,2.4)],[0.55,0.45])
  ix=np.clip(np.floor((v+2.6)/5.2*(len(pal)-1)),0,len(pal)-1).astype(int)
  im=Image.fromarray(np.asarray(pal,dtype=np.uint8)[ix],"RGB").convert("RGBA")
  d=ImageDraw.Draw(im)
  # fine, softly wind-laid sand flecks (not evenly spaced white dots)
  for stroke in ({0:[[(2,4),(4,4)],[(11,10),(13,10)]],
                  1:[[(5,7),(7,7)],[(13,2),(15,2)]],
                  2:[[(1,12),(4,12)],[(8,3),(10,3)]]}[variation]):
   d.line(stroke,fill=pal[9]+(255,))
  # Light-grey beige flecks appear in the true Carapace sand atlas.
  # A handful of irregular, 2-3px mineral grains, not isolated bright noise.
  grain_shades=((194,188,158,255),(215,202,169,255))
  grains={
   0:[[(3,8),(4,8),(4,9)],[(12,3),(13,3)]],
   1:[[(1,11),(2,11)],[(9,3),(9,4),(10,4)]],
   2:[[(5,5),(6,5)],[(13,12),(14,12),(14,13)]]
  }
  for i,grain in enumerate(grains[variation]):
   for x,y in grain:d.point((x,y),fill=grain_shades[i%2])
 elif name=="huskland_fossil":
  # Source atlas has a matte grey-beige parent matrix and pale calcified splinters.
  # Use measured matrix colours from grey half and bone palette from lower-left.
  bg=np.asarray(atlas_fossil.crop((0,0,32,16)).convert("RGB"),dtype=np.float32)
  real=np.asarray(reference[name].convert("RGB"),dtype=np.float32).reshape(-1,3)
  med=0.20*bg.reshape(-1,3).mean(axis=0)+0.80*real.mean(axis=0)
  v=clippedfield(seed,[(1.1,1.45),(.65,.85)],[0.72,.28])
  arr=np.zeros((16,16,3),dtype=np.uint8)
  for y in range(16):
   for x in range(16):
    # Biome mineral itself is deliberately low-contrast, like the original 64px atlas.
    val=v[y,x]
    arr[y,x]=np.uint8(np.clip(med+val*np.array([4.3,4.2,4.1]),0,255))
  im=Image.fromarray(arr,"RGB").convert("RGBA")
  d=ImageDraw.Draw(im)
  # MCD2 atlas Carapaces01: limestone with scattered irregular worn ivory
  # fragments, not clean continuous ribs or a decorative white lightning bolt.
  shadow=(128,130,121,255)
  bone=(193,188,168,255)
  pale=(221,213,187,255)
  outlines={
   0:[
    [(0,4),(2,3),(4,4),(4,6),(2,7),(0,6)],
    [(9,1),(12,0),(14,2),(15,3),(13,5),(10,5),(9,3)],
    [(4,11),(7,10),(8,12),(7,14),(4,15),(2,14)],
    [(12,10),(14,9),(15,11),(15,13),(13,13)]
   ],
   1:[
    [(1,1),(4,1),(6,3),(5,5),(2,5),(0,3)],
    [(9,4),(12,3),(14,5),(14,7),(12,8),(10,6)],
    [(1,10),(3,9),(5,10),(5,12),(3,13),(1,12)],
    [(10,12),(12,11),(14,12),(15,14),(13,15)]
   ],
   2:[
    [(4,0),(7,0),(8,2),(6,4),(4,3)],
    [(11,3),(14,3),(15,5),(13,7),(10,6)],
    [(0,8),(3,7),(4,9),(3,11),(0,11)],
    [(7,10),(10,10),(12,12),(10,14),(7,13)]
   ]
  }
  for i,outline in enumerate(outlines[variation]):
   # irregular 2-5px connected beige mineral fragments
   d.polygon(outline,fill=bone if i%3 else pale)
  scratches={
   0:[[(3,4),(3,5)],[(12,2),(14,3)],[(5,12),(7,12)]],
   1:[[(2,2),(4,3)],[(10,5),(12,5)],[(2,10),(3,11)]],
   2:[[(5,1),(7,2)],[(12,4),(14,5)],[(8,11),(9,12)]]
  }
  for j,seg in enumerate(scratches[variation]):
   d.line(seg,fill=(226,216,188,255) if j==1 else shadow,width=1)
 elif name=="lullaby_cliff_rock":
  # The MCD2 screenshot clearly shows vertical bluish-grey rock faces.
  pal=[(68,91,104),(77,99,109),(85,105,115),(93,111,119),
       (101,120,126),(109,128,130),(120,136,136)]
  v=clippedfield(seed,[(1.4,1.1),(2.8,1.3)],[.62,.38])
  ix=np.clip(np.floor((v+2.3)/4.6*len(pal)),0,len(pal)-1).astype(int)
  arr=np.asarray(pal,dtype=np.uint8)[ix]
  im=Image.fromarray(arr,"RGB").convert("RGBA")
  d=ImageDraw.Draw(im)
  # Short vertical cliff seams, not all-direction noisy dots.
  patterns=[
   [[(4,2),(4,5)],[(11,9),(11,12)],[(8,13),(8,15)]],
   [[(2,8),(2,11)],[(9,2),(9,4)],[(14,12),(14,15)]],
   [[(5,10),(5,13)],[(12,0),(12,3)],[(2,3),(2,5)]]
  ]
  for pts in patterns[variation]:
   d.line(pts,fill=pal[1]+(255,))
 elif name=="lullaby_green_grass":
  # Photo shows quite smooth organic green top with real blades as 3D geometry.
  # Rendered texture should stay subtle; modelled grass tufts provide 3D detail.
  pal=[(75,113,55),(83,123,61),(90,131,64),(97,139,68),
       (107,146,72),(115,153,79),(128,162,84)]
  v=clippedfield(seed,[(1.3,1.2),(1.95,2.0)],[.7,.3])
  ix=np.clip(np.floor((v+2.8)/5.6*len(pal)),0,len(pal)-1).astype(int)
  im=Image.fromarray(np.asarray(pal,dtype=np.uint8)[ix],"RGB").convert("RGBA")
  d=ImageDraw.Draw(im)
  # a handful of tiny parallel stalks as clusters, not circular clumps
  blades=[
   [[(2,2),(2,1)],[(6,7),(7,6)],[(12,3),(12,2)],[(10,12),(11,11)]],
   [[(3,5),(4,4)],[(8,1),(8,0)],[(13,10),(14,9)],[(5,14),(6,13)]],
   [[(1,10),(2,9)],[(6,3),(7,2)],[(11,14),(11,13)],[(14,5),(15,4)]]
  ]
  for pts in blades[variation]:
   d.line(pts,fill=pal[5]+(255,))
 else:raise KeyError(name)
 return im

def grass_side(variation):
 # MCD2 screenshot: thin grassy turf over desaturated brown upper earth, then
 # blue-grey cliff material. Cutover is pixelated, never horizontal uniform stripe.
 green=[(64,104,46),(83,126,56),(104,147,69),(131,171,87)]
 soil=[(80,81,69),(99,95,75),(119,108,83),(139,123,95)]
 slate=[(74,93,103),(89,108,115),(105,119,122)]
 base=clippedfield(400+variation*65,[(1.3,1.5),(.65,.7)],[.75,.25])
 im=Image.new("RGBA",(16,16))
 for y in range(16):
  for x in range(16):
   g=1+round(1.0*math.sin(x/2.2+variation*1.2))+(1 if x in (2,9,14) else 0)
   g=max(1,min(4,g))
   if y<g:
    idx=max(0,min(3,round(2+base[y,x]/2)))
    color=green[idx]
   elif y<8+int(1.0*math.cos(x/2+variation)):
    idx=max(0,min(3,round(1.5+base[y,x])))
    color=soil[idx]
   else:
    idx=max(0,min(2,round(1+base[y,x]/1.5)))
    color=slate[idx]
   im.putpixel((x,y),color+(255,))
 return im

def candidate_asset_path(name,v):
 return f"{name}"+(f"_variation_{v}" if v else "")+".png"
for n in NAMES:
 for v in (0,1,2):
  assets[candidate_asset_path(n,v)]=material_texture(n,v)
for v in (0,1,2):
 assets[candidate_asset_path(GRASS,v)]=grass_side(v)

# preview with ACTUAL new pixel art, 1x/nearest and 3x3; source material crops
# only included in private QA documentation, never inserted into mod textures.
panel=Image.new("RGB",(970,6*162),(26,29,35))
d=ImageDraw.Draw(panel)
for i,name in enumerate(NAMES):
 y=i*162
 d.text((12,y+8),f"{i+1}. {name}",fill=(237,236,232))
 d.text((13,y+34),"MCD2 original (material)",fill=(191,190,185))
 d.text((196,y+34),"NEW PNG (16x16)",fill=(191,225,206))
 d.text((375,y+34),"3 independent variants",fill=(191,225,206))
 d.text((685,y+34),"3x3 randomized scene",fill=(191,225,206))
 ref=reference[name].copy().convert("RGBA")
 # Original reference may be >16x16 from screenshot. Downsample without
 # claiming that these reference pixels are an original 16x16 tile.
 ref.thumbnail((24,24))
 ref=ref.resize((114,114),Image.Resampling.NEAREST)
 panel.paste(ref,(16,y+49),ref)
 pic=assets[candidate_asset_path(name,0)].resize((114,114),Image.Resampling.NEAREST)
 panel.paste(pic,(196,y+49),pic)
 for v in range(3):
  var=assets[candidate_asset_path(name,v)].resize((91,91),Image.Resampling.NEAREST)
  panel.paste(var,(377+v*96,y+51),var)
 scene=Image.new("RGBA",(48,48))
 for yy in range(3):
  for xx in range(3):
   choice=(xx+2*yy)%3
   img=assets[candidate_asset_path(name,choice)]
   scene.paste(img,(xx*16,yy*16))
 scene=scene.resize((138,114),Image.Resampling.NEAREST)
 panel.paste(scene,(698,y+49),scene)
y=5*162
d.text((12,y+8),"Extra: Lullaby green grass side (top / dirt / blue cliff)",fill=(237,236,232))
for v in range(3):
 img=assets[candidate_asset_path(GRASS,v)].resize((110,110),Image.Resampling.NEAREST)
 panel.paste(img,(80+v*142,y+40),img)
panel.save(PREVIEW,quality=97)

for name,img in assets.items():
 if img.size!=(16,16) or img.mode!="RGBA" or img.getchannel("A").getextrema()!=(255,255):
  raise AssertionError(f"broken PNG before install {name}")
 path=STAGE/name
 img.save(path,"PNG")

if "--install" in sys.argv:
 rows=[]
 for name,img in assets.items():
  target=ROOT/"textures/block"/name
  if not target.is_file():raise FileNotFoundError(f"existing resource not found {target}")
  backup=BACK/name
  if not backup.is_file():shutil.copy2(target,backup)
  before=hashlib.sha256(target.read_bytes()).hexdigest()
  img.save(target,"PNG")
  after=hashlib.sha256(target.read_bytes()).hexdigest()
  rows.append((name,before,after,backup.as_posix()))
 with MANIFEST.open("w",encoding="utf-8",newline="") as f:
  w=csv.writer(f);w.writerow(["png","before_sha256","after_sha256","backup"])
  w.writerows(rows)
 print("INSTALLED",len(rows),"PNG",len(NAMES),"BLOCK_IDS","NO_OLD_PIXELS_READ",True)
else:print("CANDIDATE_ONLY",len(assets),"PNG (NOT INSTALLED)")
print("QA",PREVIEW.as_posix())
