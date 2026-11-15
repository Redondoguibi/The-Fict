from PIL import Image,ImageDraw
from pathlib import Path
import os,json,math
root=Path("Dungeons (autorizado)")
# Original candidates selected to be checked visually; DO NOT copy to assets from this QA.
names=[
 ("MeadowsA2","T_MA2_fallingblocksAtlas.png"),
 ("MeadowsA2","T_MeadowA2_BGTex.png"),
 ("MeadowsA2","T_MA2_Folaige.png"),
 ("MeadowsA2","T_MA2_YellowBush-ThornFlower.png"),
 ("CarapaceA1","T_CarapaceBoulder.png"),
 ("CarapaceA1","Carapaces01.png"),
 ("CarapaceA1","FoliageRedAtlas.png"),
 ("PeaksA1","T_PeaksA1_Moss_D.png"),
 ("ForestA1","T_Stone_FA1.png"),
 ("ForestA1","T_SringyMoss_D.png"),
 ("LushT1","T_LushBoulder.png"),
 ("PlainsA1","T_PlainsA1_MeadowPlants.png"),
 ("PlainsA1","T_PlainsCoverageGrass.png"),
 ("PlainsA1","T_PlainsStrawGrass.png"),
 ("Generic","T_NaturePropsAtles_D.png"),
 ("Generic","T_FoliageGrass.png"),
 ("Generic","T_SculkTendrils.png"),
 ("DeepDark","T_SculkVieinMask.png"),
 ("DeepDark","T_Sculk_Catalyst.png"),
 ("WellspringPlains","T_MeadowAtlas.png"),
 ("Ravines","T_RavinesFoliage.png"),
 ("", "T_Sculk_Noise.png"),
 ("", "T_Monstrosity_Sculk.png"),
]
candidate=[]
for region,name in names:
 p=next((root/"Environment"/region).rglob(name),None) if region else next(root.rglob(name),None)
 if p:
  im=Image.open(p).convert('RGBA')
  candidate.append((region,name,p,im))
W=1100;CW=220;CH=226
sheet=Image.new("RGB",(W,CH*math.ceil(len(candidate)/5)),(23,26,32))
d=ImageDraw.Draw(sheet)
for i,(region,name,p,im) in enumerate(candidate):
 x=i%5*CW;y=i//5*CH
 d.rectangle((x+2,y+2,x+CW-3,y+CH-3),fill=(36,40,48),outline=(77,82,89))
 im.thumbnail((170,170),Image.Resampling.NEAREST)
 f=max(1,min(170//im.width,170//im.height))
 im=im.resize((im.width*f,im.height*f),Image.Resampling.NEAREST)
 sheet.paste(im,(x+20,y+10),im)
 d.text((x+5,y+181),name[:30],fill=(235,233,229))
 d.text((x+5,y+194),str(p.parent.relative_to(root))[:33],fill=(187,192,201))
 d.text((x+5,y+208),str(Image.open(p).size),fill=(187,192,201))
P=Path(os.environ["TEMP"])/"thefict_missing_11_source_references_QA.jpg"
sheet.save(P,quality=88)
print("IMAGE",P,"SIZE",P.stat().st_size,"CANIDATES",len(candidate))
