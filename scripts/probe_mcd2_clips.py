import json,struct
from pathlib import Path
root=Path('Dungeons (autorizado)')
cases=[
('lootkin','Friendlies (texturas talvez)/Crawler-Chestfinder'),
('prickle','Friendlies (texturas talvez)/Puke'),
('tuner','Friendlies (texturas talvez)/SingingBean'),
('wobble','Friendlies (texturas talvez)/PogoFrog'),
('sentinel','Enemies (texturas talvez)/Sentinels/CrestedSentinel'),
('sprout','Enemies (texturas talvez)/Sentinels/FloatySentinel'),
('fusefly','Enemies (texturas talvez)/Pufflet'),
('hurler','Enemies (texturas talvez)/Bonker'),
('roamroot','Enemies (texturas talvez)/WellspringRangedFella')]
for n,p in cases:
 path=root/p
 candidates=list(path.rglob('*.glb'))
 print('\n',n,'COUNT',len(candidates))
 for f in candidates[:60]:
  try:
   with open(f,'rb') as h:
    b=h.read()
   j=json.loads(b[20:20+struct.unpack_from('<I',b,12)[0]])
   ani=j.get('animations',[])
   if ani:
    print(f.relative_to(path), 'anim',len(ani), 'channels',len(ani[0]['channels']), 'nodes',len(j.get('nodes',[])), 'meshes',len(j.get('meshes',[])))
  except Exception as e:print(type(e).__name__,str(e)[:80])
