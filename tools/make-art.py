#!/usr/bin/env python3
"""Draws the item textures and the mod icon. Needs Pillow. Run from the repository root:
    python3 -I tools/make-art.py
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

RESOURCES = Path("src/main/resources")
TEXTURES = RESOURCES / "assets/create_cookie_factory/textures"
ITEMS = TEXTURES / "item"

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


def rgb(color: str) -> tuple[int, int, int]:
    return tuple(bytes.fromhex(color[1:]))


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def shades(color: str) -> dict[str, tuple]:
    """Six shades around a color, dark to light, for the disc letters 0 to 5."""
    c = rgb(color)
    return {"0": mix(c, (25, 12, 8), .62), "1": mix(c, (45, 22, 12), .38), "2": mix(c, (60, 30, 15), .16), "3": c,
            "4": mix(c, (255, 236, 190), .2), "5": mix(c, (255, 244, 214), .42)}


# The raw cookie without its cocoa: the shape all round cookies share.
DISC = [
    "................", "................", ".....222222.....", "...2244444422...", "..24444544432...", ".24454444443331.",
    ".24444454443331.", ".24454444443331.", ".24444444444331.", ".24445444443321.", ".13444444433321.", ".01334454333210.",
    "..013333333210..", "...0112222110...", ".....000000.....", "................"]


def disc(color: str) -> Image.Image:
    tones = shades(color)
    image = Image.new("RGBA", (16, 16))
    image.putdata([tones[c] + (255,) if c in tones else (0, 0, 0, 0) for row in DISC for c in row])
    return image


def draw(image: Image.Image, art: str, colors: dict[str, str], solid=True) -> Image.Image:
    """Paints letters over an image. With solid, only where the image already has something."""
    rows = [row for row in art.strip("\n").split("\n")]
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in colors and x < image.width and y < image.height and (not solid or image.getpixel((x, y))[3]):
                image.putpixel((x, y), rgb(colors[c]) + (255,))
    return image


CHIPS = """
................
................
................
......ab........
....a......b....
..........ab....
...ab...........
...b....a.......
........ab...a..
..a..........b..
......b.........
.....ab....a....
.........b......
"""
CHOCOLATE = {"a": "#3b200f", "b": "#6b3d1f"}

HAUNTED = """
................
................
................
................
....ww..........
................
....ee...ee.....
....ee...ee.....
....e.....e.....
................
......eeee......
......eeee......
.......ee.......
"""
SOGGY = """
................
................
................
......ab....w...
....a......w....
...d.......ab...
...ab...d.......
...b....a....d..
...w....ab......
..a.........b...
..d...b...w.....
.....ab....a....
....w....d......
"""
HONEY = """
................
................
................
.....hhhhh......
...hhHwhhhhh....
...hwhhhhhhhh...
..hhhhhhhHhhhh..
..hHhhhhhhhwhh..
..Hhh.hhhhhhhH..
...H..hHhh.hH...
......H.hh..H...
.........H......
"""
CINDER = """
................
................
......y.........
.....o....r.....
...r....y...o...
..o..yo.........
...r......oy....
.....r..o..r....
..y...oy.....o..
..o........r....
....r...o..y....
.....y.....o....
......r..r......
"""
CARDBOARD = """
................
................
.....t..t..t....
...t..t..t..t...
..t..t..t..t....
...t..t..t..t...
..t..t..t..t....
...tkkkkkkkk.t..
..t.kpppppppk...
...tkkkkkkkk.t..
..t..t..t..t....
...t..t..t..t...
....t..t..t.....
"""
STUDY = """
................
................
................
......gG........
.....gyG...gG...
.....GG...gyG...
...gG......GG...
..gyyG..........
...GG...gG......
.......gyyG.gG..
....gG..GGG.GG..
....GG..........
.........gG.....
"""
REDSTONE = """
................
................
................
........r.......
...R....R.......
....r..rRr...R..
.....r.R.r..r...
......rRRr.r....
...rRrRRWRrRr...
......rRRr......
....rR..R.r.....
...r....r..r....
........R.......
"""
CLOCK = """
................
................
.....gggggg.....
...ggGGGGGGgg...
..gGcccckcccGg..
..Gcccccckccccg.
.gGccccckkcccGg.
.gcccccckkccccg.
.gkcccckkkkkkcg.
.gcccccckkccccg.
.gGcccccccccGGg.
..gcccccccccgg..
..ggGcccckcGgg..
...ggGGGGGggg...
.....gggggg.....
"""
CLOCK_RIM = """
................
................
.....gggggg.....
...ggG....Ggg...
..gG........Gg..
..G.............
.g..............
.g..............
.g............g.
..............g.
.............Gg.
............gg..
...G......Ggg...
...ggGGGGGggg...
.....gggggg.....
"""
CRUMB = """
................
................
.......r..y.....
....k.p...k.....
...r..t.y..r....
....y....k...p..
..p..k.r...t....
...t....p..y....
..k..y.....k.r..
....r..t.k......
..y...k....r....
....p...y.t.....
.....t.r..k.....
"""
# Resources pressed into a cookie, from dark to light: d, m, l.
NUGGETS = """
................
................
................
.....mm.........
....mlm...mm....
....mmd..mlmm...
..........mmd...
...mm...........
..mlmm..mm...m..
..mmmd.mlmm.mm..
...dd..mmmd.....
........dd......
.....mm.........
.....md....m....
"""
GEMS = """
................
................
.......l........
......lmd...l...
...l...d...lmd..
..lmd.....lmmmd.
..lmmd..l..mmd..
...md..lmd..d...
...d..lmmmd.....
.......mmd......
...l....d..l....
..lmd.....lmd...
...d.......d....
"""
SHARDS = """
................
................
........l.......
....l..lm...l...
....lm.md...lm..
.....md......d..
......d..l......
..l......lm.....
..lm.....mmd.l..
...md.l...md.lm.
....d.lm...d..d.
.......md.......
........d..l....
"""
DUST = """
................
................
.......m........
....l....m..l...
...m..d.l..m....
.....ml......d..
..d.m....md.....
......d.l..m.l..
..l.m....d......
...d...ml...m...
.....l......d...
...m...d.m.l....
.....m..l.......
"""
STUDS = {
    "coal": (GEMS, "#3b3836"), "iron": (NUGGETS, "#d8d8d8"), "copper": (NUGGETS, "#e07b53"), "gold": (NUGGETS, "#f9d849"),
    "zinc": (NUGGETS, "#b7cbb9"), "brass": (NUGGETS, "#b98a2c"), "andesite": (NUGGETS, "#8c9088"), "lapis": (DUST, "#2f56c4"),
    "quartz": (SHARDS, "#ede6dc"), "amethyst": (SHARDS, "#a678e8"), "prismarine": (SHARDS, "#6fc0ac"), "glowstone": (DUST, "#ffe08a"),
    "emerald": (GEMS, "#2fcb66"), "diamond": (GEMS, "#5de3dc"), "obsidian": (DUST, "#4b3a6b"), "netherite": (NUGGETS, "#5a4a4c")}


def studded(dough: str, art: str, color: str) -> Image.Image:
    """A cookie that has taken on some of the color of the resource in it."""
    def hexed(c):
        return "#%02x%02x%02x" % c
    c = rgb(color)
    body = disc(hexed(mix(rgb(dough), c, .3)))
    return draw(body, art, {"d": hexed(mix(c, (20, 12, 20), .5)), "m": color, "l": hexed(mix(c, (255, 255, 255), .6))})


FACE = """
................
................
................
................
................
....wk....wk....
....kk....kk....
....kk....kk....
................
......k..k......
......kkkk......
.......mm.......
"""
SPOTS = """
................
................
.........ss.....
....ss....sss...
...sss.....ss...
...ss...........
.............s..
............ss..
..s.........ss..
..ss............
...s............
.....s.....ss...
....sss...sss...
.....s.....s....
"""
# A round cookie folded over a slip of paper.
FORTUNE = """
................
................
................
......2222......
....22444422....
...2445544432...
..245544444332..
..244444444331..
.24443322333331.
.2443wwww1333331
.133wwwwww133321
.0121pwwpw.13210
..000..www..000.
.......wpww.....
........www.....
................
"""
CRUMBS = """
................
................
................
................
................
........24......
...24...31......
...31.......2...
.......245..1...
..45...2331.....
..31.24431a.45..
.....23a3321331.
.24.2433331.110.
.3124311331145..
..0110..0110310.
................
"""


def folded(color: str) -> Image.Image:
    tones = shades(color) | {"w": rgb("#f7f3e8"), "p": rgb("#b9b3a4")}
    image = Image.new("RGBA", (16, 16))
    image.putdata([tones[c] + (255,) if c in tones else (0, 0, 0, 0) for row in FORTUNE.split() for c in row])
    return image


def crumbs() -> Image.Image:
    tones = shades("#dc8b42") | {"a": rgb("#3b200f")}
    image = Image.new("RGBA", (16, 16))
    image.putdata([tones[c] + (255,) if c in tones else (0, 0, 0, 0) for row in CRUMBS.split() for c in row])
    return image


def dip(*layers: Image.Image) -> Image.Image:
    """Chocolate over the lower half of a cookie, along a wavy edge."""
    shape = Image.new("RGBA", (16, 16))
    for layer in layers:
        shape = Image.alpha_composite(shape, layer)
    out = Image.new("RGBA", (16, 16))
    wave = [0, 0, 1, 1, 0, -1, -1, 0, 1, 2, 1, 0, 0, -1, 0, 0]
    for x in range(16):
        edge = 11 - x // 3 + wave[x]
        for y in range(16):
            if shape.getpixel((x, y))[3] and y >= edge:
                rim = y == 15 or x == 15 or not shape.getpixel((x, min(y + 1, 15)))[3] or not shape.getpixel((min(x + 1, 15), y))[3]
                color = "#8a5630" if y == edge else "#3a1f0f" if rim else "#7a4826" if (x + y) % 7 == 0 and y < edge + 3 else "#5e3618"
                out.putpixel((x, y), rgb(color) + (255,))
    return out


def ellipse_layer(cx, cy, rx, ry, height, gray) -> Image.Image:
    """A thick gray disc seen at an angle, ready to be tinted."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            def inside(shift):
                return ((x + .5 - cx) / rx) ** 2 + ((y + .5 - cy - shift) / ry) ** 2 <= 1
            if inside(0):
                light = 235 if (x + y) < cx + cy - 3 else 212 if (x + y) < cx + cy + 4 else 190
                image.putpixel((x, y), (light, light, light, 255))
            elif any(inside(h) for h in range(1, height + 1)):
                image.putpixel((x, y), (gray, gray, gray, 255))
    return image


