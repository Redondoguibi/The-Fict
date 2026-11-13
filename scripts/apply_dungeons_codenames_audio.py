#!/usr/bin/env python3
"""Complete codename-based Dungeons audio import. Uses only local authorized files.

Apply AFTER sync_authorized_dungeons_audio.py. An exact in-game codename identifies
the species; do not synthesize replacements or substitute unrelated creature audio.
"""
from __future__ import annotations
from pathlib import Path
from collections import Counter
import csv,fnmatch,hashlib,json,shutil,zipfile
import soundfile as sf

ROOT=Path(__file__).resolve().parent.parent
ASSETS=ROOT/"src/main/resources/assets/thefict"
SOUNDS=ASSETS/"sounds"
DOCS=ROOT/"docs"
SRC=next((p for p in (ROOT/"Dungeons (autorizado)").iterdir() if p.is_dir() and p.name.startswith("Mobs")),None)
if SRC is None: raise RuntimeError("No authorized audio folder")
SOUNDS_JSON=ASSETS/"sounds.json"
EVENTS=json.loads(SOUNDS_JSON.read_text(encoding="utf-8"))
manifest_path=DOCS/"assets_dungeons_audio_import.csv"
with manifest_path.open(newline="",encoding="utf-8") as file:
    existing=list(csv.DictReader(file))
