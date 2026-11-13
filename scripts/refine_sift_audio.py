#!/usr/bin/env python3
"""Refine ONLY three original The Fict biome ambience tracks.
No recordings or melody from Minecraft Dungeons II are copied.
Loop-capable low-volume atmospheric sound design intended for in-game review.
"""
from pathlib import Path
import numpy as np
import soundfile as sf
import hashlib, csv, zlib, os
ROOT=Path("src/main/resources/assets/thefict/sounds/music")
ROOT.mkdir(parents=True,exist_ok=True)
SAMPLE=16000
LENGTH=10.0
# Each region has naturalistic texture + slow resonance, not a recognizable melody.
PROFILES={
 "singers_meadow":dict(fund=94.0,wind=0.012,water=.016,flutter=.052,chime=.040),
 "humbler_huskland":dict(fund=52.0,wind=0.050,water=.004,flutter=.010,chime=.007),
 "lullaby_hills":dict(fund=71.0,wind=0.027,water=.044,flutter=.012,chime=.022)
}
def noise_band(r,t,rate):
 count=max(5,int(LENGTH*rate))
 knots=r.standard_normal(count)
 x=np.linspace(0,LENGTH,count)
 return np.interp(t,x,knots)
def file_sound(name,p):
 r=np.random.default_rng(zlib.crc32(name.encode()))
 t=np.arange(round(SAMPLE*LENGTH))/SAMPLE
 # Noise-driven filtering, slow wind gusts and distant water-like brush.
 gust=noise_band(r,t,.35)
 breezy=np.tanh(.7*gust+.4*np.sin(t*.25))*.5+.5
 wind=noise_band(r,t,48.0)*breezy
 water=noise_band(r,t,175.0)*(.5+.5*np.sin(t*.4))
 # Chime drone based on non-tonal inharmonic partials and breathing envelopes.
 drone=np.zeros_like(t,dtype=np.float64)
 for partial,amp in ((1.0,.035),(1.422,.012),(2.329,.008),(3.13,.004)):
  phase=2*np.pi*p['fund']*partial*t+0.8*np.sin(t*.17+partial*2)
  drone+=amp*np.sin(phase)
 # Subtle, unpredictable non-melodic clicks/creature-like flutter.
 chirps=np.zeros_like(t)
 times=np.sort(r.uniform(0,LENGTH,18 if name=='singers_meadow' else 8))
 for idx,start in enumerate(times):
  n=int(.18*SAMPLE);a=int(start*SAMPLE);b=min(len(t),a+n)
  tt=np.arange(b-a)/SAMPLE
  f0=(650 if name=='singers_meadow' else 310 if name=='humbler_huskland' else 410)+r.uniform(-80,80)
  chirps[a:b]+=.12*np.sin(2*np.pi*(f0*tt+270*tt*tt))*np.sin(np.pi*tt/.18)**2
 # Loop crossfade via taper; maintain silent seam.
 fade=np.minimum(1,np.minimum(t,LENGTH-t)/1.2)
 s=(drone*0.65+wind*p['wind']+water*p['water']+chirps*p['flutter']*.6)*fade
 s=np.tanh(s*1.4).astype("float32")
 return s
entries=[]
for name,p in PROFILES.items():
 if os.environ.get('SIFT_BIOME') and name != os.environ['SIFT_BIOME']:continue
 target=ROOT/f"{name}_ambient_original.ogg"
 if not target.exists():continue
 old=hashlib.sha256(target.read_bytes()).hexdigest()
 sound=file_sound(name,p)
 temp=target.with_suffix(".ogg.tmp")
 sf.write(temp,sound,SAMPLE,format="OGG",subtype="VORBIS")
 if sf.info(temp).frames<=0:raise RuntimeError("empty rendered audio")
 os.replace(temp,target)
 h=hashlib.sha256(target.read_bytes()).hexdigest()
 entries.append((str(target),"10s",old,h))
with Path("docs/assets_audio_refinement.csv").open("w",newline="",encoding="utf8") as f:
 w=csv.writer(f);w.writerow(["path","duration","sha256_before","sha256_after"]);w.writerows(entries)
print("AMBIENT_TRACKS_REFINED",len(entries))