def over(base: Image.Image, colors: dict) -> Image.Image:
    out = Image.new("RGBA", base.size)
    for (x, y), color in colors.items():
        out.putpixel((x, y), rgb(color) + (255,))
    return out


def sandwich(gap: int) -> dict[str, Image.Image]:
    """Bottom cookie, top cookie and the cream between them. The gap closes when the sandwich is pressed."""
    bottom = ellipse_layer(8, 10, 7, 3.4, 2, 140)
    top = ellipse_layer(8, 7 - gap, 7, 3.4, 2, 140)
    cream = Image.new("RGBA", (16, 16))
    band = ellipse_layer(8, 9, 6.6, 3.2, 1, 0)
    for y in range(16):
        for x in range(16):
            if band.getpixel((x, y))[3] and not top.getpixel((x, y))[3]:
                cream.putpixel((x, y), rgb("#fff6dc" if (x * 3 + y) % 5 else "#eedcae") + (255,))
    drips = {3: 12, 8: 13, 12: 12}
    for x, y in drips.items():
        cream.putpixel((x, y), rgb("#eedcae") + (255,))
    chips = {(5, 6 - gap): "#4a2813", (9, 5 - gap): "#4a2813", (11, 7 - gap): "#4a2813", (7, 8 - gap): "#4a2813", (4, 8 - gap): "#4a2813"}
    return {"bottom": bottom, "top": top, "cream": Image.alpha_composite(cream, over(cream, chips))}


