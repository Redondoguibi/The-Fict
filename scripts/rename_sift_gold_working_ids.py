#!/usr/bin/env python3
"""Rename ugly internal placeholder ids without claiming a canonical MCD2 ore name.

Working resource codename: sift_gold. Textures stay identical.
"""
from pathlib import Path
import json,csv
ROOT=Path("src/main/resources/assets/thefict")
MAP=[
 ("unidentified_sift_metal_block","sift_gold_block"),
 ("unidentified_sift_raw_block","sift_gold_raw_block"),
 ("unidentified_sift_ore_deepslate","sift_gold_ore_deepslate"),
 ("unidentified_sift_ore","sift_gold_ore"),
 ("unidentified_sift_metal","sift_gold"),
]
def change(s):
 for old,new in MAP:s=s.replace(old,new)
 return s
count=0
for p in sorted(ROOT.rglob("*")):
 if not p.is_file():continue
 new_name=change(p.name)
 if new_name!=p.name:
  newpath=p.with_name(new_name)
  if newpath.exists(): raise RuntimeError(f"Destination exists: {newpath}")
  p.rename(newpath);count+=1
for p in ROOT.rglob("*.json"):
 old=p.read_text(encoding="utf-8-sig")
 new=change(old)
 if new!=old:
  json.loads(new)
  p.write_text(new,encoding="utf-8")
  count+=1
 # Clean ugly text labels; never represent the working name as confirmed MCD2 name.
 if p.name=="en_us.json":
  obj=json.loads(p.read_text(encoding="utf-8"))
  for k,v in list(obj.items()):
   if "sift_gold" not in k:continue
   if k.endswith("raw_nugget"):obj[k]="Raw Sift Gold Nugget"
   elif k.endswith("ore_deepslate"):obj[k]="Sift Gold Ore (Deep Stone)"
   elif k.endswith("ore"):obj[k]="Sift Gold Ore"
   elif k.endswith("raw_block"):obj[k]="Raw Sift Gold Block"
   elif k.endswith("block"):obj[k]="Sift Gold Block"
   else: obj[k]="Sift Gold "+k.split("sift_gold_")[-1].replace("_"," ").title()
  p.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
# Keep scripts re-runnable with the new paths.
for p in Path("scripts").glob("*.py"):
 if p.name=="rename_sift_gold_working_ids.py":continue
 content=p.read_text(encoding="utf-8-sig")
 new=change(content)
 if new!=content:p.write_text(new,encoding="utf-8")
with Path("docs/assets_sift_gold_id_migration.csv").open("w",encoding="utf-8",newline="") as f:
 w=csv.writer(f);w.writerow(["former_provisional_id","working_id","canonical_MCD2_status"])
 for old,new in MAP:w.writerow([old,new,"unconfirmed"])
print("RENAMED_AND_UPDATED",count,"FILES_AND_JSON")
print("WORKING_ID sift_gold (NOT AN OFFICIAL MCD2 NAME)")
