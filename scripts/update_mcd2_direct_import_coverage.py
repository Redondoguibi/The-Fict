#!/usr/bin/env python3
"""Synchronize the coverage index with the new direct-source-pixel import.

Historical manifest for previous 39 imports is untouched. Coverage marks exact
pixel provenance separately from whether the original GAME resource served
exactly the same environment block.
"""
from pathlib import Path
import csv,shutil
REPORT=Path("docs/assets_mcd2_exact_coverage.csv")
NEW=Path("docs/assets_mcd2_pending11_exact_import.csv")
BACKUP=Path("docs/asset_backups/pre_mcd2_pending11_exact_import/assets_mcd2_exact_coverage_before_pending11.csv")
if not REPORT.is_file() or not NEW.is_file():raise SystemExit("missing provenance manifests")
BACKUP.parent.mkdir(parents=True,exist_ok=True)
if not BACKUP.exists():shutil.copy2(REPORT,BACKUP)
rows=list(csv.DictReader(REPORT.open(encoding="utf-8-sig",newline="")))
imported=list(csv.DictReader(NEW.open(encoding="utf-8-sig",newline="")))
mappings={}
for row in imported:
 if row["variation"]=="0":mappings[row["block"]]=row
counts={"source_original":0,"proxy":0,"unmatched":0}
for row in rows:
 name=row["blockstate_id"]
 if name in mappings:
  e=mappings[name]
  row["source_mapping"]=e["original_source"]
  row["status"]="source_original_pixels_imported"
  row["note"]="Quality="+e["mapping_quality"]+"; "+e["note"]+"; not proof of canonical exact UV"
  counts["proxy" if "proxy" in e["mapping_quality"] else "source_original"]+=1
 else:
  counts["unmatched"]+=1
with REPORT.open("w",encoding="utf-8",newline="") as f:
 w=csv.DictWriter(f,fieldnames=["blockstate_id","source_mapping","status","note"])
 w.writeheader();w.writerows(rows)
print("COVERAGE_TOTAL",len(rows),"NEW_13_RESOURCE_FAMILIES",len(mappings),
      "UPDATED",counts["source_original"]+counts["proxy"],"STILL_UNMAPPED_BY_THIS_PASS",counts["unmatched"])
