#!/usr/bin/env python3
"""Original 16x16 spawn-egg portrait sprites in the style of The Fict's eggs.

Generates only missing icons/models; the ten established egg sprites are kept.
No noise, no blurred scaling, no generic vanilla egg recolor.
"""
from PIL import Image, ImageDraw
from pathlib import Path
import json

ASSETS = Path("src/main/resources/assets/thefict")
ITEMS = ASSETS/"textures"/"item"
MODELS = ASSETS/"models"/"item"
LANG = ASSETS/"lang"/"en_us.json"

NAMES = {
    "singer":"Singer", "echo_golem":"Echo Golem", "blub":"Blub",
    "blub_meadows":"Meadows Blub", "blub_carapace":"Carapace Blub",
    "nuzzle":"Nuzzle", "slabber":"Slabber", "lootkin":"Lootkin",
    "prickle":"Prickle", "tuner":"Tuner", "wobble":"Wobble",
    "nester":"Nester", "pollinator":"Pollinator", "seedling":"Seedling",
    "sentinel":"Sentinel", "sprout":"Sprout", "bloombud":"Bloombud",
    "fusefly":"Fusefly", "hurler":"Hurler", "roamroot":"Roamroot",
    "scavenger":"Scavenger", "stalker":"Stalker"
}
NEW = {
    "blub_meadows", "blub_carapace", "lootkin", "prickle", "tuner",
    "wobble", "sentinel", "sprout", "bloombud", "fusefly", "hurler", "roamroot"
}

def img():
    image=Image.new("RGBA",(16,16))
    return image, ImageDraw.Draw(image)

def rect(d,xy,c): d.rectangle(xy, fill=c)
def poly(d,coords,c): d.polygon(coords,fill=c)
def line(d,coords,c,w=1): d.line(coords, fill=c, width=w)
def dot(d,x,y,c): d.point((x,y), fill=c)

def blub_variant(variant):
    source=Image.open(ITEMS/"blub_spawn_egg.png").convert("RGBA")
    im=Image.new("RGBA",(16,16))
    dark,base,shadow,highlight,eye = (
        ("#294958","#48A9B5","#377E94","#91E1D4","#F6D6A5") if variant=="blub_meadows" else
        ("#273C51","#506B83","#354960","#9DAEC6","#E8B976")
    )
    src=source.load()
    dst=im.load()
    for y in range(16):
        for x in range(16):
            r,g,b,a=src[x,y]
            if a==0:continue
            lum=(r*3+g*6+b)//10
            col=dark if lum<85 else shadow if lum<128 else base if lum<182 else highlight
            if variant=="blub_carapace" and lum>185 and (x+y)%5==0:col=eye
            dst[x,y]=(*bytes.fromhex(col[1:]),a)
    d=ImageDraw.Draw(im)
    if variant=="blub_meadows":
        rect(d,(10,3,12,3),"#EECFA0");dot(d,11,2,"#E989B2")
        dot(d,9,3,"#D1F2DC");dot(d,13,3,"#D1F2DC")
        rect(d,(6,8,7,8),"#F7E1B9")
    else:
        rect(d,(5,5,10,5),"#25384A")
        rect(d,(6,5,9,5),"#E1B071")
        rect(d,(5,9,10,9),"#2C4A63")
        dot(d,7,12,"#D7B07D")
    return im

def lootkin():
    im,d=img()
    poly(d,[(2,6),(3,4),(12,4),(14,6),(14,12),(12,14),(3,14),(1,12)],"#283A40")
    rect(d,(3,6,12,12),"#7C7B62")
    rect(d,(3,7,12,8),"#BEB58A")
    rect(d,(3,9,12,11),"#6C7562")
    rect(d,(4,12,11,13),"#485B54")
    rect(d,(4,5,11,5),"#E0C899")
    rect(d,(6,9,9,11),"#303B41")
    rect(d,(7,9,8,10),"#F1D382")
    dot(d,5,7,"#EDE7C7");dot(d,10,7,"#EDE7C7")
    rect(d,(1,10,2,11),"#4A6559");rect(d,(13,10,14,11),"#4A6559")
    return im