JEL="Mob_Unkillable/JellyBunny"
CAR="Mob_Unkillable/Caretaker"
WILD="Mob_Hostile/MobType1/WildSentinel"
GRO="Mob_Hostile/MobType1/GrooblerSentinel"
BABY="Mob_Hostile/MobType1/BabySentinel"
MELEE="Mob_Hostile/MobType1/ScavengerMelee"
RANGED="Mob_Hostile/MobType1/ScavengerRanged"
PUFF="Mob_Hostile/MobType1/Pufflet"
BONK="Mob_Hostile/MobType1/Bonker"
FLOAT="Mob_Hostile/MobType1/FlyingSentinel"
WMELEE="Mob_Hostile/MobType1/WellspringMelee"
WRANGED="Mob_Hostile/MobType1/WellspringRangedMob"
# (mod species, event, authorized folder, exact filename glob, max variations)
RULES=[
 ("singer","ambient","Mob_Unkillable/HealthyWarden","sfx_mob_healthyWarden_idle.ogg",1),
 ("singer","sing","Mob_Unkillable/HealthyWarden","sfx_mob_healthyWarden_idle.ogg",1),
 ("echo_golem","ambient",CAR,"sfx_mob_caretaker_voice-*.ogg",6),
 ("echo_golem","hurt",CAR,"sfx_mob_caretaker_scaredVoice-*.ogg",2),
 ("echo_golem","death",CAR,"sfx_mob_caretaker_deactivate.ogg",1),
 ("echo_golem","step",CAR,"sfx_mob_caretaker_footstep-*.ogg",5),
 ("blub","ambient",JEL,"mob_passive_jellyBunny_idle_*.ogg",5),
 ("blub_meadows","ambient",JEL,"mob_passive_jellyBunnyMeadow_idle_*.ogg",5),
 ("blub_carapace","ambient",JEL,"mob_passive_jellyBunnyCarapace_idle_*.ogg",5),
 ("nester","ambient",WILD,"Play_sfx_mob_WildSentinel_Idle_*.ogg",3),
 ("nester","hurt",WILD,"Play_sfx_mob_WildSentinel_hurt_*.ogg",3),
 ("nester","death",WILD,"Play_sfx_mob_WildSentinel_Death_*.ogg",3),
 ("nester","step",WILD,"Play_sfx_mob_WildSentinel_step_*.ogg",6),
 ("nuzzle","ambient","Mob_Unkillable/Herd","mob_herd_idle_*.ogg",4),
 ("nuzzle","hurt","Mob_Unkillable/Herd","mob_herd_hurt_*.ogg",4),
 ("nuzzle","death","Mob_Unkillable/Herd","mob_herd_death_*.ogg",2),
 ("nuzzle","step","Mob_Unkillable/Herd","mob_herd_footstep_*.ogg",4),
 ("pollinator","ambient",GRO,"sfx_mob_GrooblerSentinel_idle_*.ogg",3),
 ("pollinator","hurt",GRO,"sfx_mob_GrooblerSentinel_hurt_*.ogg",3),
 ("pollinator","death",GRO,"sfx_mob_GrooblerSentinel_death*.ogg",2),
 ("pollinator","step",GRO,"sfx_mob_GrooblerSentinel_walk_step_*.ogg",6),
 ("scavenger","step",RANGED,"sfx_Mob_ScavengerRanged_movement_*.ogg",2),
 ("seedling","ambient",BABY,"Play_sfx_mob_BabySentinel_Idle_*.ogg",3),
 ("seedling","hurt",BABY,"sfx_mob_BabySentinel_hurt_*.ogg",3),
 ("seedling","death",BABY,"sfx_mob_BabySentinel_death_*.ogg",3),
 ("seedling","step",BABY,"Play_sfx_mob_BabySentinel_Run_step_*.ogg",5),
 ("slabber","ambient","Mob_Unkillable/Camo","mob_camo_idle_*.ogg",3),
 ("slabber","hurt","Mob_Unkillable/Camo","mob_camo_hurt_*.ogg",3),
 ("slabber","step","Mob_Unkillable/Camo","mob_camo_fs_*.ogg",4),
 ("stalker","ambient",MELEE,"sfx_Mob_ScavengerMelee_idle2_*.ogg",3),
 ("stalker","hurt",MELEE,"sfx_Mob_ScavengerMelee_hurt2_*.ogg",3),
 ("stalker","death",MELEE,"sfx_Mob_ScavengerMelee_death_*.ogg",2),
 ("stalker","step",MELEE,"sfx_Mob_ScavengerMelee_step_*.ogg",5),
 ("lootkin","ambient","Mob_Unkillable/ChestFinder","mob_chestFinder_idle_*.ogg",3),
 ("lootkin","hurt","Mob_Unkillable/ChestFinder","mob_chestFinder_hurt_*.ogg",2),
 ("lootkin","death","Mob_Unkillable/ChestFinder","mob_chestFinder_death_*.ogg",2),
 ("lootkin","step","Mob_Unkillable/ChestFinder","sfx_mob_goatStep-*.ogg",4),
 ("prickle","step","Mob_Companion/Prickle","mob_prickle_movement.ogg",1),
 ("tuner","ambient","Mob_Unkillable/SingingBean","sfx_mob_singingBean_sing_*.ogg",5),
 ("tuner","step","Mob_Unkillable/SingingBean","sfx_mob_singingBean_run_step-*.ogg",5),
 ("sprout","ambient",FLOAT,"Play_sfx_mob_FlyingSentinel_Idle_*.ogg",3),
 ("sprout","hurt",FLOAT,"Play_sfx_mob_FlyingSentinel_Hurt_*.ogg",3),
 ("sprout","death",FLOAT,"Play_sfx_mob_FlyingSentinel_Death_*.ogg",3),
 ("sprout","step",FLOAT,"Play_sfx_mob_FlyingSentinel_Walk_*.ogg",3),
 ("bloombud","ambient",WMELEE,"sfx_mob_wellspringMelee_idle_*.ogg",3),
 ("bloombud","hurt",WMELEE,"sfx_mob_wellspringMelee_hurt_*.ogg",3),
 ("bloombud","death",WMELEE,"sfx_mob_wellspringMelee_death_*.ogg",3),
 ("bloombud","step",WMELEE,"sfx_mob_wellspringMelee_step_*.ogg",6),
 ("fusefly","ambient",PUFF,"sfx_mob_pufflet_idle-*.ogg",3),
 ("fusefly","hurt",PUFF,"sfx_mob_pufflet_hurt_stage1.ogg",1),
 ("fusefly","death",PUFF,"sfx_mob_pufflet_death_stage2.ogg",1),
 ("fusefly","step",PUFF,"sfx_mob_pufflet_footstepStage3_*.ogg",4),
 ("hurler","ambient",BONK,"sfx_mob_bonker_idle_*.ogg",3),
 ("hurler","hurt",BONK,"sfx_mob_bonker_smash_hurt_*.ogg",3),
 ("hurler","death",BONK,"sfx_mob_bonker_smash_death_*.ogg",3),
 ("hurler","step",BONK,"sfx_mob_bonker_chase_*.ogg",4),
 ("roamroot","ambient",WRANGED,"sfx_mob_wellspringRanged_idle_*.ogg",4),
 ("roamroot","hurt",WRANGED,"sfx_mob_wellspringRanged_hurt_*.ogg",3),
 ("roamroot","death",WRANGED,"sfx_mob_wellspringRanged_death_*.ogg",3),
 ("roamroot","step",WRANGED,"sfx_mob_wellspringRanged_step_*.ogg",5),
 # Event-matched sound design synchronized to actual in-game action callbacks.
 ("pollinator","projectile_windup",GRO,"sfx_mob_GrooblerSentinel_seedSpit_telegraph_*.ogg",3),
 ("pollinator","projectile_launch",GRO,"sfx_mob_GrooblerSentinel_seedSpit_fire*.ogg",3),
 ("pollinator","projectile_impact",GRO,"sfx_mob_GrooblerSentinel_seedSpit_land1_*.ogg",5),
 ("pollinator","projectile_burst",GRO,"sfx_mob_GrooblerSentinel_seedSpit_explosion_*.ogg",3),
 ("hurler","projectile_windup",BONK,"sfx_mob_bonker_smash_telegraph_*.ogg",3),
 ("hurler","projectile_launch",BONK,"sfx_mob_bonker_smash_fire_*.ogg",3),
 ("hurler","projectile_impact",BONK,"sfx_mob_bonker_smash_projectileHit.ogg",1),
 ("roamroot","projectile_windup",WRANGED,"sfx_mob_wellspringRanged_attack_telegraph_*.ogg",3),
 ("roamroot","projectile_launch",WRANGED,"sfx_mob_wellspringRanged_attack_shoot_*.ogg",3),
 ("roamroot","projectile_impact",WRANGED,"sfx_mob_wellspringRanged_attack_projectile_hit_*.ogg",3),
 ("fusefly","explode",PUFF,"sfx_mob_pufflet_stage2_explode.ogg",1),
 ("bloombud","melee_hit",WMELEE,"sfx_mob_wellspringMelee_attackHit_*.ogg",3),
 ("nester","lunge_windup",WILD,"Play_sfx_mob_WildSentinel_bite_telegraph_*.ogg",3),
 ("nester","lunge_hit",WILD,"Play_sfx_mob_WildSentinel_bite_hit_*.ogg",3),
 ("stalker","lunge_windup",MELEE,"sfx_Mob_ScavengerMelee_attackDash_telegraph*.ogg",2),
 ("stalker","lunge_hit",MELEE,"sfx_Mob_ScavengerMelee_attackDash_slash*.ogg",2),
 ("sprout","support_charge",FLOAT,"Play_sfx_mob_FlyingSentinel_LifeLink_Start.ogg",1),
 ("sprout","support_beam",FLOAT,"Play_sfx_mob_FlyingSentinel_LifeLink_Beam_*.ogg",5),
 ("sprout","support_break",FLOAT,"Play_sfx_mob_FlyingSentinel_LifeLink_Break.ogg",1),
 ("blub","jump",JEL,"mob_passive_jellyBunny_jump_*.ogg",3),
]
# Registered events with no actual voice/sound in the authorized game library.
# Silence is more faithful than fabricated hurt/death audio for invulnerable
# passive mobs; code keeps the hooks but no synthetic file is played.
SILENCE={
 "entity.singer.hurt","entity.singer.death","entity.singer.step",
 "entity.blub.hurt","entity.blub.death",
 "entity.scavenger.ambient","entity.slabber.death",
 "entity.tuner.hurt","entity.tuner.death",
}
ORPHAN_SPECIES="sifter"  # not present in SiftSpecies enum
def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()
def files(folder, pattern, n):
    directory=SRC/folder
    matches=sorted(
        [x for x in directory.glob("*.ogg") if fnmatch.fnmatchcase(x.name.lower(),pattern.lower())],
        key=lambda p:p.name.lower())
    out=[]
    for file in matches:
        info=sf.info(str(file))
        if info.format!="OGG" or info.subtype!="VORBIS":
            continue
        out.append(file)
    return out[:n]