def open_cream() -> Image.Image:
    """Cream spread on the bottom cookie, seen whole while nothing lies on it."""
    image = ellipse_layer(8, 9, 5.6, 2.5, 1, 0)
    for y in range(16):
        for x in range(16):
            p = image.getpixel((x, y))
            if p[3]:
                image.putpixel((x, y), rgb("#fffbea" if p[0] > 230 else "#fff0cb" if p[0] > 200 else "#e8d5a4") + (255,))
    return image


def gray_disc(raw: bool) -> Image.Image:
    """The body of a mob cookie, tinted in the mob's color. Raw ones are paler."""
    tones = {"0": 105, "1": 150, "2": 185, "3": 215, "4": 238, "5": 255}
    image = Image.new("RGBA", (16, 16))
    data = []
    for row in DISC:
        for c in row:
            v = tones.get(c)
            data.append((0, 0, 0, 0) if v is None else (min(255, v + 25 * raw),) * 3 + (255,))
    image.putdata(data)
    return image


def dough_rim() -> Image.Image:
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(DISC):
        for x, c in enumerate(row):
            near = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if c != "." and any(not (0 <= a < 16 and 0 <= b < 16) or DISC[b][a] == "." for a, b in near):
                image.putpixel((x, y), rgb(DOUGH["1" if y > 8 else "3"]) + (255,))
    return image


