#!/usr/bin/env python3
"""Draws the item, block and effect textures and the mod icon. Needs Pillow. Run from the repository root:
    python3 -I tools/make-art.py

Most textures are pixel maps: one letter per pixel, colored by a palette. Digits are a surface from dark (1) to light (4);
T, R and B are its outline at the top, the right and the bottom. Metals, gems and chocolate go from w (glint) over l, m and d to k.
"""
import json
import math
import random
import shutil
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter

RESOURCES = Path("src/main/resources")
TEXTURES = RESOURCES / "assets/create_cookie_factory/textures"


def rgb(color) -> tuple[int, int, int]:
    return tuple(bytes.fromhex(color[1:])) if isinstance(color, str) else color


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(rgb(a), rgb(b)))


def colors(text: str) -> dict[str, str]:
    """"w#ffffff k#000000" as a palette."""
    return {part[0]: part[1:] for part in text.split()}


def rows(art: str) -> list[str]:
    lines = art.strip("\n").split("\n")
    assert len({len(line) for line in lines}) == 1, [f"{line} {len(line)}" for line in lines]
    return lines


def paint(art: str, palette: dict, top=0) -> Image.Image:
    """A 16x16 picture of a map that starts at row top."""
    image = Image.new("RGBA", (16, 16))
    for y, line in enumerate(rows(art), top):
        for x, letter in enumerate(line):
            if letter in palette:
                color = palette[letter]
                image.putpixel((x, y), rgb(color) + (255,) if len(color) != 4 else color)
    return image


def layered(*images: Image.Image) -> Image.Image:
    out = Image.new("RGBA", images[0].size)
    for image in images:
        out = Image.alpha_composite(out, image)
    return out


# Dough and cookies

def baked(color: str) -> dict:
    """A cookie's palette around its main color. Shadows turn red and highlights yellow, as in the vanilla cookie."""
    return {"4": mix(color, "#ffeeb4", .36), "3": rgb(color), "2": mix(color, "#8c3a14", .17), "1": mix(color, "#7a3014", .34),
            "T": mix(color, "#6a2e12", .42), "R": mix(color, "#4a1e10", .62), "B": mix(color, "#22100a", .84)}


def dough(color: str) -> dict:
    """Unbaked, so paler, softer and without a dark crust."""
    return {"4": mix(color, "#fffbe6", .5), "3": rgb(color), "2": mix(color, "#a97f45", .32), "1": mix(color, "#8d6636", .55),
            "T": mix(color, "#8a6334", .66), "R": mix(color, "#6d4b28", .8), "B": mix(color, "#4a321c", .92)}


BAKED, RAW = "#e59a50", "#ecd59f"
CHOCOLATE = colors("w#d59a70 l#96563a m#6d3826 d#4b231b k#2b110f")
CHIP = colors("c#7a4630 k#3a1b12")

COOKIE = """
.....TTTTTT.....
...TT334343TT...
..T3444333432T..
.T344333343323R.
.T443333333332R.
.T433343333232R.
.T333333332332R.
.R334333323221R.
.BR2333232211RB.
..BR22221211RB..
...BBRRRRRRBB...
.....BBBBBB.....
"""
RAW_COOKIE = """
......TTTT......
....TT4443TT....
...T44443333T...
..T4444333332R..
..T4443333332R..
..T4433333322R..
..R4333333221R..
..R3333322211R..
...R32222211R...
....RR2111RR....
......BBBB......
"""
BODY = "1234"


def cookie(palette: dict, raw=False) -> Image.Image:
    return paint(RAW_COOKIE, palette, 3) if raw else paint(COOKIE, palette, 2)


def body(raw=False) -> set:
    """The pixels of a round cookie inside its outline."""
    top, art = (3, RAW_COOKIE) if raw else (2, COOKIE)
    return {(x, y) for y, line in enumerate(rows(art), top) for x, letter in enumerate(line) if letter in BODY}


def press(base: Image.Image, art: str, palette: dict, top=0, raw=False) -> Image.Image:
    """Puts a map on a round cookie without touching its outline."""
    picture, inside = paint(art, palette, top), body(raw)
    out = base.copy()
    for y in range(16):
        for x in range(16):
            if (x, y) in inside and picture.getpixel((x, y))[3]:
                out.putpixel((x, y), picture.getpixel((x, y)))
    return out


# Things pressed into cookies, each shaped like its item.
STAMPS = {
    "chip": "ck|kk", "bit": "k", "speck": "m", "glint": "l",
    "nugget": ".ll.|lwmd|mmmd|.dk.", "pebble": "lw.|mmd|.dk",
    "chunk": ".wlm|wlmd|lmdd|dkk.", "crumb": "lm|dk",
    "gem": ".wl.|wlmm|lmmd|.dd.", "spark": ".l.|lwm|.d.",
    "emerald": ".l.|wlm|wmd|lmd|.k.", "splinter": "wl|md|.k",
    "shard": "..wl|.lmd|lmd.|dk..", "sliver": ".wl|lmd|dk.",
    "crystal": ".w.|wlm|wlm|lmd|dkd", "spike": ".w|lm|dk",
    "prism": "..w.|.lmd|lwmd|kddk", "flake": ".l.|lmd|kk.",
    "lump": ".ml.|mwmd|mmdk|.kk.", "nub": "lm|kk",
    "scrap": "..lwm|dlmdm|mdmdk|kkk..", "strip": ".lm|mdk",
}


def studded(raw: bool, color: str, palette: dict, layout: list) -> Image.Image:
    """A cookie with stamps on it: (name, x, y)."""
    image = cookie(dough(mix(RAW, color, .7)) if raw else baked(color), raw)
    inside = body(raw)
    for name, left, top in layout:
        for y, line in enumerate(STAMPS[name].split("|"), top):
            for x, letter in enumerate(line, left):
                if letter in palette and (x, y) in inside:
                    image.putpixel((x, y), rgb(palette[letter]) + (255,))
    return image


CHIPS = [("chip", 5, 4), ("chip", 10, 5), ("chip", 3, 7), ("chip", 7, 8), ("chip", 11, 9), ("bit", 8, 3), ("bit", 8, 6), ("bit", 5, 10), ("bit", 9, 11)]
RAW_CHIPS = [("chip", 5, 5), ("chip", 9, 5), ("chip", 7, 8), ("chip", 4, 9), ("chip", 10, 9), ("bit", 4, 7), ("bit", 8, 11), ("bit", 12, 7)]

# Where the pieces lie. Every place is inside the smaller raw cookie too.
WIDE = lambda big, small, bit: [(big, 4, 4), (big, 9, 6), (small, 5, 9), (bit, 9, 4), (bit, 10, 11), (bit, 3, 8), (bit, 7, 7)]
TURNED = lambda big, small, bit: [(big, 8, 4), (big, 3, 7), (small, 9, 9), (bit, 5, 5), (bit, 12, 7), (bit, 7, 11), (bit, 12, 9)]
TALL = lambda big, small, bit: [(big, 4, 4), (big, 9, 5), (small, 7, 9), (bit, 8, 4), (bit, 5, 10), (bit, 12, 5), (bit, 11, 10)]

# For each resource: the cookie around it, its palette from the vanilla or Create item, and how it lies in the dough.
STUDS = {
    "coal": ("#b87a48", "w#74747f l#4c4c55 m#33323a d#1f1d24 k#100e13", WIDE("lump", "nub", "speck")),
    "iron": ("#e6a566", "w#ffffff l#dde4e6 m#a9b2b6 d#717c83 k#464e55", WIDE("nugget", "pebble", "speck")),
    "copper": ("#e58f55", "w#ffd9c2 l#f59a72 m#d0644a d#97402f k#672722", TURNED("nugget", "pebble", "speck")),
    "gold": ("#eda949", "w#fffcd0 l#fee24c m#f0b01d d#b96d10 k#7b3a0a", WIDE("nugget", "crumb", "glint")),
    "zinc": ("#e2b07a", "w#f8fff6 l#cff2d2 m#9acca8 d#54806d k#2f5148", TURNED("nugget", "crumb", "speck")),
    "brass": ("#cf8a4a", "w#fff7c8 l#ffd673 m#dc9d42 d#98582a k#643220", TALL("nugget", "pebble", "speck")),
    "andesite": ("#c99566", "w#f4f4ec l#cdcec4 m#9da199 d#686e6a k#3a4141", TURNED("chunk", "pebble", "speck")),
    "lapis": ("#d79a63", "w#a9c2fa l#5c86e6 m#345fc8 d#1f3f9c k#12286e", WIDE("chunk", "pebble", "speck")),
    "quartz": ("#e8ab74", "w#fffffb l#f3ece3 m#dbcdbf d#ac9789 k#7a645a", TALL("crystal", "spike", "glint")),
    "amethyst": ("#d99480", "w#fee6f1 l#cfa1f4 m#a175df d#7049ae k#4b2d83", [("shard", 4, 4), ("shard", 8, 7), ("sliver", 10, 4), ("sliver", 4, 9), ("glint", 7, 9), ("speck", 3, 7), ("speck", 12, 8), ("speck", 8, 4)]),
    "prismarine": ("#cfa36c", "w#effdf1 l#9fe3d3 m#58b5a6 d#2f7f78 k#1f5553", WIDE("prism", "flake", "speck")),
    "glowstone": ("#c98a55", "w#ffffff l#fff0a8 m#ffc95c d#d98a35 k#8a4d20",
                  [("nugget", 4, 4), ("spark", 9, 4), ("nugget", 8, 8), ("spark", 4, 9), ("glint", 7, 7), ("glint", 12, 7), ("speck", 3, 7), ("glint", 12, 10)]),
    "emerald": ("#d9a55c", "w#dcffe6 l#45f588 m#18c747 d#0a8b2d k#04521a", TALL("emerald", "splinter", "speck")),
    "diamond": ("#dfab70", "w#ffffff l#a5fcea m#4cedda d#20b4ae k#11727a", WIDE("gem", "spark", "speck")),
    "obsidian": ("#a5684f", "w#c3a6ea l#7552a8 m#463272 d#291b47 k#140b26",
                 [("chunk", 8, 4), ("pebble", 4, 5), ("chunk", 5, 8), ("pebble", 10, 9), ("glint", 12, 7), ("speck", 3, 9), ("speck", 6, 4), ("speck", 9, 11)]),
    "netherite": ("#9c6244", "w#a5938e l#745a57 m#543835 d#38221f k#1d100f",
                  [("scrap", 4, 4), ("scrap", 7, 8), ("strip", 10, 5), ("strip", 4, 9), ("speck", 9, 4), ("speck", 3, 7)]),
}

CHARCOAL = colors("4#645b56 3#4d4542 2#3d3634 1#2f2927 T#38312f R#241e1d B#110d0d k#191313 e#c94f1c y#ffab45")
CHARCOAL_CRACKS = """
.....k...k......
......k..ek.....
.......kk.yk..k.
..kk....ek...k..
....ek.k..kek...
.....yk....yk...
...k..ke....k...
....k...ky......
"""
HAUNTED = colors("4#d2fbf2 3#8fe3dd 2#66c6c8 1#48a3ab T#3c8f99 R#246170 B#0f323f k#0c2833 e#1f5566")
HAUNTED_FACE = """
...kkk....kkk...
..kkkk....kkkk..
..keek....keek..
...ek......ke...
......kkkk......
......keek......
......keek......
.......kk.......
"""
SOGGY = colors("4#c9aa83 3#b18c66 2#9c7752 1#846143 T#86633f R#5f422c B#2f2019 k#4a2e1f c#7b5638 w#d9efff l#8dc2f7 d#4a86dc")
SOGGY_SPOTS = """
......kc........
....c.ck....w...
...w........ld..
...ld..kc...d...
.......ckc...k..
.kc..c..c...ck..
..c.w........c..
...ld...kc.w....
........c.ld....
"""
STICKY = colors("w#fff6bf l#ffd54e m#f7ac1e d#d97c10 k#a34f0d")
STICKY_HONEY = """
.....lllmmm.....
...lllwlmmmmd...
..llwwlmmmmmmd..
..lwllmmmlwmmd..
..llmmmmmlmmmd..
..mmmdmmmmmmdd..
..dmmkdmmdmmkd..
...dm..dm.dm....
...km...d..d....
....k...k.......
"""
CINDER = colors("4#cf6650 3#ab453b 2#91332f 1#752626 T#762a27 R#51181b B#280a10 k#451114 r#e0561f o#ff9a35 y#ffe08a")
RAW_CINDER = dough("#d9977c") | colors("k#a3483a r#cf4a24 o#f28a3c y#ffd98a")
CINDER_SPECKS = """
.....ro...k.....
...k.oyr...ro...
.......r..k.y...
..oy..k.....r.k.
...r....oy......
.k...ro..rk..o..
....k.y.....kr..
......r..ko.....
"""
CARDBOARD = colors("4#edcb9e 3#d9b283 2#c79c6b 1#b18556 T#a2774b R#775230 B#432b19 a#c0935f b#e8c594 t#f4ecd0 u#d8caa0")
RAW_CARDBOARD = dough("#e0cda6") | colors("a#cdb68b b#f3e7c9 t#fdf8e6 u#e3d6b4")
CARDBOARD_RIDGES = """
......bbtubb....
...bbbbbtubbbb..
...aaaaatuaaaa..
..bbbbbbtubbbbb.
..aaaaaatuaaaaa.
..bbbbbbtubbbbb.
..aaaaaatuaaaaa.
..bbbbbbtubbbb..
...aaaaatuaaa...
....aaaatuaa....
"""
EXPERIENCE = "w#fbffc4 l#cdff62 m#83dc3e d#3f9b2f k#1f5f29"
STUDY_ORBS = [("spark", 4, 4), ("nugget", 8, 4), ("nugget", 4, 7), ("spark", 9, 8), ("glint", 7, 5), ("glint", 12, 8), ("speck", 7, 11), ("speck", 3, 7)]
REDSTONE = colors("w#ffd2c4 l#ff5238 m#d81f10 d#94110a")
REDSTONE_VEINS = """
....m....d......
....ld...m......
.....l..ml......
..dmlllwld..m...
......lwwllllm..
...d..mlld..d...
...mllm..l......
....d....md.....
"""
# The Clockwork Cookie wears a brass gear.
BRASS = colors("w#fff8cf l#ffd777 m#d99c44 d#9a5a2c k#5d2d1d")
def gear() -> Image.Image:
    """A cogwheel around a cookie that is a clock."""
    tones = baked("#ecba7c")
    teeth = {(x, y) for a in (6, 7, 8, 9) for x, y in [(a, 0), (a, 15), (0, a), (15, a)]}
    teeth |= {(x, y) for a, b in [(2, 2), (3, 2), (2, 3), (3, 1), (1, 3)] for x, y in [(a, b), (15 - a, b), (a, 15 - b), (15 - a, 15 - b)]}
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            reach, light = math.hypot(x - 7.5, y - 7.5), x + y - 15
            solid = lambda a, b: math.hypot(a - 7.5, b - 7.5) < 7 or (a, b) in teeth
            if not solid(x, y):
                continue
            edge = not all(solid(*p) for p in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))
            if reach < 3.9:
                tone = tones["4" if light < -2 else "3" if light < 3 else "2"]
            elif reach < 4.75:
                tone = BRASS["k" if light < 1 else "d"]
            elif edge:
                tone = BRASS["d" if light < 1 else "k"]
            else:
                tone = BRASS["w" if light in (-6, -7) else "l" if light < 2 else "m"]
            image.putpixel((x, y), rgb(tone) + (255,))
    for x, y, tone in [(7, 5, "k"), (7, 6, "k"), (7, 7, "k"), (8, 8, "k"), (9, 8, "k"), (7, 8, "k"), (5, 7, "d"), (10, 7, "d"), (8, 10, "d")]:
        image.putpixel((x, y), rgb(BRASS[tone]) + (255,))
    return image


