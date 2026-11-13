import json,struct
from pathlib import Path
root=Path('Dungeons (autorizado)')
cases=[
('lootkin','Friendlies (texturas talvez)/Crawler-Chestfinder/SK_Crawler-ChestFinder.glb'),
('prickle','Friendlies (texturas talvez)/Puke/SK_Prickle.glb'),
('tuner','Friendlies (texturas talvez)/SingingBean/SK_SingingBean.glb'),
('wobble','Friendlies (texturas talvez)/PogoFrog/SK_Wobble.glb'),
('sentinel','Enemies (texturas talvez)/Sentinels/CrestedSentinel/SK_CrestedSentinel.glb'),
('sprout','Enemies (texturas talvez)/Sentinels/FloatySentinel/SK_FloatySentinel.glb'),
('fusefly','Enemies (texturas talvez)/Pufflet/SK_Pufflet.glb'),
('hurler','Enemies (texturas talvez)/Bonker/SK_Bonker.glb'),
('roamroot','Enemies (texturas talvez)/WellspringRangedFella/SK_WellspringRanged.glb')]
for n,p in cases:
 path=root/p
 with open(path,'rb') as f:
  b=f.read()
 j=json.loads(b[20:20+struct.unpack_from('<I',b,12)[0]])
 print(n,'vertices/accessors',len(j.get('accessors',[])),'meshes',len(j.get('meshes',[])),'primitives',sum(len(m['primitives']) for m in j.get('meshes',[])),'skins',len(j.get('skins',[])),'joints',sum(len(s['joints']) for s in j.get('skins',[])),'nodes',len(j.get('nodes',[])),'anims',len(j.get('animations',[])))
 print('mesh_attrs',[list(pr['attributes']) for m in j.get('meshes',[]) for pr in m['primitives']][:2])
 print('roots',j.get('scenes',[])[0].get('nodes',[]) if j.get('scenes') else [])