def giant_top(color: str, chips: dict[str, str]) -> Image.Image:
    """The 16x16 top of a giant cookie. Only its middle 14 pixels show."""
    tones = shades(color)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x - 1, y - 1, 14 - x, 14 - y)
            corner = (x < 3 or x > 12) and (y < 4 or y > 11)
            noise = (x * 7 + y * 13 + x * y) % 11
            image.putpixel((x, y), tones["2" if edge <= 0 or corner else "5" if noise == 0 else "3" if noise < 4 else "4"] + (255,))
    for x, y in [(4, 3), (9, 2), (12, 5), (7, 6), (3, 8), (10, 9), (6, 11), (12, 12), (8, 13)]:
        for dx, dy, c in [(0, 0, "b"), (1, 0, "a"), (0, 1, "a"), (1, 1, "a")]:
            image.putpixel((min(x + dx, 15), min(y + dy, 15)), rgb(chips[c]) + (255,))
    return image


def giant_side(color: str, inside=False) -> Image.Image:
    tones = shades(color)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            tone = "4" if inside and y == 14 and x % 3 else "3" if y == 13 else "2" if y == 14 else "1"
            image.putpixel((x, y), tones[tone] + (255,))
    for x in (3, 7, 12):
        image.putpixel((x, 14), rgb("#3b200f") + (255,))
    return image


# Status effect icons, 9x9 pixels drawn twice as large.
EFFECTS = {
    "haunted": ("..wwwww..|.wwwwwww.|.wkkwkkw.|.wkkwkkw.|.wwwwwww.|.wwkkkww.|.wwwwwww.|.wwwwwww.|.w.www.w.", {"w": "#bdeef0", "k": "#1f4a52"}),
    "sticky": ("....h....|....h....|...hHh...|...hhh...|..hhhhh..|..hwhhh..|..hwhhH..|..hhhHH..|...HHH...", {"h": "#f5b335", "H": "#c9791b", "w": "#fff0b8"}),
    "climbing": ("b.......b|bbbbbbbbb|b.......b|b.......b|bbbbbbbbb|b.......b|b.......b|bbbbbbbbb|b.......b", {"b": "#c29a63"}),
    "bouncy": ("....a....|...aaa...|..aaaaa..|....a....|....a....|.........|.ggggggg.|gGgggggGg|ggggggggg", {"a": "#f2f2f2", "g": "#6cc25a", "G": "#2e6b2a"}),
    "unnoticed": (".........|.ccccccc.|cCCCtCCCc|cCCCtCCCc|cCCCCCCCc|cCkCCCkCc|cCCCCCCCc|cCCCCCCCc|ccccccccc", {"c": "#7d5a36", "C": "#c49a68", "t": "#e6cf9f", "k": "#1c120a"}),
    "radiant": ("....y....|.y..y..y.|..y.w.y..|...www...|yywwwwwyy|...www...|..y.w.y..|.y..y..y.|....y....", {"y": "#f0b840", "w": "#fff3c0"}),
    "blastproof": ("ooooooooo|oOOOOOOOo|oOOlOOOOo|oOlOOOOOo|oOOOOOOOo|.oOOOOOo.|.oOOOOOo.|..oOOOo..|...ooo...", {"o": "#2a2040", "O": "#5c4a85", "l": "#b9a5e8"}),
    "striding": ("......bbb|......bBB|......bBB|...bbbbBB|...bBBBBB|...bBBBBB|bbbbBBBBB|bBBBBBBBB|bBBBBBBBB", {"b": "#ffe39a", "B": "#c08a34"}),
    "reaching": ("......www|.......ww|......w.w|.....w...|....w....|...w.....|w.w......|ww.......|www......", {"w": "#f4eee6"}),
    "unshakable": ("...ggg...|..g...g..|..g...g..|.kkkkkkk.|.kKKKKKk.|kkKKKKKkk|kKKKKKKKk|kKKKKKKKk|kkkkkkkkk", {"g": "#a99a96", "k": "#2f2628", "K": "#6b595b"}),
    "charged": (".....rr..|....rr...|...rr....|..rrrrr..|....rr...|...rr....|..rr.....|..r......|.r.......", {"r": "#ff3b28"}),
}