CRUMBLED = colors("r#d8503a R#8f281f y#ffe06a Y#cf8c24 t#f7ddb0 T#b88a58 k#6b3a28 K#2f1610 p#8fe3dd P#3c8f99")
CRUMBLED_BITS = """
.....rr...yY....
...tT.R.....kK..
...T...pP..k....
..kK..pP..rR.t..
...K..yy..R..T..
...pP..Y.tT.....
....P.kK....yY..
....rR.K..pP....
......R..P......
"""
COOKIE_DOUGH = """
......TTTTT.....
....TT44433T....
...T44443333T...
..T444344333TT..
..T44334433332R.
.T443333333332R.
.T433333233222R.
.T333433322221R.
.R333332222211R.
..R2223222111R..
...RR211111RR...
.....BBBBBB.....
"""
FORTUNE = """
......TTTTT.....
....TT44433TT...
...T444433332T..
..T44443333322R.
.T444433333322R.
.T44433RRR33322R
.T4433RBBBR3322R
T4433RwwwwBR322R
T433RwwwwwwBR21R
R32RBwpppppqBR1R
R2RB.wwwwwwq.BRR
.RB..wppppwq..B.
.....wwwwqqq....
"""
PAPER = colors("w#fffdf2 q#d5d0c0 p#a59f90")
CRUMBS = """
.......TT.......
......T43T......
..T...T332R.....
.T4T.T4T2RT.....
.R2RT4k33R3T....
...T4433T22R....
..T43R23432kR.T.
.T433k32R4321T4R
.R2221R2R32211RB
..BBBBBBBBBBBBB.
"""
GINGERBREAD = """
......TTTT......
.....T4433T.....
.....Tk33kR.....
.....T3333R.....
.TTT..TwwR..TTT.
T443TT3333TT332R
Tw33333rq33332wR
.RRRRT3332RRRRR.
.....T3gh2R.....
.....T3332R.....
....T33rq32R....
...T433332221R..
..T4332RR3321R..
..Tw3wR..Tw2wR..
..R222R..R221R..
...BBB....BBB...
"""
ICED = colors("w#ffffff k#2b120b r#ff5a46 q#a81f1c g#6fdc5a h#2f8a34")


def gingerbread(raw: bool) -> Image.Image:
    tones = dough("#d9b277") if raw else baked("#b8703c")
    plain = {"w": tones["4"], "k": tones["R"], "r": tones["1"], "q": tones["1"], "g": tones["1"], "h": tones["1"]}
    return paint(GINGERBREAD, tones | (plain if raw else ICED))


# Sandwiches are tinted in the colors of their two cookies, so the cookies are gray.
GRAY = {"4": (255,) * 3, "3": (232,) * 3, "2": (208,) * 3, "1": (184,) * 3, "T": (160,) * 3, "R": (124,) * 3, "B": (72,) * 3}
SLAB = """
....TTTTTTTT....
..TT44433333TT..
.T444333333332R.
.T433333333322R.
.R333333332221R.
.BRR22222211RRB.
..BBBBBBBBBBBB..
"""
SLAB_CHIPS = """
................
.....ck.........
..........ck....
...ck..ck.......
...........ck...
"""
CREAM = colors("w#fffdf0 c#ffefc6 d#e6cb95")
PRESSED_CREAM = """
.w............d.
.wcwwwcwwwwcwcd.
..dcwcddcwcddd..
...d.cd..d......
......d.........
"""
THICK_CREAM = """
.wc..........cd.
.wwwcwwwwwcwwcd.
.cwwwwcwwwwwccd.
..dccwcddcwcdd..
...d.cd..cd.....
......d.........
"""
SPREAD_CREAM = """
.....wwwwww.....
...wwwwwwwccc...
..wwwcccwwwwcd..
..cwwwwwwcccdd..
...dcdccdcddd...
.....d..d.......
"""


def dip(*layers: Image.Image) -> Image.Image:
    """Chocolate from the lower right. What is in the cookie still shows as bumps under it."""
    shape = layered(*layers)
    solid = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and shape.getpixel((x, y))[3] > 0
    bright = lambda x, y: sum(shape.getpixel((x, y))[:3])
    mean = [bright(x, y) for x in range(4, 12) for y in range(4, 12) if solid(x, y)]
    mean = sum(mean) / len(mean)
    edges = [13, 12, 11, 11, 12, 11, 9, 9, 10, 9, 7, 7, 8, 7, 6, 6]
    out = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(edges[x], 16):
            if not solid(x, y):
                continue
            if not solid(x, y + 1) or not solid(x + 1, y):
                tone = "k"
            elif y == edges[x] or not solid(x, y - 1):
                tone = "l"
            elif not solid(x, y + 2) or not solid(x + 2, y):
                tone = "d"
            else:
                tone = "l" if bright(x, y) > mean + 130 else "d" if bright(x, y) < mean - 260 else "m"
            out.putpixel((x, y), rgb(CHOCOLATE[tone]) + (255,))
    for x, y in [(10, 9), (11, 8), (7, 11)]:
        if out.getpixel((x, y))[3]:
            out.putpixel((x, y), rgb(CHOCOLATE["w"]) + (255,))
    return out


def milk(*layers: Image.Image) -> Image.Image:
    """The wet end of a dunked cookie, with a drop falling off."""
    shape = layered(*layers)
    edges = [11, 11, 10, 10, 11, 10, 9, 10, 10, 11, 10, 10, 9, 10, 11, 11]
    out = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(edges[x], 16):
            if shape.getpixel((x, y))[3]:
                last = y == 15 or not shape.getpixel((x, y + 1))[3]
                color = "#ffffff" if y == edges[x] else "#c9ad86" if last else "#fbeed8" if (x + 2 * y) % 5 < 3 else "#ecd6b2"
                out.putpixel((x, y), rgb(color) + (240 if y == edges[x] or last else 205,))
    for x, y, color in [(5, 13, "#fffaf0"), (5, 14, "#ecd6b2"), (10, 13, "#fffaf0"), (10, 14, "#fbeed8"), (10, 15, "#d9bf97")]:
        out.putpixel((x, y), rgb(color) + (255,))
    return out


# Mob cookies: crimped biscuits with the mob's face pressed in and filled with jam and icing.

# One shape for each group of mobs, and the row where its faces start.
SHAPES = {
    # Farm animals and mounts
    "round": (3, """
....##.##.##....
..############..
.##############.
.##############.
################
################
.##############.
################
################
.##############.
################
################
.##############.
.##############.
..############..
....##.##.##....
"""),
    # Pets and wild animals
    "heart": (3, """
..####....####..
.######..######.
################
################
################
################
################
################
################
################
.##############.
.##############.
..############..
...##########...
.....######.....
.......##.......
"""),
    # Water creatures
    "shell": (2, """
....##.##.##....
.##.########.##.
################
################
################
################
################
################
################
.##############.
.##############.
..############..
..############..
...##########...
....########....
....########....
"""),
    # Undead
    "tombstone": (3, """
....########....
..############..
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
################
################
"""),
    # Monsters of caves and nights
    "square": (3, """
.##.##.##.##.##.
################
################
.##############.
################
################
.##############.
################
################
.##############.
################
################
.##############.
################
################
.##.##.##.##.##.
"""),
    # The Nether
    "sunburst": (3, """
.......##.......
.##...####...##.
.##############.
..############..
..############..
.##############.
.##############.
################
################
.##############.
.##############.
..############..
..############..
.##############.
.##...####...##.
.......##.......
"""),
    # The End
    "hexagon": (3, """
.......##.......
.....######.....
...##########...
.##############.
################
################
################
################
################
################
################
################
.##############.
...##########...
.....######.....
.......##.......
"""),
    # Villages
    "house": (5, """
.......##..##...
......####.##...
.....########...
....#########...
...##########...
..############..
.##############.
################
################
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
"""),
    # Raiders and witches
    "shield": (2, """
.###..####..###.
################
################
################
################
################
################
################
################
.##############.
.##############.
..############..
...##########...
....########....
.....######.....
.......##.......
"""),
    # Bosses
    "crown": (4, """
.##....##....##.
.###..####..###.
.####.####.####.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
################
################
.##############.
"""),
}
# Outline at the top, the right and the bottom, then the rim in light and shadow, the middle, its edge, and the lit edge below the jam.
BISCUIT = dict(zip("TRBhlcgj", "#c98a48 #965a2c #5a3220 #f8d293 #e6ad66 #efba74 #cf9049 #ffdda6".split()))
COCOA = dict(zip("TRBhlcgj", "#7a4a32 #4d2b1f #2c1510 #9a6243 #7d4c34 #6b3d2a #4f2a1d #8a553b".split()))
RAW_BISCUIT = dict(zip("TRBhlcgj", "#c7a671 #a5824f #7a5c37 #fbeec9 #ebd6a5 #f1dfb2 #d3b981 #fff7dc".split()))
RAW_COCOA = dict(zip("TRBhlcgj", "#9c745a #7a563f #563a2a #c29c7f #a98166 #98715a #7b5743 #b98f73".split()))

