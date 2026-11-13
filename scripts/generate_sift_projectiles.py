#!/usr/bin/env python3
"""Export the five projectile rigs and paint their UV faces from indexed material studies."""
import json
from pathlib import Path

from PIL import Image, ImageColor


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/thefict"
SIZE = 64

# The material studies describe light, seams, reflections, veins and rind.
# A face samples the study at its own native texel density.
MATERIALS = {
    "resin": (("#6b3927", "#a75b26", "#d3842c", "#f2ad43", "#ffe18a"), (
        "33444554", "33345543", "23444432", "23443332",
        "23433322", "23332322", "22222212", "11221211",
    )),
    "honeycomb": (("#53372b", "#915229", "#bf793a", "#eab563", "#ffdf98"), (
        "23434432", "34454343", "43244324", "32433432",
        "24322343", "43243232", "32334323", "23223212",
    )),
    "chitin": (("#22273d", "#333955", "#475970", "#527e88", "#86bcb9"), (
        "22333445", "23334443", "33444432", "34444321",
        "34443211", "34332112", "43321123", "33211233",
    )),
    "shard": (("#243e5a", "#276779", "#30a4ac", "#65e1cc", "#caffdc"), (
        "12334455", "12344554", "23445543", "34455432",
        "34454321", "44443211", "43332112", "33221122",
    )),
    "bronze": (("#3b333e", "#5e493e", "#98704c", "#cd9b60", "#f2cf85"), (
        "33334554", "34444432", "44432323", "43223223",
        "33222333", "32233343", "23334433", "23343321",
    )),
    "enamel": (("#1f303c", "#284655", "#3f6b7c", "#53949a", "#90ddd3"), (
        "34555432", "34444332", "33433332", "33333322",
        "33233322", "33333222", "32222232", "21122321",
    )),
    "gel": (("#193c65", "#225886", "#318bb5", "#50bfd2", "#bcf6ee"), (
        "23345543", "33455433", "34543333", "34433223",
        "33332223", "33332233", "23333322", "22222211",
    )),
    "wet_skin": (("#183856", "#276187", "#3d93b1", "#6bccdb", "#b1f5ed"), (
        "32334444", "23445543", "23454333", "34433333",
        "33333322", "33332222", "23332222", "22222112",
    )),
    "seed": (("#40382e", "#625039", "#897449", "#af9d60", "#ddd68f"), (
        "23344332", "23455432", "23454332", "23344322",
        "23343322", "22343221", "22332211", "11222112",
    )),
    "leaf": (("#2f432e", "#485b32", "#64834a", "#99b85c", "#c6d380"), (
        "32344323", "33254333", "23354323", "22454332",
        "23354322", "23343322", "23443222", "22332212",
    )),
}


def cube(origin, size, material, rotation=None, pivot=None):
    return origin, size, material, rotation, pivot


def bone(name, cubes, pivot=(0, 0, 0), parent=None):
    return name, cubes, pivot, parent


def animation(duration, **bones):
    return {"loop": True, "animation_length": duration, "bones": bones}


