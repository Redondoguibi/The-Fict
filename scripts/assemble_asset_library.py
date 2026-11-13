#!/usr/bin/env python3
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
from collections import Counter
import csv,json,os
root=Path.cwd()
base=root/"src/main/resources/assets/thefict"
jar=Path(os.environ["TEMP"])/"mielon_1.21.1_neoforge_2.0.2.jar"
prefix="assets/the_sift/"
blocks=("siftslate","cobbled_siftslate","chiseled_siftslate","reinforced_siftslate","sift_rubble","sift_portal","sonorous_deepslate","soul_block","healthy_sculk","dry_healthy_sculk","sculkflower","coral_soil","coral_bush","coral_growth","bright_coral","blue_saucer_bloom","green_saucer_bloom","overgrown_willow","stripped_overgrown_willow","ash_willow","stripped_ash_willow","overgrown_chard","overgrown_fronds","overgrown_stalks","overgrown_hanging_roots","overgrown_lotus","sunburst_plant","whisperbloom","ichor")
excluded=("siftite","charoite","_coal_ore","_diamond_ore","_emerald_ore","soulshale","royal_sculk","dark_sniffer","music_disc","ichor_snow","sift_spear","sifter_cap","armor/","monarch","tamed")
items=("ichor_bucket","ichor_bottle","soul_block","blub_spawn_egg","echo_golem_spawn_egg","nester_spawn_egg","nuzzle_spawn_egg","pollinator_spawn_egg","scavenger_spawn_egg","seedling_spawn_egg","sifter_spawn_egg","singer_spawn_egg","slabber_spawn_egg","stalker_spawn_egg")
particles=("ichor","sift","sound_wave","singer","canyon_soul","soul_fragment","soul")
entity_dirs=("blub/","echo_golem/","nester/","nuzzle/","pollinator/","scavenger/","seedling/","singer/","slabber/","stalker/")
def starts(n,arr):return any(n.startswith(p) for p in arr)
def select(rel):
 if any(s in rel for s in excluded):return "excluded"
 name=Path(rel).stem
 if rel.startswith("textures/block/") and rel.endswith(".png"): return "block_texture" if starts(name,blocks) else "excluded"
 if rel.startswith("textures/item/") and rel.endswith(".png"):return "item_texture" if starts(name,items) else "excluded"
 if rel.startswith("textures/particle/") and rel.endswith(".png"):return "particle_texture" if starts(name,particles) else "excluded"
 if rel.startswith("textures/entity/") and rel.endswith(".png"):return "entity_texture" if rel[len("textures/entity/"):].startswith(entity_dirs) else "excluded"
 if rel.startswith("blockstates/") and rel.endswith(".json"):return "blockstate" if starts(name,blocks) else "excluded"
 if rel.startswith("models/block/") and rel.endswith(".json"):return "block_model" if starts(name,blocks) else "excluded"
 if rel.startswith("models/item/") and rel.endswith(".json"):return "item_model" if starts(name,blocks+items) else "excluded"
 if rel.startswith("particles/") and rel.endswith(".json"):return "particle_definition" if starts(name,particles) else "excluded"
 return "excluded"
added=[];audit=[]
if not jar.is_file():raise SystemExit("Source JAR missing: "+str(jar))
with ZipFile(jar) as z:
 for entry in z.infolist():
  if not entry.filename.startswith(prefix) or entry.is_dir():continue
  rel=entry.filename[len(prefix):]
  category=select(rel)
  status="not_selected"
  if category!="excluded":
   dest=base/rel
   if dest.exists():status="preexisting"
   else:
    data=z.read(entry)
    if rel.endswith(".json"):
     data=data.decode("utf-8-sig").replace("the_sift:","thefict:").replace("subtitles.the_sift.","subtitles.thefict.").encode("utf-8")
     try:json.loads(data)
     except Exception:status="invalid_json";data=None
    if data is not None:
     dest.parent.mkdir(parents=True,exist_ok=True)
     dest.write_bytes(data);status="imported";added.append((rel,category,sha256(data).hexdigest()))
  audit.append((rel,category,status))
for filename,header,rows in (
 ("docs/assets_mielon_extended_import.csv",["path","category","sha256","source","license"],[[rel,cat,hash,"Mielon_2.0.2_NeoForge_1.21.1","MIT_claimed_recheck_provenance"] for rel,cat,hash in added]),
 ("docs/assets_mielon_extended_audit.csv",["path","category","status"],audit)):
 with (root/filename).open("w",newline="",encoding="utf-8") as f:
  writer=csv.writer(f);writer.writerow(header);writer.writerows(rows)
print("IMPORTED",len(added),"CATEGORIES",dict(Counter(cat for _,cat,_ in added)))
