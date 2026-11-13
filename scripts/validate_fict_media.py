#!/usr/bin/env python3
"""QA: decode OGG media; cross-reference GeoLib geometry, animations and textures."""
from pathlib import Path
from collections import Counter
import csv, json
from PIL import Image
import soundfile as sf

root=Path("src/main/resources/assets/thefict")
issues=[]
audio=[]
models=[]
for p in sorted((root/"sounds").rglob("*.ogg")):
 try:
  info=sf.info(p)
  with sf.SoundFile(p) as f:
   frame=f.read(min(f.frames,1024),dtype="float32")
  if info.frames<=0 or info.samplerate<=0: issues.append((str(p.relative_to(root)),"empty_or_invalid_audio"))
  else: audio.append((str(p.relative_to(root)),info.frames,info.samplerate,round(info.duration,3)))
 except Exception as ex:
  issues.append((str(p.relative_to(root)),"ogg_decode:"+str(ex)[:120]))
names=set()
for p in (root/"geo").glob("*.geo.json"): names.add(p.name[:-9])
for p in (root/"geckolib/models/entity").glob("*.geo.json"): names.add(p.name[:-9])
for name in sorted(names):
 geometries=list((root/"geo").glob(name+".geo.json"))+list((root/"geckolib/models/entity").glob(name+".geo.json"))
 animations=list((root/"animations").glob(name+".animation.json"))+list((root/"geckolib/animations/entity").glob(name+".animation.json"))
 textures=list((root/"textures/entity").rglob(name+".png"))
 if not geometries: issues.append((name,"no_geometry"))
 if not animations: issues.append((name,"no_animation"))
 if not textures: issues.append((name,"no_entity_texture"))
 bones=set()
 for p in geometries:
  try:
   data=json.loads(p.read_text(encoding="utf-8"))
   for geo in data.get("minecraft:geometry",[]):
    bones.update(b["name"] for b in geo.get("bones",[]))
  except Exception as ex:issues.append((str(p.relative_to(root)),"bad_geo:"+str(ex)[:100]))
 for p in animations:
  try:
   data=json.loads(p.read_text(encoding="utf-8"))
   for a in data.get("animations",{}).values():
    for b in a.get("bones",{}):
     if b not in bones: issues.append((str(p.relative_to(root)),f"anim_unknown_bone:{name}:{b}"))
  except Exception as ex:issues.append((str(p.relative_to(root)),"bad_anim:"+str(ex)[:100]))
 for p in textures:
  try:
   with Image.open(p) as im:
    w,h=im.size
   if w not in (16,32,64,128,256,512) or h not in (16,32,64,128,256,512):
    issues.append((str(p.relative_to(root)),f"unusual_skin_dim:{w}x{h}"))
  except Exception as ex:issues.append((str(p.relative_to(root)),"bad_skin:"+str(ex)[:100]))
 models.append((name,len(geometries),len(animations),len(textures)))
with Path("docs/assets_media_validation.csv").open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["resource","issue"]);w.writerows(issues)
with Path("docs/assets_entity_coverage.csv").open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["entity","geometry_files","animation_files","skin_files"]);w.writerows(models)
with Path("docs/assets_audio_coverage.csv").open("w",newline="",encoding="utf-8") as f:
 w=csv.writer(f);w.writerow(["path","frames","sample_rate","duration_seconds"]);w.writerows(audio)
print("AUDIO_DECODE_OK",len(audio),"MODELS",len(models),"WARNINGS",len(issues))
for item in issues[:35]: print(*item)
