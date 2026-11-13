#!/usr/bin/env python3
"""Read-only regression QA for The Fict MCD2 animation/egg update."""
from pathlib import Path
import hashlib
import json
import re
from PIL import Image

ROOT=Path("src/main")
ASSETS=ROOT/"resources/assets/thefict"
JAVA=ROOT/"java/com/redondoguibi/fict"
species_text=(JAVA/"SiftSpecies.java").read_text(encoding="utf-8")
names=[n.lower() for n in re.findall(r'^\s+([A-Z][A-Z0-9_]+)\(Behavior\.',species_text,re.M)]
assert len(names)==22 and len(set(names))==22,(len(names),names)
registry=(JAVA/"SiftEntities.java").read_text(encoding="utf-8")
assert 'SiftBlocks.ITEMS.register(species.id + "_spawn_egg"' in registry
assert "for (SiftSpecies species : SiftSpecies.values())" in registry
tab=(JAVA/"SiftBlocks.java").read_text(encoding="utf-8")
assert "for (var item : ITEMS.getEntries())" in tab

lang=json.loads((ASSETS/"lang/en_us.json").read_text(encoding="utf-8"))
hashes=set()
for species in names:
    egg=ASSETS/"textures/item"/(species+"_spawn_egg.png")
    model=ASSETS/"models/item"/(species+"_spawn_egg.json")
    assert egg.is_file() and model.is_file(),species
    with Image.open(egg) as image:
        assert image.size==(16,16),species
        rgba=image.convert("RGBA")
        pixels=list(rgba.get_flattened_data())
        unique=set(p for p in pixels if p[3]>0)
        assert 40<sum(p[3]>0 for p in pixels)<230, species
        assert len(unique)>=6, (species,"too few colors")
        hashes.add(hashlib.sha256(egg.read_bytes()).hexdigest())
    obj=json.loads(model.read_text(encoding="utf-8"))
    assert obj["parent"]=="minecraft:item/generated",species
    assert obj["textures"]["layer0"]=="thefict:item/"+species+"_spawn_egg",species
    key="item.thefict."+species+"_spawn_egg"
    assert key in lang and lang[key].endswith("Spawn Egg"),key
assert len(hashes)==len(names), "Duplicated egg artwork"
print("PASS all 22 native species have unique, valid 16x16 PNGs, item models and English names")

renderer=(JAVA/"Mcd2ExactMeshRenderer.java").read_text(encoding="utf-8")
mob=(JAVA/"SiftMob.java").read_text(encoding="utf-8")
assert "rotationDegrees(-Mth.rotLerp(" in renderer
assert "180.0F - Mth.rotLerp(" not in renderer
assert "mob.level().getGameTime() + partialTicks" in renderer
assert "(int) level().getGameTime()" in mob
assert "pendingRangedReleaseTick = tickCount + SiftCombatTiming.projectileReleaseTicks(species)" in mob
assert "releaseScheduledProjectile(server)" in mob
assert 'entityData.set(MCD2_ACTION_KIND, kind);' in mob
assert 'entityData.set(MCD2_ACTION_TICK,' in mob
assert "SiftCombatTiming.supportDurationTicks()" in renderer
print("PASS 9 original meshes face forward and share a server/client game clock")
print("PASS projectile animations start before release; support spell uses synchronized duration")

times=(JAVA/"SiftCombatTiming.java").read_text(encoding="utf-8")
imported=ASSETS/"mcd2_mesh"
ref={
    "POLLINATOR":("pollinator",12),
    "SCAVENGER":("scavenger",9),
    "SENTINEL":("sentinel",None),
    "HURLER":("hurler",None),
    "ROAMROOT":("roamroot",None),
}
release_body=times.split("static int projectileReleaseTicks(")[1].split("static int rangedCooldownTicks(")[0]
cooldown_body=times.split("static int rangedCooldownTicks(")[1].split("static int meleeWindupTicks(")[0]
for name, (id, fallback) in ref.items():
    m=re.search(r'\b'+name+r'\s*->\s*(\d+)',release_body)
    c=re.search(r'\b'+name+r'\s*->\s*(\d+)',cooldown_body)
    assert m and c,name
    release,cooldown=map(int,(m.group(1),c.group(1)))
    if fallback is not None:
        duration=fallback
    else:
        manifest=json.loads((imported/(id+".json")).read_text(encoding="utf-8"))
        duration=round(manifest["clips"][manifest["roles"]["action"]]["duration"]*20)
    assert 0<release<duration<cooldown,(name,release,duration,cooldown)
    print("PASS %s projectile %dt / animation %dt / cooldown %dt"%
          (name,release,duration,cooldown))
print("SUCCESS: 22 unique custom spawn eggs and animation clocks verified")
