#!/usr/bin/env python3
"""Paint individual original UV maps for The Fict creatures.

Visual research: user-provided Dungeons (autorizado) texture atlases and
https://wikily.gg/minecraft-dungeons-2/mobs. Reference images never enter
the mod's distributed assets. Model geometry/UV coordinates remain unchanged.

No procedural colour noise. Each material is constructed with connected pixel
clusters, face-aware shading, eyes, anatomical features and limited highlights.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import json,shutil,hashlib,csv,math

ROOT=Path("src/main/resources/assets/thefict")
BACK=Path("docs/asset_backups/pre_dungeons_visual_pass")
REPORT=Path("docs/assets_dungeons_visual_pass.csv")
# Distinct material ramp: recess, midtone, highlights, accent and dark detail.
MOBS={
"wobble":   dict(ramp=["#114958","#167b84","#39b6a8","#b1f5cd","#d8fff1","#092f45"],style="gel"),
"prickle":  dict(ramp=["#392c63","#7068a3","#aaa5d4","#ddd8ef","#fa87cd","#3b2d5b"],style="thorn"),
"lootkin":  dict(ramp=["#54443f","#91755c","#c7ae7b","#f1d89e","#a3e0c5","#352b34"],style="treasure"),
"sentinel": dict(ramp=["#192938","#344959","#55868e","#a0c3b5","#f3b965","#1d242b"],style="sentinel"),
"sprout":   dict(ramp=["#194b3b","#39775c","#69ae83","#b1db9e","#a3f7db","#0d352e"],style="sprout"),
"bloombud": dict(ramp=["#5c4268","#976891","#cc90a9","#efc1c9","#fff0ca","#4b3159"],style="bloom"),
"fusefly":  dict(ramp=["#1e3549","#346175","#71a9a4","#b5ddae","#ffe28a","#213241"],style="fusefly"),
"hurler":   dict(ramp=["#38404c","#606f6b","#8f9c8e","#c5cbac","#63bfcf","#273042"],style="hurler"),
"roamroot": dict(ramp=["#2c3436","#4b554a","#718463","#adac88","#d4ccaa","#292b2c"],style="root"),
"tuner":    dict(ramp=["#28434c","#49757c","#7ba6a6","#c5dad3","#f1deb8","#183a46"],style="tuner")
}
def hexrgb(s):return tuple(bytes.fromhex(s[1:]))+(255,)
def box(d,r,col):
 x,y,w,h=r
 if w>0 and h>0:d.rectangle((x,y,x+w-1,y+h-1),fill=col)
def line(d,coords,col,width=1):
 if all(isinstance(v,int) for v in coords):d.line(coords,fill=col,width=width)
def dot(d,x,y,col,region):
 bx,by,bw,bh=region
 if bx<=x<bx+bw and by<=y<by+bh:d.point((x,y),fill=col)
def slash(d,r,col,slope=1):
 x,y,w,h=r
 if w<3 or h<3:return
 for i in range(1,min(4,max(2,h//3))):
  sx=x+(i*3)%(w-1);sy=y+(i*2)%(h-1)
  dot(d,sx,sy,col,r)
  dot(d,sx+1,sy+1 if slope>0 else sy-1,col,r)
def shade_face(d,rect,palette,face,kind):
 x,y,w,h=rect
 if w<1 or h<1:return
 s,base,light,pale,accent,deep=palette
 tone=base
 if face=="up":tone=light
 if face=="down":tone=s
 if face in ("west","east"):tone=base
 box(d,rect,tone)
 # Predictable clusters of material, never random sprinkling.
 if w>=4 and h>=4:
  if face in ("north","south","east","west"):
   # shadow at bottom/right, narrow top edge; light source above
   line(d,(x,y,x+w-2,y),light)
   line(d,(x+w-1,y+1,x+w-1,y+h-1),s)
   line(d,(x,y+h-1,x+w-2,y+h-1),s)
  elif face=="up":
   line(d,(x,y,x+w-1,y),pale)
 # region sizes used by faces are their correct box-UV dimensions
 if kind=="gel":
  if w>=5 and h>=4:
   box(d,(x+1,y+1,max(2,w//3),max(1,h//3)),pale)
   box(d,(x+max(1,w-3),y+max(1,h-3),2,2),light)
   if face in ("north","south"):line(d,(x+1,y+h-2,x+max(1,w//2),y+h-2),accent)
 if kind=="thorn":
  if w>=5 and h>=4:
   # diagonal smooth lavender bands and contained magenta spines
   for delta in range(1,w,5):
    dot(d,x+delta,y+1,pale,rect)
    dot(d,x+delta+1,y+2,light,rect)
   if face in ("up","north"):
    for xx in range(2,w-1,4):
     dot(d,x+xx,y+1,accent,rect)
     dot(d,x+xx-1,y+2,accent,rect)
 if kind=="treasure":
  if w>=4 and h>=4:
   line(d,(x+1,y+max(1,h//2),x+w-2,y+max(1,h//2)),accent)
   dot(d,x+w//2,y+max(1,h//2),pale,rect)
   if face=="up":box(d,(x+1,y+1,2,2),pale)
 if kind=="sentinel":
  if w>=5 and h>=5:
   box(d,(x+1,y+1,w-2,max(1,h//3)),s)
   line(d,(x+1,y+h-2,x+w-2,y+h-2),accent)
   # copper metallic trim, blue-green plate center
   if w>=8:box(d,(x+w//3,y+2,max(2,w//3),max(1,h-4)),light)
 if kind=="sprout":
  if w>=4 and h>=4:
   # leaf midrib and branching veins
   xx=x+w//2
   line(d,(xx,y+1,xx,y+h-2),s)
   for yy in (y+max(1,h//3),y+max(1,2*h//3)):
    dot(d,xx-1,yy,light,rect);dot(d,xx+1,yy,pale,rect)
   if face=="up":box(d,(x+w//2,y+h//2,1,1),accent)
 if kind=="bloom":
  if w>=5 and h>=5:
   # flower petals / collar broad connected color clusters
   box(d,(x+1,y+1,max(1,w-2),max(2,h//3)),light)
   box(d,(x+max(1,w//3),y+max(1,h//3),max(1,w//3),max(1,h//3)),pale)
   if face=="up":box(d,(x+w//2,y+h//2,1,1),accent)
 if kind=="fusefly":
  if w>=4 and h>=4:
   # wing membranes soft teal with amber capacitor spots
   box(d,(x+1,y+1,max(1,w-2),max(1,h-2)),light)
   if w>=6 and h>=5:
    box(d,(x+max(1,w//2-1),y+max(1,h//2-1),2,2),accent)
 if kind=="hurler":
  if w>=5 and h>=5:
   # Dungeons ranged Sifter armor and cyan throat marking
   line(d,(x+1,y+1,x+w-2,y+1),pale)
   box(d,(x+2,y+h//2,max(1,w-4),2),s)
   dot(d,x+w//2,y+max(1,h//2),accent,rect)
 if kind=="root":
  if w>=5 and h>=5:
   line(d,(x+1,y+1,x+1,y+h-2),s)
   line(d,(x+w//2,y+1,x+w//2,y+h-2),light)
   dot(d,x+w-2,y+2,pale,rect)
   # moss at top face, not diffuse noise
   if face=="up":box(d,(x+1,y+1,w-2,max(1,h//3)),accent)
 if kind=="tuner":
  if w>=5 and h>=4:
   # resonance patterned turquoise plates with pale horn accents
   box(d,(x+1,y+1,max(1,w-2),max(1,h//3)),light)
   dot(d,x+w//2,y+min(h-2,2),accent,rect)
   if face=="north" and w>=7:
    line(d,(x+2,y+h-2,x+w-3,y+h-2),pale)
def face_decoration(d,r,face,bone,palette,kind):
 x,y,w,h=r
 if w<=3 or h<=3:return
 s,base,light,pale,acc,deep=palette
 if bone=="head" and face=="north":
  # eyes are intentionally readable from in-game distance
  sep=max(1,w//4)
  lx=x+sep;rx=x+w-1-sep; ey=y+max(1,h//3)
  if kind in ("gel","sprout","fusefly"):
   for xx in (lx,rx):
    dot(d,xx,ey,deep,r)
    dot(d,xx,ey+1,pale,r)
  elif kind in ("thorn","treasure","bloom"):
   for xx in (lx,rx):
    dot(d,xx,ey,deep,r)
    dot(d,xx,ey+1,acc,r)
  else:
   for xx in (lx,rx):
    dot(d,xx,ey,acc,r)
    dot(d,xx,ey+1,deep,r)
  if h>=7 and w>=7:
   row=y+min(h-2,2*h//3)
   if kind=="gel":
    line(d,(x+max(1,w//3),row,x+w-max(2,w//3),row),deep)
   elif kind=="hurler":
    box(d,(x+max(1,w//3),row,max(1,w//3),2),acc)
   elif kind=="thorn":
    dot(d,x+w//2,row,acc,r)
   elif kind=="tuner":
    line(d,(x+w//3,row,x+w-w//3,row),s)
   else:
    line(d,(x+w//3,row,x+w-w//3,row),deep)
 if bone=="body" and face=="north" and w>=6 and h>=6:
  if kind=="sentinel":
   box(d,(x+w//3,y+2,max(2,w//3),max(2,h//2)),light)
   line(d,(x+w//3,y+h-2,x+2*w//3,y+h-2),acc)
  if kind=="tuner":
   # triple concentric nested square resonance glyph, no text
   cx=x+w//2;cy=y+h//2
   dot(d,cx,cy,pale,r)
   for dx,dy in ((-2,0),(2,0),(0,-2),(0,2)):
    dot(d,cx+dx,cy+dy,acc,r)
  if kind=="bloom":
   box(d,(x+w//3,y+h//3,max(2,w//3),max(2,h//3)),acc)
  if kind=="root":
   line(d,(x+w//3,y+1,x+w//2,y+h-2),s)
   line(d,(x+2*w//3,y+2,x+w//2,y+h-2),pale)
 if "wing" in bone and kind=="fusefly" and face in ("up","north"):
  line(d,(x+1,y+1,x+w-2,y+h-2),pale)
  line(d,(x+1,y+h-2,x+w-2,y+1),s)
 if "tendril" in bone and kind=="sprout" and face=="north":
  line(d,(x+w//2,y+1,x+w//2,y+h-2),pale)
 if "leg" in bone and kind=="thorn" and face=="north":
  dot(d,x+w//2,y+1,acc,r)
def cube_faces(c):
 u,v=map(int,c.get("uv",(0,0)))
 a,b,c0=[max(1,int(round(abs(z)))) for z in c.get("size",(0,0,0))]
 return [
 ("up",(u+c0,v,a,c0)),
 ("down",(u+c0+a,v,a,c0)),
 ("west",(u,v+c0,c0,b)),
 ("north",(u+c0,v+c0,a,b)),
 ("east",(u+c0+a,v+c0,c0,b)),
 ("south",(u+2*c0+a,v+c0,a,b))]
REPORT.parent.mkdir(parents=True,exist_ok=True)
BACK.mkdir(parents=True,exist_ok=True)
rows=[]
for name,profile in MOBS.items():
 p=ROOT/"textures/entity"/name/(name+".png")
 g=ROOT/"geo"/(name+".geo.json")
 if not p.exists() or not g.exists():continue
 with Image.open(p) as old:
  old=old.convert("RGBA")
  width,height=old.size
 geom=json.loads(g.read_text(encoding="utf8"))["minecraft:geometry"][0]
 width=geom["description"].get("texture_width",width)
 height=geom["description"].get("texture_height",height)
 new=Image.new("RGBA",(width,height),(0,0,0,0))
 draw=ImageDraw.Draw(new)
 pal=[hexrgb(color) for color in profile["ramp"]]
 touched=[]
 for b in geom["bones"]:
  for cube in b.get("cubes",[]):
   for face,r in cube_faces(cube):
    x,y,w,h=r
    if x<0 or y<0 or x+w>width or y+h>height:continue
    shade_face(draw,r,pal,face,profile["style"])
    face_decoration(draw,r,face,b["name"],pal,profile["style"])
    touched.append((b["name"],face,r))
 # Backup per-file, never touch Mielon's 3rd-party skin.
 backup=BACK/p.relative_to(ROOT)
 backup.parent.mkdir(parents=True,exist_ok=True)
 if not backup.exists():shutil.copy2(p,backup)
 sourcehash=hashlib.sha256(p.read_bytes()).hexdigest()
 new.save(p,format="PNG")
 # All opaque occupied atlas texels; no hidden alpha holes where geometry expects color.
 for bone,face,(x,y,w,h) in touched:
  if any(new.getpixel((xx,yy))[3]==0 for yy in range(y,y+h) for xx in range(x,x+w)):
   raise RuntimeError(f"Atlas hole {name} {bone} {face}")
 rows.append((name,sourcehash,hashlib.sha256(p.read_bytes()).hexdigest(),len(touched),f"{width}x{height}",profile["style"]))
with REPORT.open("w",newline="",encoding="utf-8") as f:
 wr=csv.writer(f);wr.writerow(["mob","sha256_before","sha256_after","uv_faces","dimensions","material"]);wr.writerows(rows)
print("UV_SKINS_REPAINTED",len(rows),"FACES",sum(r[3] for r in rows),"BACKUPS",BACK.as_posix())