def prickle():
    im,d=img()
    poly(d,[(1,6),(3,6),(2,2),(5,4),(7,1),(9,4),(12,2),(12,6),(15,7),(13,10),(13,12),(11,14),(4,14),(2,12),(2,9)],"#2B314B")
    poly(d,[(3,6),(6,4),(10,4),(13,7),(12,12),(10,13),(5,13),(3,11)],"#665A91")
    poly(d,[(3,7),(5,5),(10,5),(12,7),(10,8),(4,8)],"#A294C8")
    rect(d,(4,9,11,12),"#54496F")
    dot(d,6,9,"#F1CCD9");dot(d,10,9,"#F1CCD9")
    dot(d,8,11,"#DA769B");dot(d,5,12,"#8C699F")
    dot(d,2,7,"#D888BA");dot(d,12,5,"#E6B3DB")
    return im

def tuner():
    im,d=img()
    poly(d,[(5,1),(7,3),(10,1),(11,4),(13,4),(13,11),(10,14),(5,14),(2,11),(2,5),(4,4)],"#273F3B")
    poly(d,[(4,5),(6,4),(10,4),(12,6),(12,11),(10,13),(5,13),(3,10)],"#70A66C")
    rect(d,(4,5,10,7),"#B3D08B")
    rect(d,(4,9,11,12),"#4D8656")
    dot(d,6,8,"#223B3E");dot(d,10,8,"#223B3E")
    rect(d,(7,10,8,11),"#DCE0AA")
    dot(d,5,10,"#E6B97F");dot(d,10,11,"#E6B97F")
    dot(d,6,3,"#CDE3A0");dot(d,10,2,"#CDE3A0")
    return im

def wobble():
    im,d=img()
    poly(d,[(2,4),(3,2),(6,2),(7,4),(9,4),(10,2),(13,2),(14,5),(14,11),(11,14),(4,14),(1,11),(1,5)],"#203D45")
    poly(d,[(2,6),(4,4),(12,4),(13,6),(13,11),(11,13),(4,13),(2,11)],"#3A9B92")
    poly(d,[(4,5),(11,5),(12,7),(3,7)],"#79D6BD")
    rect(d,(4,8,11,11),"#368E85")
    dot(d,5,5,"#F1E2B0");dot(d,11,5,"#F1E2B0")
    dot(d,5,6,"#233B42");dot(d,11,6,"#233B42")
    rect(d,(6,10,9,10),"#C0F0D4")
    dot(d,3,10,"#80DDB3");dot(d,12,10,"#80DDB3")
    return im

def sentinel():
    im,d=img()
    poly(d,[(1,5),(4,4),(4,1),(6,3),(8,0),(10,3),(12,1),(12,4),(14,5),(13,12),(11,14),(4,14),(2,12)],"#253C50")
    poly(d,[(3,5),(6,4),(8,2),(10,4),(12,5),(12,11),(10,13),(5,13),(3,11)],"#36869F")
    poly(d,[(4,5),(7,4),(8,3),(10,5),(11,7),(4,7)],"#87C6CF")
    rect(d,(5,8,10,11),"#24657A")
    dot(d,5,8,"#D8EEE0");dot(d,10,8,"#D8EEE0")
    rect(d,(7,11,8,12),"#4DADB8")
    dot(d,8,1,"#B0F1DE")
    return im

def sprout():
    im,d=img()
    # Five dangling feelers are a recognizable part of this sprite.
    for x in (2,5,8,11,13):
        line(d,[(8,8),(x,13)],"#263F37",2)
        dot(d,x,14,"#72B881")
    poly(d,[(5,3),(7,1),(10,2),(12,4),(13,8),(11,11),(5,11),(2,8),(3,5)],"#254A3B")
    poly(d,[(5,4),(7,3),(10,3),(12,5),(12,8),(10,10),(5,10),(3,8)],"#589577")
    poly(d,[(6,4),(9,4),(11,6),(5,6)],"#9DCC94")
    dot(d,6,7,"#F1E8C4");dot(d,10,7,"#F1E8C4")
    rect(d,(7,8,9,8),"#325345")
    dot(d,7,2,"#D5DFA9")
    return im

def bloombud():
    im,d=img()
    poly(d,[(6,1),(9,1),(11,3),(12,5),(14,6),(13,10),(11,11),(11,13),(4,14),(3,11),(1,9),(2,5),(5,4)],"#4D4646")
    poly(d,[(6,2),(9,2),(11,4),(10,6),(5,6),(4,4)],"#E8D8A9")
    poly(d,[(5,3),(6,1),(8,2),(10,1),(11,4),(9,5),(6,5)],"#F0E9C8")
    rect(d,(6,4,9,6),"#EDC95F")
    rect(d,(4,7,11,11),"#7A7772")
    rect(d,(5,8,10,8),"#B4ABA0")
    rect(d,(4,11,11,13),"#5A5858")
    dot(d,6,9,"#2C3536");dot(d,10,9,"#2C3536")
    dot(d,13,8,"#A6C9AE");dot(d,2,8,"#96AE94")
    return im

