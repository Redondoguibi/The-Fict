#!/usr/bin/env python3
"""Create distinct original Blockbench/GeckoLib-compatible entity resource candidates.
No exported assets from Minecraft Dungeons II are used. Model/skin quality must
be reviewed inside Minecraft; Java registrations belong to Codex.
"""
from pathlib import Path
from PIL import Image, ImageDraw
import json,csv,zlib,random
from hashlib import sha256

ROOT=Path("src/main/resources/assets/thefict")
OUTPUT=[]
# Categories are sourced from MCD2 creature roster, not newly invented species.
# Deliberately EXCLUDED: Hunter (orange puller), Trapper (pink barrier), bosses, key golems.
MOBS={
 "lootkin":("critter","#756955","#b7ab80","#e8bc76"),
 "prickle":("critter","#76616a","#c7a5a7","#eece9d"),
 
 "tuner":("golem","#536876","#90a1a4","#dfe8b7"),
 "wobble":("blob","#4b6e7b","#69b7cc","#b0f2f7"),
 "sentinel":("golem","#3c4e58","#608a8b","#e6b879"),
 "sprout":("plant","#38665e","#65ad7b","#c2e8a9"),
 "bloombud":("plant","#3c5962","#b96788","#f7c0a3"),
 "fusefly":("flying","#3b465d","#7bbcc9","#f5ca77"),
 "hurler":("biped","#3e4858","#806c91","#edb36c"),
 "roamroot":("quadruped","#4b403e","#8f7869","#a7d3bd")
}
def color(hex):return tuple(bytes.fromhex(hex[1:]))
def rng(name):return random.Random(zlib.crc32(name.encode("utf-8")))
def image_skin(name,a,b,glow):
 r=rng(name);A=color(a);B=color(b);G=color(glow)
 im=Image.new("RGBA",(64,64),(0,0,0,255));draw=ImageDraw.Draw(im)
 # 64x64 unique original UV-ready pixel atlas (not a front-view illustration).
 for y in range(64):
  for x in range(64):
   val=r.random() + 0.3*(x%12==0) + 0.14*(y%7==0)
   c=A if val<.4 else (B if val<.93 else G)
   im.putpixel((x,y),c+(255,))
 for yy in range(2,62,12):
  draw.rectangle((1,yy,14,yy+2),fill=A+(255,))
  draw.rectangle((17,yy,35,yy+1),fill=B+(255,))
 for xx in (7,16,39,50):
  draw.rectangle((xx,8,xx+1,11),fill=G+(255,))
 # distinct facial highlights, intended for head cube uv [0,0]
 draw.rectangle((17,6,21,9),fill=G+(255,))
 draw.rectangle((29,6,33,9),fill=G+(255,))
 draw.line((20,13,30,13),fill=A+(255,),width=2)
 return im
def bone(name,parent,pivot,cubes,uv_base=(0,0)):
 obj={"name":name,"parent":parent,"pivot":pivot}
 if cubes:
  obj["cubes"]=[{"origin":pos,"size":size,"uv":[uv_base[0],uv_base[1]]} for pos,size in cubes]
 return obj
