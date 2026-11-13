#!/usr/bin/env python3
"""Exact source-pixel import from the user's Dungeons (autorizado) into The Fict.

No repaint, palette synthesis, screenshot downscaling or unrelated guessed tile.
Only COPY 16x16 pixel rectangles from source game's *existing* diffuse material
atlases. Other blocks stay unchanged; uncertain UVs remain in pending report.
The mod's source code and Java registrations are not modified.

Only for user's authorized local project. Source media remains third-party and
must not be represented as The Fict MIT-origin or redistributed unreviewed.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import csv,hashlib,json,shutil,sys

ROOT=Path("src/main/resources/assets/thefict")
ORIGINAL=Path("Dungeons (autorizado)/Environment")
DOC=Path("docs")
BACK=DOC/"asset_backups/pre_mcd2_exact_authorized_import"
PREVIEW=DOC/"asset_previews/mcd2_exact_import_map.png"
MANIFEST=DOC/"assets_mcd2_exact_import.csv"
COVERAGE=DOC/"assets_mcd2_exact_coverage.csv"
STAGE=DOC/"asset_previews/mcd2_exact_staging"
BACK.mkdir(parents=True,exist_ok=True)
STAGE.mkdir(parents=True,exist_ok=True)
PREVIEW.parent.mkdir(parents=True,exist_ok=True)

# Coordinates refer to fully opaque 16x16 source tiles except one leaf sprite.
# Multiple registered blocks can share original source artwork when the game
# uses the same material. Vary through neighbouring source atlas cells ONLY
# when verified to depict the same material.
# For absent variation region, use exact same source pixels in 3 models to
# avoid inadvertently mixing invented textures into the installed pack.
# confidence: "visual_source_verified" or "stage_source_probable".
MAP={
 "huskland_blue_stone":dict(region="CarapaceA1",src="T_CarapaceBoulder.png",
   cells=[(0,16)],note="Carapace blue rock, exact 16px UV region",confidence="visual_source_verified"),
 "huskland_sand":dict(region="CarapaceA1",src="T_CarapaceBoulder.png",
   cells=[(16,0)],note="Carapace beige sand, exact 16px UV region",confidence="visual_source_verified"),
 "huskland_fossil":dict(region="CarapaceA1",src="Carapaces01.png",
   cells=[(0,16)],note="Carapace fossil-bearing limestone, atlas upper-left fossil cell",confidence="visual_source_verified"),
 "huskland_husk_bone":dict(region="CarapaceA1",src="Carapaces01.png",
   cells=[(0,0)],note="Carapace remnant's beige-grey bone/limestone material",confidence="stage_source_probable"),
 "huskland_orange_stone":dict(region="CarapaceA1",src="T_CarapaceBoulder.png",
   cells=[(32,0),(48,0),(32,16)],note="Carapace coral red rock; orange is project ID only",confidence="visual_source_verified"),
 "huskland_red_stone":dict(region="CarapaceA1",src="T_CarapaceBoulder.png",
   cells=[(48,16),(32,32),(48,32)],note="Carapace pink-red rock, native contiguous atlas cells",confidence="visual_source_verified"),
 "lullaby_cliff_rock":dict(region="MeadowsA2",src="T_MA2_fallingblocksAtlas.png",
   cells=[(16,0)],note="MeadowsA2 grey-blue rock / falling block material (not necessarily every outdoor cliff)",confidence="stage_source_probable"),
 "lullaby_hill_rock":dict(region="MeadowsA2",src="T_MeadowA2_BGTex.png",
   cells=[(0,0)],note="MeadowsA2 mauve-grey backdrop/rock texture, 16x16 original",confidence="stage_source_probable"),
 "meadow_teal_grass":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(32,0),(48,0),(32,16)],note="Wellspring cyan/teal meadow surface",confidence="visual_source_verified"),
 "meadow_teal_grass_side":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(32,48)],note="Wellspring mixed cyan and underlying soil material",confidence="visual_source_verified"),
 "meadow_pink_soil":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(0,32),(0,0),(0,32)],note="Wellspring rosy soil/mat",confidence="visual_source_verified"),
 "meadow_red_sculk":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(16,32),(16,16),(0,16)],note="Wellspring healthy reddish sculk surface",confidence="visual_source_verified"),
 "meadow_red_sculk_side":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(0,48)],note="Wellspring pink/grey side material",confidence="stage_source_probable"),
 "meadow_coral_ground":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(0,16)],note="Wellspring red/coral meadow floor",confidence="visual_source_verified"),
 "meadow_ochre_stone":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(16,48)],note="Wellspring earth/ochre-grey stone",confidence="stage_source_probable"),
 "meadow_blue_log":dict(region="WellspringPlains",src="T_TreeAtlas_Wellspring.png",
   cells=[(16,16)],note="Wellspring teal tree bark from original tree texture atlas",confidence="visual_source_verified"),
 "meadow_blue_foliage":dict(region="WellspringPlains",src="T_TreeAtlas_Wellspring.png",
   cells=[(16,0)],note="Wellspring original translucent leaf cluster; preserve source alpha",confidence="visual_source_verified"),
 "healthy_sculk":dict(region="WellspringPlains",src="T_MeadowAtlas.png",
   cells=[(16,32)],note="Wellspring red healthy sculk surface used by The Fict",confidence="visual_source_verified"),
 "coral_soil":dict(region="CarapaceA1",src="T_CarapaceBoulder.png",
   cells=[(32,0)],note="Carapace red coral soil surface",confidence="stage_source_probable"),
}

def findref(region,filename):
 p=next((ORIGINAL/region).rglob(filename),None)
 if p is None:raise FileNotFoundError(f"{region} / {filename}")
 return p
def digest(data):return hashlib.sha256(data).hexdigest()
def derived_coords(entry,i):return entry["cells"][min(i,len(entry["cells"])-1)]

# Validate the entire import before ANY installed file is changed.
ops=[]
for target,entry in MAP.items():
 src=findref(entry["region"],entry["src"])
 im=Image.open(src).convert("RGBA")
 for v in range(3):
  n=target+(f"_variation_{v}" if v else "")
  dst=ROOT/"textures/block"/(n+".png")
  if not dst.is_file():
   if v==0:raise FileNotFoundError(dst)
   continue
  xy=derived_coords(entry,v)
  x,y=xy
  if x<0 or y<0 or x+16>im.width or y+16>im.height:raise ValueError(f"invalid atlas crop {src} {xy}")
  patch=im.crop((x,y,x+16,y+16))
  if patch.size!=(16,16):raise ValueError(f"wrong crop {src}:{xy}")
  with Image.open(dst) as current:
   if current.size!=(16,16):raise ValueError(f"existing model UV requires {current.size}: {dst}")
  if target!="meadow_blue_foliage" and patch.getchannel("A").getextrema()!=(255,255):
   raise ValueError(f"refusing alpha-hole full block: {target}")
  ops.append((target,v,src,xy,patch,dst,entry))
if len(ops)<10:raise RuntimeError("unexpectedly small import set")

# A tiny QA grid of original-source-pixel candidates (not a generic
# reinterpretation) is saved under local docs and should not be republished.
cols=6;cw=140;ch=138
rowcount=(len(MAP)+cols-1)//cols
out=Image.new("RGBA",(cols*cw,rowcount*ch),(30,33,40,255))
d=ImageDraw.Draw(out)
for i,(name,entry) in enumerate(MAP.items()):
 p=next(o[4] for o in ops if o[0]==name and o[1]==0)
 x=i%cols*cw;y=i//cols*ch
 d.rectangle((x+2,y+2,x+cw-2,y+ch-2),outline=(82,85,96),width=1)
 tile=p.resize((96,96),Image.Resampling.NEAREST)
 out.alpha_composite(tile,(x+20,y+8))
 d.text((x+6,y+109),name[:21],fill=(232,232,227))
 d.text((x+6,y+122),entry["region"],fill=(183,195,204))
out.convert("RGB").save(PREVIEW,"PNG")

rows=[]
for target,v,src,xy,patch,dst,entry in ops:
 png=STAGE/dst.name
 patch.save(png,"PNG")
 # Verify against *original source pixels* after staging, before installation.
 if Image.open(png).convert("RGBA").tobytes()!=patch.tobytes():
  raise AssertionError(f"staging pixels different from MCD2 {dst}")
 rows.append((target,v,dst.relative_to(ROOT).as_posix(),src.as_posix(),f"{xy[0]},{xy[1]},16,16",digest(src.read_bytes()),digest(png.read_bytes()),entry["confidence"],entry["note"]))

allstates=sorted(p.stem for p in (ROOT/"blockstates").glob("*.json"))
with COVERAGE.open("w",encoding="utf-8",newline="") as f:
 w=csv.writer(f)
 w.writerow(["blockstate_id","source_mapping","status","note"])
 for s in allstates:
  if s in MAP:
   w.writerow([s,"MCD2 original atlas", "source-pixel import prepared",MAP[s]["note"]])
  else:
   w.writerow([s,"","no unambiguous direct material mapping","No source 16x16 match verified; preserve existing asset. Some have non-cube UV/foliage/fluid/wood/third-party rendering."])

if "--install" in sys.argv:
 # Backup and replace atomically per PNG, using exact original crop pixels.
 for target,v,src,xy,patch,dst,entry in ops:
  backup=BACK/dst.relative_to(ROOT)
  backup.parent.mkdir(parents=True,exist_ok=True)
  if not backup.exists():shutil.copy2(dst,backup)
  # Correct alpha behaviour from original atlas, no recolor/resample.
  new=STAGE/dst.name
  shutil.copy2(new,dst)
  if Image.open(dst).convert("RGBA").tobytes()!=patch.tobytes():
   raise AssertionError(f"installed pixels not exact source pixels: {dst}")
 with MANIFEST.open("w",encoding="utf-8",newline="") as f:
  w=csv.writer(f)
  w.writerow(["block","variation","destination","original_source","crop_xywh","source_file_sha256","installed_sha256","confidence","note"])
  w.writerows(rows)
 print("EXACT_MCD2_SOURCE_COPIES_INSTALLED",len(rows),"BLOCK_TEXTURE_IDS",len(MAP))
else:
 print("STAGED_ONLY",len(rows),"BLOCK_TEXTURE_IDS",len(MAP),"NOT_INSTALLED")
print("BLOCKSTATES_AUDITED",len(allstates),"NOT_MAPPED",len(set(allstates)-set(MAP)))
print("PREVIEW",PREVIEW.as_posix(),"COVERAGE",COVERAGE.as_posix())
