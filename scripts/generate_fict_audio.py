#!/usr/bin/env python3
"""Generate original Minecraft-ready OGG (Vorbis) events, not MCD2 ripped audio.
Sound assets are unique original placeholders for in-game iteration.
"""
from pathlib import Path
from hashlib import sha256
import csv, json, zlib, math
import numpy as np
import soundfile as sf
ROOT=Path("src/main/resources/assets/thefict")
DEST=ROOT/"sounds"
DEST.mkdir(parents=True,exist_ok=True)
SAMPLE=22050
MOBS=("singer","echo_golem","blub","sifter","nester","nuzzle","pollinator",
      "scavenger","seedling","slabber","stalker","lootkin","prickle","tuner",
      "wobble","sentinel","sprout","bloombud","fusefly","hurler","roamroot")
EVENTS=("ambient","hurt","death","step")
EXTRA=("sing",)  # Singer's unique, non-canonical tune-like pulse.
files=[]
keys={}
def gen(name,event,duration):
 seed=zlib.crc32((name+"/"+event).encode())
 r=np.random.default_rng(seed)
 t=np.arange(int(duration*SAMPLE),dtype=np.float64)/SAMPLE
 freq=100+(seed%290)
 if event=="ambient":
  f=freq*(1+0.012*np.sin(2*math.pi*5.0*t))
  a=(0.28*np.sin(2*math.pi*f*t)+.17*np.sin(2*math.pi*(1.51*f)*t)+.10*np.sin(2*math.pi*(0.55*f)*t))
  a+=0.09*r.normal(size=len(t))
 elif event=="step":
  z=r.normal(size=len(t))
  z=np.convolve(z,[0.1,0.2,0.4,0.2,0.1],mode="same")
  a=(0.6*np.sin(2*math.pi*65*t)*np.exp(-t*15)+.15*z)*np.exp(-t*7)
 elif event=="hurt":
  f=freq*(1.0+0.2*np.exp(-t*12))
  a=np.sin(2*math.pi*f*t)*(.45+.15*np.sin(2*math.pi*17*t))+0.07*r.normal(size=len(t))
 elif event=="death":
  f=freq*np.maximum(.2,1-0.85*t/max(duration,0.01))
  a=.44*np.sin(2*math.pi*f*t)+.17*np.sin(2*math.pi*0.43*f*t)+.05*r.normal(size=len(t))
 elif event=="sing":
  # Original harmonics and cadences, NOT the melody of Dungeons II.
  notes=(196.,233.08,349.23,277.18)
  a=np.zeros_like(t)
  for i,f in enumerate(notes):
   wt=np.clip(1-np.abs(t-(i+.5)*duration/4)/(duration/4),0,1)
   a+=.32*wt*np.sin(2*math.pi*f*t)+.13*wt*np.sin(2*math.pi*2*f*t)
 else: # Portal/Ichor
  a=.35*np.sin(2*math.pi*freq*(1+.1*t)*t)+.15*r.normal(size=len(t))
 fade=min(round(.06*SAMPLE),max(1,len(t)//10))
 env=np.ones(len(t))
 if fade>0:env[:fade]=np.linspace(0,1,fade);env[-fade:]=np.linspace(1,0,fade)
 # Wide differences by creature, but keep volume safe.
 a=np.clip(a*env,-1,1).astype(np.float32)
 return a
def store(rel,a,label):
 target=DEST/rel
 if target.exists():return
 target.parent.mkdir(parents=True,exist_ok=True)
 sf.write(target,a,SAMPLE,format="OGG",subtype="VORBIS")
 files.append((str(target.relative_to(ROOT)).replace("\\","/"),sha256(target.read_bytes()).hexdigest(),label))
def sound_key(k,entry_list,subtitle):
 if k not in keys:
  keys[k]={"sounds":[{"name":f"thefict:{s}"} for s in entry_list],"subtitle":subtitle}
for mob in MOBS:
 for event in EVENTS:
  dur={"ambient":0.95,"hurt":0.28,"death":0.62,"step":0.15}[event]
  sample=gen(mob,event,dur)
  # Shift each species timbre to prevent identical noise envelopes.
  path=f"entity/{mob}/{event}.ogg"
  store(path,sample,"generated_mob_"+event)
  sound_key(f"entity.{mob}.{event}",[path[:-4]],f"subtitles.thefict.entity.{mob}.{event}")
if True:
 track="entity/singer/sing_original.ogg"
 store(track,gen("singer","sing",2.1),"original_singer_chime")
 sound_key("entity.singer.sing",[track[:-4]],"subtitles.thefict.entity.singer.sing")
for event,dur in (("ichor_bubble",0.34),("ichor_flow",0.75),("ichor_burn",0.7),
                  ("soul_block_remove",0.8),("soul_block_restore",0.8),
                  ("portal_hum",1.25),("portal_close_original",0.9)):
 track=f"ambient/{event}.ogg"
 store(track,gen(event,"other",dur),"original_environment_event")
 sound_key("ambient."+event,[track[:-4]],"subtitles.thefict.ambient."+event)
for region,base in (("singers_meadow",92),("humbler_huskland",77),("lullaby_hills",107)):
 r=np.random.default_rng(zlib.crc32(region.encode()))
 dur=18.0;t=np.arange(int(dur*SAMPLE),dtype=np.float64)/SAMPLE
 hum=np.zeros_like(t)
 for i,ratio in enumerate((1,1.502,2.248,.747)):
  f=base*ratio
  phase=2*math.pi*f*t+.9*np.sin(2*math.pi*(.014+i*.003)*t)
  hum+= (.13/(i+1))*np.sin(phase)
 # Gentle low-frequency ambient haze with seamless fade; no copyrighted melody.
 noise=r.normal(0,.018,size=len(t))
 for off in (1,2,4,8,16):
  noise=(noise+np.roll(noise,off))*.5
 hum=hum+noise
 ramp=np.minimum(1.0,np.minimum(t, dur-t)/.75)
 hum=(hum*ramp).astype(np.float32)
 path=f"music/{region}_ambient_original.ogg"
 store(path,hum,"original_ambient_composition")
 sound_key("music."+region,[path[:-4]],f"subtitles.thefict.music.{region}")
# Extend the 10 OGG portal/note entries already present.
soundfile=ROOT/"sounds.json"
obj=json.loads(soundfile.read_text(encoding="utf-8")) if soundfile.exists() else {}
for k,v in keys.items():
 if k not in obj:obj[k]=v
soundfile.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
with Path("docs/assets_original_audio.csv").open("w",encoding="utf-8",newline="") as f:
 writer=csv.writer(f);writer.writerow(["path","sha256","origin","rights"]);writer.writerows([(p,h,l,"original_The_Fict_MIT") for p,h,l in files])
print("SOUNDS_GENERATED",len(files),"SOUND_EVENTS_IN_JSON",len(obj))