def dump(path, data):
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
def csvwrite(path, fields, rows):
    with path.open("w",newline="",encoding="utf-8") as f:
        writer=csv.DictWriter(f,fieldnames=fields);writer.writeheader();writer.writerows(rows)
def substitute(text,needle,replacement,descr):
    if needle in text:return text.replace(needle,replacement,1)
    if replacement in text:return text
    raise RuntimeError("Java changed, refusing to edit "+descr)
def patch():
    path=ROOT/"src/main/java/com/redondoguibi/fict/SiftMob.java"
    text=path.read_text(encoding="utf-8")
    text=substitute(text,
"""        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_windup"), 0.75F, 1.0F);
        }
        pendingRangedTarget""",
"""        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_windup"), 0.75F, 1.0F);
        } else if (species == SiftSpecies.POLLINATOR || species == SiftSpecies.HURLER
                || species == SiftSpecies.ROAMROOT) {
            playSound(SiftSounds.get("entity." + species.id + ".projectile_windup"), 0.75F, 1.0F);
        }
        pendingRangedTarget""","ranged windup")
    text=substitute(text,
"""        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_launch"), 0.9F, 1.0F);
        }
    }

    @Override
    public void die""",
"""        } else if (species == SiftSpecies.SENTINEL) {
            playSound(SiftSounds.get("entity.sentinel.projectile_launch"), 0.9F, 1.0F);
        } else if (species == SiftSpecies.POLLINATOR || species == SiftSpecies.HURLER
                || species == SiftSpecies.ROAMROOT) {
            playSound(SiftSounds.get("entity." + species.id + ".projectile_launch"), 0.9F, 1.0F);
        }
    }

    @Override
    public void die""","ranged launch")
    text=substitute(text,
"""                        SoundEvents.GENERIC_EXPLODE);""",
"""                        SiftSounds.get("entity.fusefly.explode"));""","fusefly explosion")
    text=substitute(text,
"""        if (species.isBlub() && onGround() && getNavigation().isInProgress() && tickCount % 9 == 0) {
            jumpFromGround();
        }""",
"""        if (species.isBlub() && onGround() && getNavigation().isInProgress() && tickCount % 9 == 0) {
            jumpFromGround();
            playSound(SiftSounds.get("entity.blub.jump"), 0.6F, 1.0F);
        }""","blub jump")
    text=substitute(text,
"""    private int pendingRangedReleaseTick;""",
"""    private int pendingRangedReleaseTick;
    private int lastMovementSoundTick = -120;""","movement cooldown")
    text=substitute(text,
"""    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(sound("step"), 0.25F, 1);
    }

    private SoundEvent sound(String name) {
        String family = switch (species) {
            case BLUB_MEADOWS, BLUB_CARAPACE -> "blub";
            default -> species.id;
        };
        return SiftSounds.get("entity." + family + "." + name);
    }""",
"""    protected void playStepSound(BlockPos pos, BlockState state) {
        // Some original Dungeons movement events are full motion sequences,
        // not short single steps. Do not overlap them on every footfall.
        int interval = switch (species) {
            case SCAVENGER -> 55;
            case PRICKLE -> 20;
            case SPROUT -> 35;
            case HURLER -> 9;
            default -> 0;
        };
        if (tickCount - lastMovementSoundTick < interval) {
            return;
        }
        lastMovementSoundTick = tickCount;
        SoundEvent cue = sound("step");
        if (cue != null) {
            playSound(cue, 0.25F, 1);
        }
    }

    private SoundEvent sound(String name) {
        String family = switch (species) {
            case BLUB_MEADOWS -> "ambient".equals(name) ? "blub_meadows" : "blub";
            case BLUB_CARAPACE -> "ambient".equals(name) ? "blub_carapace" : "blub";
            default -> species.id;
        };
        String event = "entity." + family + "." + name;
        // The game has no authored cue for these passive/unused events.
        return SiftAudioAvailability.isSilent(event) ? null : SiftSounds.get(event);
    }""","step/variant/silence")
    path.write_text(text,encoding="utf-8")
    path=ROOT/"src/main/java/com/redondoguibi/fict/SiftCombatEffects.java"
    text=path.read_text(encoding="utf-8")
    for before,after in [
    ('case ICHOR_POD -> SoundEvents.HONEY_BLOCK_HIT;',
     'case ICHOR_POD -> SiftSounds.get("entity.pollinator.projectile_impact");'),
    ('case BLUE_GLOB -> SoundEvents.SLIME_BLOCK_HIT;',
     'case BLUE_GLOB -> SiftSounds.get("entity.hurler.projectile_impact");'),
    ('case THORN_BURR -> SoundEvents.AZALEA_LEAVES_BREAK;',
     'case THORN_BURR -> SiftSounds.get("entity.roamroot.projectile_impact");')
    ]:
        text=substitute(text,before,after,"projectile impact")
    text=substitute(text,
"""        new SiftVisual(stalker ? STALKER_CHARGE : NESTER_CHARGE, origin, origin.add(heading),
                mob.getId(), -1, 1, 0).send(level);
    }""",
"""        new SiftVisual(stalker ? STALKER_CHARGE : NESTER_CHARGE, origin, origin.add(heading),
                mob.getId(), -1, 1, 0).send(level);
        level.playSound(null, mob.blockPosition(),
                SiftSounds.get("entity." + mob.species().id + ".lunge_windup"), SoundSource.HOSTILE, 0.8F, 1);
    }""","lunge windup")
    text=substitute(text,
"""        new SiftVisual(kind, body(mob), body(victim), mob.getId(), victim.getId(), hit ? 1 : 0, tint).send(level);
    }""",
"""        new SiftVisual(kind, body(mob), body(victim), mob.getId(), victim.getId(), hit ? 1 : 0, tint).send(level);
        if (hit && (mob.species() == SiftSpecies.STALKER || mob.species() == SiftSpecies.NESTER
                || mob.species() == SiftSpecies.BLOOMBUD)) {
            String event = mob.species() == SiftSpecies.BLOOMBUD ? "melee_hit" : "lunge_hit";
            level.playSound(null, mob.blockPosition(),
                    SiftSounds.get("entity." + mob.species().id + "." + event), SoundSource.HOSTILE, 0.8F, 1);
        }
    }""","melee hit")
    text=substitute(text,
"""        new SiftVisual(SPROUT_CHARGE, origin, origin, sprout.getId(), -1, 1, 0).send(level);
    }""",
"""        new SiftVisual(SPROUT_CHARGE, origin, origin, sprout.getId(), -1, 1, 0).send(level);
        level.playSound(null, sprout.blockPosition(), SiftSounds.get("entity.sprout.support_charge"), SoundSource.HOSTILE, 0.75F, 1);
    }""","sprout charge")
    text=substitute(text,
"""        new SiftVisual(SPROUT_BEAM, sproutTip(sprout), body(ally), sprout.getId(), ally.getId(), 1, 0).send(level);
    }""",
"""        new SiftVisual(SPROUT_BEAM, sproutTip(sprout), body(ally), sprout.getId(), ally.getId(), 1, 0).send(level);
        level.playSound(null, sprout.blockPosition(), SiftSounds.get("entity.sprout.support_beam"), SoundSource.HOSTILE, 0.8F, 1);
    }""","sprout beam")
    text=substitute(text,
"""        new SiftVisual(SPROUT_BREAK, origin, end, sprout.getId(), ally.getId(), 1, 0).send(level);
    }""",
"""        new SiftVisual(SPROUT_BREAK, origin, end, sprout.getId(), ally.getId(), 1, 0).send(level);
        level.playSound(null, sprout.blockPosition(), SiftSounds.get("entity.sprout.support_break"), SoundSource.HOSTILE, 0.7F, 1);
    }""","sprout break")
    path.write_text(text,encoding="utf-8")
    path=ROOT/"src/main/java/com/redondoguibi/fict/SiftSpit.java"
    text=path.read_text(encoding="utf-8")
    text=substitute(text,
"""        level.playSound(null, blockPosition(), SoundEvents.SLIME_BLOCK_BREAK, SoundSource.HOSTILE, 1, 0.8F);""",
"""        level.playSound(null, blockPosition(),
                SiftSounds.get("entity.pollinator.projectile_burst"), SoundSource.HOSTILE, 1, 1);""","pollinator blast")
    path.write_text(text,encoding="utf-8")