def fusefly():
    im,d=img()
    poly(d,[(1,5),(4,4),(5,2),(10,2),(11,4),(14,5),(15,9),(12,12),(10,14),(5,14),(3,12),(0,9)],"#55442F")
    poly(d,[(2,6),(5,4),(10,4),(13,6),(13,10),(10,13),(5,13),(2,10)],"#D89F4D")
    poly(d,[(4,5),(7,3),(10,5),(11,8),(4,8)],"#F6D483")
    rect(d,(4,9,11,11),"#B87943")
    dot(d,5,9,"#42D4B8");dot(d,10,9,"#42D4B8")
    dot(d,7,11,"#F4E6A8");dot(d,8,12,"#E8C46C")
    dot(d,1,7,"#75DBD4");dot(d,14,7,"#75DBD4")
    dot(d,7,3,"#FFF1BF")
    return im

def hurler():
    im,d=img()
    poly(d,[(2,5),(3,2),(6,3),(8,1),(10,3),(13,2),(14,5),(14,11),(12,14),(3,14),(1,11)],"#31364B")
    poly(d,[(3,5),(5,4),(10,4),(13,5),(13,11),(11,13),(4,13),(2,11)],"#767993")
    poly(d,[(4,5),(10,5),(12,7),(3,7)],"#B7AFBF")
    rect(d,(4,9,11,12),"#293F55")
    dot(d,5,7,"#E7D9D8");dot(d,10,7,"#E7D9D8")
    rect(d,(6,10,9,11),"#50D3C2")
    dot(d,8,12,"#69B7D3")
    dot(d,3,3,"#B7B3C7");dot(d,12,3,"#B7B3C7")
    return im

def roamroot():
    im,d=img()
    poly(d,[(6,1),(8,3),(11,0),(11,4),(14,4),(13,8),(13,12),(11,14),(5,14),(2,11),(2,6),(4,4)],"#303F36")
    poly(d,[(5,5),(10,4),(12,6),(12,11),(10,13),(5,13),(3,10)],"#68856C")
    poly(d,[(5,5),(7,3),(9,4),(11,6),(4,7)],"#A6BD96")
    rect(d,(4,9,11,12),"#506C59")
    dot(d,5,8,"#E7E0B2");dot(d,10,8,"#E7E0B2")
    rect(d,(7,10,8,11),"#29493D")
    line(d,[(3,12),(1,14)],"#536B4D",1)
    line(d,[(12,12),(14,14)],"#536B4D",1)
    dot(d,10,2,"#BCE6AC")
    return im

DRAWERS = {
    "lootkin":lootkin,"prickle":prickle,"tuner":tuner,"wobble":wobble,
    "sentinel":sentinel,"sprout":sprout,"bloombud":bloombud,
    "fusefly":fusefly,"hurler":hurler,"roamroot":roamroot,
}

def main():
    assert len(NEW)==12
    for species in sorted(NEW):
        output=ITEMS/(species+"_spawn_egg.png")
        image=blub_variant(species) if species.startswith("blub_") else DRAWERS[species]()
        assert image.mode=="RGBA" and image.size==(16,16),species
        assert image.getbbox() is not None
        image.save(output, optimize=True)
        model=MODELS/(species+"_spawn_egg.json")
        model.write_text(json.dumps({
            "parent":"minecraft:item/generated",
            "textures":{"layer0":"thefict:item/"+species+"_spawn_egg"}
        },indent=2)+"\n",encoding="utf-8")
        print("EGG",species,"pixels",sum(1 for a in image.getchannel("A").getdata() if a > 0))
    translations=json.loads(LANG.read_text(encoding="utf-8"))
    for species,display in NAMES.items():
        translations["item.thefict."+species+"_spawn_egg"]=display+" Spawn Egg"
    LANG.write_text(json.dumps(translations,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    assert len(list(ITEMS.glob("*_spawn_egg.png")))==len(NAMES)
    assert len(list(MODELS.glob("*_spawn_egg.json")))==len(NAMES)
    print("SUCCESS",len(NEW),"new sprites + models;",len(NAMES),"spawn egg names")

if __name__=="__main__":main()
