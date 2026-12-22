#!/usr/bin/env python3
"""Draws the item textures and the mod icon. Needs Pillow. Run from the repository root:
    python3 -I tools/make-art.py
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

RESOURCES = Path("src/main/resources")
ITEMS = RESOURCES / "assets/create_cookie_factory/textures/item"

# Butter-yellow dough, dark to light, and cocoa.
DOUGH = {"0": "#8a5f33", "1": "#b3854a", "2": "#d3a765", "3": "#e6c283", "4": "#f3d9a2", "5": "#fcecc6"}
COCOA = {"a": "#3b200f", "b": "#5e3618", "c": "#84522b"}

# A scoop of dough: a smooth dome on a ragged foot.
COOKIE_DOUGH = """
................
................
................
.....222221.....
...2244443321...
..224554443321..
..245544443331..
.22455444433321.
.23444443433321.
.23444434333221.
.22343333332221.
1243323433223211
1332213322113321
0111001110001110
.00...000...00..
................
"""

# A thin disc of dough with cocoa pressed in.
RAW_COOKIE = """
................
................
.....222222.....
...2244444422...
..244ba4544432..
.24454a4444cb31.
.2444444544ba31.
.24cb4544443331.
.24ba444ba44331.
.2444544a444321.
.1344444444b321.
.0133cb4543a210.
..013ba3333210..
...0112222110...
.....000000.....
................
"""


def paint(rows: str) -> Image.Image:
    colors = {k: tuple(bytes.fromhex(v[1:])) + (255,) for k, v in (DOUGH | COCOA).items()}
    rows = rows.split()
    assert len(rows) == 16 and all(len(row) == 16 for row in rows), [len(row) for row in rows]
    image = Image.new("RGBA", (16, 16))
    image.putdata([colors.get(c, (0, 0, 0, 0)) for row in rows for c in row])
    return image


ICON = 512
CENTER = ICON / 2
RADIUS = 238
RIM = 13
EDGE = 4
GRID = 64
ART = 34  # The cookie cog is pixel art on a 34x34 grid,
PIXEL = 12  # drawn with 12-pixel squares.


def cog() -> Image.Image:
    """A baked cookie shaped like a cogwheel, with chocolate chips and a white outline."""
    middle = ART / 2
    inside = set()
    for y in range(ART):
        for x in range(ART):
            dx, dy = x + 0.5 - middle, y + 0.5 - middle
            # Eight teeth of even width around a round body.
            turn = math.atan2(dy, dx)
            off = turn - round(turn / (math.tau / 8)) * (math.tau / 8)
            reach = math.hypot(dx, dy)
            if reach < 12.6 or (abs(reach * math.sin(off)) < 2.9 and reach * math.cos(off) < 15.6):
                inside.add((x, y))

    def around(p, reach=1):
        return [(p[0] + i, p[1] + j) for i in range(-reach, reach + 1) for j in range(-reach, reach + 1)]

    image = Image.new("RGBA", (ART, ART))
    outline = {q for p in inside for q in around(p)} - inside
    for p in outline:
        if 0 <= p[0] < ART and 0 <= p[1] < ART:
            image.putpixel(p, (255, 255, 255, 255))
    for x, y in inside:
        edge = any(q not in inside for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
        light = (x - middle) + (y - middle)
        color = "#e9a055" if light < -9 else "#dc8b42" if light < 8 else "#c67636"
        if edge:
            color = "#6b371a"
        elif any(q not in inside for q in around((x, y), 2)):
            color = "#f2b86f" if light < 0 else "#b0642d"
        image.putpixel((x, y), tuple(bytes.fromhex(color[1:])) + (255,))

    chip = {(1, 0): 0, (2, 0): 0, (0, 1): 0, (1, 1): 1, (2, 1): 0, (3, 1): 2, (0, 2): 0, (1, 2): 0, (2, 2): 2, (3, 2): 2,
            (1, 3): 2, (2, 3): 2}
    shades = [(110, 62, 34, 255), (160, 100, 62, 255), (62, 31, 16, 255)]
    for left, top in [(10, 8), (19, 7), (7, 15), (15, 14), (23, 14), (10, 22), (19, 21)]:
        for (dx, dy), shade in chip.items():
            image.putpixel((left + dx, top + dy), shades[shade])
    return image


def badge() -> Image.Image:
    """Round blueprint badge: blue gradient, faint grid, white rim with a dark edge."""
    scale = 4  # Draw large, then shrink for smooth edges.
    s = ICON * scale
    c, r = CENTER * scale, RADIUS * scale

    # The gradient is smooth, so it can be drawn small and scaled up.
    small = Image.new("RGBA", (ICON, ICON))
    light, dark = (118, 178, 236), (40, 96, 170)
    px = small.load()
    for y in range(ICON):
        for x in range(ICON):
            t = min(1.0, math.hypot(x - CENTER * 0.8, y - CENTER * 0.75) / (RADIUS * 1.35))
            px[x, y] = tuple(round(a + (b - a) * t) for a, b in zip(light, dark)) + (255,)
    inner = small.resize((s, s), Image.BICUBIC)

    grid = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(grid)
    for i in range(0, s + 1, GRID * scale):
        width = 3 * scale if (i // (GRID * scale)) % 2 == 0 else scale
        draw.line([(i, 0), (i, s)], fill=(190, 225, 255, 70), width=width)
        draw.line([(0, i), (s, i)], fill=(190, 225, 255, 70), width=width)
    inner = Image.alpha_composite(inner, grid)

    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).ellipse([c - r, c - r, c + r, c + r], fill=255)
    out = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    draw = ImageDraw.Draw(out)
    for reach, color in [(r + (RIM + EDGE) * scale, (29, 63, 115, 255)), (r + RIM * scale, (255, 255, 255, 255))]:
        draw.ellipse([c - reach, c - reach, c + reach, c + reach], fill=color)
    out.paste(inner, (0, 0), mask)
    return out.resize((ICON, ICON), Image.LANCZOS)


def icon() -> Image.Image:
    art = cog().resize((ART * PIXEL, ART * PIXEL), Image.NEAREST)
    corner = (ICON - ART * PIXEL) // 2
    out = badge()
    alpha = Image.new("L", out.size, 0)
    alpha.paste(art.getchannel("A"), (corner, corner + 10))
    alpha = alpha.filter(ImageFilter.GaussianBlur(8)).point(lambda a: a * 0.45)
    shadow = Image.new("RGBA", out.size, (15, 40, 80, 0))
    shadow.putalpha(alpha)
    out = Image.alpha_composite(out, shadow)
    out.alpha_composite(art, (corner, corner))
    return out


ITEMS.mkdir(parents=True, exist_ok=True)
paint(COOKIE_DOUGH).save(ITEMS / "cookie_dough.png")
paint(RAW_COOKIE).save(ITEMS / "raw_cookie.png")
icon().save(RESOURCES / "icon.png")