# The vanilla mobs by shape. An asterisk stands for cocoa dough. Then come the colors and ten rows of the face, from the top.
# A row of five is the left half of a symmetric one. Dots are bare biscuit.
SHARED = colors("w#fffaf0 k#2a110b")
MOBS = {
    "round": {
        "camel": "*c#e0a552 d#b0702e l#f7d08c n#6e4320|c...d|.ccdd|.dddd|.cccc|.wkcl|.wkcl|.clll|.lnll|.dddd|..ccc",
        "chicken": "o#ffae22 r#df2f2f||.kk..|.kk..|..ooo|.oooo|..ooo|...rr|..rrr|...rr|",
        "cow": "*w#fff3dc p#f2a79c||ww.ww|w..ww|...ww|.kk.w|.kk.w|..ppp|.pppp|.pkpp|..ppp",
        "donkey": "g#9c8874 d#65554a c#f4ebdd n#4c413b|dg...|.dg..|.dgdd|.gggd|.gggg|.wkgg|.wkgg|.cccc|.nknn|..nnn",
        "goat": "h#8a8071 s#ddd2c1 n#5a534e b#a39b90 y#e9b23c|.hh..|.hh..|.wwww|swwww|sykww|.ykww|.swww|.swnn|..snk|..bbb",
        "horse": "b#a8682f d#5e3216 m#43230f l#c58a4c c#f7ead6|.d..m|.bd.m|.bbmm|.bbbc|.lbbc|.kkbc|.kkbc|.bbbc|.dkdd|..ddd",
        "llama": "*c#f0dcaa l#fff2cf d#ab8757 n#775a38|.cd..|.cc..|.cccc|.lcll|.ddcc|.kwcc|.kwdl|.clll|.cnnn|.cccc",
        "mooshroom": "r#b8161c l#dd3432 g#f3e6dc n#ab8480 m#f7efe8|..lmr|.lrrr|rrrgg|lrrrg|kkrrg|kkrrr|rrrrr|rgggg|rgknn|.gnnn",
        "mule": "g#8c4d29 d#542a14 c#e6c092 n#43251a|dg...|.dg..|.dgdd|.gggd|.gggg|.wkgg|.wkgg|.cccc|.nknn|..nnn",
        "pig": "p#f3a09e d#d9777a l#ffc3bd n#97383f|.pppp|plppp|pplpp|ppppp|kwppp|kwppp|pplll|ppnll|dpddd|.dppp",
        "sheep": "f#cda68b d#a67a61 p#f2a3a3 s#ddd5ca|.wwsw|wswww|wwwws|swfff|wkwff|wkwff|sffff|wwdpp|.wdpp|.swdd",
        "trader_llama": "*c#f0dcaa l#fff2cf d#ab8757 n#775a38 b#3f66b5 y#f2b935 r#c0281f|.cd..|.cc..|bcccc|bclll|bddcc|bkwcc|bkwdl|bclll|bcnnn|yrbyr",
    },
    "heart": {
        "allay": "c#5fd6ee d#2c9fc4 l#b4f5fc m#46bedd|.llcc|llccm|lccmc|ccccc|cwwcc|cwwcm|cwwcc|dcccc|.dmcc|..ddd",
        "armadillo": "a#ab625a d#783b39 l#e29b8c p#f7c0ae n#54262a|aadaa|dadad|daaaa|ddlll|akwll|akwlp|.dllp|..lpp|..lpp|...nn",
        "bat": "b#54403a d#35261f e#7a5473 p#a06f98|be...|bee..|bbebb|bdbbb|bwkbp|bwkpp|bbbpp|.dkkk|.dwkk|..ddd",
        "bee": "*y#f7c440 l#ffe486 o#c07a20 e#251b2b c#86e0ee|.o...|..o..|oyyll|yyyyl|ecyyy|eeyyy|eeyyy|ooyyy|oyyyy|.oooo",
        "cat": "b#373145 d#1e1928 g#a6d23a p#ec959c s#d3cccf|b....|bb...|bbbdb|dbbbd|bwgkb|bwgkb|bbbpp|bbwww|.bwws|..www",
        "fox": "o#ee7a22 d#b54c0d l#ff9f4d|wd...|owo..|ooloo|olooo|doooo|kwooo|kwdol|wwwkk|wwwkk|.wwww",
        "frog": "o#d4703c d#8f3a18 y#f5dda6 l#ee9c66 s#d9b57a|.llo.|.ykk.|.okk.|ollll|ooloo|ddddd|yyyyy|yyyys|.ysyy|..yyy",
        "ocelot": "*y#eabb55 d#a5692f l#fdebb8 g#2f913f n#6b3719|d....|yd...|dyydy|yddyy|wgkyy|wgkyy|lllnn|yllln|.dlll|..yll",
        "panda": "g#cdc7c0|kk...|kkwww|wwwww|wwwww|wkkkw|kkwkw|kkkww|gwwwk|.gwwk|..ggw",
        "parrot": "r#e0211f d#a01216 l#ff6a57 c#f7d8c0 b#2b2527 y#ffc62e u#2f6fd0|..lrr|.lrrr|.lrrr|rrrrr|rwkbb|rwwbb|rccbb|drccb|udrrr|.yudr",
        "polar_bear": "s#ddd6c6 d#a99b87 n#24211e|wd...|wwwww|swwww|wddww|wwkww|swkww|swsss|swsnn|.wdnn|..sdd",
        "rabbit": "b#91623a d#5d3a1e l#cfa474 p#f4b3bb|..bd.|..bl.|..bl.|.bbbb|.bbbb|.kwbb|.kwbp|.dlll|..lld|...ww",
        "sniffer": "g#1f7d57 h#41b382 d#13563b r#95261f y#eab92e l#fbdc70 o#a3650f n#583507|hgdgh|gdghg|dghgd|gdlll|glnyl|rynyy|ryyyy|roooo|.yoyy|..yyy",
        "wolf": "g#ddd7d3 d#a79d97 b#a07a58 n#2a2323 m#51484a|gd...|gg...|ggggg|dgggg|wkbgg|wkbgg|dbwwn|.bwnn|.dmmm|..www",
    },
    "shell": {
        "axolotl": "p#f7b3d9 l#ffd6ec g#cc2f7e h#f06fae m#b0528e e#35105f|g.g..|.hlll|hlppp|.pppp|hewpp|gewmm|.pppp|hpppp|g.hpp|.g...",
        "cod": "b#8f6844 d#65432a l#fff0d2 t#b08a62 f#4d2f16||....ff...f|..bdbdb.ff|.tbdbdbdf.|twkdbdbdf.|tttbbbbbf.|.llllllff.|..lllll.ff|...f.....f|",
        "dolphin": "b#a0b4ca d#6b83a2 l#e6eef5 f#54698a|....ff....|....fff...|..bbbbbb..|.bbbbbbbbf|bbkwbdddbf|bbbbdddbff|lllllldd.f|..llffll..|.....ff...|",
        "glow_squid": "*t#2fa8a0 d#1a7376 l#72e6d0 c#dcfff2|.tttt|dtltt|dlttt|dtttt|dkktt|dcctt|dcctt|dtttl|t.t.t|d.d.d",
        "guardian": "g#6fa394 d#416f60 h#9accba o#ee7a2a r#b4161c|o.hho|.hggg|hggdg|gdddd|ogwwr|ogwwr|gdddg|gggdg|.gdgg|o.ddo",
        "pufferfish": "*y#f7b733 d#b96f17 l#fff0cf s#ecd29a b#79c4e2|d.d.d|.yyyy|dydyy|yyyyy|ykwyy|bkwyy|byydd|dllll|.slls|d.dss",
        "salmon": "r#cc3a33 d#93211d g#4a9a78 h#2c6a52 l#f5bcab f#7a2a20 o#a87c35||....oo...f|..ghrdr.ff|.gghdrdrf.|gwkgrdrdf.|ggghdrdrf.|.gglllllf.|..glll..ff|...o.....f|",
        "squid": "b#547895 l#7698b3 d#2a4257|.dddd|dlbbb|dlbbb|dbbbb|dkwbb|dkwbb|dbbbb|dbbll|b.b.b|d.d.d",
        "tadpole": "b#74503a d#472a1b l#9a6f50||..ddd|.dbbb|dbbll|dkwbb|dkwbb|bbbbb|.bbdd|..lll|....d",
        "tropical_fish": "o#f88a26 d#c4560f||....oo...o|..owwoo.oo|.oowwoowo.|owkwwoowo.|ooowwdowd.|.dowwdowd.|..dwwdd.dd|....dd...d|",
        "turtle": "s#2f7f3c h#55ab50 d#1d5429 g#58c24a l#9be87c y#e8dcaa|.dsss|dshsd|shssh|sdlll|dgggg|dkwgg|dkwgg|ygggg|.yggg|..yyy",
    },
    "tombstone": {
        "bogged": "s#ddd6b8 m#6d813b d#475821 n#96a566 e#f0f8c0 r#d2322c b#a5785a|.bb...rrr.|mbsssnmrmm|ssssnmmdmd|ssnsmmdddm|skkssmdkkd|seessmdeed|sssnmmmddm|skkkkkkkkd|ssnssmmnmm|.snssmmdm.",
        "drowned": "t#4f928c d#376a68 l#77bba9 g#46a332 h#2b721d c#b4fff2 b#62d0d6|ggtdtldtgh|ghttldttdg|gtdtttltdt|dttldttttd|tccttttcct|tccdttdcct|dttdbbdttd|ttbbbbbbtt|tdbccccbdt|.dtdttdtd.",
        "giant": "z#6ea64e l#93c86e d#4b7c35 h#345a24 c#1fb8b5|hhdhd|dzzdz|zllll|hhhzl|kkkzl|kkkzz|zlddd|dzhhh|hdhhh|ccchh",
        "husk": "*s#cbb07b l#ead5a4 d#977c4d n#6b5733|lldll|dsdsl|sdsss|sslsd|skksd|skkss|dllsd|sdnnn|dnnnn|.sdnn",
        "phantom": "p#5468b0 d#303f75 l#8093dc g#c4ff5a h#5ee02a||d....|pd.dd|plllp|gghpp|gghpp|ppppp|.dppp|.wddd|...dd",
        "skeleton": "s#ebe8e3 g#c0bbb5 d#8d8782|sssgs|sgsss|ssssg|gssss|skkss|skksg|gssdd|skkkk|sgsgs|.gsgs",
        "skeleton_horse": "s#ebe8e1 g#b8b2a8 d#6e6862|.s...|.sg..|.ssss|.sgss|.kkss|.kksg|.dgss|.dggg|.gkgg|..wgw",
        "stray": "h#527379 i#375359 s#d3e5e7 g#9cb5ba d#7d989e e#f4ffff|hihhi|hhihh|ihhih|hsgih|skkss|seesg|gssdd|skkkk|hsgss|.hsgh",
        "wither_skeleton": "b#565053 l#706a6d d#393437 n#0d090b|bdbbl|lbbdb|bblbb|dbbbb|bnnbl|bnnbb|lbbdd|bbnnn|dbnnn|.bdbl",
        "zombie": "z#6fa84f l#93c970 d#4d7f37 h#365f26|dhddh|dzzdz|dzlll|zlzll|zkkzl|zkkzz|zlldd|dzzhh|ddhhh|.dhdd",
        "zombie_horse": "g#5ea05a l#92d383 d#2f5f38 n#1c3a26|.d...|.gd.d|.ggdl|.glll|.gglg|.kkgg|.kkdg|.nnnn|.nlnn|..nnn",
        "zombie_villager": "g#679a40 l#8dba5b d#41672a b#2a170d r#d2262e n#365720|gglgg|lgggl|gglgg|dgggg|dbbbb|gwrgg|gwrgn|dggnn|ddgnn|.ddnn",
    },
    "square": {
        "breeze": "p#a99fe0 l#d3ccfa d#6d6ab8 b#40509a n#24315f y#ffdf55 s#e8eefd|.pppp|plppd|ppdpp|pdbbb|ssbbb|sssbb|yynnb|yynnn|ssnnn|.ssss",
        "cave_spider": "b#22707a d#11434d r#ff2e26 m#a3130f f#e3d5bf|.dbbd|brbbd|bbmbb|rbdbm|rbrrm|bdrrm|bbdbb|bdfbd|.dfdb|..f..",
        "creeper": "g#52b248 l#97dc8b d#2f7f2c n#0f170b v#d3efca|gldggldgvl|dgglgdggld|glgdgglgdg|gnnnglnnnl|lnnndgnnng|dgglnngdgg|gldnnnngld|vggnnnndgg|dglndgnglg|.gldggdlg.",
        "silverfish": "g#aab0b6 d#737a83 b#8fabc0 y#a9a88e|..b.y|b.gyg|ygbgg|.gggd|bkkgg|.kkgg|ygdgg|.dggd|..ddd|",
        "slime": "s#76c95f l#aeeb96 d#519c40 n#2b6624|lllll|lssss|lssss|snnss|snnss|snnss|sssss|sssssnssss|dssss|ddddd",
        "spider": "b#66554a d#413329 r#ff2e26 m#a3130f f#e3d5bf|.dbbd|brbbd|bbmbb|rbdbm|rbrrm|bdrrm|bbdbb|bdfbd|.dfdb|..f..",
    },
    "sunburst": {
        "blaze": "*y#f9c93f l#fff39a o#e08a1c d#a34c0d n#56200a|.llyl|lylyy|ylyyy|yyyly|ynwyy|ynwyo|oyooo|dodoo|ndodd|.nddn",
        "ghast": "*s#ddd6d6 d#453d41 t#cbb0bd|.wwww|wtwww|wwtwt|wwwww|wdddw|wstww|wwtww|swwww|.wwdd|.swdd",
        "hoglin": "*p#eb9a6c l#ffc094 d#b8653f h#6e3f2a t#fff3b8 g#bbac6c n#5e2216|.dhhh|ddphh|ddppl|tdplp|tkwpl|tkwpp|gdlll|gdnll|.dnll|..ddd",
        "magma_cube": "m#43130d d#260906 r#74200f o#f25f1c y#ffd84f|mdmrm|dmmmd|mrmmm|mooom|myyym|mmmdm|rmdmm|mrooo|dmrrm|.dmrm",
        "piglin": "*p#ec9f72 l#ffc59c d#ad5f39 e#cb8257 n#77251e t#fff5ba g#cfc27c|.ppll|eplpp|epppp|epppl|dwkpp|dwkpp|eplll|dtnll|dgnll|..ddd",
        "piglin_brute": "*p#ec9f72 l#ffc59c d#ad5f39 e#cb8257 n#77251e t#fff5ba g#cfc27c s#93261f y#ffc93a|.ppllllpp.|eplppppspe|epppppppse|eppplllpse|dwkppppksd|dwkppppksd|eplllllspe|dtnllllntd|dgnllllngd|.kyykkyyk.",
        "strider": "*r#b53c3e d#7c2226 l#d25855 h#f2e6cd n#4b1216|h..d.|hrrrr|rlrrr|hrrdr|rrrrr|wkrrr|wkrlr|rrrrr|dnnnn|.rdrr",
        "zoglin": "*p#ee8f8c l#ffbab3 s#dfdbd7 g#6f9040 d#bd5a59 n#53191d t#fff3dc|..sgppll..|.ssggpplp.|sssgpppppd|tsssgppppt|tkksgppkwt|tkksgplkwt|sssgglllpd|.ssgllllg.|.snglplnp.|..sggddd..",
        "zombified_piglin": "*p#f09c94 g#6f9a44 d#b5605a s#ffc4b6 n#7d2f30 t#fff3dc|..gggpp...|.gggggppp.|gggggppppp|ggggpppppp|gkkgppkkpp|dgggssspgd|dggssssspd|.gsnssnsp.|tgsssssspt|..gggppp..",
    },
    "hexagon": {
        "enderman": "b#211b25 d#120d15 l#3b3241 m#e79bff p#bf45ea|bblbb|lbbbd|bbdbb|bdbbb|wmwbb|mpmbb|bbbbd|lbddd|bdddb|.bbdb",
        "endermite": "p#634a83 d#402f5c l#866cae e#96203e r#ff5a78||..lpp|.lppd|ppddd|dpeer|ppeee|ddddd|.pppd|.dppp|..ddd",
        "shulker": "p#a46fa6 d#7a4a80 l#c593c4 y#f5f1b8 n#38223d|dpdpd|pllll|dlppp|pdddd|nyyyy|nykwy|nyyyy|dpppp|pllll|dpdpd",
    },
    "house": {
        "iron_golem": "i#ddd0c3 l#f3eae0 g#b3a294 b#59463a r#dd2230 n#c0a28c v#6f9a3e|.llii|iiiig|igiii|bbbbb|ikrin|ikrin|giinn|viinn|vgiin|vviig",
        "snow_golem": "*o#e88a1e l#fbbd58 d#ad5a0c n#3b1605|dlodo|lnood|onnoo|lnnno|oolod|dodol|nolon|nnnnn|onlnn|dlodo",
        "villager": "*s#cb9275 l#e0ad90 d#a4694f b#2f1d0e g#23a548 n#985c3f m#773d2e|.ssll|sslss|sssls|dssss|dbbbb|swgss|swgsn|dssnn|dsmnn|.ddnn",
        "wandering_trader": "h#3f64ad i#2a447a y#eeb23a o#a8661c r#a81c13 s#cb9275 b#2f1d0e g#23a548 n#985c3f|ihhhh|hhiih|oyyoy|yorrr|yobbb|ywgss|ywgsn|orrsn|yrrrn|oyrrr",
    },
    "shield": {
        "evoker": "i#98a3a3 l#b7c0bf d#758080 b#262123 g#2e8f4a n#667171 y#e6bf40|illii|iilii|iiiil|bbiii|ibbbi|iwgii|iwgnn|didnn|.ddnn|.yyyn",
        "illusioner": "h#2478c0 j#154f86 o#b5dcf6 i#98a3a3 d#758080 b#262123 g#2e8f4a n#667171|hhhhj|hohhh|jhhhh|hjjjj|hbbii|hwgbi|hwgnn|jdinn|.jdnn|..jhn",
        "pillager": "i#98a3a3 l#b7c0bf d#758080 b#262123 g#2e8f4a n#667171 r#8f2c33 c#74472b|iiill|ilili|liiii|bbiii|ibbbi|iwgii|iwgnn|didnn|.cdnn|.crrn",
        "ravager": "g#8d827a d#5c524c l#aba098 e#1b1614 u#4fcf70 n#352b27 t#dbe3d3 m#4a403a|t....|tdggg|dglgd|gdggl|dggdg|eeeee|dwugn|mdgnn|.tknn|.tkkn",
        "vex": "v#adc4dc d#6c88a8 l#dbe8f4 n#48658a|.lvvv|vllvv|dvvvd|nddvd|wwndd|wwwvd|vvvvd|dvnnn|.dvvv|..dvv",
        "vindicator": "i#98a3a3 l#b7c0bf d#758080 b#262123 g#3a86c0 n#667171 r#46221f|iilii|liiil|iliii|bbiii|bbbbi|iwgbi|iwgnn|didnn|.rdnn|.rrrn",
        "witch": "h#2c2530 j#4a3f52 e#35d052 s#d3b39d d#a78672 b#2f2019 p#7f4fa8 o#9f5b3c q#6e3520|...he|..jhe|hhhhh|jjjjj|dbbbb|swpss|swpso|dssoo|.dsooqosd.|..doo",
    },
    "crown": {
        "elder_guardian": "*s#d6cfb8 l#f0ead6 d#a0987d b#736b50 o#a39bd0 q#eab09a r#a8283a|o.lld|.lssd|lsdss|sbbbb|osqwr|osqwr|sdsds|ssdss|.dssd|o.ddo",
        "ender_dragon": "b#2c2733 d#17131b l#4b4356 h#a19ab0 m#f6c0ff p#b84ff0|h....|hd.bb|hbbbb|blblb|bppbb|bmmpb|bbbbd|.dbld|.blbb|..dwd",
        "warden": "t#15556a d#0c323e l#23808f q#35a9b5 e#04070c c#4df2f7|c.tlt|cqtdt|ctdtt|tdddl|dtqqq|tqeee|qeeee|qeqqq|dqtdt|.tdtt",
        "wither": "b#413b39 d#272221 l#5f5855 g#e0dbd5 n#0c0909|dbbld|bbdbb|blblb|bbbld|nnnnb|bgggb|bgggl|lbbll|bgggg|.dbbb",
    },
}


