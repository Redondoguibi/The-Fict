#!/usr/bin/env python3
"""Inventory every shipped asset and its provenance from existing import logs."""
from pathlib import Path
import csv,hashlib,json,collections
root=Path("src/main/resources/assets/thefict")
known={}
def load(filename,col,origin):
 p=Path("docs")/filename
 if not p.exists():return
 with p.open("r",encoding="utf-8-sig",newline="") as f:
  for row in csv.DictReader(f,delimiter="\t" if filename.endswith(".tsv") else ","):
   name=(row.get(col) or "").replace("\\","/").strip()
   if name and name not in known:known[name]=origin
load("assets_mielon_import_manifest.tsv","asset_relative_path","mielon_mit_public_snapshot")
load("assets_mielon_neoforge_2_0_2_manifest.tsv","asset_relative_path","mielon_mit_neoforge_1_21_1")
load("assets_mielon_extended_import.csv","path","mielon_mit_neoforge_1_21_1")
load("assets_mielon_portal_frames.csv","path","mielon_mit_neoforge_1_21_1")
load("assets_reference_repair_manifest.csv","path","mielon_mit_dependency_repair")
load("assets_original_generated.csv","path","thefict_original_generated")
load("assets_original_mobs.csv","path","thefict_original_mob_model")
load("assets_original_audio.csv","path","thefict_original_synthesized_audio")
for p in root.rglob("*"):
 if not p.is_file():continue
 rel=p.relative_to(root).as_posix()
 if rel.startswith("textures/block/echo_golem_statue") or rel.endswith("/echo_golem_statue.json"):
  known[rel]="thefict_original_statue"
 if rel.startswith("particles/trill_") or rel.startswith("textures/particle/trill_") or rel=="sounds/ambient/trill.ogg":
  known[rel]="thefict_original_ambient_trill"
 if rel.endswith(".png.mcmeta"):
  known[rel]="mielon_mit_animation_metadata"
for p in root.rglob("*"):
 if not p.is_file():continue
 rel=p.relative_to(root).as_posix()
 if "sift_gold" in rel:
  if rel.endswith(".png"):
   known[rel]="mojang_derived_vanilla_repalette_NOT_MIT_rights_review"
  elif rel.endswith(".json"):
   known[rel]="thefict_model_json_for_sift_gold"
# 2026-11-11: researched original pixel-art passes against local Dungeons refs
for manifest,field,template,source in (
 ("assets_dungeons_visual_pass.csv","mob","textures/entity/{0}/{0}.png","thefict_repaint_reference_researched_entity_uv"),
 ("assets_dungeons_material_pass.csv","block","textures/block/{0}.png","thefict_repaint_reference_researched_material"),
 ("assets_dungeons_flora_pass.csv","block","textures/block/{0}.png","thefict_repaint_reference_researched_flora")
):
 p=Path("docs")/manifest
 if not p.exists():continue
 with p.open("r",encoding="utf-8",newline="") as fi:
  for row in csv.DictReader(fi):
   n=row.get(field)
   if n:known[template.format(n)]=source
# 2026-11-11 selective MCD2-reference block art (original artwork, not ripped)
for manifest,field,template,origin in (
 ("assets_nov11_selective_block_refinement.csv","block","textures/block/{0}.png","thefict_original_refined_block_mcd2_reference"),
 ("assets_nov11_cube_face_models.csv","block","models/block/{0}.json","thefict_original_cube_face_fix")
):
 p=Path("docs")/manifest
 if not p.exists():continue
 with p.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   n=row.get(field)
   if n:known[template.format(n)]=origin
p=Path("docs/assets_nov11_block_variants.csv")
if p.exists():
 with p.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   name=row.get("block");idx=row.get("variation")
   if name and idx:
    known[f"textures/block/{name}_variation_{idx}.png"]="thefict_original_block_texture_variant"
    known[f"models/block/{name}_variation_{idx}.json"]="thefict_original_block_variant_model"
# Original 2026-11-11 rebuild, guided by user's local MCD2 CarapaceA1/MeadowsA2.
p=Path("docs/assets_huskland_lullaby_rebuild_manifest.csv")
if p.is_file():
 with p.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   rel=row.get("path")
   if rel:known[rel]="thefict_original_redraw_carapaceA1_or_MeadowsA2_visual_reference"
p=Path("docs/assets_huskland_lullaby_model_variations.csv")
if p.is_file():
 with p.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   if row.get("texture"):known[row["texture"]]="thefict_original_block_variation_authored"
   if row.get("model"):known[row["model"]]="thefict_original_weighted_block_model"
for n in ("lullaby_green_grass","lullaby_pink_grass"):
 known[f"models/block/{n}.json"]="thefict_original_three_face_grass_model"
# High-fidelity pilot: hand-authored original individual 16x16 resource textures.
pilot_path=Path("docs/assets_pilot_5_blocks.csv")
if pilot_path.exists():
 with pilot_path.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   n=row.get("png")
   if n:known["textures/block/"+n]="thefict_original_pixel_by_pixel_5_block_pilot"
# Rebuilt directly from MCD2 reference palettes and screenshot, 5 block IDs / 18 PNGs.
m=Path("docs/assets_piloto5_v3_manifest.csv")
if m.is_file():
 with m.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   n=row.get("png")
   if n:known["textures/block/"+n]="thefict_pilot_5_mcd2_reference_original_art_v3"
# Direct pixels from user-supplied MCD2 original atlas -- not covered by
# project's MIT grant; preserve provenance and investigate redistribution.
srcmanifest=Path("docs/assets_mcd2_exact_import.csv")
if srcmanifest.is_file():
 with srcmanifest.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   rel=row.get("destination")
   if rel:known[rel]="mcd2_original_direct_authorized_local_source_not_mit_relicense"
# 2026-11-13 direct MCD2 source pixels: eleven previously-unmapped
# block resources and both grassy-block side textures (37 RGBA PNGs).
# These are third-party source pixels, not MIT-authored by The Fict.
more_direct=Path("docs/assets_mcd2_pending11_exact_import.csv")
if more_direct.exists():
 with more_direct.open("r",encoding="utf-8-sig",newline="") as fi:
  for row in csv.DictReader(fi):
   rel=row.get("destination")
   if rel:known[rel]="mcd2_original_authorized_direct_pixel_copy_mapping_may_be_proxy"
known["lang/en_us.json"]="thefict_lang_generated_and_initial_template"
known["sounds.json"]="mixed_mielon_events_and_thefict_generated_events"
rows=[]
for p in sorted(root.rglob("*")):
 if not p.is_file():continue
 rel=p.relative_to(root).as_posix()
 origin=known.get(rel,"UNCLASSIFIED")
 rows.append((rel,p.suffix.lower(),p.stat().st_size,hashlib.sha256(p.read_bytes()).hexdigest(),origin))
with Path("docs/assets_complete_provenance.csv").open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["path","ext","bytes","sha256","provenance"]);w.writerows(rows)
stats=collections.Counter(r[-1] for r in rows)
print("ASSETS",len(rows),"BY_ORIGIN",dict(stats))
for rel,_,_,_,origin in rows:
 if origin=="UNCLASSIFIED":print("UNCLASSIFIED",rel)