RIGS = {
    "ichor_pod": (
        [bone("sac", [
            cube((-3.5, -2.5, -3.5), (7, 5, 7), "resin"),
            cube((-2.5, 2.5, -2.5), (5, 2, 5), "honeycomb"),
            cube((-2, -4.5, -2), (4, 2, 4), "honeycomb"),
            cube((2, -4.5, -1), (2, 3, 2), "resin"),
            cube((-4.5, -1.5, 1), (1, 3, 2), "resin"),
        ])],
        animation(0.8, sac={
            "rotation": {"0.0": [9, 0, -9], "0.4": [-10, 32, 7], "0.8": [9, 0, -9]},
            "scale": {"0.0": [0.91, 1.12, 0.91], "0.4": [1.11, 0.89, 1.11], "0.8": [0.91, 1.12, 0.91]},
        }),
        animation(0.6, sac={
            "position": [0, 2.3, 0],
            "scale": {"0.0": [1.19, 0.56, 1.18], "0.3": [1.11, 0.68, 1.11], "0.6": [1.19, 0.56, 1.18]},
        }),
        {"resin"},
    ),
    "sculk_dart": (
        [bone("shaft", [
            cube((-1, -1, -4), (2, 2, 10), "chitin"),
            cube((-1.5, -1.5, -6), (3, 3, 3), "shard", (0, 0, 45), (0, 0, -4.5)),
            cube((-0.5, -0.5, -9), (1, 1, 4), "shard"),
            cube((-2.5, -0.5, 3), (2, 1, 5), "chitin", (0, -14, 0), (-1, 0, 3)),
            cube((0.5, -0.5, 3), (2, 1, 5), "chitin", (0, 14, 0), (1, 0, 3)),
            cube((-0.5, 0.8, -3), (1, 1, 6), "shard"),
        ])],
        animation(1.1, shaft={"rotation": {"0.0": [0, 0, 0], "1.1": [0, 0, 360]}}),
        None,
        {"shard"},
    ),
    "sentinel_rotor": (
        [bone("rotor", [
            cube((-3.5, 3, -1), (7, 2, 2), "bronze"),
            cube((-3.5, -5, -1), (7, 2, 2), "bronze"),
            cube((-5.5, -3, -1), (2, 6, 2), "bronze"),
            cube((3.5, -3, -1), (2, 6, 2), "bronze"),
            cube((-5.5, 3, -1.5), (2, 2, 3), "enamel"),
            cube((3.5, 3, -1.5), (2, 2, 3), "enamel"),
            cube((-5.5, -5, -1.5), (2, 2, 3), "enamel"),
            cube((3.5, -5, -1.5), (2, 2, 3), "enamel"),
            cube((-1.5, 4.25, -1.5), (3, 2, 3), "enamel"),
            cube((-1.5, -6.25, -1.5), (3, 2, 3), "enamel"),
        ])],
        animation(0.55, rotor={"rotation": {"0.0": [0, 0, 0], "0.55": [0, 0, -360]}}),
        None,
        {"enamel"},
    ),
    "blue_glob": (
        [bone("gel", [
            cube((-3.5, -2.5, -5), (7, 5, 7), "gel"),
            cube((-2.5, -1.5, -6), (5, 3, 2), "wet_skin"),
            cube((-2.5, 2.5, -4.5), (5, 1, 5), "wet_skin"),
            cube((-2.5, -3.5, -4.5), (5, 1, 6), "gel"),
            cube((-2.5, -1.5, 2), (5, 3, 3), "gel"),
            cube((0, 0.5, 4.5), (3, 2, 3), "wet_skin", (8, 17, 12), (1, 1, 5)),
            cube((-2, -1.8, 4.5), (2, 2, 2), "wet_skin", (-13, -18, 0), (-1, -1, 5)),
        ])],
        animation(0.7, gel={
            "rotation": {"0.0": [5, -7, 0], "0.35": [-4, 9, 180], "0.7": [5, -7, 360]},
            "scale": {"0.0": [0.93, 0.89, 1.15], "0.35": [1.06, 1.13, 0.90], "0.7": [0.93, 0.89, 1.15]},
        }),
        None,
        set(),
    ),
    "thorn_burr": (
        [
            bone("seed", [
                cube((-2.5, -2, -3.5), (5, 4, 7), "seed"),
                cube((-1.5, 2, -2.5), (3, 2, 5), "seed"),
                cube((-1, -1.5, -5), (2, 3, 2), "seed"),
                cube((-0.5, -0.5, 3), (1, 1, 3), "leaf", (-20, 0, 0), (0, 0, 3)),
                cube((-0.5, -3.5, -2), (1, 2, 1), "seed", (20, 0, -20), (0, -2, -2)),
            ]),
            bone("left_husk", [
                cube((-5.5, 0, -2), (4, 1, 4), "leaf", (0, 14, -24), (-2, 0, 0)),
                cube((-6.5, 0, -0.5), (2, 1, 2), "leaf", (0, 14, -24), (-2, 0, 0)),
            ], (-2, 0, 0), "seed"),
            bone("right_husk", [
                cube((1.5, -0.5, -1.5), (4, 1, 4), "leaf", (0, -20, 20), (2, 0, 0)),
                cube((4.5, -0.5, 0.5), (2, 1, 2), "leaf", (0, -20, 20), (2, 0, 0)),
            ], (2, 0, 0), "seed"),
        ],
        animation(0.8, seed={"rotation": {"0.0": [-12, 0, 5], "0.4": [15, 180, -20], "0.8": [-12, 360, 5]}},
                  left_husk={"rotation": {"0.0": [0, 0, 9], "0.4": [0, 0, -9], "0.8": [0, 0, 9]}},
                  right_husk={"rotation": {"0.0": [0, 0, -7], "0.4": [0, 0, 11], "0.8": [0, 0, -7]}}),
        None,
        set(),
    ),
}