def edges(area: set) -> set:
    return {(x, y) for x, y in area if not {(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)} <= area}


def biscuit(shape: str, tones: dict) -> tuple[Image.Image, set]:
    """A plain biscuit, and its flat middle, where the jam goes."""
    outside = {(x, y) for y, line in enumerate(rows(SHAPES[shape][1])) for x, letter in enumerate(line) if letter == "#"}
    image = Image.new("RGBA", (16, 16))
    draw = lambda spot, tone: image.putpixel(spot, rgb(tones[tone]) + (255,))
    outline = edges(outside)
    for x, y in outline:
        draw((x, y), "B" if (x, y + 1) not in outside else "R" if (x + 1, y) not in outside or y > 9 else "T")
    rim = outside - outline
    for x, y in rim:
        draw((x, y), "h" if x + y < 17 else "l")
    middle = rim - edges(rim)
    # Notches in the outline don't reach the middle.
    if shape in ("round", "sunburst"):
        middle = {(x, y) for x, y in rim if math.hypot(x - 7.5, y - 7.5) < 5.7}
    elif shape in ("square", "shell"):
        middle = {(x, y) for x, y in middle if 2 < x < 13 and 2 < y < 13}
    groove = edges(middle)
    for x, y in middle:
        draw((x, y), "g" if (x, y) in groove and x + y < 15 else "c")
    return image, rim


def jam(image: Image.Image, room: set, cells: dict, edge: str, wet: bool):
    """Presses colored spots into a biscuit: dark at the top, where the dough is higher, with a lit edge of dough below."""
    cells = {spot: rgb(color) for spot, color in cells.items() if spot in room}
    for x, y in cells:
        if (x, y + 1) in room and (x, y + 1) not in cells:
            image.putpixel((x, y + 1), rgb(edge) + (255,))
    for (x, y), color in cells.items():
        if (x, y - 1) not in cells:
            color = mix(color, "#280a05", .25 if wet else .12)
        elif wet and cells[x, y - 1] == color and (x - 1, y) not in cells and cells.get((x + 1, y)) == color and (x, y - 2) not in cells:
            color = mix(color, "#ffffff", .55)
        image.putpixel((x, y), color + (255,))


def portrait(shape: str, mob: str, raw: bool) -> Image.Image:
    """The cookie of a vanilla mob."""
    palette, *art = MOBS[shape][mob].split("|")
    assert len(art) == 10 and all(len(line) in (0, 5, 10) for line in art), mob
    tones = (RAW_COCOA if raw else COCOA) if palette.startswith("*") else (RAW_BISCUIT if raw else BISCUIT)
    palette = SHARED | colors(palette.lstrip("*"))
    image, room = biscuit(shape, tones)
    cells = {(x, y): palette[letter] for y, line in enumerate(art, SHAPES[shape][0])
             for x, letter in enumerate(line + line[::-1] if len(line) == 5 else line, 3) if letter != "."}
    if raw:
        cells = {spot: mix(color, tones["h"], .14) for spot, color in cells.items()}
    jam(image, room, cells, tones["j"], not raw)
    return image


# Mobs from other mods get a round biscuit filled with jam in the colors of their spawn egg.
FACE = """
.ww....ww.
.wk....kw.
.kk....kk.
..........
...k..k...
....kk....
"""
SPOTS = """
...33.....
..333...3.
...3...333
........3.
3.........
33........
3.......33
.......333
...33...3.
....3.....
"""


def strangers(raw: bool) -> dict[str, Image.Image]:
    """The layers of a cookie for any other mob: jam and spots, which the game tints, and the biscuit around them with a face on top."""
    tones = RAW_BISCUIT if raw else BISCUIT
    image, _ = biscuit("round", tones)
    hole = {(x, y) for x in range(16) for y in range(16) if math.hypot(x - 7.5, y - 7.5) < 5}
    base, spots = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
    pattern = rows(SPOTS)
    for x, y in hole:
        top, glint = (x, y - 1) not in hole, not raw and (x, y) in ((5, 4), (4, 5))
        base.putpixel((x, y), (255 if glint else 185 if top else 235,) * 3 + (255,))
        if pattern[y - 3][x - 3] == "3" and not glint:
            spots.putpixel((x, y), (190 if top else 240,) * 3 + (255,))
        image.putpixel((x, y), (0, 0, 0, 0))
        if (x, y + 1) not in hole:
            image.putpixel((x, y + 1), rgb(tones["j"]) + (255,))
    return {"base": base, "spots": spots, "face": layered(image, paint("\n".join("..." + line + "..." for line in rows(FACE)), SHARED, 5))}


GIANT = """
....TTTTTTTT....
..TT44433333TT..
.T444ck3333332T.
T444kk333ck3332R
T4433333kk33322R
T33ck3333333ck2R
T33kk33ck332kk2R
RT3ck3333322221R
R2TT33332222TR1R
B122TTTTTTTT211B
.B1122k2222111B.
..BBB1111111BB..
....BBBBBBBB....
"""


def items() -> dict[str, Image.Image]:
    plain, raw_plain = cookie(baked(BAKED)), cookie(dough(RAW), True)
    chocolate_chip = studded(False, BAKED, CHIP, CHIPS)
    clock, half = gear(), Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x + y < 14 and math.hypot(x - 7.5, y - 7.5) > 4.4:
                half.putpixel((x, y), clock.getpixel((x, y)))
    soggy = press(cookie(SOGGY), SOGGY_SPOTS, SOGGY, 3)
    sticky = press(chocolate_chip, STICKY_HONEY, STICKY, 3)
    sticky.alpha_composite(paint("........d.......\n........k.......", STICKY, 12))
    out = {
        "cookie_dough": paint(COOKIE_DOUGH, dough(RAW), 2), "raw_cookie": studded(True, RAW, CHIP, RAW_CHIPS),
        "charcoal_cookie": press(cookie(CHARCOAL), CHARCOAL_CRACKS, CHARCOAL, 4),
        "haunted_cookie": press(cookie(HAUNTED), HAUNTED_FACE, HAUNTED, 4),
        "soggy_cookie": soggy, "dipped_cookie": chocolate_chip, "sticky_cookie": sticky,
        "raw_cinder_cookie": press(cookie(RAW_CINDER, True), CINDER_SPECKS, RAW_CINDER, 4, True),
        "cinder_cookie": press(cookie(CINDER), CINDER_SPECKS, CINDER, 4),
        "raw_cardboard_cookie": press(cookie(RAW_CARDBOARD, True), CARDBOARD_RIDGES, RAW_CARDBOARD, 3, True),
        "cardboard_cookie": press(cookie(CARDBOARD), CARDBOARD_RIDGES, CARDBOARD, 3),
        "raw_fortune_cookie": paint(FORTUNE, dough(RAW) | PAPER, 2), "fortune_cookie": paint(FORTUNE, baked("#eba94e") | PAPER, 2),
        "raw_study_cookie": studded(True, "#e6d58c", colors(EXPERIENCE), STUDY_ORBS),
        "study_cookie": studded(False, "#d79c4c", colors(EXPERIENCE), STUDY_ORBS),
        "raw_redstone_cookie": press(cookie(dough("#e8bb93"), True), REDSTONE_VEINS, REDSTONE, 4, True),
        "redstone_cookie": press(cookie(baked("#cf7a4c")), REDSTONE_VEINS, REDSTONE, 4),
        "incomplete_clockwork_cookie": layered(chocolate_chip, half), "clockwork_cookie": clock,
        "cookie_crumbs": paint(CRUMBS, baked(BAKED) | CHIP, 5),
        "crumb_cookie": press(cookie(baked("#cc8a4e")), CRUMBLED_BITS, CRUMBLED, 3),
        "gingerbread_dough": gingerbread(True), "gingerbread": gingerbread(False),
    }
    for name, (color, palette, layout) in STUDS.items():
        out[f"raw_{name}_cookie"] = studded(True, color, colors(palette), layout)
        out[f"{name}_cookie"] = studded(False, color, colors(palette), layout)
    for name, raw in [("raw_mob_cookie", True), ("mob_cookie", False)]:
        out |= {f"{name}_{layer}": image for layer, image in strangers(raw).items()}
        out |= {f"{name}/{shape}/{mob}": portrait(shape, mob, raw) for shape, mobs in MOBS.items() for mob in mobs}
    for shape in SHAPES:
        plain_biscuit, _ = biscuit(shape, BISCUIT)
        out |= {f"mob_cookie_dip/{shape}": dip(plain_biscuit), f"mob_cookie_dunk/{shape}": milk(plain_biscuit)}
    bottom = paint(SLAB, GRAY, 8)
    pressed = {"bottom": bottom, "top": paint(SLAB, GRAY, 2), "cream": layered(paint(PRESSED_CREAM, CREAM, 8), paint(SLAB_CHIPS, CHIP, 2))}
    out["soggy_cookie"] = layered(soggy, paint("...ld.....d.....\n....d...........", SOGGY, 14))
    out |= {f"cookie_sandwich_{part}": image for part, image in pressed.items()}
    out |= {"open_cookie_sandwich_bottom": bottom, "open_cookie_sandwich_top": paint(SLAB, GRAY, 0),
            "open_cookie_sandwich_cream": paint(SPREAD_CREAM, CREAM, 8),
            "open_cookie_sandwich_filling": layered(paint(THICK_CREAM, CREAM, 6), paint(SLAB_CHIPS, CHIP, 0))}
    out["dunked_cookie"] = layered(chocolate_chip, milk(chocolate_chip))
    out["cookie_dunk"] = milk(plain)
    out["fortune_cookie_dunk"] = milk(out["fortune_cookie"])
    out["cookie_sandwich_dunk"] = milk(*pressed.values())
    for name in ("charcoal", "haunted", "soggy", "sticky", "cinder", "cardboard", "fortune", "study", "redstone", "clockwork", "crumb", "dunked", *STUDS):
        out[f"{name}_cookie_dip"] = dip(soggy if name == "soggy" else out[f"{name}_cookie"])
    out["dipped_cookie"] = layered(chocolate_chip, dip(chocolate_chip))
    out["cookie_sandwich_dip"] = dip(*pressed.values())
    out["raw_giant_cookie"] = paint(GIANT, dough(RAW) | CHIP, 1)
    out["giant_cookie"] = paint(GIANT, baked(BAKED) | CHIP, 1)
    return out | gear_items()


# What the bakery wears and hangs up.
COTTON = colors("4#ffffff 3#f2f0f5 2#dcd8e5 1#c0bbd0 T#bcb7ca R#8d87a3 B#67617f")
BAKERS_HAT = """
................
.....TTTT.TTT...
...TT4443T443T..
..T44443344332R.
.T444324432322R.
.T443244432321R.
.T433244332221R.
.T333233322211R.
..R3223322121R..
...RR223212RR...
...T43233221R...
...T43233221R...
...T43233221R...
...T44333221R...
...RRRRRRRRRB...
................
"""
MONOCLE = """
................
....llwlmm......
..llwllmmmmd....
.lwmkaaabkmmd...
.llkaawabbkmd...
lwmaawaabbckmd..
lllaaaaabbckmd..
lmmaaaabbbckmd..
mmmaaabbwcckdk..
.mmkabbwbckmdk..
.dmmkcccckmdkl..
..kddmmmmddk..d.
....kkkkkk....l.
..............d.
.............l..
.............d..
"""
GOLD = colors("w#fffbd2 l#ffe068 m#efb32c d#b56f18 k#73380f")
LENS = colors("a#dff6fa b#b5e0ea c#86bfcf")
ICING = colors("4#ffffff 3#f8f4f3 2#e6e0e8 1#c9c1d1 R#9f97b0")
ICING_TRIM = """
2222222222222222
4444444444444444
4443444444344443
4433334443333444
4433333443333344
3332333333323333
2R33R2333R2332R3
1.23.R332.R23R.2
R.13..23R..1R..1
..R2..12....R..R
...R..R2........
.......1........
.......R........
"""
# A smiling cookie inside a glowing tube. A bite is missing when powered.
NEON = """
.....PPOOPP.....
...PO444443Op...
..O44ck3333332..
.P44ckk333ck33p.
.O443kk333kk32p.
P4433333333333pp
P433ee3333ee332p
O433ee3333ee332p
O4rr33333333rr1p
P43333e33e33322p
P3ck333ee333321p
.p3kk3333ck322p.
.pp33333ckk221p.
..pp3333kk221p..
...pp222211pp...
.....pppppp.....
"""
NEON_BITTEN = """
.....PPOO.......
...PO4443P...a..
..O44ck33P......
.P44ckk33p...a..
.O443kk333p.....
P44333333pp..P..
P433ee3333pPPOp.
O433ee3333ee332p
O4rr33333333rr1p
P43333e33e33322p
P3ck333ee333321p
.p3kk3333ck322p.
.pp33333ckk221p.
..pp3333kk221p..
...pp222211pp...
.....pppppp.....
"""


