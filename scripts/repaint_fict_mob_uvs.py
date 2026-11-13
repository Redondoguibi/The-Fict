#!/usr/bin/env python3
"""Repaint only 10 The Fict-created 64x64 mob UV textures with actual cube-face art.

Reads each Bedrock/GeckoLib .geo.json; paints the six unfolded cube faces so
art aligns to model geometry. No MCD2 assets/pixels are reused. This is a
reference-informed original texture pass and STILL requires in-game visual QA.
"""
from PIL import Image,ImageDraw
from pathlib import Path
import random,zlib,json,csv,hashlib,math
R=Path("src/main/resources/assets/thefict")
# No Trill here: it's a particle effect, not a model.
PALETTES={
 "lootkin":("#322b36","#6f5960","#c2a58a","#e6ca9b","fur"),
 "prickle":("#5c4250","#b48487","#d7b7ad","#f1d9b5","spines"),
 "wobble":("#195b71","#3b9bb9","#81dce1","#d0f5e9","gel"),
 "sentinel":("#3b4855","#68828d","#9db5b6","#e6cab0","sculk"),
 "sprout":("#184e48","#467e62","#77b68b","#cae8b8","plant"),
 "bloombud":("#4e4866","#986a97","#d59cb1","#f7d2b2","bloom"),
 "fusefly":("#3f5061","#658da1","#c5bb79","#ffe9a6","glow"),
 "hurler":("#3f3657","#675b85","#8ca2b5","#7fd6ee","mouth"),
 "roamroot":("#493e41","#75645d","#a2947d","#c6b39c","root"),
 "tuner":("#4d5058","#7e7d80","#b0b3a8","#e6dcc0","resonant")
}
def RGB(h):return tuple(bytes.fromhex(h[1:]))
def clamp(v):return max(0,min(255,int(v)))
def shade(c,fac):return tuple(clamp(x*fac) for x in c)+(255,)
def rect(d,x,y,w,h,fill):
 if w<=0 or h<=0:return
 d.rectangle((int(x),int(y),int(x+w-1),int(y+h-1)),fill=fill)
def face_paint(draw,x,y,w,h,base,light,shadow,acc,r,kind,bone,face):
 if w<=0 or h<=0:return
 # Deliberate, edge-aware voxel shading rather than raw random pixel noise.
 q=1.08 if face=='top' else .73 if face=='bottom' else .86 if face in ('west','east') else 1.
 col=shade(base,q)
 rect(draw,x,y,w,h,col)
 for i in range(max(1,int(w*h*.11))):
  px=int(x+r.randrange(max(1,int(w))))
  py=int(y+r.randrange(max(1,int(h))))
  # Tiny material imperfections, avoid noise filling entire UV.
  tint=shade(light,1 if i%3 else .85) if i%4 else shade(shadow,.95)
  draw.point((px,py),fill=tint)
 if kind in ('root','plant','bloom','spines'):
  # subtle vertical root/fiber/leaf segmentation
  for nx in range(1,max(1,int(w)),3):
   xx=int(x+nx)
   draw.line((xx,int(y),xx,int(y+h-1)),fill=shade(shadow,.72),width=1)
 if kind=='resonant':
  if w>=4 and h>=4:
   draw.rectangle((int(x+1),int(y+1),int(x+w-2),int(y+h-2)),outline=shade(acc,.9))
 if kind=='sculk':
  if w>=5 and h>=5:
   draw.line((int(x+1),int(y+h-2),int(x+w//2),int(y+1)),fill=shade(acc,.78))
 if kind=='gel' and w>=3 and h>=3:
  draw.line((int(x+1),int(y+1),int(x+w-2),int(y+1)),fill=shade(acc,.9))
 if face=='north' and ('head' in bone or bone=='body' and kind=='gel'):
  # symmetrical readable eyes that land on the front of the cube.
  if w>=6 and h>=5:
   yy=int(y+max(1,h//3))
   l=int(x+max(1,w//3-1));rr=int(x+w-max(2,w//3))
   draw.point((l,yy),fill=shade(acc,1.12))
   draw.point((rr,yy),fill=shade(acc,1.12))
  if kind in ('mouth','resonant','gel') and w>=6 and h>=6:
   my=int(y+h*.67)
   draw.line((int(x+w*.35),my,int(x+w*.64),my),fill=shade(shadow,.48),width=1)
 if kind=='spines' and face in ('top','north') and w>=4:
  for j in range(1,int(w),3):
   draw.point((int(x+j),int(y+1)),fill=shade(acc,1.08))
 if kind=='bloom' and face=='top' and w>=4 and h>=4:
  cx=int(x+w//2);cy=int(y+h//2)
  for dx,dy in ((-2,0),(2,0),(0,-2),(0,2)):
   draw.point((cx+dx,cy+dy),fill=shade(acc,1.1))
def generate(name,info):
 base,light,mid,glow,kind=info
 C=[RGB(x) for x in (base,light,mid,glow)]
 r=random.Random(zlib.crc32((name+'-uv-v2').encode()))
 geom=json.loads((R/'geo'/f'{name}.geo.json').read_text(encoding='utf8'))
 b=geom['minecraft:geometry'][0]['bones']
 canvas=Image.new("RGBA",(64,64),(0,0,0,0))
 d=ImageDraw.Draw(canvas)
 count=0
 for bone in b:
  bn=bone['name']
  for cube in bone.get("cubes",[]):
   uv=cube.get("uv");size=cube.get("size")
   if not isinstance(uv,list) or not isinstance(size,list) or len(uv)<2 or len(size)<3:continue
   sx,sy,sz=[int(round(abs(n))) for n in size]
   if sx==0 or sy==0 or sz==0:
    # zero-thickness plane geometry uses front area with adapted painting
    sx=max(1,sx);sy=max(1,sy);sz=max(1,sz)
   x,y=map(int,uv)
   if any(key in bn for key in ('leg','arm','wing','leaf')):
    head_base=C[1];light_color=C[2];dark_color=C[0]
   elif 'head' in bn:
    head_base=C[2];light_color=C[3];dark_color=C[0]
   else:
    head_base=C[1];light_color=C[2];dark_color=C[0]
   # Texture layout Bedrock cube UV: west,north,east,south plus top,bottom.
   faces=[
    ('top',x+sz,y,sx,sz),
    ('bottom',x+sz+sx,y,sx,sz),
    ('west',x,y+sz,sz,sy),
    ('north',x+sz,y+sz,sx,sy),
    ('east',x+sz+sx,y+sz,sz,sy),
    ('south',x+sx+2*sz,y+sz,sx,sy)
   ]
   for face,fx,fy,fw,fh in faces:
    if fx<0 or fy<0 or fx+fw>64 or fy+fh>64:continue
    face_paint(d,fx,fy,fw,fh,head_base,light_color,dark_color,C[3],r,kind,bn,face)
    count+=1
 out=R/'textures/entity'/name/(name+'.png')
 if not out.exists():return None
 old=hashlib.sha256(out.read_bytes()).hexdigest()
 canvas.save(out)
 new=hashlib.sha256(out.read_bytes()).hexdigest()
 return (name,old,new,count)
rows=[]
for name,info in PALETTES.items():
 if (R/'geo'/f'{name}.geo.json').exists():
  row=generate(name,info)
  if row:rows.append(row)
with Path('docs/assets_mob_uv_refinement.csv').open('w',newline='',encoding='utf8') as f:
 wr=csv.writer(f);wr.writerow(['species','sha256_old','sha256_new','faces_painted']);wr.writerows(rows)
print('IMPROVED_UV_SKINS',len(rows),'FACES',sum(row[3] for row in rows))