class Atlas:
    def __init__(self):
        self.image = Image.new("RGBA", (SIZE, SIZE))
        self.glow = Image.new("RGBA", (SIZE, SIZE))
        self.x, self.y, self.row_height = 1, 1, 0

    def face(self, width, height, material, face, emissive):
        if self.x + width >= SIZE:
            self.x = 1
            self.y += self.row_height + 1
            self.row_height = 0
        assert self.y + height < SIZE, material
        u, v = self.x, self.y
        self.x += width + 1
        self.row_height = max(self.row_height, height)
        ramp, drawing = MATERIALS[material]
        colors = [ImageColor.getrgb(color) for color in ramp]
        for y in range(height):
            for x in range(width):
                sx, sy = x * 8 // width, y * 8 // height
                value = int(drawing[sy][sx]) - 1
                if face in ("south", "west") and value < 4:
                    value = max(0, value - 1)
                elif face == "up" and value == 1:
                    value = 2
                elif face == "down":
                    value = max(0, value - 1)
                pixel = (*colors[value], 255)
                self.image.putpixel((u + x, v + y), pixel)
                if emissive and value == 4:
                    self.glow.putpixel((u + x, v + y), pixel)
        return {"uv": [u, v], "uv_size": [width, height]}


def export_cube(spec, atlas, glow_materials):
    origin, size, material, rotation, pivot = spec
    x, y, z = size
    faces = {"north": (x, y), "east": (z, y), "south": (x, y), "west": (z, y), "up": (x, z), "down": (x, z)}
    data = {"origin": origin, "size": size,
            "uv": {face: atlas.face(*dims, material, face, material in glow_materials) for face, dims in faces.items()}}
    if rotation is not None:
        data.update(rotation=rotation, pivot=pivot)
    return data


def export(name, bones, flight, rest, glow_materials):
    atlas = Atlas()
    geometry = []
    for bone_name, cubes, pivot, parent in bones:
        data = {"name": bone_name, "pivot": pivot, "cubes": [export_cube(c, atlas, glow_materials) for c in cubes]}
        if parent is not None:
            data["parent"] = parent
        geometry.append(data)
    model = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {
            "identifier": "geometry." + name, "texture_width": SIZE, "texture_height": SIZE,
            "visible_bounds_width": 2, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0, 0],
        }, "bones": geometry,
    }]}
    animations = {"flight": flight}
    if rest is not None:
        animations["rest"] = rest
    clips = {"format_version": "1.8.0", "animations": animations}
    for directory, suffix, data in (("geo", "geo", model), ("animations", "animation", clips)):
        path = ASSETS / directory / "projectile"
        path.mkdir(exist_ok=True)
        (path / f"{name}.{suffix}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    textures = ASSETS / "textures/entity/projectile"
    textures.mkdir(exist_ok=True)
    atlas.image.save(textures / f"{name}.png")
    glow_path = textures / f"{name}_glowmask.png"
    if atlas.glow.getchannel("A").getbbox():
        atlas.glow.save(glow_path)
    else:
        glow_path.unlink(missing_ok=True)


if __name__ == "__main__":
    for name, rig in RIGS.items():
        export(name, *rig)
