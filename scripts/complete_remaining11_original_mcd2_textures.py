#!/usr/bin/env python3
"""Install 11 missing block texture IDs using EXACT pixels from local MCD2 original files.

Copies original 16x16 rectangle RGBA bytes verbatim, no mixing,
no resampling, no recoloring, no procedural art. Includes existing blockstate
variations and grass side faces, backups, source SHA-256 and per-ID match quality.

Caveat: For models not represented by a canonical source block UV, use a
documented visually appropriate original-MCD2 material as a LOCAL proxy.
These proxies are NOT asserted to be original texture of that named block.

Only use 'Dungeons (autorizado)' to source 16x16 rectangles. No Java edits.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import csv,shutil,hashlib,sys,json,math

R=Path("src/main/resources/assets/thefict")
ORIG=Path("Dungeons (autorizado)")
BACK=Path("docs/asset_backups/pre_mcd2_pending11_exact_import")
STAGE=Path("docs/asset_previews/mcd2_pending11_staging")
PREVIEW=Path("docs/asset_previews/mcd2_pending11_original_import_review.png")
MANIFEST=Path("docs/assets_mcd2_pending11_exact_import.csv")
BACK.mkdir(parents=True,exist_ok=True)
STAGE.mkdir(parents=True,exist_ok=True)
PREVIEW.parent.mkdir(parents=True,exist_ok=True)
# (filename, 16x16 coordinates per variant 0/1/2, proven original material,
# classification and remark). Source filename located uniquely under original.
M={
 "huskland_blue_stone_cracked":(
  "T_CarapaceBoulder.png",[(16,16)],"related_carapace_material",
  "Carapace blue stone with pale cracked/marble face, native original cell"),
 "huskland_sediment":(
  "T_CarapaceBoulder.png",[(0,32)],"related_carapace_material",
  "Carapace red/cyan mineral sediment, native original cell"),
 "lullaby_green_grass":(
  "T_LushBoulder.png",[(32,0),(48,0),(32,16)],"original_MCD2_visual_proxy",
  "Green terrain from LushT1; no confirmed Lullaby grass material 16x16 was supplied"),
 "lullaby_green_grass_side":(
  "T_LushBoulder.png",[(0,0)],"original_MCD2_visual_proxy",
  "Natural mixed stone/vegetation side from LushT1, not verified Lullaby"),
 "lullaby_luminous_stone":(
  "T_Monstrosity_Sculk.png",[(192,80)],"original_MCD2_visual_proxy",
  "Original Sculk Monstrosity luminous mineral palette, not confirmed standalone Lullaby stone"),
 "lullaby_moss":(
  "T_PeaksA1_Moss_D.png",[(32,0),(48,0),(32,0)],"matching_material_other_region",
  "Original MCD2 moss, PeaksA1, not confirmed Lullaby material"),
 "lullaby_pale_stone":(
  "T_Stone_FA1.png",[(0,0)],"matching_material_other_region",
  "Original pale stone, ForestA1; no verified Lullaby pale-stone diffuse found"),
 "lullaby_pink_grass":(
  "T_MeadowA2_BGTex.png",[(0,0)],"original_MCD2_visual_proxy",
  "Mauve-grey regional ground/background in MeadowsA2, not proven grass surface"),
 "lullaby_pink_grass_side":(
  "T_MA2_fallingblocksAtlas.png",[(16,16)],"original_MCD2_visual_proxy",
  "Mauve-grey MeadowA2 fallblock material for side; not proven grass-dirt texture"),
 "lullaby_sculk":(
  "T_Monstrosity_Sculk.png",[(16,0)],"original_MCD2_visual_proxy",
  "Original cyan/dark sculk creature diffuse; not verified Lullaby terrain sculk UV"),
 "lullaby_sculk_vein":(
  "T_Monstrosity_Sculk.png",[(208,48),(176,48),(192,48)],"original_MCD2_visual_proxy",
  "Original sculk pixels in varied cyan vein locations of monster atlas"),
 "lullaby_soil":(
  "T_MA2_fallingblocksAtlas.png",[(0,16)],"original_MCD2_visual_proxy",
  "MeadowsA2 regional mauve-grey debris material, not confirmed topsoil"),
 "lullaby_white_flower":(
  "T_MA2_Folaige.png",[(0,16)],"matching_Lullaby_white_foliage",
  "Original white foliage from MeadowsA2. White plant, not proven exact flower species")
}
assert len(M)==13
def srcpath(name):
 matches=list(ORIG.rglob(name))
 if len(matches)!=1:
  raise ValueError(f"Found {len(matches)} source candidates for {name}, expected 1: {matches[:4]}")
 return matches[0]
def src_coords(v,coordinates):
 return coordinates[v] if v<len(coordinates) else coordinates[0]
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()

ops=[]
for id,(source,coords,quality,note) in M.items():
 sp=srcpath(source)
 with Image.open(sp) as src: src=src.convert("RGBA")
 variants=(0,) if id=="lullaby_white_flower" else (0,1,2)
 for v in variants:
  filename=id+(f"_variation_{v}" if v else "")+".png"
  dst=R/"textures/block"/filename
  if not dst.is_file():raise FileNotFoundError(f"Expected existing registered resource {dst}")
  with Image.open(dst) as old:
   if old.size!=(16,16):raise ValueError(f"target not 16x16 {dst}")
  x,y=src_coords(v,coords)
  tile=src.crop((x,y,x+16,y+16))
  a=tile.getchannel("A").getextrema()
  if tile.size!=(16,16):raise ValueError(f"source crop invalid {sp}@{x},{y}")
  if id=="lullaby_white_flower":
   if a!=(0,255):raise ValueError("flower must have transparent + opaque pixels")
  elif a!=(255,255):raise ValueError(f"opaque block {id} has source alpha holes: {a}")
  ops.append((id,v,sp,(x,y),tile,dst,quality,note))
assert len(ops)==37,len(ops)
# Required models must use these textures:
for name in ("lullaby_green_grass","lullaby_pink_grass"):
 for v in (0,1,2):
  id=name+(f"_variation_{v}" if v else "")
  mod=R/"models/block"/(id+".json")
  obj=json.loads(mod.read_text(encoding="utf-8"))
  expected_side=f"thefict:block/{name}_side"+(f"_variation_{v}" if v else "")
  if obj.get("textures",{}).get("side")!=expected_side:
   raise AssertionError(f"wrong side texture ref {mod}")

# Inspect original cropped pixels only: output is a *local QA preview*.
cw,ch=174,153;cols=5
rows=math.ceil(len(M)/cols)
sheet=Image.new("RGBA",(cw*cols,ch*rows),(27,29,36,255))
d=ImageDraw.Draw(sheet)
for i,(name,(_,coords,quality,note)) in enumerate(M.items()):
 op=next(x for x in ops if x[0]==name and x[1]==0)
 x=i%cols*cw;y=i//cols*ch
 d.rectangle((x+2,y+2,x+cw-2,y+ch-2),outline=(76,81,88))
 img=op[4].resize((112,112),Image.Resampling.NEAREST)
 # plain checker background underneath transparent plant
 for yy in range(7):
  for xx in range(7):
   d.rectangle((x+20+xx*16,y+6+yy*16,x+35+xx*16,y+21+yy*16),fill=(53,58,64) if (xx+yy)%2 else (86,89,98))
 sheet.alpha_composite(img,(x+20,y+6))
 d.text((x+6,y+121),name[:23],fill=(238,237,233))
 d.text((x+6,y+134),quality[:25],fill=(185,196,201))
sheet.convert("RGB").save(PREVIEW,"PNG")

if "--install" in sys.argv:
 results=[]
 for id,v,sp,xy,tile,dst,quality,note in ops:
  staged=STAGE/dst.name
  tile.save(staged,"PNG")
  if Image.open(staged).convert("RGBA").tobytes()!=tile.tobytes():raise AssertionError("staging changed pixels")
  backup=BACK/dst.name
  if not backup.exists():shutil.copy2(dst,backup)
  old_sha=sha(dst)
  shutil.copy2(staged,dst)
  if Image.open(dst).convert("RGBA").tobytes()!=tile.tobytes():raise AssertionError(f"installed differs {dst}")
  results.append((id,v,dst.relative_to(R).as_posix(),sp.as_posix(),
                  f"{xy[0]},{xy[1]},16,16",sha(sp),sha(dst),old_sha,quality,note))
 with MANIFEST.open("w",newline="",encoding="utf-8") as f:
  w=csv.writer(f)
  w.writerow(["block","variation","destination","original_source","crop_xywh",
              "source_file_sha256","installed_sha256","previous_sha256","mapping_quality","note"])
  w.writerows(results)
 print("INSTALLED_EXACT_SOURCE_PIXEL_PNG",len(ops),"RESOURCE_TEXTURE_FAMILIES",len(M))
else:
 print("READY_TO_INSTALL",len(ops),"PNG",len(M),"RESOURCE_TEXTURE_FAMILIES")

print("SOURCE_MCD2_ASSETS_USED",len({v[0] for v in M.values()}))
print("PREVIEW",PREVIEW)