def geometry(name,shape):
 bones=[{"name":"root","pivot":[0,0,0]}]
 if shape=="critter":
  bones += [
   bone("body","root",[0,8,0],[([-6,4,-5],[12,9,10])]),
   bone("head","body",[0,12,-5],[([-5,9,-10],[10,8,7])],(0,24)),
   bone("leg_left","root",[-4,4,3],[([-5,0,2],[3,5,4])],(28,0)),
   bone("leg_right","root",[4,4,3],[([3,0,2],[3,5,4])],(28,8)),
   bone("front_left_leg","root",[-4,4,-3],[([-5,0,-5],[3,5,3])],(43,0)),
   bone("front_right_leg","root",[4,4,-3],[([3,0,-5],[3,5,3])],(43,8))
  ]
 elif shape=="quadruped":
  bones += [
   bone("body","root",[0,9,0],[([-8,5,-4],[16,8,8])]),
   bone("head","root",[0,12,-6],[([-4,9,-11],[8,7,7])],(0,24)),
   bone("leg_left","root",[-6,6,3],[([-7,0,1],[3,7,4])],(35,0)),
   bone("leg_right","root",[6,6,3],[([4,0,1],[3,7,4])],(35,12)),
   bone("front_left_leg","root",[-6,6,-3],[([-7,0,-5],[3,7,4])],(47,0)),
   bone("front_right_leg","root",[6,6,-3],[([4,0,-5],[3,7,4])],(47,12))
  ]
 elif shape=="golem":
  bones += [
   bone("body","root",[0,11,0],[([-6,6,-4],[12,14,8])]),
   bone("head","body",[0,20,0],[([-5,19,-5],[10,8,10])],(0,24)),
   bone("arm_left","body",[-7,18,0],[([-10,4,-3],[4,13,6])],(30,0)),
   bone("arm_right","body",[7,18,0],[([6,4,-3],[4,13,6])],(44,0)),
   bone("leg_left","root",[-3,4,0],[([-5,0,-3],[4,7,6])],(30,27)),
   bone("leg_right","root",[3,4,0],[([1,0,-3],[4,7,6])],(44,27))
  ]
 elif shape=="flying":
  bones += [
   bone("body","root",[0,8,0],[([-4,4,-4],[8,9,8])]),
   bone("head","body",[0,13,-3],[([-4,11,-7],[8,7,5])],(0,22)),
   bone("wing_left","body",[-5,10,0],[([-14,9,-3],[10,1,7])],(30,0)),
   bone("wing_right","body",[5,10,0],[([4,9,-3],[10,1,7])],(30,14)),
   bone("leg_left","root",[-2,4,2],[([-3,0,2],[2,4,2])],(42,26)),
   bone("leg_right","root",[2,4,2],[([1,0,2],[2,4,2])],(50,26))
  ]
 elif shape=="plant":
  bones += [
   bone("body","root",[0,7,0],[([-3,1,-3],[6,13,6])]),
   bone("head","body",[0,16,0],[([-6,13,-5],[12,6,10])],(0,24)),
   bone("leaf_left","body",[-4,8,0],[([-11,7,-2],[8,1,5])],(32,0)),
   bone("leaf_right","body",[4,8,0],[([3,7,-2],[8,1,5])],(32,12)),
   bone("leg_left","root",[-2,3,0],[([-3,0,-2],[2,4,3])],(42,25)),
   bone("leg_right","root",[2,3,0],[([1,0,-2],[2,4,3])],(50,25))
  ]
 elif shape=="blob":
  bones += [
   bone("body","root",[0,8,0],[([-7,2,-6],[14,12,12])]),
   bone("head","body",[0,12,-3],[([-5,10,-7],[10,6,6])],(0,30)),
   bone("leg_left","root",[-4,3,0],[([-5,0,-3],[3,4,5])],(36,0)),
   bone("leg_right","root",[4,3,0],[([2,0,-3],[3,4,5])],(36,16))
  ]
 else:
  bones += [
   bone("body","root",[0,11,0],[([-5,5,-3],[10,13,6])]),
   bone("head","body",[0,19,0],[([-5,18,-4],[10,8,8])],(0,24)),
   bone("arm_left","body",[-6,17,0],[([-8,7,-2],[3,11,4])],(34,0)),
   bone("arm_right","body",[6,17,0],[([5,7,-2],[3,11,4])],(45,0)),
   bone("leg_left","root",[-3,5,0],[([-5,0,-3],[4,6,6])],(34,22)),
   bone("leg_right","root",[3,5,0],[([1,0,-3],[4,6,6])],(44,22))
  ]
 return {"format_version":"1.12.0","minecraft:geometry":[{
   "description":{"identifier":"geometry."+name,"texture_width":64,"texture_height":64,
                  "visible_bounds_width":3,"visible_bounds_height":3,"visible_bounds_offset":[0,1,0]},
   "bones":bones
 }]}
def anim(name,shape):
 resting={"animation_length":2.0,"loop":True,"bones":{
  "body":{"rotation":{"0.0":[0,0,0],"1.0":[2,0,0],"2.0":[0,0,0]}},
  "head":{"rotation":{"0.0":[0,-4,0],"1.0":[-2,4,0],"2.0":[0,-4,0]}}
 }}
 moving={"animation_length":1.0,"loop":True,"bones":{
  "leg_left":{"rotation":{"0.0":[17,0,0],"0.5":[-17,0,0],"1.0":[17,0,0]}},
  "leg_right":{"rotation":{"0.0":[-17,0,0],"0.5":[17,0,0],"1.0":[-17,0,0]}},
  "body":{"rotation":{"0.0":[0,0,0],"0.25":[2,0,0],"0.5":[0,0,0],"0.75":[-2,0,0],"1.0":[0,0,0]}}
 }}
 if shape in ("plant",):
  for key in ("leaf_left","leaf_right"):
   resting["bones"][key]={"rotation":{"0.0":[0,0,-7],"1.0":[0,0,7],"2.0":[0,0,-7]}}
 if shape=="flying":
  moving["bones"]["wing_left"]={"rotation":{"0.0":[0,0,-18],"0.5":[0,0,38],"1.0":[0,0,-18]}}
  moving["bones"]["wing_right"]={"rotation":{"0.0":[0,0,18],"0.5":[0,0,-38],"1.0":[0,0,18]}}
 action={"animation_length":0.5,"bones":{"head":{"rotation":{"0.0":[0,0,0],"0.25":[-18,0,0],"0.5":[0,0,0]}}}}
 return {"format_version":"1.8.0","animations":{"animation."+name+".idle":resting,"animation."+name+".walk":moving,"animation."+name+".action":action}}
def save(rel,data,kind):
 dest=ROOT/rel
 if dest.exists():return
 dest.parent.mkdir(parents=True,exist_ok=True)
 if isinstance(data,Image.Image):data.save(dest,format="PNG")
 else:dest.write_text(json.dumps(data,indent=2)+"\n",encoding="utf-8")
 OUTPUT.append((str(rel).replace("\\","/"),kind,sha256(dest.read_bytes()).hexdigest()))
for name,(shape,base,hi,glow) in MOBS.items():
 save(Path("textures/entity")/name/(name+".png"),image_skin(name,base,hi,glow),"entity_skin_uv64")
 save(Path("geo")/(name+".geo.json"),geometry(name,shape),"geckolib_geometry")
 save(Path("animations")/(name+".animation.json"),anim(name,shape),"geckolib_animations")
with Path("docs/assets_original_mobs.csv").open("w",newline="",encoding="utf-8") as f:
 writer=csv.writer(f);writer.writerow(["path","type","sha256","rights","review"])
 writer.writerows([(p,t,d,"original_MIT_The_Fict","functional_candidate_visual_review_needed") for p,t,d in OUTPUT])
print("MOBS",len(MOBS),"FILES",len(OUTPUT))
print("NAMES",",".join(MOBS))
