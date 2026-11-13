#!/usr/bin/env python3
"""Resolve asset-model dependencies from source 1.21.1 MIT reference JAR."""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
import csv, os, json
ROOT=Path("src/main/resources/assets/thefict")
JAR=Path(os.environ["TEMP"])/"mielon_1.21.1_neoforge_2.0.2.jar"
REPORT=Path("docs/assets_integrity_report.csv")
MANIFEST=Path("docs/assets_reference_repair_manifest.csv")
seen=set()
requests=[]
with REPORT.open(encoding="utf-8") as f:
 for row in csv.DictReader(f):
  err=row["issue"]
  if err.startswith("missing_parent:") or err.startswith("missing_blockstate_model:"):
   _,ref=err.split(":",1)
   if ref.startswith("thefict:block/"):requests.append("models/block/"+ref.split(":",1)[1][len("block/"):]+".json")
  if err.startswith("missing_texture:"):
   _,ref=err.split(":",1)
   if ref.startswith("thefict:"):requests.append("textures/"+ref.split(":",1)[1]+".png")
# the texture source for item models is for a selected candidate only.
added=[]
with ZipFile(JAR) as z:
 for rel in requests:
  if rel in seen:continue
  seen.add(rel)
  if any(s in rel for s in ("soulshale","dark_sniffer","music/","music_disc","monarch")):
   continue
  key="assets/the_sift/"+rel
  try:data=z.read(key)
  except KeyError:print("SOURCE_MISSING",rel);continue
  path=ROOT/rel
  if path.exists():continue
  if path.suffix==".json":
   data=data.decode("utf-8-sig").replace("the_sift:","thefict:").encode()
   json.loads(data)
  path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)
  added.append([rel,sha256(data).hexdigest(),"Mielon_2.0.2_NeoForge_MIT_claimed"])
with MANIFEST.open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["path","sha256","origin"]);w.writerows(added)
print("REPAIRED_FILES",len(added))