def neon(art: str, lit: bool) -> Image.Image:
    tube = "O#fff3f8 P#ff9ad0 p#ff4fa8 a#f2ab58 e#4a1c12 r#ff8a86" if lit else "O#a86a86 P#8f4a6c p#6b2f50 a#8a5a34 e#2b120b r#a35a4e"
    tones = {"4": "#ffd68a", "3": "#f2ab58", "2": "#dd8a3e", "1": "#c4702f"} if lit else {"4": "#a87848", "3": "#8a5a34", "2": "#744827", "1": "#5f3a20"}
    return paint(art, tones | (colors("c#8a4e33 k#4f2417") if lit else colors("c#53301f k#331a11")) | colors(tube))


def shield(quarter: int) -> Image.Image:
    """A cookie as big as the picture, with an iced rim and up to three bites gone."""
    tones, icing = baked(BAKED), ICING
    bites = [(15, 2.5, 4.6), (.5, 12.5, 4.8), (14.5, 14, 5.2)][:quarter]
    inside = lambda x, y: math.hypot(x - 7.5, y - 7.5) <= 7.9 and all(math.hypot(x + .5 - a, y + .5 - b) >= r for a, b, r in bites)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            reach, light = math.hypot(x - 7.5, y - 7.5), x + y - 15
            bitten = any(math.hypot(x + .5 - a, y + .5 - b) < r + 1.05 for a, b, r in bites)
            if not (inside(x, y + 1) and inside(x + 1, y) and inside(x - 1, y) and inside(x, y - 1)):
                tone = tones["1" if bitten else "T" if light < 0 else "R" if y < 12 else "B"]
            elif bitten:
                tone = tones["4"]
            elif reach > 5.4 + .5 * math.sin(math.atan2(y - 7.5, x - 7.5) * 7):
                tone = icing["4" if light < -2 else "3" if light < 5 else "2"]
            elif reach > 4.6:
                tone = tones["1" if light < 0 else "2"]
            else:
                tone = tones["4" if (x * 5 + y * 3) % 7 == 0 and light < 3 else "3" if light < 3 else "2"]
            image.putpixel((x, y), rgb(tone) + (255,))
    for left, top in [(5, 5), (9, 4), (7, 8), (10, 9), (5, 10)]:
        for dx, dy, tone in [(0, 0, "c"), (1, 0, "k"), (0, 1, "k"), (1, 1, "k")]:
            if inside(left + dx, top + dy) and all(math.hypot(left + dx + .5 - a, top + dy + .5 - b) > r + 1 for a, b, r in bites):
                image.putpixel((left + dx, top + dy), rgb(CHIP[tone]) + (255,))
    return image


def gear_items() -> dict[str, Image.Image]:
    return {
        "bakers_hat": paint(BAKERS_HAT, COTTON), "cookie_monocle": paint(MONOCLE, GOLD | LENS | {"w": "#ffffff"}),
        "icing_trim": paint(ICING_TRIM, ICING, 1), "neon_cookie_sign": neon(NEON, True),
        **{f"cookie_shield_{quarter}": shield(quarter) for quarter in range(4)}}


# Blocks

def mottled(tones: list, seed: str, stretch=2.2, shares=None) -> Image.Image:
    """A surface of irregular patches that tiles, like vanilla mud or planks. Tones go from dark to light; stretch makes
    the patches wider than high; shares says how much of the surface each tone takes."""
    dice = random.Random(seed)
    noise = [[dice.random() for _ in range(16)] for _ in range(16)]

    def soft(x, y):
        total = weight = 0
        for dx in range(-3, 4):
            for dy in range(-2, 3):
                w = math.exp(-((dx / stretch) ** 2 + (dy / .75) ** 2))
                total, weight = total + w * noise[(y + dy) % 16][(x + dx) % 16], weight + w
        return total / weight + noise[y][x] * .1

    field = {(x, y): soft(x, y) for y in range(16) for x in range(16)}
    order = sorted(field, key=field.get)
    shares = shares or [1] * len(tones)
    image, done = Image.new("RGBA", (16, 16)), 0
    for tone, share in zip(tones, shares):
        count = round(256 * share / sum(shares))
        for spot in order[done:done + count] if tone is not tones[-1] else order[done:]:
            image.putpixel(spot, rgb(tone) + (255,))
        done += count
    return image


def shade(image: Image.Image, x: int, y: int, amount: float):
    """Lights a pixel up (above 0) or darkens it."""
    p = image.getpixel((x, y))
    image.putpixel((x, y), mix(p[:3], "#fff6d8" if amount > 0 else "#2a1020", abs(amount)) + (p[3],))


def bevel(image: Image.Image, left: int, top: int, right: int, bottom: int, amount=.35) -> Image.Image:
    """Lit edges at the top left of a box and dark ones at the bottom right."""
    for x in range(left, right + 1):
        shade(image, x, top, amount)
        shade(image, x, bottom, -amount)
    for y in range(top + 1, bottom):
        shade(image, left, y, amount * .7)
        shade(image, right, y, -amount * .7)
    return image


def sheen(tones: list, seed: str) -> Image.Image:
    """Polished metal with broad diagonal reflections."""
    dice = random.Random(seed)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            wave = math.sin((x + y) * math.tau / 16) + .55 * math.sin((x + y) * math.tau / 8 + 1.3) + dice.uniform(-.28, .28)
            image.putpixel((x, y), rgb(tones[min(len(tones) - 1, max(0, int((wave + 1.5) / 3 * len(tones))))]) + (255,))
    return image


# One plump biscuit with a layer of cream below and beside it. The second course is shifted by half a biscuit.
BRICK = """
T4444444444443Tx
444333333333332x
433333333343332x
433343333333332x
433333333333322x
333333333333222x
T2222222222221Tx
wxxxwwxxxxwxxxxy
"""
BRICK_CHIPS = [[(3, 2), (8, 1), (11, 3), (6, 4)], [(2, 3), (6, 1), (12, 2), (9, 4)]]
CREAM_FILLING = colors("w#fffaf0 x#f8e8cd y#e2c8a2")


def cookie_bricks() -> Image.Image:
    image = Image.new("RGBA", (16, 16))
    for course, chips in enumerate(BRICK_CHIPS):
        row = paint(BRICK, baked("#eda458") | CREAM_FILLING)
        for x, y in chips:
            for dx, dy, tone in [(0, 0, "c"), (1, 0, "k"), (0, 1, "k"), (1, 1, "k")]:
                row.putpixel((x + dx, y + dy), rgb(CHIP[tone]) + (255,))
        for x in range(16):
            for y in range(8):
                image.putpixel(((x + 8 * course) % 16, y + 8 * course), row.getpixel((x, y)))
    return image


CHIP_TILE = """
T44443Tx
4433332x
43ck332x
43kk332x
4333ck2x
3333kk1x
T22211Tx
wxxxxxxy
"""
HEART_TILE = """
T44443Tx
4433332x
43h3h32x
43hhh32x
433h322x
3333221x
T22111Tx
wxxxxxxy
"""


