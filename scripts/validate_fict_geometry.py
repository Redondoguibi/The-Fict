#!/usr/bin/env python3
"""Check generated GeoLib resources for valid rig references and UV bounds."""
from pathlib import Path
import json,csv
ROOT=Path("src/main/resources/assets/thefict")
paths=list((ROOT/"geo").glob("*.geo.json"))
issues=[]
for geo in paths:
 try:
  data=json.loads(geo.read_text(encoding="utf-8"))
  model=data["minecraft:geometry"][0]
  W=int(model["description"]["texture_width"]);H=int(model["description"]["texture_height"])
  bones=model["bones"];ids={b["name"] for b in bones}
  for b in bones:
   if b.get("parent") and b["parent"] not in ids:
    issues.append((geo.name,"missing_bone_parent:"+b["parent"]))
   for cube in b.get("cubes",[]):
    s=cube.get("size");uv=cube.get("uv")
    if not isinstance(s,list) or not isinstance(uv,list):continue
    if len(s)<3 or len(uv)<2:continue
    reqW=uv[0]+2*(s[0]+s[2]);reqH=uv[1]+s[2]+s[1]
    if reqW>W or reqH>H:
     issues.append((geo.name,f"uv_outside_atlas:{b['name']} uv={uv} size={s} atlas={W}x{H}"))
 except Exception as exc:
  issues.append((geo.name,str(exc)))
with Path("docs/assets_geometry_validation.csv").open("w",newline="",encoding="utf-8") as f:
 wr=csv.writer(f);wr.writerow(["file","issue"]);wr.writerows(issues)
print("GEO_CHECKED",len(paths),"WARNINGS",len(issues))
for item in issues[:50]:print(*item)
