from pathlib import Path
from PIL import Image,ImageDraw
import csv
root=Path(__file__).resolve().parents[1]
inp=root/"src/main/resources/assets/thefict/textures/block"
back=root/"docs/asset_backups/pre_nov15_authorized_terrain/textures/block"
items=list(csv.DictReader((root/"docs/assets_nov15_authorized_terrain_provenance.csv").open(encoding="utf8")))
for prefix in ("huskland","lullaby","meadow"):
    these=[a for a in items if a["block"].startswith(prefix) and "variation" not in a["block"]]
    w=420;h=190;cols=3
    o=Image.new("RGB",(cols*w,((len(these)+cols-1)//cols)*h),(26,30,39));d=ImageDraw.Draw(o)
    for n,row in enumerate(these):
        stem=row["block"];x=(n%cols)*w;y=(n//cols)*h
        for j,folder in enumerate((back,inp)):
            im=Image.open(folder/(stem+".png")).convert("RGBA").resize((144,144),Image.Resampling.NEAREST)
            o.paste(im,(x+16+j*184,y+7),im)
            d.text((x+20+j*184,y+151),"ANTES" if j==0 else "AGORA",fill="white")
        d.text((x+12,y+171),stem,fill=(202,222,230))
    file=root/"docs/asset_previews"/f"nov15_{prefix}_before_after.jpg"
    o.save(file,quality=85)
    print(file.relative_to(root),file.stat().st_size)
