#!/usr/bin/env python3
"""Restore the project terrain's pixel language using user-authorized game assets.

Every material pixel comes from an authorized source texture; no synthetic
noise, palette guessing, gradients, or painted dots. Texture models remain
untouched. Existing originals are backed up before modification.
"""
from __future__ import annotations
import csv
import hashlib
import shutil
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "Dungeons (autorizado)" / "Environment"
TARGET = ROOT / "src/main/resources/assets/thefict/textures/block"
BACKUP = ROOT / "docs/asset_backups/pre_nov15_authorized_terrain/textures/block"
REPORT = ROOT / "docs/assets_nov15_authorized_terrain_provenance.csv"
SRC = {
    "meadow": "WellspringPlains/Interactables/WSP_RoadBlockers/T_MeadowAtlas.png",
    "carapace": "CarapaceA1/Interactables/T_CarapaceBoulder.png",
    "remnant": "CarapaceA1/Remnants/Carapaces01.png",
    "plains": "PlainsA1/Interactable/RoadBlocker/T_PlainsA1A2Boulder.png",
    "lush": "LushT1/Interactable/Blocker/T_LushBoulder.png",
    "sand": "Town/Props/Ocean/T_TownSandTile.png",
    "stone": "ForestA1/Props/TerrainPatch/T_Stone_FA1.png",
    "sculk_mask": "DeepDark/Props/Skulk/T_SculkVieinMask.png",
    "lullaby_falling": "MeadowsA2/Interactables/FallingBlockMeshes/T_MA2_fallingblocksAtlas.png",
}
# Mapping is deliberately selective: do not assign the source of an unrelated
# biome to an unverified material such as sculk, luminous stone, or rare flora.
rules = {}
def add(stem, atlas, cells, transform=None):
    for i, suffix in enumerate(("", "_variation_1", "_variation_2")[:len(cells)]):
        rules[stem+suffix] = ("tile", atlas, cells[i], transform[i] if transform else "")
def one(name, atlas, cell, transform=""):
    rules[name] = ("tile", atlas, cell, transform)

# Carapace/Huskland geological palette, retaining native pixel shapes.
add("huskland_blue_stone", "carapace", [(0,1),(0,1),(0,1)], ["", "flipx", "flipy"])
add("huskland_blue_stone_cracked", "carapace", [(0,1)]*3, ["crack0", "crack1", "crack2"])
add("huskland_red_stone", "carapace", [(2,0),(3,0),(2,1)])
add("huskland_orange_stone", "meadow", [(0,1),(1,1),(0,0)])
add("huskland_sand", "carapace", [(1,0)]*3, ["", "flipx", "rot90"])

add("huskland_fossil", "remnant", [(0,1)]*3, ["", "rot90", "rot180"])
# Husk bone and fossil share the source rock's ancient remains. Separate
# orientations break up adjacent repeats without invented marks.
add("huskland_husk_bone", "remnant", [(0,1)]*3, ["flipy", "rot270", "flipx"])

# Green, pink and mineral biomes use actual landscape atlas pixels.
add("lullaby_cliff_rock", "lullaby_falling", [(1,0),(0,0),(3,0)])
add("lullaby_hill_rock", "lullaby_falling", [(0,0),(3,0),(1,1)])

add("lullaby_green_grass", "plains", [(2,0),(3,0),(2,1)])




# Wellspring's atlas is the source for the Sift's pink/teal meadow.

one("meadow_teal_grass", "meadow", (2,0))
one("meadow_teal_grass_side", "meadow", (1,0))


# Grass sides are assembled solely from stone/soil and grass source pixels.
# Heights are a contour, not generated splotches. Tops match their grass blocks.
one("lullaby_green_grass_side", "plains", (1,0), "side_green")
one("lullaby_green_grass_side_variation_1", "plains", (1,0), "side_green1")
one("lullaby_green_grass_side_variation_2", "plains", (1,0), "side_green2")




def read_tile(atlas, xy):
    p = SOURCE / SRC[atlas]
    image = Image.open(p).convert("RGBA")
    x,y = xy
    tile = image.crop((x*16,y*16,x*16+16,y*16+16))
    assert image.width >= (x+1)*16 and image.height >= (y+1)*16, (p,xy)
    assert tile.getextrema()[3][0] == 255, (p,xy,"alpha not opaque")
    return tile

def transform_tile(image, op):
    if op == "flipx": return image.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    if op == "flipy": return image.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
    if op.startswith("rot"):
        angle=int(op[3:]); return image.rotate(angle, expand=False, resample=Image.Resampling.NEAREST)
    if op.startswith("crack"):
        mask=read_tile("sculk_mask",(0,0)).convert("L")
        angle=int(op[-1])*90
        mask=mask.rotate(angle, resample=Image.Resampling.NEAREST)
        pixels=image.load()
        mp=mask.load()
        for y in range(16):
            for x in range(16):
                if mp[x,y]<90:
                    r,g,b,a = pixels[x,y]
                    pixels[x,y]=(int(r*.70),int(g*.71),int(b*.72),a)
        return image
    if op.startswith("side_"):
        pink=op.startswith("side_pink")
        which=int(op[-1]) if op[-1].isdigit() else 0
        # Native grass and soil images sampled directly from source atlas.
        top=read_tile("meadow" if pink else "plains", (0,0) if pink else (2+which%2,0))
        if pink: under=read_tile("meadow",(1,3))
        else: under=read_tile("plains",(1,0))
        if which==1: under=under.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        if which==2: under=under.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        contour=[4,4,5,5,4,3,3,4,5,6,5,4,4,5,4,3]
        img=under.copy()
        for x in range(16):
            height=contour[(x+which*3)%16]
            for y in range(height):
                img.putpixel((x,y),top.getpixel((x,y)))
        return img
    assert not op, op
    return image

def digest(p): return hashlib.sha256(p.read_bytes()).hexdigest()

def main():
    # Existing game-inspired textures with better biome provenance are retained.
    # Avoid replacing MeadowA2's mauve cliffs/soils with unrelated lush-green
    # palettes, or Huskland's blue/red sediment with generic brown.
    retained_prefixes = (
        "huskland_sediment", "meadow_coral_ground", "meadow_pink_soil",
        "lullaby_pale_stone", "lullaby_pink_grass", "lullaby_soil",
        "lullaby_moss",
    )
    BACKUP.mkdir(parents=True,exist_ok=True)
    rows=[]
    for stem,(kind,atlas,xy,op) in sorted(rules.items()):
        if stem.startswith(retained_prefixes):
            continue
        dst=TARGET/(stem+".png")
        assert dst.exists(), dst
        backup=BACKUP/dst.name
        if not backup.exists(): shutil.copy2(dst,backup)
        before=digest(backup)
        out=transform_tile(read_tile(atlas,xy),op)
        assert out.size==(16,16) and out.getextrema()[3][0]==255,(dst,op)
        out.save(dst,optimize=True)
        rows.append({"block":stem,"source":SRC[atlas],"atlas_cell":str(xy),"operation":op or "direct crop",
                     "original_backup":str(backup.relative_to(ROOT)),
                     "sha256_before":before,"sha256_after":digest(dst)})
    with REPORT.open("w",newline="",encoding="utf-8") as f:
        w=csv.DictWriter(f,fieldnames=list(rows[0]))
        w.writeheader(); w.writerows(rows)
    print("Textures replaced:",len(rows))
    print("Authorization origin: Dungeons (autorizado)/Environment")
    print("Provenance:",REPORT.relative_to(ROOT))
if __name__=="__main__": main()
