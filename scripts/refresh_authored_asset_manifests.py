#!/usr/bin/env python3
"""Ensure author-generated manifests contain current paths and hashes."""
from pathlib import Path
import csv,hashlib
ROOT=Path("src/main/resources/assets/thefict")
FILES=("assets_original_generated.csv","assets_original_mobs.csv","assets_original_audio.csv")
for filename in FILES:
 p=Path("docs")/filename
 if not p.exists():continue
 with p.open(newline="",encoding="utf-8-sig") as f:
  reader=csv.DictReader(f)
  columns=reader.fieldnames
  rows=[]
  for row in reader:
   rel=row.get("path","")
   target=ROOT/rel
   if not rel or not target.is_file():continue
   if "sha256" in row:row["sha256"]=hashlib.sha256(target.read_bytes()).hexdigest()
   rows.append(row)
 with p.open("w",newline="",encoding="utf-8") as f:
  wr=csv.DictWriter(f,fieldnames=columns)
  wr.writeheader();wr.writerows(rows)
 print(filename,"ACTIVE_ROWS",len(rows))
p=Path("docs/assets_original_ambient_trill.csv")
added=[
 "sounds/ambient/trill.ogg",
 *[f"particles/trill_{v}.json" for v in ("blue","yellow","purple")],
 *[f"textures/particle/trill_{v}.png" for v in ("blue","yellow","purple")]
]
with p.open("w",newline="",encoding="utf-8") as f:
 wr=csv.writer(f);wr.writerow(["path","sha256","origin","status"])
 for rel in added:
  target=ROOT/rel
  if target.is_file():wr.writerow([rel,hashlib.sha256(target.read_bytes()).hexdigest(),"The Fict original MIT","Trill ambient particle; not an entity"])
print("TRILL_MANIFEST_READY")
