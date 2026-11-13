#!/usr/bin/env python3
"""QA for selective block textures and random-variation model sets."""
from pathlib import Path
from PIL import Image
import json,csv,hashlib
R=Path("src/main/resources/assets/thefict")
A=Path("docs/assets_nov11_selective_block_refinement.csv")
V=Path("docs/assets_nov11_block_variants.csv")
issues=[]
rows=list(csv.DictReader(A.open(encoding="utf8")))
alts=list(csv.DictReader(V.open(encoding="utf8")))
for item in rows:
 name=item["block"]
 p=R/"textures/block"/(name+".png")
 if not p.exists():issues.append((name,"missing_png"));continue
 with Image.open(p) as img:
  if img.size!=(16,16):issues.append((name,"wrong_dimensions"))
  if img.mode!="RGBA":issues.append((name,"not_rgba"))
  if img.convert("RGBA").getchannel("A").getextrema()!=(255,255):
   issues.append((name,"unexpected_alpha_holes"))
 if hashlib.sha256(p.read_bytes()).hexdigest()!=item["sha256_after"]:
  issues.append((name,"changed_since_manifest"))
for item in alts:
 name=item["block"];i=item["variation"]
 p=R/"textures/block"/f"{name}_variation_{i}.png"
 model=R/"models/block"/f"{name}_variation_{i}.json"
 for path,sha in [(p,item["texture_sha256"]),(model,item["block_model_sha256"])]:
  if not path.is_file():issues.append((name,str(path)+" missing"));continue
  if hashlib.sha256(path.read_bytes()).hexdigest()!=sha:
   issues.append((name,str(path)+" sha_mismatch"))
 if model.is_file():
  obj=json.loads(model.read_text(encoding="utf8"))
  if obj.get("parent")!="minecraft:block/cube_all" or obj.get("textures",{}).get("all")!=f"thefict:block/{name}_variation_{i}":
   issues.append((name,"invalid_variant_model"))
for name in sorted({row["block"] for row in alts}):
 state=R/"blockstates"/(name+".json")
 if not state.is_file():issues.append((name,"missing_blockstate"));continue
 data=json.loads(state.read_text(encoding="utf8"))
 opts=data.get("variants",{}).get("")
 if not isinstance(opts,list) or len(opts)!=3 or any(not isinstance(x,dict) or not x.get("model","").startswith(f"thefict:block/{name}") for x in opts):
  issues.append((name,"bad_weighted_blockstate"))
out=Path("docs/assets_nov11_block_qa_issues.csv")
with out.open("w",newline="",encoding="utf8") as f:
 wr=csv.writer(f);wr.writerow(["resource","issue"]);wr.writerows(issues)
print("REFINED",len(rows),"ALTERNATE_PNG",len(alts),"WEIGHTED_BLOCKSTATES",len({row["block"] for row in alts}),"ISSUES",len(issues))
for row in issues:print(*row)
