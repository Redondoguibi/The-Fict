#!/usr/bin/env python3
"""Prepare only English asset display labels and sound subtitles."""
from pathlib import Path
import json
p=Path("src/main/resources/assets/thefict/lang/en_us.json")
base=json.loads(p.read_text(encoding="utf-8"))
base["itemGroup.thefict"]="The Fict"
mobs=("singer","echo_golem","blub","sifter","nester","nuzzle","pollinator",
"scavenger","seedling","slabber","stalker","lootkin","prickle",
"tuner","wobble","sentinel","sprout","bloombud","fusefly","hurler","roamroot")
for mob in mobs:
 name=mob.replace("_"," ").title()
 base[f"entity.thefict.{mob}"]=name
 for event in ("ambient","hurt","death","step"):
  suffix={"ambient":"calls","hurt":"is hurt","death":"dies","step":"steps"}[event]
  base[f"subtitles.thefict.entity.{mob}.{event}"]=f"{name} {suffix}"
base["subtitles.thefict.entity.singer.sing"]="Singer sings"
for evt in ("ichor_bubble","ichor_flow","ichor_burn","soul_block_remove",
"soul_block_restore","portal_hum","portal_close_original"):
 base[f"subtitles.thefict.ambient.{evt}"]=evt.replace("_"," ").capitalize()
for place in ("singers_meadow","humbler_huskland","lullaby_hills"):
 base[f"subtitles.thefict.music.{place}"]="The Sift ambience"
base["subtitles.thefict.the_sift_portal_open"]="Sift portal opens"
base["subtitles.thefict.the_sift_portal_close"]="Sift portal closes"
for i in range(1,9):
 base[f"subtitles.thefict.block.sonorous_deepslate.sound_{i}"]="Sonorous deepslate plays"
blocks=("meadow_red_sculk","meadow_red_sculk_side","meadow_teal_grass",
"meadow_teal_grass_side","meadow_pink_soil","meadow_blue_foliage",
"meadow_coral_ground","meadow_ochre_stone","meadow_blue_log",
"meadow_blue_log_top","huskland_blue_stone","huskland_blue_stone_cracked",
"huskland_sand","huskland_orange_stone","huskland_red_stone",
"huskland_husk_bone","huskland_sediment","huskland_fossil",
"lullaby_pink_grass","lullaby_pink_grass_side","lullaby_soil",
"lullaby_pale_stone","lullaby_sculk","lullaby_sculk_vein",
"lullaby_luminous_stone","lullaby_hill_rock","lullaby_green_grass","lullaby_green_grass_side","lullaby_cliff_rock","lullaby_moss","lullaby_white_flower","echo_golem_statue",
"ichor_reaction_stone","sift_gold_ore",
"sift_gold_ore_deepslate","sift_gold_block",
"sift_gold_raw_block",
"sift_blue_grass","sift_tall_blue_grass","sift_pale_blue_flower",
"sift_green_flower","sift_yellow_flower","sift_pink_flower",
"sift_hanging_blue_vines","sift_coral_sprout","sift_hills_fungus",
"sift_hills_sculk_sprouts","sift_glow_grass","sift_orange_reed")
for block in blocks:
 base[f"block.thefict.{block}"]=block.replace("_"," ").title().replace("Unidentified Sift","Unknown Sift")
items=("sift_gold_raw_nugget","sift_gold_ingot",
"sift_gold_helmet","sift_gold_chestplate",
"sift_gold_leggings","sift_gold_boots",
"sift_gold_pickaxe","sift_gold_axe",
"sift_gold_shovel","sift_gold_hoe")
for item in items:
 base[f"item.thefict.{item}"]=item.replace("_"," ").title().replace("Unidentified Sift","Unknown Sift")
p.write_text(json.dumps(base,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
print("ENGLISH_KEYS",len(base))