def main():
    selected=[]
    unmatched=[]
    for mob,event,folder,pattern,count in RULES:
        sources=files(folder,pattern,count)
        if not sources:
            unmatched.append(f"entity.{mob}.{event} ({folder}/{pattern})")
        else:
            selected.append((mob,event,sources,folder))
    if unmatched:
        raise RuntimeError("Expected source files missing: " + ", ".join(unmatched))
    import sys
    if "--dry-run" in sys.argv:
        print(json.dumps({"new_or_replaced_events":len(selected),"imported_variants":sum(len(x[2]) for x in selected),
            "to_silence":sorted(SILENCE),"orphan_to_remove":ORPHAN_SPECIES},ensure_ascii=False,indent=2))
        return
    backup=DOCS/"backups/sounds_before_dungeons_codenames_2026-11-12.zip"
    backup.parent.mkdir(parents=True,exist_ok=True)
    if not backup.exists():
        with zipfile.ZipFile(backup,"w",compression=zipfile.ZIP_DEFLATED) as zip:
            for file in SOUNDS.rglob("*.ogg"):
                zip.write(file,file.relative_to(ROOT).as_posix())
            for file in [SOUNDS_JSON,ASSETS/"lang/en_us.json",ASSETS/"lang/pt_br.json",
                ROOT/"src/main/java/com/redondoguibi/fict/SiftMob.java",
                ROOT/"src/main/java/com/redondoguibi/fict/SiftCombatEffects.java",
                ROOT/"src/main/java/com/redondoguibi/fict/SiftSpit.java"]:
                zip.write(file,file.relative_to(ROOT).as_posix())
    by_dest={}
    allrows={r["destination"].replace("\\","/"):r for r in existing}
    for mob,event,sources,folder in selected:
        key=f"entity.{mob}.{event}"
        sounds=[]
        for i,source in enumerate(sources):
            suffix="" if i==0 else "_"+str(i+1)
            filename=f"entity/{mob}/{event}{suffix}"
            path=SOUNDS/(filename+".ogg")
            path.parent.mkdir(parents=True,exist_ok=True)
            shutil.copyfile(source,path)
            assert sha(path)==sha(source)
            sounds.append("thefict:"+filename)
            dest=path.relative_to(ROOT).as_posix()
            by_dest[dest]={
                "event":key,"destination":dest,
                "source":source.relative_to(ROOT).as_posix(),
                "sha256":sha(path),"duration_seconds":round(sf.info(str(path)).duration,3),
                "confidence":"verified_in_game_codename",
            }
        if key not in EVENTS: EVENTS[key]={"sounds":sounds}
        else:EVENTS[key]["sounds"]=sounds
    for key in SILENCE:
        if key not in EVENTS: raise RuntimeError("Unknown silent target "+key)
        EVENTS[key]["sounds"]=[]
    for event in ["ambient","hurt","death","step"]:
        key=f"entity.{ORPHAN_SPECIES}.{event}"
        if key not in EVENTS: raise RuntimeError("Old Sifter event missing "+key)
        del EVENTS[key]

    # Update localized subtitles for the additional action and Blub variant events.
    for lang in ["en_us","pt_br"]:
        path=ASSETS/"lang"/(lang+".json")
        data=json.loads(path.read_text(encoding="utf-8"))
        for mob,event,sources,folder in selected:
            key=f"entity.{mob}.{event}"
            subkey="subtitles.thefict."+key
            EVENTS[key]["subtitle"]=subkey
            if subkey not in data:
                data[subkey]=(mob+" "+event).replace("_"," ").capitalize()
        for event in ["ambient","hurt","death","step"]:
            data.pop("subtitles.thefict.entity.sifter."+event,None)
        dump(path,data)
    dump(SOUNDS_JSON,EVENTS)
    # Delete unreferenced synthetic files for silenced and obsolete legacy species.
    removed=[]
    for key in SILENCE:
        entity,event=key.rsplit(".",1)
        mob=entity.removeprefix("entity.")
        path=SOUNDS/"entity"/mob/(event+".ogg")
        if path.is_file():
            path.unlink();removed.append(path.relative_to(ASSETS).as_posix())
    for file in (SOUNDS/"entity"/"sifter").glob("*.ogg"):
        file.unlink();removed.append(file.relative_to(ASSETS).as_posix())
    old_sing=SOUNDS/"entity/singer/sing_original.ogg"
    if old_sing.exists():
        old_sing.unlink();removed.append(old_sing.relative_to(ASSETS).as_posix())
    # An explicit code predicate prevents absent original sounds from being
    # requested by Minecraft; older mod event identifiers stay registered.
    class_path=ROOT/"src/main/java/com/redondoguibi/fict/SiftAudioAvailability.java"
    if not class_path.exists():
        checks="\n".join(f'            case "{key}" -> true;' for key in sorted(SILENCE))
        class_path.write_text("""package com.redondoguibi.fict;

// These actions have no sound authored for the corresponding MCD2 creature.
final class SiftAudioAvailability {
    private SiftAudioAvailability() {}

    static boolean isSilent(String event) {
        return switch (event) {
"""+checks+"""
            default -> false;
        };
    }
}
""",encoding="utf-8")
    patch()
    with (DOCS/"assets_complete_provenance.csv").open(newline="",encoding="utf-8") as f:
        provenance={r["path"].replace("\\","/"):r for r in csv.DictReader(f)}
    for rel in removed:provenance.pop(rel,None)
    for row in by_dest.values():
        dest=ROOT/row["destination"]
        rel=dest.relative_to(ASSETS).as_posix()
        provenance[rel]={
            "path":rel, "ext":".ogg","bytes":dest.stat().st_size,
            "sha256":row["sha256"],"provenance":"dungeons_authorized:"+row["source"]}
    csvwrite(DOCS/"assets_complete_provenance.csv",
             ["path","ext","bytes","sha256","provenance"],
             [provenance[k] for k in sorted(provenance)])
    with (DOCS/"assets_original_audio.csv").open(newline="",encoding="utf-8") as f:
        remaining=list(csv.DictReader(f))
    new_paths={k.relative_to(ASSETS).as_posix() for k in
                [ROOT/r["destination"] for r in by_dest.values()]}
    remaining=[r for r in remaining if r["path"].replace("\\","/") not in
               set(removed).union(new_paths)]
    csvwrite(DOCS/"assets_original_audio.csv",
             ["path","sha256","origin","rights"],remaining)
    allrows.update(by_dest)
    csvwrite(manifest_path,
             ["event","destination","source","sha256","duration_seconds","confidence"],
             [allrows[k] for k in sorted(allrows)])
    coverage=[]
    for path in sorted(SOUNDS.rglob("*.ogg")):
        info=sf.info(str(path))
        coverage.append({"path":str(path.relative_to(ASSETS)).replace("/","\\"),
                         "frames":info.frames,"sample_rate":info.samplerate,
                         "duration_seconds":round(info.duration,3)})
    csvwrite(DOCS/"assets_audio_coverage.csv",
             ["path","frames","sample_rate","duration_seconds"],coverage)
    for key,obj in EVENTS.items():
        for value in obj.get("sounds",[]):
            name=value["name"] if isinstance(value,dict) else value
            if name.startswith("thefict:"):
                path=SOUNDS/(name.removeprefix("thefict:")+".ogg")
                if not path.exists(): raise RuntimeError("Broken reference "+key+" -> "+str(path))
    print(json.dumps({
      "codename_mapped_events":len(selected),
      "new_original_variants":sum(len(x[2]) for x in selected),
      "unmatched_synthetic_events_silenced":len(SILENCE),
      "removed_obsolete_sifter_events":4,
      "obsolete_original_audio_files_removed":len(removed),
      "remaining_generated_or_original_manifest":len(remaining),
      "remaining_manifest_origins":dict(Counter(r["origin"] for r in remaining)),
      "current_ogg":len(coverage),"registered_events":len(EVENTS),
      "original_dungeons_rows":len(allrows),"backup":backup.relative_to(ROOT).as_posix()
    },ensure_ascii=False,indent=2))
if __name__=="__main__":
    main()
