#!/usr/bin/env python3
"""Compare packaged resource bytes to source assets after Gradle processResources."""
from pathlib import Path
from hashlib import sha256
import csv
source=Path("src/main/resources/assets/thefict")
build=Path("build/resources/main/assets/thefict")
problems=[]
checked=0
if not build.is_dir():
 print("NO_PACKAGED_ASSET_FOLDER")
 raise SystemExit(2)
for path in source.rglob("*"):
 if not path.is_file():continue
 rel=path.relative_to(source)
 target=build/rel
 if not target.is_file():
  problems.append((str(rel),"missing"));continue
 if sha256(path.read_bytes()).digest()!=sha256(target.read_bytes()).digest():
  problems.append((str(rel),"different_sha256"));continue
 checked+=1
for path in build.rglob("*"):
 if path.is_file() and not (source/path.relative_to(build)).exists():
  problems.append((str(path.relative_to(build)),"stale_extra"))
with Path("docs/assets_packaged_validation.csv").open("w",encoding="utf8",newline="") as f:
 w=csv.writer(f);w.writerow(["resource","problem"]);w.writerows(problems)
print("PACKAGED_MATCHES",checked,"PROBLEMS",len(problems))
for p in problems[:20]:print(*p)
