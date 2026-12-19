"""Preferences and bounded wallpaper decoding for the desktop launcher."""
import json
from pathlib import Path
from PIL import Image, ImageOps

WALLS={"Graphite":("#0d1110","#30483c"),"Obsidian":("#070909","#252c29"),"Slate":("#101b29","#263b50"),"Warm sand":("#261b15","#584535")}
COLORS={"Pearl":"#f1f3ef","Sage":"#c1d4bd","Ice blue":"#a2d4ef","Sand":"#e0c6a2","Lavender":"#c9bcf1","Rose":"#efaebc"}

def load(path: Path) -> dict:
    try:
        d=json.loads(path.read_text())
        if not isinstance(d,dict):raise ValueError()
    except (ValueError,OSError):
        d={}
    return {"wall":d.get("wall") if d.get("wall") in (*WALLS,"Custom photo") else "Graphite",
            "icon":d.get("icon") if isinstance(d.get("icon"),str) and d.get("icon") in COLORS else "Pearl"}

def save(path: Path, state: dict) -> None:
    path.parent.mkdir(parents=True,exist_ok=True)
    temp=path.with_suffix(".tmp")
    temp.write_text(json.dumps(state),encoding="utf-8")
    temp.replace(path)

def import_photo(source: Path, destination: Path) -> None:
    with Image.open(source) as image:
        if image.width*image.height>25_000_000:raise ValueError("Photo exceeds 25 megapixels.")
        picture=ImageOps.exif_transpose(image).convert("RGB")
        picture.thumbnail((2048,2048))
        destination.parent.mkdir(parents=True,exist_ok=True)
        temp=destination.with_suffix(".tmp")
        try:
            picture.save(temp,"JPEG",quality=88)
            temp.replace(destination)
        finally:
            if temp.exists():temp.unlink()

def wallpaper(state: dict, photo: Path, width: int=1000, height: int=220) -> Image.Image:
    if state["wall"]=="Custom photo":
        try:
            with Image.open(photo) as im:
                return ImageOps.fit(im.convert("RGB"),(width,height))
        except (OSError,ValueError):pass
    a,b=WALLS.get(state["wall"],WALLS["Graphite"])
    from PIL import ImageColor
    c1,c2=ImageColor.getrgb(a),ImageColor.getrgb(b)
    line=Image.new("RGB",(1,height))
    for y in range(height):
        t=y/max(1,height-1)
        line.putpixel((0,y),tuple(round(u+(v-u)*t) for u,v in zip(c1,c2)))
    return line.resize((width,height))
