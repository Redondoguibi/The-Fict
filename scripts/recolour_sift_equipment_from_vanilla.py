#!/usr/bin/env python3
"""The Fict: palette-test from installed Minecraft 1.21.1 vanilla sprites.

Read local client jar. Recolour netherite item and ARMOUR UV sprites,
preserving every alpha pixel and source proportions. Also repalette
vanilla gold-ore geometry instead of drawing random ores.

IMPORTANT: These are derived from Mojang source imagery. Keep provenance
and do NOT assume the derivative sprites are MIT-licensable.
"""
from pathlib import Path
import os, zipfile, io, shutil, csv, hashlib, math, json
from PIL import Image

ROOT=Path.cwd()
OUT=ROOT/"src/main/resources/assets/thefict"
VANILLA=Path(os.environ["APPDATA"])/".minecraft"/"versions"/"1.21.1"/"1.21.1.jar"
BACKUP=ROOT/"docs"/"asset_backups"/"pre_vanilla_repalette"
AUDIT=ROOT/"docs"/"assets_vanilla_repalette_audit.csv"
if not VANILLA.is_file():raise SystemExit(f"Missing vanilla 1.21.1 jar {VANILLA}")

# The colour order intentionally follows increasing brightness of vanilla metal.
# Deep bronze shadows -> muted gold midtones -> selective light golden highlights.
RAMP=[
 (0.00,(35,26,31)),
 (0.15,(73,44,39)),
 (0.30,(111,64,42)),
 (0.48,(150,97,47)),
 (0.63,(188,133,57)),
 (0.78,(216,168,77)),
 (0.90,(241,199,111)),
 (1.00,(255,228,161))
]
def lerp(a,b,t):
 return tuple(int(round(a[i]*(1-t)+b[i]*t)) for i in range(3))
def ramp(t):
 t=max(0.,min(1.,t))
 for (p,a),(q,b) in zip(RAMP,RAMP[1:]):
  if t<=q:return lerp(a,b,(t-p)/(q-p))
 return RAMP[-1][1]
def luma(c):
 return 0.2126*c[0]+0.7152*c[1]+0.0722*c[2]
def recolour(img,mode):
 img=img.convert("RGBA")
 result=Image.new("RGBA",img.size,(0,0,0,0))
 for y in range(img.height):
  for x in range(img.width):
   r,g,b,a=img.getpixel((x,y))
   if not a:continue
   if mode=="tool" and (r-g>16 or g-b>10 or r-b>18):
    result.putpixel((x,y),(r,g,b,a)) # Preserve vanilla handle shading
    continue
   if mode=="ore":
    # Gold clusters are non-grey; preserve exact ore pattern and brighten with warm ramp.
    if max(r,g,b)-min(r,g,b) > 32 and r>g:
     brightness=(luma((r,g,b))-70)/188
     c=ramp(0.47+0.5*brightness)
    else: # recolour surrounding stone into Sift-like blue/ochre
     gray=luma((r,g,b))
     q=max(0.,min(1.,(gray-70)/100))
     low=(37,56,66);high=(142,133,107)
     c=lerp(low,high,q)
   elif mode=="ore_deep":
    if max(r,g,b)-min(r,g,b)>32 and r>g:
     brightness=(luma((r,g,b))-70)/188
     c=ramp(0.47+0.5*brightness)
    else:
     q=max(0.,min(1.,(luma((r,g,b))-36)/96))
     c=lerp((25,45,61),(96,117,131),q)
   elif mode=="block":
    q=max(0.,min(1.,(luma((r,g,b))-35)/215))
    c=ramp(q*.8+.18)
   else:
    # True metal recolour: remap only its shading; exact alpha and contours.
    q=max(0.,min(1.,(luma((r,g,b))-10)/129))
    c=ramp(q)
   result.putpixel((x,y),c+(a,))
 return result