def effect(art: str, colors: dict[str, str]) -> Image.Image:
    image = Image.new("RGBA", (9, 9))
    return draw(image, art.replace("|", "\n"), colors, solid=False).resize((18, 18), Image.NEAREST)


def items() -> dict[str, Image.Image]:
    baked = "#dc8b42"
    gold = {"g": "#a8741f", "G": "#f0c752", "c": "#e9b56a", "k": "#3b200f"}
    ember = {"o": "#d9542b", "y": "#f0a040", "r": "#6e2016"}
    out = {
        "cookie_dough": paint(COOKIE_DOUGH), "raw_cookie": paint(RAW_COOKIE),
        "charcoal_cookie": draw(draw(disc("#4a4440"), CHIPS, {"a": "#17120f", "b": "#241d19"}), CINDER.replace("r", ".").replace("y", "."), {"o": "#8a3a1e"}),
        "haunted_cookie": draw(disc("#6fc7c9"), HAUNTED, {"e": "#173f47", "w": "#e6ffff"}),
        "soggy_cookie": draw(disc("#9a7b5c"), SOGGY, {"a": "#4a3222", "b": "#6b4c35", "d": "#4f8fd0", "w": "#a9d4f5"}),
        "dipped_cookie": draw(disc(baked), CHIPS, CHOCOLATE),
        "sticky_cookie": draw(draw(disc(baked), CHIPS, CHOCOLATE), HONEY, {"h": "#f7b52c", "H": "#d4841a", "w": "#fff2bd"}),
        "raw_cinder_cookie": draw(disc("#c98f72"), CINDER, ember), "cinder_cookie": draw(disc("#93372a"), CINDER, ember | {"r": "#4a120c"}),
        "raw_cardboard_cookie": draw(disc("#dcc7a0"), CARDBOARD, {"t": "#c4ab80", "k": "#a88b5e", "p": "#eadcbb"}),
        "cardboard_cookie": draw(disc("#b58a5e"), CARDBOARD, {"t": "#94693f", "k": "#6e4a29", "p": "#d9c08f"}),
        "raw_fortune_cookie": folded(DOUGH["3"]), "fortune_cookie": folded("#e0a044"),
        "raw_study_cookie": draw(disc(DOUGH["3"]), STUDY, {"g": "#a6dc4c", "G": "#5f9a22", "y": "#f1ff9a"}),
        "study_cookie": draw(disc(baked), STUDY, {"g": "#8fd62f", "G": "#4b8418", "y": "#eaff7a"}),
        "raw_redstone_cookie": draw(disc("#e3b28d"), REDSTONE, {"r": "#c4261a", "R": "#e8402f", "W": "#ffb3a6"}),
        "redstone_cookie": draw(disc("#b9603a"), REDSTONE, {"r": "#a01208", "R": "#f0301c", "W": "#ffc4b8"}),
        "incomplete_clockwork_cookie": draw(draw(disc(baked), CHIPS, CHOCOLATE), CLOCK_RIM, gold),
        "clockwork_cookie": draw(disc(baked), CLOCK, gold),
        "cookie_crumbs": crumbs(),
        "crumb_cookie": draw(disc("#b8783c"), CRUMB, {"r": "#c2402c", "y": "#f0c752", "k": "#2f1a0e", "p": "#6fc7c9", "t": "#e8cf9a"}),
        "raw_mob_cookie_base": gray_disc(True), "mob_cookie_base": gray_disc(False),
    }
    for name, (art, color) in STUDS.items():
        out[f"raw_{name}_cookie"] = studded(DOUGH["3"], art, color)
        out[f"{name}_cookie"] = studded(baked, art, color)
    out["dipped_cookie"].alpha_composite(dip(out["dipped_cookie"]))
    for name in ("raw_mob_cookie", "mob_cookie"):
        shape = out[name + "_base"]
        spots = draw(shape.copy(), SPOTS, {"s": "#ffffff"})
        out[name + "_spots"] = Image.new("RGBA", (16, 16))
        out[name + "_spots"].putdata([p if c == "s" and p[3] else (0, 0, 0, 0) for p, c in zip(
            spots.getdata(), "".join(row.ljust(16, ".") for row in SPOTS.strip("\n").split("\n")).ljust(256, "."))])
        out[name + "_face"] = draw(dough_rim() if name.startswith("raw") else Image.new("RGBA", (16, 16)), FACE,
                                   {"k": "#1a100a", "w": "#ffffff", "m": "#8e2f2f"}, solid=False)
    pressed, loose = sandwich(0), sandwich(2)
    out |= {f"cookie_sandwich_{part}": image for part, image in pressed.items()}
    out |= {"open_cookie_sandwich_bottom": loose["bottom"], "open_cookie_sandwich_top": loose["top"], "open_cookie_sandwich_cream": open_cream(),
            "open_cookie_sandwich_filling": loose["cream"]}
    for name in ("charcoal", "haunted", "soggy", "sticky", "cinder", "cardboard", "fortune", "study", "redstone", "clockwork", "crumb", *STUDS):
        out[f"{name}_cookie_dip"] = dip(out[f"{name}_cookie"])
    out["mob_cookie_dip"] = dip(out["mob_cookie_base"])
    out["cookie_sandwich_dip"] = dip(*pressed.values())
    for name, color in [("raw_giant_cookie", DOUGH["3"]), ("giant_cookie", baked)]:
        slab = ellipse_layer(8, 7.5, 7.9, 5, 2, 140)
        tones = shades(color)
        slab.putdata([(0, 0, 0, 0) if not p[3] else tones["1" if p[0] < 150 else "3" if p[0] < 200 else "4" if p[0] < 230 else "5"] + (255,)
                      for p in slab.getdata()])
        for x, y in [(5, 4), (9, 4), (12, 6), (3, 7), (7, 7), (10, 9), (6, 10)]:
            slab.putpixel((x, y), rgb("#6b3d1f") + (255,))
            slab.putpixel((x + 1, y), rgb("#3b200f") + (255,))
        out[name] = slab
    return out


def main():
    for folder in ("item", "block", "mob_effect"):
        (TEXTURES / folder).mkdir(parents=True, exist_ok=True)
    for name, image in items().items():
        image.save(ITEMS / f"{name}.png")
    # The raw block is tinted browner as it bakes, so it starts nearly white.
    chips = {"a": "#3b200f", "b": "#6b3d1f"}
    giant_top("#efd6a4", chips).save(TEXTURES / "block/raw_giant_cookie_top.png")
    giant_side("#efd6a4").save(TEXTURES / "block/raw_giant_cookie_side.png")
    giant_top("#dc8b42", chips).save(TEXTURES / "block/giant_cookie_top.png")
    giant_side("#dc8b42").save(TEXTURES / "block/giant_cookie_side.png")
    giant_side("#e8a862", inside=True).save(TEXTURES / "block/giant_cookie_inside.png")
    for name, (art, colors) in EFFECTS.items():
        effect(art, colors).save(TEXTURES / f"mob_effect/{name}.png")
    icon().save(RESOURCES / "icon.png")


if __name__ == "__main__":
    main()
