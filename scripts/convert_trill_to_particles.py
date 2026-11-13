#!/usr/bin/env python3
"""Represent Trill as ambient particle sprites, as in MCD2, not as a 3D mob.
Changes only The Fict-generated placeholders. Mielon files untouched.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import json,shutil
R=Path("src/main/resources/assets/thefict")
variants={
 "blue":("#18b0c7","#7cf3ec","#d4ffff"),
 "yellow":("#b18c42","#ffe17c","#fff5b7"),
 "purple":("#755cbb","#c1a3ff","#efe1ff"),
}
for name,(shade,wing,glow) in variants.items():
 im=Image.new("RGBA",(16,16),(0,0,0,0));d=ImageDraw.Draw(im)
 d.ellipse((6,6,9,9),fill=glow+(255,) if False else wing)
 # Tiny spark/fly with wing arcs
 for cx,cy in ((4,5),(11,5),(4,10),(11,10)):
  d.polygon([(cx,cy),(cx+1,cy-1),(cx+2,cy+1)],fill=wing)
 d.rectangle((7,5,8,10),fill=shade)
 d.point((8,6),fill=glow)
 p=R/"textures/particle"/f"trill_{name}.png"
 p.parent.mkdir(parents=True,exist_ok=True)
 im.save(p)
 j=R/"particles"/f"trill_{name}.json"
 j.parent.mkdir(parents=True,exist_ok=True)
 j.write_text(json.dumps({"textures":[f"thefict:trill_{name}"]},indent=2)+"\n",encoding="utf-8")
# "trill" 3D rig, animation and skin were The Fict-generated speculative placeholders.
for rel in ("geo/trill.geo.json","animations/trill.animation.json","textures/entity/trill/trill.png"):
 p=R/rel
 if p.exists(): p.unlink()
# Retain one original ambient audio, discard invented hurt/death/steps of non-entity.
snd_src=R/"sounds/entity/trill/ambient.ogg"
snd_dst=R/"sounds/ambient/trill.ogg"
snd_dst.parent.mkdir(parents=True,exist_ok=True)
if snd_src.exists() and not snd_dst.exists():shutil.copy2(snd_src,snd_dst)
for rel in ("sounds/entity/trill/ambient.ogg","sounds/entity/trill/hurt.ogg","sounds/entity/trill/death.ogg","sounds/entity/trill/step.ogg"):
 p=R/rel
 if p.exists():p.unlink()
sp=R/"sounds.json"
o=json.loads(sp.read_text(encoding="utf-8"))
for event in ("ambient","hurt","death","step"):o.pop(f"entity.trill.{event}",None)
o["ambient.trill"]={"sounds":[{"name":"thefict:ambient/trill"}],"subtitle":"subtitles.thefict.ambient.trill"}
sp.write_text(json.dumps(o,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
lang=R/"lang/en_us.json"
loc=json.loads(lang.read_text(encoding="utf-8"))
for key in list(loc):
 if key.startswith("subtitles.thefict.entity.trill.") or key=="entity.thefict.trill":loc.pop(key)
loc["subtitles.thefict.ambient.trill"]="Trills flutter"
lang.write_text(json.dumps(loc,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
print("TRILL_CONVERTED_TO_3_PARTICLE_VARIANTS")
