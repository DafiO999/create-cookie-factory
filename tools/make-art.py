#!/usr/bin/env python3
"""Draws the item, block and effect textures and the mod icon. Needs Pillow. Run from the repository root:
    python3 -I tools/make-art.py

Most textures are pixel maps: one letter per pixel, colored by a palette. Digits are a surface from dark (1) to light (4);
T, R and B are its outline at the top, the right and the bottom. Metals, gems and chocolate go from w (glint) over l, m and d to k.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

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


SPOTS = """
......3443......
....3...333.....
..333....3..34..
..3333......333.
...33........3..
................
.............33.
..3.........332.
..333.......32..
...322....32....
....2.....222...
"""
FACE = """
....wk....wk....
....kk....kk....
....kk....kk....
..pp........pp..
......k..k......
.......kk.......
"""
FACE_COLORS = {"w": "#ffffff", "k": "#20110c", "p": (255, 105, 110, 105)}


def face() -> Image.Image:
    """The face with a faint glow around it, which keeps it readable on black mobs such as the Enderman."""
    image, lines = paint(FACE, FACE_COLORS, 6), rows(FACE)
    for y, line in enumerate(lines):
        for x, key in enumerate(line):
            for dx, dy in [(-1, 0), (1, 0), (0, -1), (0, 1)]:
                spot = (x + dx, y + 6 + dy)
                if key in "wk" and image.getpixel(spot)[3] == 0:
                    image.putpixel(spot, (255, 236, 210, 62))
    return image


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
    raw_mob, mob = {k: mix(v, "#ffffff", .35) for k, v in GRAY.items()}, GRAY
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
        "raw_mob_cookie_base": cookie(raw_mob, True), "mob_cookie_base": cookie(mob),
        "gingerbread_dough": gingerbread(True), "gingerbread": gingerbread(False),
    }
    for name, (color, palette, layout) in STUDS.items():
        out[f"raw_{name}_cookie"] = studded(True, color, colors(palette), layout)
        out[f"{name}_cookie"] = studded(False, color, colors(palette), layout)
    for name, tones, raw in [("raw_mob_cookie", raw_mob, True), ("mob_cookie", mob, False)]:
        empty = Image.new("RGBA", (16, 16))
        out[name + "_spots"] = press(empty, SPOTS, tones, 3, raw)
        # The outline of a raw one stays dough, whatever the mob.
        rim = paint(RAW_COOKIE, {k: v for k, v in dough(RAW).items() if k in "TRB"}, 3) if raw else empty
        out[name + "_face"] = layered(rim, face())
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
    out["mob_cookie_dip"] = dip(out["mob_cookie_base"])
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
# Glass tubes: the rim of a cookie and its chips. A bite is missing when powered.
NEON = """
.....oOOOoo.....
...oOO....ooo...
..oO........oo..
.oO...Pp.....oo.
.O....pq......o.
oO.........Pp.oo
O..........pq..o
O...Pp.........o
O...pq.........e
o........Pp....e
oo.......pq...oe
.o............e.
.oo...Pp.....oe.
..oo..pq....oe..
...ooo....oee...
.....ooeeee.....
"""
NEON_BITTEN = """
.....oOO........
...oOO.oo.......
..oO....o.......
.oO...Ppo.......
.O....p.oo......
oO.......oo.....
O.........oOOooo
O...Pp.........o
O...pq.........e
o........Pp....e
oo.......pq...oe
.o............e.
.oo...Pp.....oe.
..oo..pq....oe..
...ooo....oee...
.....ooeeee.....
"""


def neon(art: str, lit: bool) -> Image.Image:
    return paint(art, colors("O#fff0c4 o#ffb648 e#f0852a P#ffd3ee p#ff62b6 q#e03a94" if lit else
                             "O#a8703c o#8a4f22 e#663314 P#a3547f p#7f2a58 q#5e1a40"))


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


COOKIE_BRICKS = """
4443433w4343443w
33k3323x3332k33x
2321221x2212321y
yxxwxxyxxwxxyxxw
343w4434343w4433
332x33k3232x3323
121x2212321y2122
xxwxxyxxwxxxyxwx
4344343w3443434w
32333k2x33k3233x
2122212y1232122x
xwxxyxxwxxxwxxyx
434w3443443w3434
3k3x2333323x33k2
212y1221232x2212
xxyxxwxxxyxxwxxx
"""
MORTAR = colors("w#fff6e0 x#f0dcb8 y#d3b68c k#3a1b12")
# A square biscuit, pressed with a pattern of holes.
BISCUIT = """
T4444443
43333332
43h33h32
43333332
4333h332
43h33332
43333322
3222222R
"""


def tiles() -> Image.Image:
    light, dark = baked(BAKED), baked("#8f5638")
    light, dark = light | {"h": light["R"]}, dark | {"h": rgb("#f6e2bd"), "R": mix("#8f5638", "#22100a", .75)}
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            tones = light if (x // 8 + y // 8) % 2 == 0 else dark
            column, row = (x % 8, y % 8) if y < 8 else (y % 8, x % 8)  # The lower two are turned, so the pattern repeats less.
            image.putpixel((x, y), rgb(tones[rows(BISCUIT)[row][column]]) + (255,))
    return image


GINGER = ["#965830", "#a26236", "#aa6a3b", "#b27241", "#bd7f4d"]
SUGAR_WHITE = ["#ebe5ee", "#f5f1f4", "#fbf9f8", "#ffffff"]


def gingerbread_crumb() -> Image.Image:
    return mottled(GINGER, "gingerbread", 1.15, [2, 5, 6, 5, 2])


def iced_side() -> Image.Image:
    """Icing that has run down the side, with a shadow under its edge."""
    image, icing = gingerbread_crumb(), mottled(SUGAR_WHITE, "icing", 3)
    for x, length in enumerate([3, 3, 5, 6, 6, 4, 3, 3, 4, 7, 8, 7, 4, 3, 5, 4]):
        for y in range(length):
            image.putpixel((x, y), icing.getpixel((x, y)))
        image.putpixel((x, length - 1), rgb("#cfc6d6") + (255,))
        shade(image, x, length, -.4)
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


def gumdrop(color: str) -> Image.Image:
    """Clear jelly, bright in the middle, under grains of sugar."""
    base = rgb(color)
    tones = [mix(base, "#5a1030", .34), mix(base, "#7a1838", .16), base, mix(base, "#ffe9a0", .16), mix(base, "#fff6d0", .32)]
    image = mottled(tones, color, 1.1, [2, 4, 6, 4, 1])
    for x in range(16):
        shade(image, x, 8, .1)
        shade(image, x, 15, -.3)
        shade(image, x, 14, -.12)
    dice = random.Random(color + " sugar")
    # One grain in every cell of a loose grid, so that they never clump.
    for left in range(0, 16, 4):
        for top in range(0, 16, 3):
            x, y = left + dice.randrange(3), (top + dice.randrange(2)) % 16
            image.putpixel((x, y), mix(base, "#ffffff", .86) + (255,))
            if dice.random() < .45:
                image.putpixel(((x + 1) % 16, y), mix(base, "#ffffff", .5) + (255,))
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


GUMDROPS = {"red": "#e8383c", "orange": "#f58a22", "yellow": "#f7cf35", "green": "#58c549", "purple": "#a055dc"}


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
        "cookie_bricks": paint(COOKIE_BRICKS, baked("#dd9049") | MORTAR), "cookie_tiles": tiles(),
        "gingerbread": gingerbread_crumb(), "iced_gingerbread_side": iced_side(),
        "icing": mottled(SUGAR_WHITE, "icing", 3), **{f"{name}_gumdrop_lamp": gumdrop(color) for name, color in GUMDROPS.items()},
        "bakers_hat": cloth(False), "bakers_hat_top": cloth(True), "monocle_gold": monocle_gold(),
        "monocle_lens": glass(0, 0, 15, 15, [(3, 6), (4, 5), (5, 4), (6, 3), (3, 7), (4, 6), (11, 12), (12, 11)]),
        "giant_cookie_top": giant_top(crust), "giant_cookie_side": giant_side(crust), "giant_cookie_inside": giant_side(baked("#efb673"), True),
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


# The mod icon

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
    tones = baked(BAKED)
    crumb = mottled([tones["2"], tones["3"], tones["4"]], "icon", 1.5, [2, 6, 1])
    for x, y in inside:
        near = [q in inside for q in ((x, y - 1), (x - 1, y), (x + 1, y), (x, y + 1))]
        light = (x - middle) + (y - middle)
        if not all(near):
            color = tones["T"] if near[2] and near[3] else tones["R"] if near[3] else tones["B"]
        elif any(q not in inside for q in around((x, y), 2)):
            color = tones["4"] if light < 0 else tones["1"]
        elif y + 2 < ART and (x, y + 2) not in inside:
            color = tones["1"]
        else:
            color = crumb.getpixel((x % 16, y % 16))[:3] if light < 12 else tones["2"]
        image.putpixel((x, y), rgb(color) + (255,))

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


def main():
    for folder in ("item", "block", "mob_effect"):
        (TEXTURES / folder).mkdir(parents=True, exist_ok=True)
    for name, image in items().items():
        image.save(TEXTURES / f"item/{name}.png")
    for name, image in blocks().items():
        image.save(TEXTURES / f"block/{name}.png")
    save_neon("neon_cookie", NEON)
    save_neon("neon_cookie_bitten", NEON_BITTEN)
    for name, look in EFFECTS.items():
        effect(*look).save(TEXTURES / f"mob_effect/{name}.png")
    icon().save(RESOURCES / "icon.png")


if __name__ == "__main__":
    main()