def tiles() -> Image.Image:
    """Biscuits with chocolate chips and chocolate ones with an icing heart, in turns."""
    light = paint(CHIP_TILE, baked("#eda458") | CREAM_FILLING | CHIP)
    dark = paint(HEART_TILE, baked("#8a4f36") | {"T": rgb("#5a2c1e"), "4": rgb("#ad6f50")} | CREAM_FILLING | colors("h#ffb3c9"))
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            image.putpixel((x, y), (light if (x // 8 + y // 8) % 2 == 0 else dark).getpixel((x % 8, y % 8)))
    return image


# Two boards of gingerbread, pricked like a biscuit and dusted with sugar.
GINGERBREAD_BOARD = """
4444444444444444
3343333343333433
33333333s3333333
33h33333333h3333
333333s333333333
3334333333333343
2222322222223222
1111111111111111
"""
GINGERBREAD_COLORS = colors("4#e2995a 3#cd7f42 2#b96c35 1#94502a h#a55d2e s#ffe9cc")
SUGAR_WHITE = ["#efe8f0", "#f8f4f7", "#fdfbfb", "#ffffff"]
SPRINKLES = ["#ff5a66", "#ffcf3f", "#5fd070", "#55b4f7", "#ff8ec9"]


def gingerbread_boards() -> Image.Image:
    image, board = Image.new("RGBA", (16, 16)), paint(GINGERBREAD_BOARD, GINGERBREAD_COLORS)
    for x in range(16):
        for y in range(16):
            image.putpixel((x, y), board.getpixel(((x + 5 * (y // 8)) % 16, y % 8)))
    return image


def sprinkle(image: Image.Image, spots: list) -> Image.Image:
    """Sugar sprinkles, each two pixels long."""
    for i, (x, y, down) in enumerate(spots):
        color = SPRINKLES[i % len(SPRINKLES)]
        image.putpixel((x, y), mix(color, "#ffffff", .3) + (255,))
        image.putpixel((x + (not down), y + down), rgb(color) + (255,))
    return image


def sugar_icing() -> Image.Image:
    return sprinkle(mottled(SUGAR_WHITE, "icing", 3), [(2, 2, 0), (9, 1, 1), (13, 5, 0), (5, 6, 1), (10, 9, 0), (1, 11, 1), (7, 13, 0), (14, 12, 1)])


def drip(image: Image.Image, lengths: list) -> Image.Image:
    """Thick icing that runs down from the top edge in round drops, with a shadow under it."""
    for x, length in enumerate(lengths):
        before, after = lengths[x - 1], lengths[(x + 1) % 16]
        for y in range(length):
            tone = "#ffffff" if y < 2 or y >= before else "#e3d6e6" if y >= after else "#fbf8fa"
            image.putpixel((x, y), rgb(tone) + (255,))
        image.putpixel((x, length - 1), rgb("#d5c5da") + (255,))
        shade(image, x, length, -.38)
    return image


def iced_side() -> Image.Image:
    image = drip(gingerbread_boards(), [5, 7, 7, 5, 4, 4, 6, 9, 9, 6, 4, 5, 7, 7, 4, 4])
    return sprinkle(image, [(1, 3, 1), (4, 1, 0), (8, 5, 1), (10, 2, 0), (13, 3, 1)])


def gumball(image: Image.Image, left: int, top: int, color: str):
    """A round candy, three pixels wide, pressed into the gingerbread."""
    for dx, dy, tone in [(0, 0, .25), (1, 0, .45), (2, 0, 0), (0, 1, .1), (1, 1, 0), (2, 1, -.2), (0, 2, -.15), (1, 2, -.25), (2, 2, -.4)]:
        image.putpixel((left + dx, top + dy), mix(color, "#ffffff" if tone > 0 else "#3a0c20", abs(tone)) + (255,))
    for dx in range(3):
        shade(image, left + dx, top + 3, -.3)


def fence(post: bool) -> Image.Image:
    """An iced fence with candies. The post shows columns 4 to 11."""
    image = drip(gingerbread_boards(), [4, 4, 3, 3, 3, 5, 5, 3, 3, 4, 6, 3, 3, 3, 3, 4] if post else [3, 5, 5, 3, 3, 4, 4, 3, 3, 5, 5, 3, 3, 4, 4, 3])
    if post:
        gumball(image, 6, 7, SPRINKLES[0])
        gumball(image, 6, 12, SPRINKLES[2])
    else:
        for left, top, color in [(1, 8, SPRINKLES[1]), (5, 8, SPRINKLES[4]), (9, 8, SPRINKLES[3]), (13, 8, SPRINKLES[0])]:
            gumball(image, left, top, color)
    return image


def glass(left: int, top: int, right: int, bottom: int, glints: list) -> Image.Image:
    """Clear glass with a pale frame, as in vanilla. The box is the part of the texture that the sides use."""
    image = Image.new("RGBA", (16, 16), (214, 240, 244, 26))
    for y in range(top, bottom + 1):
        for x in range(left, right + 1):
            if x == right or y == bottom:
                image.putpixel((x, y), (123, 174, 183, 190) if (x + y) % 4 else (139, 193, 205, 190))
            elif x == left or y == top:
                image.putpixel((x, y), (208, 234, 233, 205) if (x + y) % 7 else (168, 208, 217, 205))
    for x, y in glints:
        image.putpixel((x, y), (240, 252, 252, 200))
    return image


def stand() -> Image.Image:
    """White enamel with a turned rim. The plate's top is x and z 1 to 14, and its edge is row 11."""
    image = mottled(["#d5d9df", "#e2e5e9", "#eceff1", "#f7f8f8"], "stand", 3, [1, 3, 4, 2])
    bevel(image, 1, 1, 14, 14, .22)
    for i in range(3, 13):
        for x, y in [(i, 3), (3, i)]:
            shade(image, x, y, -.16)
        for x, y in [(i, 12), (12, i)]:
            shade(image, x, y, .5)
    for x in range(16):
        shade(image, x, 0, .5)
        shade(image, x, 15, -.25)
    return image


def lid() -> Image.Image:
    """Red enamel. The knob's sides are rows 0 and 1, the lid's are rows 2 and 3."""
    image = mottled(["#a92f2c", "#bd3b34", "#cb4a3f", "#d85c4c"], "lid", 3, [1, 3, 4, 2])
    bevel(image, 3, 3, 12, 12, .24)
    bevel(image, 6, 6, 9, 9, .3)
    for x in range(16):
        shade(image, x, 0, .3)
        shade(image, x, 1, -.22)
        shade(image, x, 2, .26)
    for x, y in [(4, 5), (5, 4), (4, 4)]:
        shade(image, x, y, .4)
    return image


def frame() -> Image.Image:
    image = mottled(["#5a3420", "#6b4027", "#7a4b2e", "#895938"], "frame", 5, [2, 3, 3, 2])
    for y in range(16):
        shade(image, 2, y, .16)
        shade(image, 13, y, -.18)
    for x in range(16):
        shade(image, x, 0, .2)
        shade(image, x, 11, -.2)
    return image


def felt() -> Image.Image:
    """The lining of a frame, in the shadow of the wood at its top and left."""
    image = mottled(["#28503f", "#2e5a47", "#34644f", "#3b6f58"], "felt", 1.4, [1, 3, 3, 1])
    for i in range(16):
        shade(image, i, 1, -.38)
        shade(image, i, 2, -.16)
        shade(image, i, 10, .08)
        for x in (3, 12):
            shade(image, x, i, -.2)
    return image


BRASS_TONES = ["#c08345", "#d49b50", "#e2b05c", "#f0c56b", "#fad783"]
GOLD_TONES = ["#e09a1c", "#f2b526", "#fccb38", "#ffdd52", "#fff07a"]


def plaque() -> Image.Image:
    """Brass. The front is rows 12 to 15."""
    image = sheen(BRASS_TONES, "plaque")
    for x in range(16):
        shade(image, x, 12, .4)
        shade(image, x, 15, -.4)
    for y in (13, 14):
        shade(image, 1, y, .3)
        shade(image, 14, y, -.4)
    return image


# The golden cookie faces the front from x 3 to 12 and in rows 0 to 9.
def trophy() -> Image.Image:
    image = mottled(GOLD_TONES[1:4], "trophy", 1.5, [2, 6, 3])
    for y in range(16):
        for x in range(16):
            reach, light = math.hypot(x - 7.5, y - 4.5), x + y - 12
            if y < 10 and 3.9 < reach:
                shade(image, x, y, .5 if light < -2 else -.1 if light < 2 else -.34)
            elif y < 10 and 3 < reach and light > 1:
                image.putpixel((x, y), rgb(GOLD_TONES[0]) + (255,))
    for left, top in [(6, 1), (9, 3), (5, 4), (8, 6)]:
        for dx, dy, color in [(0, 0, "#c27a16"), (1, 0, "#a86212"), (0, 1, "#a86212"), (1, 1, "#fff6a8")]:
            image.putpixel((left + dx, top + dy), rgb(color) + (255,))
    for x in range(16):
        shade(image, x, 14, .3)
        shade(image, x, 15, -.3)
    return image


def trophy_base() -> Image.Image:
    """Dark polished wood in two steps: rows 12 and 13 are the upper one's sides, 14 and 15 the lower one's."""
    image = mottled(["#3a2118", "#472a1e", "#543426", "#613e2e"], "base", 5, [2, 3, 3, 2])
    bevel(image, 3, 3, 12, 12, .16)
    for x in range(16):
        for y, amount in [(12, .3), (13, -.2), (14, .24), (15, -.34)]:
            shade(image, x, y, amount)
    return image


CUSHION_TOP = """
....TTTTTTTT....
....34444443....
..T34443344432..
..344s34s34s32..
T334433343334432
3444ck3333343342
344skk33333ck3s2
34433333333kk332
3433334ck3333322
344s333kk33333s2
34333333333ck321
33433ck3333kk221
..34skk33s3322..
..233333333221..
....22222221....
....22222111....
"""


def cushion() -> tuple[Image.Image, Image.Image]:
    """A stuffed cookie with a stitched seam. The sides are rows 8 to 14 from the top down, the foot is row 15."""
    tones = baked("#e0944c") | CHIP | colors("s#ffe9bd")
    top = mottled([tones["2"], tones["3"]], "cushion", shares=[1, 3])
    top.alpha_composite(paint(CUSHION_TOP, tones))
    side = mottled([tones["2"], tones["3"], tones["4"]], "cushion side", 3, [2, 4, 1])
    for x in range(16):
        for y, amount in [(8, .25), (12, -.14), (13, -.24), (14, -.4), (15, -.55)]:
            shade(side, x, y, amount)
        side.putpixel((x, 11), rgb("#fff0cc" if x % 3 else "#b0713f") + (255,))
        if x % 3 == 0:
            shade(side, x, 10, -.12)
    return top, side


TIMER_TONES = ["#b4523a", "#c4604a", "#d16f55", "#dd8064"]


def timer() -> Image.Image:
    image = sheen(TIMER_TONES, "timer")
    for x in range(16):
        shade(image, x, 5, .3)
        shade(image, x, 14, -.25)
        shade(image, x, 15, -.4)
    return image


def dial(step: int) -> Image.Image:
    """The face of the oven timer. Its middle is at (8, 10); the pointer goes almost once around in twelve steps."""
    image = timer()
    for y in range(16):
        for x in range(16):
            reach, light = math.hypot(x + .5 - 8, y + .5 - 10), x + y - 17
            if reach < 3.6:
                image.putpixel((x, y), rgb("#fffaf0" if light < 1 else "#eee3d2") + (255,))
            elif reach < 4.6:
                image.putpixel((x, y), rgb("#7c2f27" if light < 0 else "#f2a486") + (255,))
    for mark in range(4):
        turn = mark * math.tau / 4 + math.tau / 8
        image.putpixel((math.floor(8 + math.sin(turn) * 3.1), math.floor(10 - math.cos(turn) * 3.1)), rgb("#b9a58e") + (255,))
    turn = step * math.tau / 13
    for reach, color in [(3, "#8f1d18"), (2, "#d8301f"), (1, "#d8301f"), (0, "#4a1512")]:
        image.putpixel((math.floor(8 + math.sin(turn) * reach), math.floor(10 - math.cos(turn) * reach)), rgb(color) + (255,))
    return image


def cookie_milk() -> Image.Image:
    image = mottled(["#ead0a6", "#f1dcb8", "#f7e7ca", "#fdf3df"], "milk", 2.6, [1, 3, 4, 2])
    for left, top in [(6, 6), (9, 8), (5, 10), (8, 12), (10, 14), (2, 3), (12, 3), (13, 11), (2, 13)]:
        image.putpixel((left, top), rgb("#c98a4c") + (255,))
        if (left + top) % 3:
            image.putpixel(((left + 1) % 16, top), rgb("#8f5230") + (255,))
    return image


# A gumdrop is a wide piece with a smaller one on it: clear jelly with a gloss ("w") above a crust of sugar ("s", "z" in the
# shade). Only the edge of the lower top shows, with the shadow of the upper piece around it.
# Both tops are upside down, so that their gloss is up when the lamp hangs on a wall.
GUMDROP = {
    (0, 0): """
34444445
42222225
42222225
42222225
42222225
42222225
42222225
55555555
""", (8, 0): """
333344
354455
344555
3455w5
45www5
455554
""", (8, 6): """
455543
5w4432
332221
""", (0, 8): """
55555543
5ww44432
4w443332
s433s32z
zsszssz1
""", (8, 9): """
55555443
4w544432
44443s32
4s33sz2s
szszszz1
"""}


def gumdrop(color: str, shadow: str, light: str) -> Image.Image:
    """Two faces for the lower piece, one for the upper piece, and both tops."""
    tones = {"1": mix(color, shadow, .95), "2": mix(color, shadow, .5), "3": rgb(color), "4": mix(color, light, .4), "5": mix(color, light, .85),
             "w": mix(light, "#ffffff", .85), "s": mix(light, "#ffffff", .7), "z": mix(color, "#ffffff", .5)}
    image = Image.new("RGBA", (16, 16), rgb(color) + (255,))
    for (left, top), art in GUMDROP.items():
        for y, line in enumerate(rows(art), top):
            for x, letter in enumerate(line, left):
                image.putpixel((x, y), rgb(tones[letter]) + (255,))
    return image


def cloth(top: bool) -> Image.Image:
    """White cotton in soft pleats, gathered to the middle on top."""
    image = Image.new("RGBA", (16, 16))
    tones = ["#ffffff", "#f6f4f8", "#e4e0eb", "#cfcada"]
    dice = random.Random("cloth")
    for y in range(16):
        for x in range(16):
            fold = int((math.atan2(y - 7.5, x - 7.5) / math.tau + .5) * 24) if top else x + (y // 6) * (x % 8 == 3)
            tone = [1, 0, 0, 2, 1, 0, 1, 3][fold % 8]
            image.putpixel((x, y), rgb(tones[min(3, max(0, tone + dice.choice([0, 0, 0, 0, 1, -1])))]) + (255,))
    return image


def monocle_gold() -> Image.Image:
    image = sheen(GOLD_TONES, "monocle")
    for x in range(16):
        shade(image, x, 15, -.3)
    return image


# Color, shadow and light. The shadow of a candy is a deeper color, not a grey one.
GUMDROPS = {"red": ("#e8383c", "#8f1240", "#ff8468"), "orange": ("#f5821f", "#b53d10", "#ffbe4d"), "yellow": ("#f7c52e", "#cc7412", "#fff07c"),
            "green": ("#4fbf47", "#1b7a4b", "#b2ee62"), "purple": ("#9c50dc", "#55269a", "#dd9cf8")}


def on_giant(x: int, y: int) -> bool:
    """Whether the giant cookie covers a pixel of its top: it is round, in steps of two."""
    return 1 <= x <= 14 and 1 <= y <= 14 and not ((x < 3 or x > 12) and (y < 3 or y > 12))


def giant_top(tones: dict) -> Image.Image:
    image = mottled([tones["2"], tones["3"], tones["4"]], "giant", 1.5, [2, 5, 2])
    for y in range(16):
        for x in range(16):
            near = [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]
            if not on_giant(x, y) or not all(on_giant(*p) for p in near):
                image.putpixel((x, y), rgb(tones["T"]) + (255,))
            elif math.hypot(x - 7.5, y - 7.5) > 5.9:
                image.putpixel((x, y), rgb(tones["2" if x + y > 14 else "3"]) + (255,))
    for left, top, art in [(4, 3, "ckk|kkk"), (9, 2, "ck|kk"), (11, 5, "ck|kk|.k"), (6, 6, "ckk|.kk"), (3, 8, "ck|kk"), (9, 9, "ckk|kkk"),
                           (5, 11, "ck|kk"), (11, 11, "ck|kk"), (8, 12, "k")]:
        for y, line in enumerate(art.split("|"), top):
            for x, letter in enumerate(line, left):
                if letter in CHIP:
                    image.putpixel((x, y), rgb(CHIP[letter]) + (255,))
    for x, y in [(8, 4), (9, 5), (3, 6), (4, 7), (12, 9), (7, 10)]:  # Cracks from baking.
        image.putpixel((x, y), rgb(tones["1"]) + (255,))
    return image


def giant_side(tones: dict, inside=False) -> Image.Image:
    """The edge is rows 13 to 15. A bite shows the soft crumb between the crusts."""
    image = Image.new("RGBA", (16, 16), rgb(tones["2"]) + (255,))
    edge = ["3323332333233332", "4k334ck3343k3343" if inside else "2221k2222122ck22", "T1TTT1TTTT1TTT1T" if inside else "RRTRRRRTRRRRTRRR"]
    for y, line in enumerate(edge, 13):
        for x, letter in enumerate(line):
            image.putpixel((x, y), rgb((tones | CHIP)[letter]) + (255,))
    return image


# Create's parts, baked. Their models are Create's own, so each texture is laid out as those expect.

COG_CHIP = colors("w#b5714d m#70371f k#3f1c11")
COG_BODY = {"4": "#f2b765", "3": "#e59f4d", "2": "#d98d3e", "1": "#c67b34"}
COG_RIM, COG_SHADE = "#a9622b", "#c37b37"


def cog_sheet(size: int, faces: list, chips: list, seed: str) -> Image.Image:
    """Biscuit with a toasted rim around each face of a model. Faces are left, top, width and height."""
    dough = mottled([COG_BODY[tone] for tone in "1234"], seed, 1.6, [2, 5, 5, 2])
    image = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            image.putpixel((x, y), dough.getpixel(((x + 5 * (y // 16)) % 16, y % 16)))
    for left, top, width, height in faces:
        for x in range(left, left + width):
            for y in range(top, top + height):
                if x in (left, left + width - 1) or y in (top, top + height - 1):
                    image.putpixel((x, y), rgb(COG_RIM if x == left + width - 1 or y == top + height - 1 else COG_SHADE) + (255,))
    for x, y, shape in chips:
        for dy, row in enumerate(shape):
            for dx, letter in enumerate(row):
                if letter in COG_CHIP:
                    image.putpixel((x + dx, y + dy), rgb(COG_CHIP[letter]) + (255,))
    return image


CHIP_BIG = ["wm.", "mmk", ".kk"]
CHIP_SMALL = ["wm", "mk"]


def small_cog() -> Image.Image:
    # The hub, the plate under it, their edges, then the bars from above, from the side and from their ends.
    faces = [(8, 0, 12, 12), (0, 0, 8, 8), (0, 8, 8, 4), (0, 12, 12, 3), (14, 12, 18, 3), (14, 16, 18, 4), (10, 16, 3, 4)]
    chips = [(0, 1, CHIP_SMALL), (6, 0, CHIP_SMALL), (5, 6, CHIP_SMALL), (0, 5, CHIP_SMALL),
             (8, 2, CHIP_SMALL), (13, 0, CHIP_SMALL), (18, 5, CHIP_SMALL), (15, 10, CHIP_SMALL), (9, 9, CHIP_SMALL),
             (2, 9, CHIP_SMALL), (3, 12, CHIP_SMALL), (9, 13, CHIP_SMALL), (15, 12, CHIP_SMALL), (28, 17, CHIP_SMALL)]
    return cog_sheet(32, faces, chips, "small cog")


def large_cog() -> Image.Image:
    # The hub lies inside the plate. Its flanges are the four strips at the top right.
    faces = [(0, 0, 20, 20), (0, 20, 20, 3), (0, 23, 30, 3), (0, 26, 30, 4), (20, 18, 3, 4)]
    chips = [(5, 5, CHIP_BIG), (12, 4, CHIP_BIG), (13, 11, CHIP_BIG), (4, 12, CHIP_BIG), (8, 14, CHIP_SMALL), (15, 8, CHIP_SMALL),
             (1, 1, CHIP_SMALL), (17, 2, CHIP_SMALL), (16, 17, CHIP_SMALL), (0, 16, CHIP_SMALL), (9, 0, CHIP_SMALL),
             (4, 21, CHIP_SMALL), (13, 20, CHIP_SMALL), (1, 24, CHIP_SMALL), (27, 27, CHIP_SMALL),
             (22, 3, CHIP_SMALL), (21, 10, CHIP_SMALL), (24, 5, CHIP_SMALL), (27, 9, CHIP_SMALL), (28, 2, CHIP_SMALL), (30, 8, CHIP_SMALL)]
    image = cog_sheet(32, faces, chips, "large cog")
    for x in (24, 27, 29, 30):  # The outer edges of the flanges.
        for y in range(14):
            image.putpixel((x, y), rgb(COG_SHADE) + (255,))
    return image


def chocolate_shaft(end: bool) -> Image.Image:
    """The shaft's four pixels are columns 6 to 9. A gloss runs down it, broken by ripples."""
    image = Image.new("RGBA", (16, 16), rgb(CHOCOLATE["d"]) + (255,))
    if end:
        for x in range(6, 10):
            for y in range(6, 10):
                image.putpixel((x, y), rgb(CHOCOLATE["l" if 6 < x < 9 and 6 < y < 9 else "m"]) + (255,))
        return image
    for y in range(16):
        for x, tone in enumerate("mlmd" if y % 8 not in (3, 4) else "mmmd" if y % 8 == 3 else "wlmk", 6):
            image.putpixel((x, y), rgb(CHOCOLATE[tone]) + (255,))
    return image


def casing_inside(kind: str) -> Image.Image:
    """The wall behind a cogwheel."""
    if kind == "cookie":
        return mottled(["#b56f30", "#c98139", "#d68f43"], "inside", 1.8, [3, 5, 2])
    return mottled([CHOCOLATE["k"], CHOCOLATE["d"], "#5a2c1f"], "chocolate inside", 1.8, [2, 5, 3])


def casing_panel(kind: str) -> Image.Image:
    """The filling of a casing, which goes on over every casing it connects to."""
    if kind == "cookie":
        image = mottled([COG_BODY[tone] for tone in "1234"], "casing", 1.8, [2, 5, 5, 2])
        for x, y, shape in [(3, 3, CHIP_BIG), (10, 5, CHIP_SMALL), (6, 9, CHIP_SMALL), (11, 11, CHIP_BIG), (2, 12, CHIP_SMALL), (13, 1, CHIP_SMALL)]:
            for dy, row in enumerate(shape):
                for dx, letter in enumerate(row):
                    if letter in COG_CHIP:
                        image.putpixel((x + dx, y + dy), rgb(COG_CHIP[letter]) + (255,))
        return image
    # A bar of chocolate: squares of eight pixels with a slanted edge.
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            i, j = x % 8, y % 8
            tone = "k" if 7 in (i, j) else "l" if 0 in (i, j) else "d" if 6 in (i, j) else "m"
            image.putpixel((x, y), rgb(CHOCOLATE["w" if (i, j) in ((0, 0), (2, 2)) else tone]) + (255,))
    return image


# The frame, from the outside in, and the stud on its corners.
FRAMES = {"cookie": (["#8a4a22", "#d79a55", "#a9622b"], "#fff7ea", "#e2cba9"),
          "chocolate": (["#7a4a12", "#f3c552", "#b87a1f"], "#fff0b0", "#c98d2a")}


def casing(kind: str, up=False, down=False, left=False, right=False, corners=(False, False, False, False)) -> Image.Image:
    """A framed panel. The frame is missing where the casing connects, but for the corners that have no neighbor."""
    image = casing_panel(kind)
    tones, stud, shadow = FRAMES[kind]
    open_corners = dict(zip([(0, 0), (1, 0), (0, 1), (1, 1)], corners))
    for y in range(16):
        for x in range(16):
            near = [15 if joined else distance for joined, distance in ((up, y), (down, 15 - y), (left, x), (right, 15 - x))]
            depth = min(near)
            side = (x > 7, y > 7)
            if (down if side[1] else up) and (right if side[0] else left) and not open_corners[side]:
                depth = min(depth, max(min(x, 15 - x), min(y, 15 - y)))
            if depth < 3:
                image.putpixel((x, y), rgb(tones[depth]) + (255,))
            elif depth == 3 and (y < 8 and near[0] == 3 or x < 8 and near[2] == 3):
                shade(image, x, y, -.3)
    for (right_side, low), joined in open_corners.items():
        if not joined and (down if low else up) == (right if right_side else left):
            x, y = 13 if right_side else 1, 13 if low else 1
            for dx in range(2):
                for dy in range(2):
                    image.putpixel((x + dx, y + dy), rgb(shadow if dx and dy else stud) + (255,))
    return image


def casing_sheet(kind: str) -> Image.Image:
    """All the ways a casing can connect, each where Create's connected textures look for it."""
    sheet = Image.new("RGBA", (128, 128))
    for bits in range(256):
        up, down, left, right, *corners = (bool(bits >> i & 1) for i in range(8))
        top_left, top_right, bottom_left, bottom_right = corners
        # Create only asks about a corner between two connected sides.
        if (top_left > (up and left)) or (top_right > (up and right)) or (bottom_left > (down and left)) or (bottom_right > (down and right)):
            continue
        x, y = up + 2 * down, left + 2 * right
        ends = 4 - up - down - left - right
        if ends == 0:
            x, y = x + top_right + 2 * top_left, y + 2 * bottom_right + bottom_left
        elif ends == 1:
            row, first, second = next(case for joined, case in [
                (right, (4, bottom_left, top_left)), (left, (5, bottom_right, top_right)),
                (down, (6, top_left, top_right)), (up, (7, bottom_left, bottom_right))] if not joined)
            if first or second:
                x, y = first + 2 * second - 1, row
        elif ends == 2 and any(corners):
            x += 3
        sheet.paste(casing(kind, up, down, left, right, corners), (16 * x, 16 * y))
    return sheet


def casing_opening(kind: str) -> Image.Image:
    """The end of a casing with a hole for the shaft."""
    image = casing_inside(kind)
    tones, _, _ = FRAMES[kind]
    for y in range(16):
        for x in range(16):
            reach = max(abs(x - 7.5), abs(y - 7.5))
            if reach < 3:
                image.putpixel((x, y), rgb("#1c0b08") + (255,))
            elif reach < 4:
                image.putpixel((x, y), rgb(tones[1] if x + y < 15 else tones[2]) + (255,))
            elif reach < 6:
                shade(image, x, y, -.12)
    return image


def cased_side(kind: str, first=False, last=False) -> Image.Image:
    """The side of a casing with a slot for the teeth. The slot is open at an end that connects."""
    image = casing(kind)
    tones, _, _ = FRAMES[kind]
    for x in range(16):
        inside = (first or x > 2) and (last or x < 13)
        if (first and x < 3) or (last and x > 12):  # The frame goes on along the slot.
            for y in range(16):
                depth = min(y, 15 - y)
                image.putpixel((x, y), rgb(tones[depth]) + (255,) if depth < 3 else casing_panel(kind).getpixel((x, y)))
        if inside:
            image.putpixel((x, 5), rgb(tones[2]) + (255,))
            image.putpixel((x, 10), rgb(tones[1]) + (255,))
            for y in range(6, 10):
                image.putpixel((x, y), (0, 0, 0, 0))
    return image


def cased_side_sheet(kind: str) -> Image.Image:
    sheet = Image.new("RGBA", (32, 32))
    for i in range(4):
        sheet.paste(cased_side(kind, first=i % 2 == 1, last=i >= 2), (16 * (i % 2), 16 * (i // 2)))
    return sheet


def kinetics() -> dict[str, Image.Image]:
    parts = {"cookie_cogwheel": small_cog(), "large_cookie_cogwheel": large_cog(),
             "chocolate_shaft": chocolate_shaft(False), "chocolate_shaft_end": chocolate_shaft(True)}
    for kind in FRAMES:
        parts |= {f"{kind}_casing": casing(kind), f"{kind}_casing_connected": casing_sheet(kind),
                  f"{kind}_casing_inside": casing_inside(kind), f"{kind}_casing_opening": casing_opening(kind),
                  f"{kind}_encased_cogwheel_side": cased_side(kind), f"{kind}_encased_cogwheel_side_connected": cased_side_sheet(kind)}
    return parts


def blocks() -> dict[str, Image.Image]:
    top, side = cushion()
    crust, pale = baked(BAKED), dough("#f3dfb0")
    return {
        "cookie_stand": stand(), "cookie_stand_glass": glass(2, 4, 13, 10, [(4, 7), (5, 6), (6, 5), (4, 8), (5, 7), (10, 9), (11, 8)]),
        "cookie_stand_roof": glass(2, 2, 13, 13, [(4, 6), (5, 5), (6, 4), (10, 11), (11, 10)]),
        "cookie_jar_glass": glass(2, 4, 13, 15, [(4, 9), (5, 8), (6, 7), (7, 6), (4, 10), (5, 9), (10, 13), (11, 12)]), "cookie_jar_lid": lid(),
        "cookie_frame": frame(), "cookie_frame_back": felt(), "cookie_frame_plaque": plaque(),
        "cookie_trophy": trophy(), "cookie_trophy_base": trophy_base(), "cookie_cushion_top": top, "cookie_cushion_side": side,
        "oven_timer": timer(), **{f"oven_timer_dial_{step}": dial(step) for step in range(13)},
        "tall_glass": glass(5, 5, 10, 15, [(6, 9), (7, 8), (6, 10), (9, 13)]), "cookie_milk": cookie_milk(),
        "cookie_bricks": cookie_bricks(), "cookie_tiles": tiles(),
        "gingerbread": gingerbread_boards(), "iced_gingerbread_side": iced_side(),
        "gingerbread_wall": fence(False), "gingerbread_wall_post": fence(True),
        "icing": sugar_icing(), **{f"{name}_gumdrop_lamp": gumdrop(*look) for name, look in GUMDROPS.items()},
        "bakers_hat": cloth(False), "bakers_hat_top": cloth(True), "monocle_gold": monocle_gold(),
        "monocle_lens": glass(0, 0, 15, 15, [(3, 6), (4, 5), (5, 4), (6, 3), (3, 7), (4, 6), (11, 12), (12, 11)]),
        "giant_cookie_top": giant_top(crust), "giant_cookie_side": giant_side(crust), "giant_cookie_inside": giant_side(baked("#efb673"), True),
        **kinetics(),
        # The raw block is tinted browner as it bakes, so it starts nearly white.
        "raw_giant_cookie_top": giant_top(pale), "raw_giant_cookie_side": giant_side(pale)}


# Status effect icons: 16x16 maps that get a dark outline, as the vanilla ones have.
EFFECTS = {
    "haunted": ("#173f49", "w#e9fffb l#bdf3ee m#84d3d5 d#4f9fa9 k#12303a", """
................
.....wwwll......
...wwwwwllll....
..wwwwwwllllm...
..wwwllllllmm...
.wwkkklllkkkmm..
.wwkkklllkkkmm..
.wwlkklllkklmm..
.wwlllllllllmm..
.wllllkkkllmmd..
.wllllkkklmmmd..
.wllllkkkmmmmd..
.wlllllmmmmmdd..
.wllmllmmdmmdd..
.ll.mlm.md.mdd..
.l...m...d..d...
"""),
    "sticky": ("#7a3608", "w#fffbd6 l#ffe06a m#fbb526 d#de8013 k#b35c0c", """
.......l........
.......l........
......llm.......
......lmm.......
.....llmmm......
.....lmmmm......
....llmmmmd.....
...llmmmmmdd....
...lwlmmmmmd....
..lwwlmmmmmdd...
..lwlmmmmmmdd...
..lwlmmmmmddk...
..llmmmmmmddk...
...lmmmmdddk....
....mddddkk.....
......kkk.......
"""),
    "climbing": ("#1b1210", "w#ffffff l#6e5a50 m#4a3a34 d#30241f r#ff3b30 s#d9d9e2", """
.......ss.......
.......s........
.......s........
..l....s....l...
.l.l..lll..l.m..
l...lllmmll...m.
.....lrmrm......
..llllrmrmmmm...
.l...lmmmm...m..
l..llmmmmmmm..d.
..l..lmmmmd..m..
.l..llmmmdd...d.
.l.l..mmdd.m..d.
...l...dd..m....
..l.........d...
................
"""),
    "bouncy": ("#1f4d1c", "w#d8ffc4 l#93dc7c m#6cbf57 d#4a9440 k#234d20 a#ffffff b#cfe9ff", """
.......a........
......aab.......
.....aaabb......
....aaaabbb.....
......aab.......
......aab.......
................
..llllllllllm...
.lwwlllllllmmm..
.lwllllllllmmm..
.llkkllllkkmmd..
.llkkllllkkmmd..
.lllllklllmmmd..
.llllllllmmmdd..
.mmmmmmmmmmddd..
..mddddddddddd..
"""),
    "unnoticed": ("#4b2f17", "w#f4e3bd l#e6c08d m#d0a26e d#ab7c4c k#2a180c t#f7eed0 u#d9c798 e#ffffff", """
................
.....llttll.....
...lllltulllm...
.lllllltullllmm.
lllllllttllllllm
mddddddudddddddd
mmmmmmmtummmmmmd
mmmmmmmtummmmmmd
mkkkkkmmmmkkkkkd
mkekkkkmmkkkekkd
mkkkkkkmmkkkkkkd
mmmmmmmmmmmmmmmd
mmmmmmmmmmmmmmdd
mmlmmmmmmmmmmmdd
mddddddddddddddd
................
"""),
    "radiant": ("#8a4a14", "w#fffff0 l#fff0a0 m#ffcf52 d#ef9a2c", """
.......m........
.......l........
..d....l....d...
...m...l...m....
....l.lll.l.....
.....lwwwl......
....lwwwwwl.....
mlllwwwwwwwlllm.
....lwwwwwm.....
.....lwwwm......
....l.lmm.m.....
...m...l...d....
..d....l....d...
.......m........
.......d........
................
"""),
    "blastproof": ("#150c24", "w#d5bff5 l#8a68bd m#5b4189 d#3b2a60 k#271a42 r#ffb13b y#fff0a0 o#e8552a", """
.llll......mmmm.
.lwllllmmmmmmmd.
.lwlmmmmmmmmmmd.
.llmmmommommmdd.
.lmmmmorrommmdd.
.lmmoorryyroodd.
.lmmmoryyrommdd.
.lmmmmorromdddk.
..lmmmmoommddd..
..lmmmmmmmdddk..
..mmmmmmmddddk..
...mmmmmddddk...
....mmmddddk....
.....mddddk.....
......dddk......
.......dk.......
"""),
    "striding": ("#5a2c16", "w#fff6c4 l#ffd673 m#dda046 d#a9672f a#ffffff b#d8ecff", """
.a..............
aab.............
.a.......wwwwwww
.b.......lllllll
.........lmmmmmd
.........lmmmmmd
.....wwwwlmmmmmd
.....lllllmmmmmd
.....lmmmmmmmmmd
.....lmmmmmmmmmd
wwwwwlmmmmmmmmmd
llllllmmmmmmmmmd
lmmmmmmmmmmmmmmd
lmmmmmmmmmmmmmmd
ddddddddddddddd.
................
"""),
    "reaching": ("#5b4840", "w#fffefa l#f3eae0 m#d9c9ba d#b19c8c", """
.........wwwwww.
.........wllllm.
...........llmm.
..........llmlm.
.........llm.lm.
........llm..mm.
.......llm......
......llm.......
.....llm........
....llm.........
ww.llm..........
wlllm...........
wllm............
wllll...........
wmmmmd..........
................
"""),
    "unshakable": ("#140b0c", "w#b3a19c l#87716d m#665250 d#493736 k#33241f", """
................
................
wwwwwwwwwwwwww..
wlllllllllllllm.
.lmmmmmmmmmmmdd.
..dmmmmmmmmmdd..
....dmmmmmdd....
.....lmmmd......
.....lmmmd......
.....lmmmd......
....lmmmmdd.....
...llmmmmmdd....
..wllllllllld...
..lmmmmmmmmdd...
..dddddddddkk...
................
"""),
    "charged": ("#5e0805", "w#fff0e4 l#ff9a7c m#ff4430 d#c4170c", """
.........wllm...
........wllm....
.......wllm.....
......wllm......
.....wllm.......
....wllm........
...wlllllllm....
..wllllllmm.....
......llmd......
.....llmd.......
.....lmd........
....lmd.........
....md..........
...md...........
...d............
................
"""),
}


def effect(outline: str, palette: str, art: str) -> Image.Image:
    picture = paint(art, colors(palette))
    image = Image.new("RGBA", (18, 18))
    image.paste(picture, (1, 1))
    solid = {(x, y) for x in range(18) for y in range(18) if image.getpixel((x, y))[3]}
    for x in range(18):
        for y in range(18):
            if (x, y) not in solid and any(p in solid for p in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))):
                image.putpixel((x, y), rgb(outline) + (255,))
    return image


def save_neon(name: str, art: str):
    """Two frames, lit and dark, and the order in which a tired tube shows them."""
    strip = Image.new("RGBA", (16, 32))
    strip.paste(neon(art, True), (0, 0))
    strip.paste(neon(art, False), (0, 16))
    strip.save(TEXTURES / f"block/{name}.png")
    frames = [(0, 70), (1, 2), (0, 3), (1, 1), (0, 110), (1, 3), (0, 2), (1, 2), (0, 40)]
    (TEXTURES / f"block/{name}.png.mcmeta").write_text(json.dumps(
        {"animation": {"frames": [{"index": index, "time": time} for index, time in frames]}}, indent=2) + "\n")


# The mod icon: a cookie in the shape of Create's cogwheel, on a round blueprint badge

ICON = 512
CENTER = ICON / 2
RADIUS = 238
RIM = 13
EDGE = 4
GRID = 64
COG = 430  # Size of the cogwheel in pixels.
OUTLINE = 10
TURN, TILT, LEAN = -27, 22, 6  # How the cogwheel faces the viewer, in degrees.
SUN = (-.42, .62, .74)
TEXELS = 2  # Per unit of length. A block is 16 units wide.

COG_DOUGH = ["#cf7f35", "#e09443", "#eda955", "#f8c275"]
BIG = [".mm.", "mwmk", "mmkk", ".kk."]
SMALL = ["wm.", "mmk", ".kk"]
FRONT, TOP, RIGHT = (2, 1), (1, 1), (0, 1)  # Axis and side of a box's face.


def dot(a, b):
    return sum(p * q for p, q in zip(a, b))


def spin(a, b, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return a * c - b * s, a * s + b * c


def view(p):
    """A point as the viewer sees it: right, up and towards them."""
    x, y, z = p
    z, x = spin(z, x, TURN)
    y, z = spin(y, z, TILT)
    x, y = spin(x, y, LEAN)
    return x, y, z


class Box:
    """A box from low to high, turned around the axle, which runs along z. skin(axis, side, i, j, width, height) colors a texel."""

    def __init__(self, low, high, skin, turn=0):
        self.low, self.high, self.skin, self.turn = low, high, skin, turn

    def out(self, p):
        return (*spin(p[0], p[1], self.turn), p[2])

    def blocks(self, start, way) -> bool:
        """Whether a ray hits the box."""
        start, way = ((*spin(p[0], p[1], -self.turn), p[2]) for p in (start, way))
        near, far = 1e-3, 1e9
        for low, high, s, w in zip(self.low, self.high, start, way):
            if abs(w) < 1e-9:
                if not low < s < high:
                    return False
                continue
            a, b = sorted(((low - s) / w, (high - s) / w))
            near, far = max(near, a), min(far, b)
        return near < far


def cog_cookie(seed: int, chips: dict):
    """Baked dough with toasted rims. chips are maps by face, each with the texel of its lower left corner."""
    rng = random.Random(seed)
    grain = [[rng.random() for _ in range(40)] for _ in range(80)]
    spots = {(axis, side, i + x, j + y): COG_CHIP[letter]
             for (axis, side), placed in chips.items() for i, j, art in placed
             for y, line in enumerate(reversed(art)) for x, letter in enumerate(line) if letter != "."}

    def soft(i, j, size):
        x, y = int(i / size), int(j / size)
        a, b = i / size - x, j / size - y
        at = lambda u, v: grain[u % 80][v % 40]
        return (at(x, y) * (1 - a) + at(x + 1, y) * a) * (1 - b) + (at(x, y + 1) * (1 - a) + at(x + 1, y + 1) * a) * b

    def skin(axis, side, i, j, width, height):
        if (axis, side, i, j) in spots:
            return spots[axis, side, i, j]
        x = i + axis * 20
        level = .62 * soft(x + 7, j + 3, 4.3) + .25 * soft(x + 31, j + 11, 2) + .13 * grain[x % 80][(j + 17) % 40]
        color = COG_DOUGH[sum(level >= step for step in (.36, .5, .63))]
        if axis != 2:
            return mix(color, "#a8602a", .38)
        rim = min(i, width - 1 - i, j, height - 1 - j)
        return mix(color, "#96501f", .62) if rim == 0 else mix(color, "#c77a33", .3) if rim == 1 else color
    return skin


def chocolate_axle(axis, side, i, j, width, height):
    return "#8a4c30" if axis == 2 and 1 < i < width - 2 and 1 < j < height - 2 else "#5c2c1b"


def cogwheel() -> list[Box]:
    """Four bars whose ends are the eight teeth, a plate, a hub and the axle."""
    bars = [(0, {FRONT: [(1, 1, BIG), (31, 2, SMALL)], TOP: [(31, 2, SMALL)]}),
            (45, {FRONT: [(2, 2, SMALL), (31, 1, BIG)], TOP: [(32, 1, SMALL)]}),
            (90, {FRONT: [(1, 2, SMALL), (31, 1, BIG)], RIGHT: [(2, 1, SMALL)]}),
            (-45, {FRONT: [(1, 1, BIG), (32, 1, SMALL)]})]
    # Each bar is a hair thicker than the last, so that crossing faces don't flicker.
    boxes = [Box((-9, -1.5, -1.5 - .004 * k), (9, 1.5, 1.5 + .004 * k), cog_cookie(55 + turn, chips), turn)
             for k, (turn, chips) in enumerate(bars)]
    plate = {FRONT: [(0, 17, BIG), (15, 20, BIG), (20, 7, BIG), (5, 0, BIG), (16, 1, SMALL), (1, 6, SMALL)],
             TOP: [(14, 1, BIG)], RIGHT: [(8, 1, BIG)]}
    hub = {FRONT: [(0, 12, BIG), (11, 12, BIG), (12, 2, BIG), (4, 0, SMALL)]}
    return boxes + [Box((-6, -6, -1.45), (6, 6, 1.7), cog_cookie(3, plate)), Box((-4, -4, -2.3), (4, 4, 2.7), cog_cookie(5, hub)),
                    Box((-2, -2, -8), (2, 2, 4.4), chocolate_axle)]


def lit(boxes: list[Box], box: Box, spot, facing, sun, color) -> tuple:
    light = max(0, dot(facing, sun))
    if light and any(other.blocks(spot, sun) for other in boxes if other is not box):
        light *= .4
    level = .34 + .86 * light
    if level > .8:
        return mix(color, "#ffecb0", min(.38, (level - .8) * .9)) + (255,)
    return mix(color, "#40141e", min(.7, (.8 - level) * .86)) + (255,)


def cog(size: int) -> Image.Image:
    """The cogwheel in a picture of the given size, with every texel lit on its own."""
    boxes = cogwheel()
    axes = [view(axis) for axis in ((1, 0, 0), (0, 1, 0), (0, 0, 1))]
    sun = tuple(dot(axis, SUN) / math.hypot(*SUN) for axis in axes)
    corners = [view(box.out((x, y, z))) for box in boxes for x in (box.low[0], box.high[0])
               for y in (box.low[1], box.high[1]) for z in (box.low[2], box.high[2])]
    left, right = min(p[0] for p in corners), max(p[0] for p in corners)
    bottom, top = min(p[1] for p in corners), max(p[1] for p in corners)
    zoom = COG / ICON * size / max(right - left, top - bottom)
    middle_x, middle_y = size / 2 - (left + right) / 2 * zoom, size / 2 + (bottom + top) / 2 * zoom

    image = Image.new("RGBA", (size, size))
    px = image.load()
    depth = [-math.inf] * (size * size)
    for box in boxes:
        for axis, side in ((axis, side) for axis in range(3) for side in (0, 1)):
            facing = box.out([(1 if side else -1) if k == axis else 0 for k in range(3)])
            if view(facing)[2] <= 1e-3:
                continue
            u, v = [k for k in range(3) if k != axis]
            wide, high = box.high[u] - box.low[u], box.high[v] - box.low[v]
            across, up = round(wide * TEXELS), round(high * TEXELS)

            def at(a, b):
                p = [0, 0, 0]
                p[axis] = (box.high if side else box.low)[axis]
                p[u], p[v] = box.low[u] + a, box.low[v] + b
                return box.out(p)

            texels = [[lit(boxes, box, [p + n * .06 for p, n in zip(at((i + .5) * wide / across, (j + .5) * high / up), facing)],
                           facing, sun, box.skin(axis, side, i, j, across, up)) for j in range(up)] for i in range(across)]
            start = view(at(0, 0))
            a, b = ([p - q for p, q in zip(view(at(*step)), start)] for step in ((1, 0), (0, 1)))
            area = a[0] * b[1] - a[1] * b[0]
            face = [view(at(i, j)) for i in (0, wide) for j in (0, high)]
            columns = [middle_x + p[0] * zoom for p in face]
            lines = [middle_y - p[1] * zoom for p in face]
            for y in range(int(min(lines)), int(max(lines)) + 2):
                dy = (middle_y - y - .5) / zoom - start[1]
                for x in range(int(min(columns)), int(max(columns)) + 2):
                    dx = (x + .5 - middle_x) / zoom - start[0]
                    i, j = (dx * b[1] - dy * b[0]) / area, (a[0] * dy - a[1] * dx) / area
                    if not (0 <= i < wide and 0 <= j < high):
                        continue
                    near = start[2] + a[2] * i + b[2] * j
                    if near > depth[y * size + x]:
                        depth[y * size + x] = near
                        px[x, y] = texels[int(i * across / wide)][int(j * up / high)]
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
    scale = 2  # Draw large, then shrink for smooth edges.
    art = cog(ICON * scale)
    shape = art.getchannel("A")
    outline = shape
    for reach in (OUTLINE * scale, OUTLINE * scale * .6):
        for step in range(32):
            turn = math.tau * step / 32
            outline = ImageChops.lighter(outline, ImageChops.offset(shape, round(reach * math.cos(turn)), round(reach * math.sin(turn))))
    outline = outline.resize((ICON, ICON), Image.LANCZOS)

    disc = Image.new("L", (ICON * 4, ICON * 4), 0)
    ImageDraw.Draw(disc).ellipse([(CENTER - RADIUS) * 4] * 2 + [(CENTER + RADIUS) * 4] * 2, fill=255)
    shadow = ImageChops.offset(outline, 3, 12).filter(ImageFilter.GaussianBlur(9)).point(lambda a: a * .5)
    shadow = ImageChops.multiply(shadow, disc.resize((ICON, ICON), Image.LANCZOS))
    layers = [badge()]
    for mask, color in ((shadow, (12, 34, 78)), (outline, (255, 255, 255))):
        layer = Image.new("RGBA", (ICON, ICON), color)
        layer.putalpha(mask)
        layers.append(layer)
    return layered(*layers, art.resize((ICON, ICON), Image.LANCZOS))


def main():
    for folder in ("block", "mob_effect"):
        (TEXTURES / folder).mkdir(parents=True, exist_ok=True)
    for folder in ("mob_cookie", "raw_mob_cookie", "mob_cookie_dip", "mob_cookie_dunk"):
        shutil.rmtree(TEXTURES / "item" / folder, ignore_errors=True)
    for name, image in items().items():
        path = TEXTURES / f"item/{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)
    for name, image in blocks().items():
        image.save(TEXTURES / f"block/{name}.png")
    save_neon("neon_cookie", NEON)
    save_neon("neon_cookie_bitten", NEON_BITTEN)
    for name, look in EFFECTS.items():
        effect(*look).save(TEXTURES / f"mob_effect/{name}.png")
    icon().save(RESOURCES / "icon.png")


if __name__ == "__main__":
    main()
