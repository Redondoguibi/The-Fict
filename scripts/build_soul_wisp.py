"""Derive animated Sift soul wisps from the project's original soul artwork.

The source sprite is kept intact; generated frames bend the tail without
redrawing the face or replacing the source with generic glowing shapes.
Run from the project root: python scripts/build_soul_wisp.py
"""
from math import pi, sin
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PARTICLES = ROOT / "src/main/resources/assets/thefict/textures/particle"
SOURCE = PARTICLES / "soul.png"
FRAMES = 12
WIDTH = 96
HEIGHT = 96

source = Image.open(SOURCE).convert("RGBA")
pixels = source.load()
for index in range(FRAMES):
    phase = index * (2 * pi / FRAMES)
    image = Image.new("RGBA", (WIDTH, HEIGHT))
    out = image.load()
    for y in range(HEIGHT):
        progress = y / (HEIGHT - 1)
        # Keep the ghost's face readable. Compress the exceptionally long
        # straight tail, allowing it to flow instead of behaving as a rod.
        src_y = 3 + y if y <= 57 else 60 + (y - 57) * (210.0 / 38)
        bend = (progress ** 1.8) * (
            8.2 * sin(phase + y * 0.072)
            + 2.8 * sin(phase * 0.7 - y * 0.041)
        )
        head_motion = 1.15 * sin(phase)
        sway = head_motion + bend
        width_scale = (1.0 + 0.055 * sin(phase - y * 0.065)) * (
            1.0 - 0.24 * max(0.0, (progress - 0.67) / 0.33)
        )
        opacity = 1.0
        if progress > 0.66:
            fade = (progress - 0.66) / 0.34
            opacity = 1.0 - 0.83 * fade * fade
        for x in range(WIDTH):
            src_x = int(round(136.5 + (x - 47.5 - sway) / width_scale))
            iy = int(round(src_y))
            if 0 <= src_x < source.width and 0 <= iy < source.height:
                r, g, b, a = pixels[src_x, iy]
                if a:
                    out[x, y] = (r, g, b, int(a * opacity))
    image.save(PARTICLES / f"soul_wisp_{index:02d}.png", optimize=True)
print(f"Generated {FRAMES} animated soul frames from {SOURCE}")
