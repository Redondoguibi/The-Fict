#!/usr/bin/env python3
"""Audit asset integrity and local references; write report in docs."""
from pathlib import Path
from PIL import Image
from collections import Counter
import json,csv
ROOT=Path("src/main/resources/assets/thefict")
issues=[]
stats=Counter()
def issue(path,msg):issues.append((str(path.relative_to(ROOT)).replace("\\","/"),msg))
files=list(ROOT.rglob("*"))
for p in files:
 if not p.is_file():continue
 stats[p.suffix.lower()]+=1
 if p.suffix.lower()==".png":
  try:
   with Image.open(p) as im:im.verify()
  except Exception as ex:issue(p,"invalid_png:"+str(ex)[:100])
 if p.suffix.lower()==".ogg":
  try:
   if p.read_bytes()[:4]!=b"OggS":issue(p,"bad_ogg_magic")
  except Exception as ex:issue(p,"invalid_ogg:"+str(ex)[:80])
 if p.suffix.lower()!=".json":continue
 try:obj=json.loads(p.read_text(encoding="utf-8-sig"))
 except Exception as ex:
  issue(p,"invalid_json:"+str(ex)[:110]);continue
 if p.name=="sounds.json":
  for key,v in obj.items():
   for s in v.get("sounds",[]):
    ref=s if isinstance(s,str) else s.get("name","")
    if ref.startswith("thefict:"):
     path=ROOT/"sounds"/(ref.split(":",1)[1]+".ogg")
     if not path.exists():issue(p,f"missing_sound:{key}:{ref}")
 if p.parts[-3:-2]==("particles",) or "particles" in p.parts:
  for ref in obj.get("textures",[]):
   if ref.startswith("thefict:"):
    tex=ROOT/"textures/particle"/(ref.split(":",1)[1]+".png")
    if not tex.exists():issue(p,"missing_particle:"+ref)
 if "models" in p.parts:
  parent=obj.get("parent","")
  if parent.startswith("thefict:"):
   pa=ROOT/"models"/(parent.split(":",1)[1]+".json")
   if not pa.exists():issue(p,"missing_parent:"+parent)
  for tex in (obj.get("textures",{}) or {}).values():
   if isinstance(tex,str) and tex.startswith("thefict:"):
    path=ROOT/"textures"/(tex.split(":",1)[1]+".png")
    if not path.exists():issue(p,"missing_texture:"+tex)
 if "blockstates" in p.parts:
  for values in (obj.get("variants",{}) or {}).values():
   arr=values if isinstance(values,list) else [values]
   for v in arr:
    ref=v.get("model","")
    if ref.startswith("thefict:"):
     pa=ROOT/"models"/(ref.split(":",1)[1]+".json")
     if not pa.exists():issue(p,"missing_blockstate_model:"+ref)
  for part in (obj.get("multipart",[]) or []):
   apply=part.get("apply",[])
   for v in apply if isinstance(apply,list) else [apply]:
    if isinstance(v,dict):
     ref=v.get("model","")
     if ref.startswith("thefict:"):
      pa=ROOT/"models"/(ref.split(":",1)[1]+".json")
      if not pa.exists():issue(p,"missing_multipart_model:"+ref)

with Path("docs/assets_integrity_report.csv").open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["resource","issue"]);w.writerows(issues)
print("ASSETS",sum(stats.values()),"COUNTS",dict(stats),"INTEGRITY_ISSUES",len(issues))
for path,err in issues[:25]:print(path,err)