ITEMS={
 "helmet":"netherite_helmet",
 "chestplate":"netherite_chestplate",
 "leggings":"netherite_leggings",
 "boots":"netherite_boots",
 "pickaxe":"netherite_pickaxe",
 "axe":"netherite_axe",
 "shovel":"netherite_shovel",
 "hoe":"netherite_hoe",
 
 "ingot":"netherite_ingot",
 "raw_nugget":"gold_nugget"
}
# existing public-facing name is provisional; keep resource IDs to avoid Java integration churn
FILES=[]
with zipfile.ZipFile(VANILLA,"r") as z:
 def fromjar(path):return Image.open(io.BytesIO(z.read("assets/minecraft/textures/"+path))).convert("RGBA")
 for part,src in ITEMS.items():
  destname="sift_gold_"+part
  path=OUT/"textures/item"/(destname+".png")
  template=fromjar("item/"+src+".png")
  mode="tool" if part in ("pickaxe","axe","shovel","hoe") else "metal"
  # gold nugget template already golden; remap consistently with the armour
  img=recolour(template,mode)
  FILES.append((path,img,src,mode))
 for layer in (1,2):
  src=f"netherite_layer_{layer}"
  path=OUT/"textures/models/armor"/(f"sift_gold_layer_{layer}.png")
  FILES.append((path,recolour(fromjar("models/armor/"+src+".png"),"metal"),src,"armour_uv"))
 for name,src,mode in [
  ("sift_gold_ore","gold_ore","ore"),
  ("sift_gold_ore_deepslate","deepslate_gold_ore","ore_deep"),
  ("sift_gold_block","gold_block","block"),
  ("sift_gold_raw_block","raw_gold_block","block")
 ]:
  path=OUT/"textures/block"/(name+".png")
  FILES.append((path,recolour(fromjar("block/"+src+".png"),mode),src,mode))
 # Check source asset shape, alpha, and topology.
 checks=[]
 BACKUP.mkdir(parents=True,exist_ok=True)
 for target,img,source,mode in FILES:
  target.parent.mkdir(parents=True,exist_ok=True)
  if target.exists():
   b=BACKUP/target.relative_to(OUT)
   b.parent.mkdir(parents=True,exist_ok=True)
   if not b.exists():shutil.copy2(target,b)
  srcpath=("models/armor/" if mode=="armour_uv" else "block/" if mode.startswith("ore") or mode=="block" else "item/")+source+".png"
  actual=fromjar(srcpath)
  if actual.size!=img.size:raise AssertionError(f"shape mismatch {target}")
  if [p[3] for p in img.getdata()]!=[p[3] for p in actual.getdata()]:
   raise AssertionError(f"alpha mask mismatch {target}")
  img.save(target,format="PNG")
  checks.append((target.relative_to(OUT).as_posix(),srcpath,str(actual.size),
                hashlib.sha256(target.read_bytes()).hexdigest(),"Mojang-derived palette modification, rights review"))
 # Item models only for the equipment included in this task
 for part in ("pickaxe","axe","hoe","shovel"):
  name=f"sift_gold_{part}"
  p=OUT/"models/item"/(name+".json")
  p.parent.mkdir(parents=True,exist_ok=True)
  obj={"parent":"minecraft:item/handheld","textures":{"layer0":f"thefict:item/{name}"}}
  p.write_text(json.dumps(obj,indent=2)+"\n",encoding="utf-8")
 AUDIT.parent.mkdir(parents=True,exist_ok=True)
 with AUDIT.open("w",newline="",encoding="utf-8") as f:
  writer=csv.writer(f)
  writer.writerow(["path","vanilla_source","dimensions","sha256","rights_note"])
  writer.writerows(checks)
 print("RECOLOURED",len(FILES),"PNG",len(FILES),"BACKUPS",str(BACKUP))
 print("ITEMS",len(ITEMS),"ARMOR_LAYERS",2,"BLOCKS",4)
 print("VALIDATED_ALPHA_AND_DIMENSIONS",len(checks))
