#!/usr/bin/env python3
"""Correct the original The Fict Sprout geometry to floating tentacled form.
Inspired by gameplay description, not copied from Dungeons II model files.
"""
from pathlib import Path
import json
r=Path("src/main/resources/assets/thefict")
def cube(origin,size,uv):
 return {"origin":origin,"size":size,"uv":uv}
bones=[{"name":"root","pivot":[0,0,0]},
       {"name":"body","parent":"root","pivot":[0,12,0],
        "cubes":[cube([-4,8,-4],[8,8,8],[0,0])]},
       {"name":"head","parent":"body","pivot":[0,16,0],
        "cubes":[cube([-4,14,-4],[8,5,8],[32,0])]}]
places=[(-3,-3),(-3,3),(3,-3),(3,3),(0,0)]
for i,(x,z) in enumerate(places):
 bones.append({"name":f"tendril_{i}","parent":"body","pivot":[x,9,z],
  "cubes":[cube([x-1,1,z-1],[2,9,2],[i*10,32])]})
for side,s in (("left",-1),("right",1)):
 bones.append({"name":f"wing_{side}","parent":"body","pivot":[5*s,13,0],
 "cubes":[cube([-9,12,-3],[5,1,6],[0 if s<0 else 22,52]) if s<0 else cube([4,12,-3],[5,1,6],[22,52])]})
geo={"format_version":"1.12.0","minecraft:geometry":[{
 "description":{"identifier":"geometry.sprout","texture_width":64,"texture_height":64,
 "visible_bounds_width":3,"visible_bounds_height":3,"visible_bounds_offset":[0,1,0]},
 "bones":bones}]}
anim={
 "format_version":"1.8.0",
 "animations":{
  "animation.sprout.idle":{"loop":True,"animation_length":2.0,"bones":{
   "body":{"position":{"0.0":[0,0,0],"1.0":[0,1.0,0],"2.0":[0,0,0]}},
   **{f"tendril_{i}":{"rotation":{"0.0":[-6,0,0],"1.0":[8 if i%2 else -8,0,0],"2.0":[-6,0,0]}} for i in range(5)}}},
  "animation.sprout.walk":{"loop":True,"animation_length":1.0,"bones":{
   "body":{"rotation":{"0.0":[0,-7,0],"0.5":[0,7,0],"1.0":[0,-7,0]}},
   **{f"tendril_{i}":{"rotation":{"0.0":[-16,0,0],"0.5":[15,0,0],"1.0":[-16,0,0]}} for i in range(5)}}},
  "animation.sprout.action":{"loop":False,"animation_length":1.0,"bones":{
   **{f"tendril_{i}":{"rotation":{"0.0":[0,0,0],"0.3":[-35,0,0],"0.8":[20,0,0],"1.0":[0,0,0]}} for i in range(5)}}}
 }
}
(r/"geo/sprout.geo.json").write_text(json.dumps(geo,indent=2)+"\n",encoding="utf8")
(r/"animations/sprout.animation.json").write_text(json.dumps(anim,indent=2)+"\n",encoding="utf8")
print("SPROUT_GEOMETRY_TENTACLES",len([b for b in bones if b["name"].startswith("tendril_")]))
