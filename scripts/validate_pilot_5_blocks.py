#!/usr/bin/env python3
"""QA: five selected original texture IDs and all their pre-existing weighted variants."""
from pathlib import Path
from PIL import Image
import csv,json,hashlib
R=Path("src/main/resources/assets/thefict")
A=Path("docs/assets_pilot_5_blocks.csv")
names=("huskland_blue_stone","huskland_sand","huskland_fossil","lullaby_cliff_rock","lullaby_green_grass")
issues=[]
rows=list(csv.DictReader(A.open(encoding="utf-8-sig")))
for row in rows:
 p=R/"textures/block"/row["png"]
 if not p.exists():issues.append((row["png"],"missing"));continue
 if hashlib.sha256(p.read_bytes()).hexdigest()!=row["new_sha256"]:
  issues.append((row["png"],"hash mismatch"))
 try:
  with Image.open(p) as im:
   if im.size!=(16,16):issues.append((row["png"],"not 16x16"))
   if im.convert("RGBA").getchannel("A").getextrema()!=(255,255):
    issues.append((row["png"],"alpha not opaque"))
 except Exception as e:issues.append((row["png"],str(e)))
for n in names:
 bs=R/"blockstates"/f"{n}.json"
 if not bs.exists():issues.append((n,"missing blockstate"));continue
 obj=json.loads(bs.read_text(encoding="utf-8"))
 variants=obj.get("variants",{}).get("")
 if not isinstance(variants,list) or len(variants)!=3:
  issues.append((n,"weighted three-model list missing"))
  continue
 for index,item in enumerate(variants):
  expected=f"thefict:block/{n}"+(f"_variation_{index}" if index else "")
  if item.get("model")!=expected:issues.append((n,"unexpected model "+str(item)))
  model=R/"models/block"/(expected.split(":",1)[1].split("/",1)[1]+".json")
  if not model.is_file():issues.append((n,f"model missing {expected}"))
for i in (0,1,2):
 name="lullaby_green_grass"+(f"_variation_{i}" if i else "")
 m=R/"models/block"/(name+".json")
 obj=json.loads(m.read_text(encoding="utf-8"))
 if obj.get("parent")!="minecraft:block/cube_bottom_top":issues.append((name,"not 3-faced"))
 for face in ("top","side","bottom"):
  uri=obj.get("textures",{}).get(face,"")
  if not uri.startswith("thefict:block/"):issues.append((name,f"bad {face} texture {uri}"))
  else:
   target=R/"textures"/(uri.split(":",1)[1]+".png")
   if not target.is_file():issues.append((name,f"missing {face} texture {target}"))
preview=Path("docs/asset_previews/piloto_5_blocos_referencia_mcd2_antes_depois.png")
if not preview.is_file():issues.append(("QA","preview missing"))
with Path("docs/assets_pilot_5_validation.csv").open("w",newline="",encoding="utf-8") as f:
 writer=csv.writer(f);writer.writerow(["resource","problem"]);writer.writerows(issues)
print("PILOT_IDS",len(names),"PNG_VALIDATED",len(rows),"ISSUES",len(issues))
for row in issues:print(*row)
if issues:raise SystemExit(1)
