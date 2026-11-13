#!/usr/bin/env python3
"""Validate direct-MCD2-source block textures from user's authorized local folder.

This explicitly checks that the file pixels are *identical* to the atlas crop,
not recolored, retouched, resized, or procedurally generated.
"""
from pathlib import Path
from PIL import Image
import csv,hashlib,json
ROOT=Path("src/main/resources/assets/thefict")
MANIFEST=Path("docs/assets_mcd2_exact_import.csv")
COVERAGE=Path("docs/assets_mcd2_exact_coverage.csv")
PROBLEMS=[]
if not MANIFEST.exists():raise SystemExit("exact-import manifest missing")
rows=list(csv.DictReader(MANIFEST.open(encoding="utf-8-sig")))
for row in rows:
 dest=ROOT/row["destination"]
 src=Path(row["original_source"])
 if not dest.is_file():PROBLEMS.append((row["destination"],"destination missing"));continue
 if not src.is_file():PROBLEMS.append((row["destination"],"original missing"));continue
 if hashlib.sha256(src.read_bytes()).hexdigest()!=row["source_file_sha256"]:
  PROBLEMS.append((row["destination"],"source original atlas changed"))
 if hashlib.sha256(dest.read_bytes()).hexdigest()!=row["installed_sha256"]:
  PROBLEMS.append((row["destination"],"output hash differs from recorded import"))
 x,y,w,h=[int(v) for v in row["crop_xywh"].split(",")]
 with Image.open(src) as original:
  expected=original.convert("RGBA").crop((x,y,x+w,y+h))
 with Image.open(dest) as imported:
  actual=imported.convert("RGBA")
 if actual.size!=(16,16):PROBLEMS.append((row["destination"],"unexpected dimensions"))
 if expected.size!=actual.size or expected.tobytes()!=actual.tobytes():
  PROBLEMS.append((row["destination"],"pixels NOT exact original-source copy"))
 backup=Path("docs/asset_backups/pre_mcd2_exact_authorized_import")/row["destination"]
 if not backup.is_file():PROBLEMS.append((row["destination"],"backup missing"))
 # If this texture is one of the 3 variants, the model points at correct file.
 if row["variation"] in ("1","2"):
  stem=dest.stem
  model=ROOT/"models/block"/(stem+".json")
  if model.is_file():
   obj=json.loads(model.read_text(encoding="utf-8"))
   refs=[v for v in obj.get("textures",{}).values() if isinstance(v,str)]
   if not any(row["block"] in ref for ref in refs):
    PROBLEMS.append((row["destination"],"model does not refer to this texture family"))
if not COVERAGE.is_file():PROBLEMS.append(("coverage","missing"))
out=Path("docs/assets_mcd2_exact_validation.csv")
with out.open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["resource","issue"]);w.writerows(PROBLEMS)
print("EXACT_IMPORTED_PNG",len(rows),"SOURCE_MATCHES",len(rows)-len(PROBLEMS),"ISSUES",len(PROBLEMS))
print("BLOCK_RESOURCE_IDS",len({r["block"] for r in rows}))
for p in PROBLEMS[:30]:print("PROBLEM",*p)
if PROBLEMS:raise SystemExit(1)
