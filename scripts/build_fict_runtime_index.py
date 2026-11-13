#!/usr/bin/env python3
"""Generate machine-readable asset integration map for Codex from installed files."""
from pathlib import Path
import json,csv,hashlib
R=Path("src/main/resources/assets/thefict")
C=Path("docs/assets_complete_provenance.csv")
source={}
if C.exists():
 with C.open(newline='',encoding='utf-8-sig') as f:
  source={x["path"]:x["provenance"] for x in csv.DictReader(f)}
def rel(p):return p.relative_to(R).as_posix()
def item(p):
 if p is None:return None
 path=rel(p)
 return {"path":path,"sha256":hashlib.sha256(p.read_bytes()).hexdigest(),"origin":source.get(path,"unknown")}
def exists(relpath):
 p=R/relpath
 return p if p.is_file() else None
models=[]
for g in sorted((R/"geo").glob("*.geo.json")):
 name=g.name[:-9]
 a=exists(f"animations/{name}.animation.json")
 textures=(sorted((R/"textures/entity").rglob(name+".png")) if (R/"textures/entity").is_dir() else [])
 if not textures:continue
 obj={
   "id":f"thefict:{name}",
   "geometry":item(g),
   "animation":item(a),
   "primary_skin":item(textures[0]),
   "additional_skins":[item(p) for p in textures[1:]],
   "runtime":"requires_EntityType_and_GeckoLib_renderer",
   "visual_status":"candidate_not_1to1_MCD2",
   "status":"model_assets_available"
 }
 models.append(obj)
# Sifter is present only as an older format in the snapshot
for name in ("sifter",):
 if any(x["id"]==f"thefict:{name}" for x in models):continue
 g=exists(f"geckolib/models/entity/{name}.geo.json")
 a=exists(f"geckolib/animations/entity/{name}.animation.json")
 textures=sorted((R/"textures/entity").rglob(name+".png"))
 if g and a and textures:
  models.append({"id":f"thefict:{name}","geometry":item(g),"animation":item(a),"primary_skin":item(textures[0]),"runtime":"requires_GeckoLib_legacy_format_verification","visual_status":"candidate_not_1to1_MCD2","status":"legacy_only"})
particles=[]
for p in sorted((R/"particles").glob("*.json")):
 try:o=json.loads(p.read_text(encoding='utf8'))
 except Exception:continue
 refs=[]
 for r in o.get("textures",[]):
  if r.startswith("thefict:"):
   ref=exists("textures/particle/"+r.split(":",1)[1]+".png")
   refs.append(item(ref))
 particles.append({"id":"thefict:"+p.stem,"definition":item(p),"textures":refs})
blocks=[]
for p in sorted((R/"blockstates").glob("*.json")):
 name=p.stem
 model=exists("models/block/"+name+".json")
 tex=exists("textures/block/"+name+".png")
 blocks.append({"id":f"thefict:{name}","blockstate":item(p),"model":item(model),"texture":item(tex),"registration":"requires_DeferredRegister_block_and_BlockItem_when_applicable"})
sounds=json.loads((R/"sounds.json").read_text(encoding="utf8"))
sound_events=[]
for k,v in sorted(sounds.items()):
 refs=[]
 for s in v.get("sounds",[]):
  reference=s if isinstance(s,str) else s.get("name","")
  if reference.startswith("thefict:"):
   refs.append(item(exists("sounds/"+reference.split(":",1)[1]+".ogg")))
 sound_events.append({"id":f"thefict:{k}","samples":refs,"subtitle":v.get("subtitle"),"registration":"requires_SoundEvent_registration"})
doc={
 "format":"thefict_assets_v1",
 "game":"Minecraft Java 1.21.1",
 "loader":"NeoForge 21.1.x",
 "namespace":"thefict",
 "scope":"RESOURCE_FILES_ONLY; Codex must register/render/synchronize in Java",
 "excluded_mobs":["hunter","trapper","monarch","harmonizer","dartback","sculk_monstrosity"],
 "particle_only":["trill"],
 "entities":models,
 "particles":particles,
 "blocks":blocks,
 "sounds":sound_events,
 "note":"No assets are automatically in-game functional without runtime code. Some entities/blocks are speculative candidates and must pass visual QA."
}
p=Path("docs/assets_runtime_registry.json")
p.write_text(json.dumps(doc,indent=2,ensure_ascii=False)+"\n",encoding="utf8")
print("ENTITY_RIGS",len(models),"BLOCKSTATES",len(blocks),"PARTICLES",len(particles),"SOUND_EVENTS",len(sound_events))
