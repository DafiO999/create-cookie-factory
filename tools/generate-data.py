#!/usr/bin/env python3
"""Writes recipes, tags, loot tables, models and the English text. Run from the repository root:
    python3 -I tools/generate-data.py
"""
import gzip
import json
import re
import shutil
import struct
from pathlib import Path

RESOURCES = Path("src/main/resources")
MOD = "create_cookie_factory"
DATA = RESOURCES / "data"
ASSETS = RESOURCES / "assets" / MOD


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def nbt(value):
    """The tag type and payload of a value. Strings, whole numbers, floats, lists and dicts are all a scene needs."""
    if isinstance(value, str):
        return 8, struct.pack(">H", len(value.encode())) + value.encode()
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, float):
        return 5, struct.pack(">f", value)
    if isinstance(value, dict):
        tags = [(key, *nbt(inner)) for key, inner in value.items()]
        return 10, b"".join(bytes([kind]) + nbt(key)[1] + payload for key, kind, payload in tags) + b"\0"
    tags = [nbt(inner) for inner in value]
    return 9, bytes([tags[0][0] if tags else 0]) + struct.pack(">i", len(tags)) + b"".join(payload for _, payload in tags)


def scene_block(id, entity=None, speed=None, **properties):
    """A block of a Ponder scene, with its block entity and the speed it turns at."""
    return {"Name": id, "Properties": properties}, {"id": entity} | ({"Speed": float(speed)} if speed else {}) if entity else None


def cog(id, axis, speed):
    return scene_block(id, "create:simple_kinetic", speed, axis=axis, waterlogged="false")


def write_scene(name, blocks):
    """Writes the blocks of a Ponder scene. A plain ID stands for a block without properties."""
    blocks = {pos: scene_block(value) if isinstance(value, str) else value for pos, value in blocks.items()}
    palette = []
    placed = []
    for pos, (state, entity) in blocks.items():
        if state not in palette:
            palette.append(state)
        placed.append({"pos": list(pos), "state": palette.index(state)} | ({"nbt": entity} if entity else {}))
    size = [max(pos[axis] for pos in blocks) + 1 for axis in range(3)]
    path = ASSETS / f"ponder/{name}.nbt"
    path.parent.mkdir(parents=True, exist_ok=True)
    # Without a time stamp, the same scene always gives the same file.
    path.write_bytes(gzip.compress(b"\x0a\0\0" + nbt({"DataVersion": 3955, "size": size, "palette": palette, "blocks": placed, "entities": []})[1],
                                   mtime=0))


def ponder_texts():
    """Ponder looks its texts up by scene and order, so they are read from the scenes themselves."""
    source = Path("src/main/java/com/buildwithoutreason/createcookiefactory/client/CookiePonder.java").read_text()
    texts = {}
    for scene in source.split("scene.title(")[1:]:
        id, title = re.match(r'"(\w+)", "([^"]+)"', scene).groups()
        texts[f"{MOD}.ponder.{id}.header"] = title
        texts |= {f"{MOD}.ponder.{id}.text_{i}": text for i, text in enumerate(re.findall(r'\.text\("([^"]+)"\)', scene), 1)}
    return texts


def full(id):
    return id if ":" in id else f"{MOD}:{id}"


def item(id):
    return {"tag": id[1:]} if id.startswith("#") else {"item": full(id)}


def out(id, count=1, chance=None):
    result = {"id": full(id)}
    if count != 1:
        result["count"] = count
    if chance is not None:
        result["chance"] = chance
    return result


def fluid(id, amount):
    if id.startswith("#"):
        return {"type": "neoforge:tag", "amount": amount, "tag": id[1:]}
    return {"type": "neoforge:single", "amount": amount, "fluid": full(id)}


def create(kind, name, ingredients, results, type=None, **extra):
    write(DATA / MOD / "recipe" / kind / f"{name}.json",
          {"type": type or f"create:{kind}", **extra, "ingredients": ingredients, "results": results})


def bake(raw, baked, keep=False):
    """Furnace, smoker, campfire and fan. With keep, the result keeps the raw cookie's mob or fortune."""
    for kind, ticks in [("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)]:
        write(DATA / MOD / "recipe" / kind / f"{baked.split(':')[-1]}{'_from_soggy' if raw == 'soggy_cookie' else ''}.json", {
            "type": f"{MOD if keep else 'minecraft'}:{kind}", "category": "food", "cookingtime": ticks,
            "experience": 0 if raw in ("soggy_cookie", "raw_study_cookie") else 0.1,
            "ingredient": item(raw), "result": {"id": full(baked)}})


for folder in [DATA, ASSETS / "models", ASSETS / "blockstates", ASSETS / "lang"]:
    shutil.rmtree(folder, ignore_errors=True)

# Doughs and raw cookies.
create("mixing", "cookie_dough", [item(f"#{MOD}:flour"), item("minecraft:sugar"), fluid("minecraft:water", 250)],
       [out("cookie_dough", 2)])
create("mixing", "raw_cinder_cookie", [item("cookie_dough"), item("create:cinder_flour")], [out("raw_cinder_cookie", 4)],
       heat_requirement="heated")
create("mixing", "raw_cardboard_cookie", [item("cookie_dough"), item("create:pulp")], [out("raw_cardboard_cookie", 4)])
create("mixing", "cream", [item("minecraft:sugar"), fluid("#c:milk", 250)], [{"amount": 250, "id": f"{MOD}:cream"}])
create("mixing", "cookie_milk", [item("cookie_crumbs"), item("cookie_crumbs"), fluid("#c:milk", 250)], [{"amount": 250, "id": f"{MOD}:cookie_milk"}])
create("mixing", "gingerbread_dough", [item("cookie_dough"), item("cookie_dough"), fluid("#c:honey", 100)], [out("gingerbread_dough", 4)])
# Resource: what a Deployer presses into the dough, what the cookie does, and whether it hits hard as ammunition.
RESOURCES = {
    "coal": ("minecraft:coal", "Full steam ahead", False),
    "iron": ("#c:nuggets/iron", "Toughens you up", True),
    "copper": ("#c:nuggets/copper", "Lightning strikes the nearest monster", True),
    "gold": ("#c:nuggets/gold", "Golden hearts", True),
    "zinc": ("#c:nuggets/zinc", "Clears harmful effects", True),
    "brass": ("#c:nuggets/brass", "Stride up full blocks", True),
    "andesite": ("create:andesite_alloy", "Very filling. Chew well.", True),
    "lapis": ("#c:gems/lapis", "Brings you luck", False),
    "quartz": ("#c:gems/quartz", "Lengthens your reach", True),
    "amethyst": ("#c:gems/amethyst", "Reveals nearby monsters", False),
    "prismarine": ("#c:gems/prismarine", "Breathe underwater", False),
    "glowstone": ("#c:dusts/glowstone", "Makes you shine", False),
    "emerald": ("#c:gems/emerald", "Villagers give you better prices", True),
    "diamond": ("#c:gems/diamond", "Dig much faster", True),
    "obsidian": ("#c:dusts/obsidian", "Shrug off explosions", True),
    "netherite": ("minecraft:netherite_scrap", "Fire and blows can't move you", True)}
for name, (filling, _, _) in RESOURCES.items():
    create("deploying", f"raw_{name}_cookie", [item("cookie_dough"), item(filling)], [out(f"raw_{name}_cookie", 4)])
for name, filling, count in [("raw_cookie", "minecraft:cocoa_beans", 8), ("raw_fortune_cookie", "minecraft:paper", 4),
                             ("raw_study_cookie", "create:experience_nugget", 1), ("raw_redstone_cookie", "minecraft:redstone", 4)]:
    create("deploying", name, [item("cookie_dough"), item(filling)], [out(name, count)])

# Baking.
bake("raw_cookie", "minecraft:cookie")
bake("soggy_cookie", "minecraft:cookie")
for name in ["cinder", "cardboard", "study", "redstone", *RESOURCES]:
    bake(f"raw_{name}_cookie", f"{name}_cookie")
for name in ["mob", "fortune"]:
    bake(f"raw_{name}_cookie", f"{name}_cookie", keep=True)

bake("gingerbread_dough", "gingerbread")

# What wind does to a finished cookie.
write(DATA / MOD / "recipe/blasting/charcoal_cookie.json", {
    "type": "minecraft:blasting", "category": "food", "cookingtime": 100, "experience": 0.1,
    "ingredient": item("minecraft:cookie"), "result": {"id": f"{MOD}:charcoal_cookie"}})
create("haunting", "haunted_cookie", [item("minecraft:cookie")], [out("haunted_cookie")])
create("splashing", "soggy_cookie", [item("minecraft:cookie")], [out("soggy_cookie")])

# Finished cookies worked further. Chocolate and cream need no recipe: see CookieGlaze.
create("filling", "sticky_cookie", [item("minecraft:cookie"), fluid("#c:honey", 100)], [out("sticky_cookie")])
create("pressing", "cookie_sandwich", [item("open_cookie_sandwich")], [out("cookie_sandwich")], type=f"{MOD}:sandwich_pressing")
create("crushing", "cookie_crumbs", [item(f"#{MOD}:cookies")], [out("cookie_crumbs", 2)], processing_time=100)
create("compacting", "crumb_cookie", [item("cookie_crumbs")] * 4, [out("crumb_cookie")])

part = "incomplete_clockwork_cookie"
write(DATA / MOD / "recipe/sequenced_assembly/clockwork_cookie.json", {
    "type": "create:sequenced_assembly", "ingredient": item("minecraft:cookie"), "loops": 2,
    "results": [out("clockwork_cookie", 2, 85.0), out("cookie_crumbs", 1, 15.0)],
    "sequence": [
        {"type": "create:deploying", "ingredients": [item(part), item("create:cogwheel")], "results": [out(part)]},
        {"type": "create:deploying", "ingredients": [item(part), item("minecraft:gold_nugget")], "results": [out(part)]},
        {"type": "create:pressing", "ingredients": [item(part)], "results": [out(part)]}],
    "transitional_item": out(part)})
write(DATA / MOD / "recipe/mechanical_crafting/raw_giant_cookie.json", {
    "type": "create:mechanical_crafting", "accept_mirrored": False, "category": "misc",
    "key": {"D": item("cookie_dough"), "C": item("minecraft:cocoa_beans")}, "pattern": ["DCD", "CDC", "DCD"],
    "result": {"count": 1, "id": f"{MOD}:raw_giant_cookie"}, "show_notification": False})


# Cookie milk by the glass.
create("filling", "glass_of_cookie_milk", [item("tall_glass"), fluid("cookie_milk", 250)], [out("glass_of_cookie_milk")])
create("emptying", "glass_of_cookie_milk", [item("glass_of_cookie_milk")], [out("tall_glass"), {"amount": 250, "id": f"{MOD}:cookie_milk"}])

# Building with cookies.
create("filling", "iced_gingerbread_block", [item("gingerbread_block"), fluid("cream", 100)], [out("iced_gingerbread_block")])
create("compacting", "icing_trim", [item("minecraft:sugar"), fluid("cream", 100)], [out("icing_trim", 4)])


def shaped(result, pattern, count=1, **key):
    write(DATA / MOD / "recipe/crafting" / f"{result}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "key": {letter: item(id) for letter, id in key.items()},
        "pattern": pattern, "result": {"count": count, "id": full(result)}})


def shapeless(result, *ingredients, count=1):
    write(DATA / MOD / "recipe/crafting" / f"{result}.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [item(id) for id in ingredients],
        "result": {"count": count, "id": full(result)}})


def cut(source, result, count=1):
    write(DATA / MOD / "recipe/stonecutting" / f"{result}_from_{source}.json", {
        "type": "minecraft:stonecutting", "ingredient": item(source), "result": {"count": count, "id": full(result)}})


GLASS, SUGAR, COOKIE = "#c:glass_blocks/colorless", "minecraft:sugar", "minecraft:cookie"
shaped("cookie_stand", [" G ", "G G", "SSS"], G=GLASS, S="#c:plates/iron")
shaped("cookie_jar", [" S ", "G G", "GGG"], G=GLASS, S="#minecraft:wooden_slabs")
shaped("cookie_frame", ["SSS", "S S", "SBS"], S="#c:rods/wooden", B="#c:plates/brass")
shaped("cookie_bricks", ["CC", "CC"], 4, C=COOKIE)
shaped("cookie_tiles", ["BB", "BB"], 4, B="cookie_bricks")
shaped("gingerbread_block", ["GG", "GG"], 4, G="gingerbread")
shaped("gingerbread_wall", ["GGG", "GGG"], 6, G="gingerbread_block")
cut("gingerbread_block", "gingerbread_wall")
cut("cookie_bricks", "cookie_tiles")
# Full block: its stairs and slab.
SHAPES = {"cookie_bricks": "cookie_brick", "cookie_tiles": "cookie_tile", "gingerbread_block": "gingerbread"}
for block, name in SHAPES.items():
    shaped(f"{name}_stairs", ["B  ", "BB ", "BBB"], 4, B=block)
    shaped(f"{name}_slab", ["BBB"], 6, B=block)
    cut(block, f"{name}_stairs")
    cut(block, f"{name}_slab", 2)
GUMDROPS = ["red", "orange", "yellow", "green", "purple"]
for color in GUMDROPS:
    shaped(f"{color}_gumdrop_lamp", [" S ", "SDS", " G "], 4, S=SUGAR, D=f"#c:dyes/{color}", G="#c:dusts/glowstone")
shaped("neon_cookie_sign", ["PPP", "PCP", "PTP"], P="#c:glass_panes/colorless", C=COOKIE, T="create:electron_tube")
shapeless("cookie_cushion", COOKIE, "#minecraft:wool", "#minecraft:wooden_slabs")
shaped("tall_glass", ["P P", "P P", "PPP"], 3, P="#c:glass_panes/colorless")
shaped("oven_timer", [" G ", "SCS", " R "], G="create:cogwheel", S="#c:plates/copper", C=COOKIE, R="#c:dusts/redstone")
shaped("bakers_hat", ["WWW", "P P"], W="minecraft:white_wool", P="minecraft:paper")
shaped("cookie_monocle", [" N ", "NPN", " NS"], N="#c:nuggets/gold", P="#c:glass_panes/colorless", S="#c:strings")
shaped("cookie_shield", ["LGL", " I "], L="#c:leathers", G="giant_cookie", I="#c:ingots/iron")
# Create's parts, baked. A Deployer can put them together too.
CASINGS = {"cookie": COOKIE, "chocolate": "create:bar_of_chocolate"}
SHAFTS = ["shaft", "chocolate_shaft"]
COGWHEELS = ["cogwheel", "cookie_cogwheel"]
create("filling", "chocolate_shaft", [item("create:shaft"), fluid(f"#{MOD}:chocolate", 50)], [out("chocolate_shaft")])
shapeless("cookie_cogwheel", "chocolate_shaft", COOKIE)
shapeless("large_cookie_cogwheel", "chocolate_shaft", COOKIE, COOKIE)
create("deploying", "cookie_cogwheel", [item("chocolate_shaft"), item(COOKIE)], [out("cookie_cogwheel")])
create("deploying", "large_cookie_cogwheel", [item("cookie_cogwheel"), item(COOKIE)], [out("large_cookie_cogwheel")])
for name, filling in CASINGS.items():
    for wood in ["log", "wood"]:
        create("item_application", f"{name}_casing_from_{wood}", [item(f"#c:stripped_{wood}s"), item(filling)], [out(f"{name}_casing")])
# By hand, from a bucket to four glasses.
shapeless("glass_of_cookie_milk", "cookie_milk_bucket", *["tall_glass"] * 4, count=4)

# Other mods. Their recipes load only next to the mod they name, and their tag entries may be missing.
def with_mod(mod, kind, name, ingredients, results, **extra):
    create(kind, f"compat/{mod}/{name}", ingredients, results, **{"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": mod}], **extra})


def optional(*ids):
    return [{"id": id, "required": False} for id in ids]


def flavored(mod, cookie, flavor, *left):
    """Dough baked with a flavor in a heated Basin, for cookies that have no raw form."""
    with_mod(mod, "compacting", cookie, [item("cookie_dough"), flavor], [out(f"{mod}:{cookie}", 4), *left], heat_requirement="heated")


flavored("farmersdelight", "sweet_berry_cookie", item("minecraft:sweet_berries"))
flavored("farmersdelight", "honey_cookie", fluid("#c:honey", 250))
with_mod("farmersdelight", "emptying", "milk", [item("farmersdelight:milk_bottle")],
         [out("minecraft:glass_bottle"), {"amount": 250, "id": "minecraft:milk"}])
with_mod("farmersdelight", "filling", "milk_bottle", [item("minecraft:glass_bottle"), fluid("#c:milk", 250)], [out("farmersdelight:milk_bottle")])
for cookie, flavor in {"adzuki": "roasted_adzuki_beans", "banana": "banana", "chocolate": "chocolate_bar", "mint": "mint_leaves",
                       "strawberry": "strawberries", "vanilla": "dried_vanilla_pods"}.items():
    flavored("cookielicious", f"{cookie}_cookie", item(f"neapolitan:{flavor}"))
for jam in ["chocolate", "strawberry", "sweetberry"]:
    flavored("bakery", f"{jam}_glazed_cookie", item(f"bakery:{jam}_jam"))
for raw, filling in {"raw_raisin_cookie": "crispy:raisins", "date_cookie_dough": "crispy:date", "jam_cookie_dough": "crispy:sweet_berry_jam",
                     "peanut_butter_cookie_dough": "crispy:peanut_butter", "glowberry_cookie_dough": "minecraft:glow_berries"}.items():
    with_mod("crispy", "deploying", raw, [item("cookie_dough"), item(filling)], [out(f"crispy:{raw}", 4)])
for mod, caramel in {"create_confectionery": "caramel", "createcafe": "caramel_syrup"}.items():
    with_mod(mod, "filling", "sticky_cookie", [item("minecraft:cookie"), fluid(f"{mod}:{caramel}", 100)], [out("sticky_cookie")])

# Cookies that other mods leave out of the common cookie tags.
OTHER_COOKIES = ["#c:cookies", "#neoforge:cookies"] + [
    f"crispy:{cookie}_cookie" for cookie in [
        "burnt", "chocolate", "date", "fortune", "gingerbread_man", "glowberry", "heart_shaped", "heart_shaped_chocolate",
        "heart_shaped_white_chocolate", "honey", "honey_covered_star_shaped", "jam", "peanut_butter", "plain", "raisin", "red_velvet",
        "spider_eye", "sprinkled", "star_shaped", "star_shaped_chocolate", "star_shaped_white_chocolate", "white_chocolate",
        "white_chocolate_chip"]] + [
    "bakery:chocolate_glazed_cookie", "bakery:strawberry_glazed_cookie", "bakery:sweetberry_glazed_cookie", "bakery:misslilitu_biscuit",
    "garnished:cashew_cookie", "garnished:chorus_cookie", "create_confectionery:gingerbread", "create_confectionery:gingerbread_man"]

# Finished cookies, and how they fly out of a Potato Cannon.
SPECIAL = ["charcoal_cookie", "mob_cookie", "haunted_cookie", "soggy_cookie", "dipped_cookie", "dunked_cookie", "sticky_cookie", "cinder_cookie",
           "cardboard_cookie", "fortune_cookie", "study_cookie", "redstone_cookie", "clockwork_cookie", "crumb_cookie"] + [f"{name}_cookie" for name in RESOURCES]
COOKIES = SPECIAL + ["cookie_sandwich"]


def shot(name, cookies, **extra):
    write(DATA / MOD / "create/potato_projectile/type" / f"{name}.json", {
        "items": cookies if isinstance(cookies, str) else [full(cookie) for cookie in cookies], "damage": 4, "knockback": 0.3, "reload_ticks": 10,
        "render_mode": {"type": "create:tumble"}, "sound_pitch": 1.3, "velocity_multiplier": 1.4, **extra})


def curse(effect, seconds):
    return {"type": "create:potion_effect", "effect": effect, "level": 1, "ticks": seconds * 20, "recoverable": False}


fire = {"type": "create:set_on_fire", "ticks": 80}
shot("charcoal_cookie", ["charcoal_cookie"], pre_entity_hit=fire)
shot("cinder_cookie", ["cinder_cookie"], damage=5, pre_entity_hit=fire)
shot("mob_cookie", ["mob_cookie"], damage=2, on_entity_hit={"type": f"{MOD}:mob_cookie"})
shot("haunted_cookie", ["haunted_cookie"], on_entity_hit=curse("minecraft:darkness", 5))
shot("sticky_cookie", ["sticky_cookie"], sticky=True, on_entity_hit=curse("minecraft:slowness", 8))
hard = [f"{name}_cookie" for name, (_, _, is_hard) in RESOURCES.items() if is_hard]
shot("hard_cookie", hard, damage=6)
shot("glowing_cookie", ["glowstone_cookie", "amethyst_cookie"], on_entity_hit=curse("minecraft:glowing", 15))
plain = ["minecraft:cookie"] + [c for c in COOKIES if c not in hard + ["charcoal_cookie", "cinder_cookie", "mob_cookie", "haunted_cookie",
                                                                    "sticky_cookie", "glowstone_cookie", "amethyst_cookie"]]
shot("cookie", f"#{MOD}:plain_cookies")

write(DATA / "neoforge/data_maps/item/furnace_fuels.json", {"values": {f"{MOD}:charcoal_cookie": {"burn_time": 200}, f"{MOD}:coal_cookie": {"burn_time": 400}}})


def tag(namespace, kind, name, values):
    write(DATA / namespace / "tags" / kind / f"{name}.json", {"values": values})


tag(MOD, "item", "cookies", ["#c:foods/cookie"] + [full(cookie) for cookie in COOKIES] + optional(*OTHER_COOKIES))
tag(MOD, "item", "plain_cookies", [full(cookie) for cookie in plain]
    + optional("farmersdelight:honey_cookie", "farmersdelight:sweet_berry_cookie", *OTHER_COOKIES))
tag(MOD, "item", "flour", ["#c:flours/wheat"] + optional("#c:flour", "farm_and_charm:flour"))
tag("c", "item", "foods/cookie", [full(cookie) for cookie in SPECIAL])
tag(MOD, "fluid", "cream", [f"{MOD}:cream"])
tag(MOD, "fluid", "cookie_milk", [f"{MOD}:cookie_milk"])
CRUMBLY = [*SHAPES, "iced_gingerbread_block", *[f"{name}_{shape}" for name in SHAPES.values() for shape in ("stairs", "slab")], "gingerbread_wall"]
tag(MOD, "block", "crumbly", [full(block) for block in CRUMBLY + ["cookie_casing"]])
KINETIC = ["chocolate_shaft", "cookie_cogwheel", "large_cookie_cogwheel", *[f"{name}_casing" for name in CASINGS]]
# What turns inside each cased block.
CASED = {f"{name}_encased_{large}{inside}": f"create:{large}{inside}" if inside in ("shaft", "cogwheel") else large + inside
         for name in CASINGS for large, insides in [("", SHAFTS + COGWHEELS), ("large_", COGWHEELS)] for inside in insides}
for tool in ["pickaxe", "axe"]:
    tag("minecraft", "block", f"mineable/{tool}", [full(block) for block in (CRUMBLY if tool == "pickaxe" else []) + KINETIC + list(CASED)])
for kind in ["block", "item"]:
    for shape in ["stairs", "slab"]:
        tag("minecraft", kind, shape.removesuffix("s") + "s", [full(f"{name}_{shape}") for name in SHAPES.values()])
    tag("minecraft", kind, "walls", [full("gingerbread_wall")])
    tag("create", kind, "seats", [full("cookie_cushion")])
    tag("create", kind, "casing", [full(f"{name}_casing") for name in CASINGS])
tag("create", "block", "wrench_pickup", [full(block) for block in [
    "cookie_stand", "cookie_jar", "cookie_frame", "cookie_trophy", "neon_cookie_sign", "oven_timer", *[f"{color}_gumdrop_lamp" for color in GUMDROPS]]])
# These need a block to hold on to. Contraptions put brittle blocks back last, once that block is there.
tag("create", "block", "brittle", [full(block) for block in [
    "giant_cookie", "raw_giant_cookie", "cookie_frame", "neon_cookie_sign", "icing_trim", *[f"{color}_gumdrop_lamp" for color in GUMDROPS]]])
tag("c", "item", "tools/shield", [full("cookie_shield")])
tag("minecraft", "item", "enchantable/durability", [full("cookie_shield")])
# Create 6.0.7 renamed its chocolate tag.
tag(MOD, "fluid", "chocolate", optional("#c:chocolate", "#c:chocolates", "create_confectionery:black_chocolate"))
MOBS = {"explosive": ["creeper"], "milky": ["cow", "mooshroom", "goat"], "feathery": ["chicken", "parrot", "phantom", "bat"],
        "teleporting": ["enderman", "endermite", "shulker"], "climbing": ["spider", "cave_spider"], "bouncy": ["slime", "magma_cube"],
        "trading": ["villager", "wandering_trader"], "sensing": ["warden"],
        "aquatic": ["cod", "salmon", "tropical_fish", "squid", "tadpole", "drowned"], "graceful": ["dolphin", "turtle"],
        "oceanic": ["guardian", "elder_guardian"], "fireproof": ["blaze", "strider", "zombified_piglin"],
        "swift": ["horse", "donkey", "mule", "camel", "wolf", "ocelot", "zombie_horse", "skeleton_horse"],
        "leaping": ["rabbit", "frog", "breeze"], "seeing": ["cat", "fox", "glow_squid"],
        "strong": ["zombie", "husk", "zombie_villager", "vindicator", "pillager", "llama", "trader_llama", "zoglin", "piglin_brute", "giant"],
        "sturdy": ["iron_golem", "armadillo", "skeleton"], "healing": ["axolotl"], "filling": ["pig", "sheep", "panda", "hoglin"],
        "digging": ["silverfish", "sniffer"], "venomous": ["bee", "pufferfish", "bogged"], "withering": ["wither", "wither_skeleton"],
        "freezing": ["snow_golem", "stray", "polar_bear"], "roaring": ["ender_dragon", "ravager"], "collecting": ["allay", "piglin"],
        "magic": ["witch", "evoker", "illusioner"], "floating": ["ghast", "vex"]}
assert len(set(sum(MOBS.values(), []))) == len(sum(MOBS.values(), [])), "a mob has one power"
for power, mobs in MOBS.items():
    tag(MOD, "entity_type", f"mob_cookies/{power}", [f"minecraft:{mob}" for mob in mobs])
tag(MOD, "entity_type", "no_mob_cookies", [])  # Empty: for data packs.


def loot(block, conditions):
    write(DATA / MOD / "loot_table/blocks" / f"{block}.json", {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{block}"}],
                                             "conditions": conditions}], "random_sequence": f"{MOD}:blocks/{block}"})


loot("raw_giant_cookie", [{"condition": "minecraft:survives_explosion"}])
loot("giant_cookie", [{"condition": "minecraft:survives_explosion"},
                      {"condition": "minecraft:block_state_property", "block": f"{MOD}:giant_cookie", "properties": {"bites": "0"}}])


def table(name, *entries, type="block", folder="blocks", **pool):
    write(DATA / MOD / "loot_table" / folder / f"{name}.json", {
        "type": f"minecraft:{type}", "pools": [{"rolls": 1, "entries": list(entries), **pool}], "random_sequence": f"{MOD}:{folder}/{name}"})


def drop(id, **extra):
    return {"type": "minecraft:item", "name": full(id), **extra}


def has(block, **properties):
    return {"condition": "minecraft:block_state_property", "block": full(block), "properties": properties}


SELF_DROPS = ["cookie_stand", "cookie_jar", "cookie_frame", "cookie_trophy", "neon_cookie_sign", "cookie_cushion", "oven_timer", "icing_trim",
              *[block for block in CRUMBLY if not block.endswith("slab")], *[f"{color}_gumdrop_lamp" for color in GUMDROPS], *KINETIC]
for block in SELF_DROPS:
    loot(block, [{"condition": "minecraft:survives_explosion"}])
for name in SHAPES.values():
    slab = f"{name}_slab"
    table(slab, drop(slab, functions=[
        {"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [has(slab, type="double")]},
        {"function": "minecraft:explosion_decay"}]))
# As with Create's, the casing is free: only what turns in it drops.
for block, inside in CASED.items():
    table(block, drop(inside), conditions=[{"condition": "minecraft:survives_explosion"}])
# A glass somebody drank from is only a glass.
table("tall_glass", {"type": "minecraft:alternatives", "children": [
    drop("glass_of_cookie_milk", conditions=[has("tall_glass", level="4")]), drop("tall_glass")]},
      conditions=[{"condition": "minecraft:survives_explosion"}])
table("cookie_trophy", drop("cookie_trophy"), type="advancement_reward", folder="advancement")


# Advancements. The trophy needs a cookie of every vanilla mob, which the advancement screen counts.
def advancement(name, icon, criteria, parent=None, frame="task", **extra):
    write(DATA / MOD / "advancement" / f"{name}.json", {
        **({"parent": full(parent)} if parent else {}),
        "display": {"icon": icon, "title": {"translate": f"advancement.{MOD}.{name}"}, "description": {"translate": f"advancement.{MOD}.{name}.description"},
                    "frame": frame, **({} if parent else {"background": f"{MOD}:textures/block/cookie_tiles.png", "show_toast": False, "announce_to_chat": False})},
        "criteria": criteria, **extra})


def carry(id, **components):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [
        {"items": full(id) if id[0] != "#" else id, **({"components": components} if components else {})}]}}


TROPHY_MOBS = sorted(set(sum(MOBS.values(), [])) - {"giant", "illusioner"})  # Those two never spawn.
assert len(TROPHY_MOBS) == 80, len(TROPHY_MOBS)
MOB_COOKIES = {mob: carry("mob_cookie", **{f"{MOD}:mob": f"minecraft:{mob}"}) for mob in TROPHY_MOBS}
advancement("root", {"id": full("cookie_dough")}, {"dough": carry("cookie_dough")})
advancement("mob_cookie", {"id": full("mob_cookie"), "components": {f"{MOD}:mob": "minecraft:creeper"}}, {"cookie": carry("mob_cookie")}, "root")
advancement("cookie_trophy", {"id": full("cookie_trophy")}, MOB_COOKIES, "mob_cookie", "challenge",
            rewards={"loot": [f"{MOD}:advancement/cookie_trophy"], "experience": 100})


def eat(id):
    return {"trigger": "minecraft:consume_item", "conditions": {"item": {"items": full(id)}}}


def any_of(criteria):
    return {"criteria": criteria, "requirements": [list(criteria)]}


EAT_RESOURCES = {name: eat(f"{name}_cookie") for name in RESOURCES}
advancement("resource_cookie", {"id": full("iron_cookie")}, parent="root", **any_of(EAT_RESOURCES))
advancement("every_resource", {"id": full("netherite_cookie")}, EAT_RESOURCES, "resource_cookie", "challenge", rewards={"experience": 100})
advancement("winds", {"id": full("haunted_cookie")}, {wind: carry(f"{wind}_cookie") for wind in ["charcoal", "haunted", "soggy"]}, "root", "goal")
advancement("dipped", {"id": full("dipped_cookie")}, parent="root", **any_of({
    "plain": carry("dipped_cookie"),
    "coated": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"components": {f"{MOD}:dipped": {}}}]}}}))
advancement("sandwich", {"id": full("cookie_sandwich")}, {"sandwich": carry("cookie_sandwich")}, "dipped")
advancement("fortune", {"id": full("fortune_cookie")}, {"fortune": eat("fortune_cookie")}, "root")
advancement("clockwork", {"id": full("clockwork_cookie")}, {"cookie": carry("clockwork_cookie")}, "root")
advancement("crumbs", {"id": full("crumb_cookie")}, {"cookie": eat("crumb_cookie")}, "root")
advancement("giant_cookie", {"id": full("giant_cookie")}, {"slice": {"trigger": "minecraft:default_block_use", "conditions": {"location": [
    {"condition": "minecraft:location_check", "predicate": {"block": {"blocks": full("giant_cookie")}}}]}}}, "root", "goal")
recipes = sorted(f"{MOD}:{path.parent.name}/{path.stem}" for folder in ("crafting", "stonecutting") for path in (DATA / MOD / "recipe" / folder).glob("*.json"))
write(DATA / MOD / "advancement/recipes.json", {"criteria": {"cookie": carry("minecraft:cookie")}, "rewards": {"recipes": recipes}})


# Item models.
def flat(name, *layers, overrides=None, **extra):
    model = {"parent": "minecraft:item/generated", "textures": {f"layer{i}": f"{MOD}:item/{layer}" for i, layer in enumerate(layers)}} | extra
    if overrides:
        model["overrides"] = overrides
    write(ASSETS / "models/item" / f"{name}.json", model)


def when(property, model, *more):
    return [{"predicate": {f"{MOD}:{name}": 1 for name in (property, *more)}, "model": f"{MOD}:item/{model}"}]


MOB_LAYERS = ["_base", "_spots", "_face"]


def pictures(name, *coatings):
    """Shows the face of the mob a cookie was shaped on. The layers are for mobs without a picture. The folder of a picture is its shape."""
    drawn = sorted((ASSETS / f"textures/item/{name}").glob("*/*.png"))
    missing = {mob for mobs in MOBS.values() for mob in mobs} ^ {path.stem for path in drawn}
    assert not missing, f"tools/make-art.py and MOBS differ in {missing}"
    shapes = {}
    for path in drawn:
        shapes.setdefault(path.parent.name, []).append(f"minecraft:{path.stem}")
    return {"loader": f"{MOD}:mob_cookie", "pictures": f"{MOD}:item/{name}", "coatings": [f"{MOD}:item/{coating}" for coating in coatings],
            "shapes": shapes}


for name in ["cookie_dough", "raw_cookie", "raw_cinder_cookie", "raw_cardboard_cookie", "raw_fortune_cookie", "raw_study_cookie",
             "raw_redstone_cookie", *[f"raw_{name}_cookie" for name in RESOURCES], part, "cookie_crumbs", "raw_giant_cookie", "giant_cookie",
             "gingerbread_dough", "gingerbread", "icing_trim", "neon_cookie_sign"]:
    flat(name, name)
flat("raw_mob_cookie", *["raw_mob_cookie" + layer for layer in MOB_LAYERS], **pictures("raw_mob_cookie"))
SANDWICH = ["cookie_sandwich_bottom", "cookie_sandwich_top", "cookie_sandwich_cream"]
for name in COOKIES:
    mob = name == "mob_cookie"
    layers = [name + layer for layer in MOB_LAYERS] if mob else SANDWICH if name == "cookie_sandwich" else [name]
    dip = f"{name}_dip"
    milk = f"{name}_dunk" if name in ("fortune_cookie", "cookie_sandwich", "mob_cookie") else "cookie_dunk"

    def coated(model, *coatings, **extra):
        """Mob cookies have a coating for each shape. Mobs without a picture are round."""
        flat(model, *layers, *[f"{coating}/round" if mob else coating for coating in coatings], **(pictures(name, *coatings) if mob else {}), **extra)

    dips, dunks = name != "dipped_cookie", name != "dunked_cookie"
    coated(name, overrides=(when("dipped", f"{name}_dipped") if dips else []) + (when("dunked", f"{name}_dunked") if dunks else [])
           + (when("dipped", f"{name}_dipped_dunked", "dunked") if dips and dunks else []))
    if dips:
        coated(f"{name}_dipped", dip)
    if dunks:
        coated(f"{name}_dunked", milk)
    if dips and dunks:
        coated(f"{name}_dipped_dunked", dip, milk)
flat("open_cookie_sandwich", "open_cookie_sandwich_bottom", "open_cookie_sandwich_cream", overrides=when("full", "open_cookie_sandwich_full"))
flat("open_cookie_sandwich_full", "open_cookie_sandwich_bottom", "open_cookie_sandwich_top", "open_cookie_sandwich_filling")
for name in ["cream", "cookie_milk"]:
    write(ASSETS / f"models/item/{name}_bucket.json", {"parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container",
                                                       "fluid": f"{MOD}:{name}"})


# Giant cookies: a round-cornered disc, 3 pixels high, that loses 2 pixels per bite.
def box(x0, x1, z0, z1, cut, tinted):
    faces = {}
    for side in ["up", "down", "north", "south", "west", "east"]:
        face = {"texture": "#top" if side in ("up", "down") else "#inside" if side == "west" and cut else "#side"}
        if side == "down":
            face["cullface"] = "down"
        if tinted:
            face["tintindex"] = 0
        faces[side] = face
    return {"from": [x0, 0, z0], "to": [x1, 3, z1], "faces": faces}


def giant(name, texture, bites, tinted):
    edge = 1 + bites * 2
    boxes = [box(1, 3, 3, 13, False, tinted)] if edge == 1 else []
    if edge < 13:
        boxes.append(box(max(edge, 3), 13, 1, 15, bites > 0, tinted))
    boxes.append(box(max(edge, 13), 15, 3, 13, edge == 13, tinted))
    write(ASSETS / "models/block" / f"{name}.json", {
        "parent": "minecraft:block/block", "textures": {"particle": f"{MOD}:block/{texture}_top", "top": f"{MOD}:block/{texture}_top",
                                                       "side": f"{MOD}:block/{texture}_side", "inside": f"{MOD}:block/giant_cookie_inside"},
        "elements": boxes})


giant("raw_giant_cookie", "raw_giant_cookie", 0, True)
write(ASSETS / "blockstates/raw_giant_cookie.json", {"variants": {"": {"model": f"{MOD}:block/raw_giant_cookie"}}})
for bites in range(7):
    giant(f"giant_cookie_{bites}", "giant_cookie", bites, False)
write(ASSETS / "blockstates/giant_cookie.json",
      {"variants": {f"bites={bites}": {"model": f"{MOD}:block/giant_cookie_{bites}"} for bites in range(7)}})
for aura in ["redstone_aura", "light_aura"]:
    write(ASSETS / f"blockstates/{aura}.json", {"variants": {"": {"model": "minecraft:block/air"}}})



# Blocks to show cookies in, build with and play with. Models that face somewhere face north.
def cuboid(start, end, texture, sides="north south east west up down", glow=False, **faces):
    """Textures follow the position in the block, unless a face brings its own uv."""
    element = {"from": start, "to": end, "faces": {side: {"texture": f"#{texture}"} | faces.get(side, {}) for side in sides.split()}}
    if glow:
        element |= {"shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15}}
    return element


def model(name, elements, particle, layer=None, parent="minecraft:block/block", folder="block", display=None, **textures):
    write(ASSETS / "models" / folder / f"{name}.json", {
        "parent": parent, **({"render_type": f"minecraft:{layer}"} if layer else {}),
        "textures": {id: f"{MOD}:block/{texture}" for id, texture in {"particle": textures.get(particle, particle), **textures}.items()},
        **({"display": display} if display else {}), "elements": elements})


def child(folder, name, parent, layer=None, **textures):
    write(ASSETS / "models" / folder / f"{name}.json", {
        "parent": parent, **({"render_type": f"minecraft:{layer}"} if layer else {}),
        **({"textures": {id: f"{MOD}:block/{texture}" for id, texture in textures.items()}} if textures else {})})


def states(block, variants):
    write(ASSETS / "blockstates" / f"{block}.json", {"variants": variants})


def shown(name, **turn):
    return {"model": f"{MOD}:block/{name}", **{axis: angle for axis, angle in turn.items() if angle}}


TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}


def facing(block, name=None):
    states(block, {f"facing={side}": shown(name or block, y=y) for side, y in TURNS.items()})


def as_item(name, block=None):
    child("item", name, f"{MOD}:block/{block or name}")


def upright_disc(x, y, z0, z1, texture, **faces):
    """Ten pixels across, standing on its edge."""
    columns = [(-5, -4, 3), (-4, -3, 4), (-3, 3, 5), (3, 4, 4), (4, 5, 3)]
    return [cuboid([x + left, y - half, z0], [x + right, y + half, z1], texture, **faces) for left, right, half in columns]


model("cookie_stand", [
    cuboid([4, 0, 4], [12, 1, 12], "metal"), cuboid([7, 1, 7], [9, 4, 9], "metal"), cuboid([1, 4, 1], [15, 5, 15], "metal"),
    cuboid([7, 14, 7], [9, 15, 9], "metal"), cuboid([2, 5, 2], [14, 12, 14], "glass", "north south east west up", up={"texture": "#roof"}),
    cuboid([4, 12, 4], [12, 14, 12], "roof", "north south east west up")],
      "metal", "translucent", metal="cookie_stand", glass="cookie_stand_glass", roof="cookie_stand_roof")
states("cookie_stand", {"": shown("cookie_stand")})
model("cookie_jar", [
    cuboid([2, 0, 2], [14, 12, 14], "glass"), cuboid([3, 12, 3], [13, 14, 13], "lid"), cuboid([6, 14, 6], [10, 16, 10], "lid")],
      "lid", "translucent", glass="cookie_jar_glass", lid="cookie_jar_lid")
states("cookie_jar", {"": shown("cookie_jar")})
model("cookie_frame", [
    cuboid([2, 4, 14], [3, 16, 16], "wood"), cuboid([13, 4, 14], [14, 16, 16], "wood"), cuboid([3, 15, 14], [13, 16, 16], "wood"),
    cuboid([3, 4, 14], [13, 5, 16], "wood"), cuboid([3, 5, 15], [13, 15, 16], "back", "north south"), cuboid([1, 0, 14.5], [15, 3.6, 16], "plaque")],
      "wood", wood="cookie_frame", back="cookie_frame_back", plaque="cookie_frame_plaque")
facing("cookie_frame")
model("cookie_trophy", [
    cuboid([3, 0, 3], [13, 2, 13], "base"), cuboid([4, 2, 4], [12, 4, 12], "base"), cuboid([5, 0.5, 2.8], [11, 1.5, 3], "gold"),
    cuboid([7, 4, 7], [9, 6, 9], "gold"), *upright_disc(8, 11, 7, 9, "gold")], "gold", base="cookie_trophy_base", gold="cookie_trophy")
facing("cookie_trophy")
model("cookie_cushion", [
    cuboid([3, 0, 3], [13, 1, 13], "side"),
    *[cuboid([x0, 1, z0], [x1, 7, 16 - z0], "side", up={"texture": "#top"}, down={"texture": "#top"})
      for x0, x1, z0 in [(0, 2, 4), (2, 4, 2), (4, 12, 0), (12, 14, 2), (14, 16, 4)]],
    *[cuboid([x0, 7, z0], [x1, 8, 16 - z0], "side", up={"texture": "#top"}) for x0, x1, z0 in [(2, 4, 4), (4, 12, 2), (12, 14, 4)]]],
      "top", top="cookie_cushion_top", side="cookie_cushion_side")
states("cookie_cushion", {"": shown("cookie_cushion")})
for dial in range(13):
    model(f"oven_timer_{dial}", [
        cuboid([4, 0, 6], [6, 3, 10], "body"), cuboid([10, 0, 6], [12, 3, 10], "body"), cuboid([7, 11, 7], [9, 12, 9], "body"),
        *upright_disc(8, 6, 5, 11, "body", north={"texture": "#dial"})], "body", body="oven_timer", dial=f"oven_timer_dial_{dial}")
states("oven_timer", {f"dial={dial},facing={side}": shown(f"oven_timer_{dial}", y=y) for dial in range(13) for side, y in TURNS.items()})
as_item("oven_timer", "oven_timer_3")
for name in ["neon_cookie", "neon_cookie_bitten"]:
    model(name, [cuboid([0, 0, 14.5], [16, 16, 14.5], "neon", "north south", glow=True), cuboid([8, 14, 14.6], [9, 15, 16], "mount"),
                 cuboid([7, 1, 14.6], [8, 2, 16], "mount")], "neon", "cutout", neon=name, mount="cookie_stand")
states("neon_cookie_sign", {f"facing={side},powered={powered}": shown("neon_cookie_bitten" if powered == "true" else "neon_cookie", y=y)
                            for side, y in TURNS.items() for powered in ("false", "true")})
for level in range(5):
    milk = [cuboid([5.3, 0.6, 5.3], [10.7, 0.6 + level * 2.2, 10.7], "milk", "north south east west up")] if level else []
    model(f"tall_glass_{level}", milk + [cuboid([5, 0, 5], [11, 11, 11], "glass", "north south east west down")], "glass", "translucent",
          glass="tall_glass", milk="cookie_milk")
states("tall_glass", {f"level={level}": shown(f"tall_glass_{level}") for level in range(5)})
for name, block in {"tall_glass": "tall_glass_0", "glass_of_cookie_milk": "tall_glass_4"}.items():
    write(ASSETS / f"models/item/{name}.json", {"parent": f"{MOD}:block/{block}", "display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, 1.5, 0], "scale": [1.05, 1.05, 1.05]}}})
for name in ["cookie_stand", "cookie_jar", "cookie_trophy", "cookie_cushion"]:
    as_item(name)
write(ASSETS / "models/item/cookie_frame.json", {"parent": f"{MOD}:block/cookie_frame", "display": {
    "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}, "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]}}})

# Create's parts keep the shapes of its models, so that they mesh and connect. Only the textures are cookies.
AXES = {"x": {"x": 90, "y": 90}, "y": {}, "z": {"x": 90, "y": 180}}
AXLE = {"0": "chocolate_shaft", "1": "chocolate_shaft_end", "particle": "chocolate_shaft"}
child("block", "chocolate_shaft", "create:block/shaft", **AXLE)
child("block", "chocolate_shaft_half", "create:block/shaft_half", **AXLE)
for name, teeth in [("cookie_cogwheel", "1_2"), ("large_cookie_cogwheel", "4")]:
    parent = f"create:block/{name.replace('cookie_', '')}"
    child("block", name, parent, **{"0": "chocolate_shaft", "3": "chocolate_shaft_end", teeth: name, "particle": "cookie_casing_inside"})
    child("block", f"{name}_shaftless", f"{parent}_shaftless", **{teeth: name, "particle": "cookie_casing_inside"})
for block in ["chocolate_shaft", "cookie_cogwheel", "large_cookie_cogwheel"]:
    states(block, {f"axis={axis}": shown(block, **turn) for axis, turn in AXES.items()})
    as_item(block)
for name in CASINGS:
    casing = f"{name}_casing"
    child("block", casing, "minecraft:block/cube_all", all=casing)
    states(casing, {"": shown(casing)})
    as_item(casing)
    child("block", f"{name}_encased_shaft", "create:block/encased_shaft/block", casing=casing, opening=f"{casing}_opening")
    for shaft in SHAFTS:
        states(f"{name}_encased_{shaft}", {f"axis={axis}": shown(f"{name}_encased_shaft", **turn) | {"uvlock": True} for axis, turn in AXES.items()})
    for large, side in [("", ""), ("large_", "_connected")]:
        ends = {}
        for top in [False, True]:
            for bottom in [False, True]:
                suffix = "_top" * top + "_bottom" * bottom
                cased = f"{name}_encased_{large}cogwheel{suffix}"
                child("block", cased, f"create:block/encased_{large}cogwheel/block{suffix}", "cutout_mipped", casing=casing, particle=casing,
                      side=f"{name}_encased_cogwheel_side{side}", **{"1": f"{casing}_inside"}, **({"4": f"{casing}_opening"} if suffix else {}))
                ends |= {f"axis={axis},bottom_shaft={str(bottom).lower()},top_shaft={str(top).lower()}": shown(cased, **turn)
                         for axis, turn in AXES.items()}
        for cogwheel in COGWHEELS:
            states(f"{name}_encased_{large}{cogwheel}", ends)

# Icing hangs from the top edge in drips of different lengths.
DRIPS = [(0, 2, 5), (2, 4, 7), (4, 5, 5), (5, 7, 4), (7, 8, 6), (8, 10, 8), (10, 11, 6), (11, 13, 4), (13, 14, 5), (14, 16, 6)]
for name, top in [("icing_trim", 16), ("icing_trim_low", 8)]:
    model(name, [cuboid([x0, top - length, 15], [x1, top, 16], "icing") for x0, x1, length in DRIPS], "icing", icing="icing")
states("icing_trim", {f"facing={side},low={low}": shown("icing_trim_low" if low == "true" else "icing_trim", y=y)
                      for side, y in TURNS.items() for low in ("false", "true")})


def jelly(start, end, top, fronts):
    """A piece of a gumdrop. It glows but keeps its shading, so that its edges show."""
    wide, high = end[0] - start[0], end[1] - start[1]
    faces = {side: {"uv": [u, v, u + wide, v + high]} for side, (u, v) in zip(["north", "south", "east", "west"], fronts * 2)}
    return cuboid(start, end, "jelly", "north south east west up", glow=True, up={"uv": [*top, top[0] + wide, top[1] + wide]}, **faces) | {"shade": True}


# The candy sticks to a dab of icing.
GUMDROP = [cuboid([3, 0, 4], [13, 1, 12], "icing"), cuboid([4, 0, 3], [12, 1, 13], "icing"),
           jelly([4, 1, 4], [12, 6, 12], (0, 0), [(0, 8), (8, 9)]), jelly([5, 6, 5], [11, 9, 11], (8, 0), [(8, 6), (8, 6)])]
for color in GUMDROPS:
    lamp = f"{color}_gumdrop_lamp"
    model(lamp, GUMDROP, "jelly", jelly=lamp, icing="icing")
    states(lamp, {"facing=up": shown(lamp), "facing=down": shown(lamp, x=180),
                  **{f"facing={side}": shown(lamp, x=90, y=y) for side, y in TURNS.items()}})
    write(ASSETS / f"models/item/{lamp}.json", {"parent": f"{MOD}:block/{lamp}", "display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, 3, 0], "scale": [1, 1, 1]}}})

child("block", "iced_gingerbread_block", "minecraft:block/cube_bottom_top", top="icing", side="iced_gingerbread_side", bottom="gingerbread")
states("iced_gingerbread_block", {"": shown("iced_gingerbread_block")})
as_item("iced_gingerbread_block")
STAIR_TURNS = {"east": 0, "south": 90, "west": 180, "north": 270}
for block, name in SHAPES.items():
    texture = "gingerbread" if name == "gingerbread" else block
    child("block", block, "minecraft:block/cube_all", all=texture)
    states(block, {"": shown(block)})
    as_item(block)
    sides = {"bottom": texture, "top": texture, "side": texture}
    stairs, slab = f"{name}_stairs", f"{name}_slab"
    for suffix, parent in [("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")]:
        child("block", stairs + suffix, f"minecraft:block/{parent}", **sides)
    child("block", slab, "minecraft:block/slab", **sides)
    child("block", f"{slab}_top", "minecraft:block/slab_top", **sides)
    states(slab, {"type=bottom": shown(slab), "type=top": shown(f"{slab}_top"), "type=double": shown(block)})
    variants = {}
    for side, turn in STAIR_TURNS.items():
        for half in ["bottom", "top"]:
            for shape in ["straight", "inner_left", "inner_right", "outer_left", "outer_right"]:
                # A left corner is the right one, turned a quarter; upside down it is the other way around.
                back = shape.endswith("left") and half == "bottom"
                ahead = shape.endswith("right") and half == "top"
                y = (turn - 90 * back + 90 * ahead) % 360
                x = 180 if half == "top" else 0
                variant = shown(stairs + {"s": "", "i": "_inner", "o": "_outer"}[shape[0]], x=x, y=y)
                variants[f"facing={side},half={half},shape={shape}"] = variant | ({"uvlock": True} if x or y else {})
    states(stairs, variants)
    as_item(stairs)
    as_item(slab)


def fence(start, end, texture):
    """A part of the fence with icing on top. The icing also starts at the top of the sides when the part is low."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    height = y1 - y0
    return cuboid(start, end, texture, up={"texture": "#icing"}, down={"texture": "#bottom"}, **{side: {"uv": [left, 0, right, height]} for side, left, right in [
        ("north", 16 - x1, 16 - x0), ("south", x0, x1), ("east", 16 - z1, 16 - z0), ("west", z0, z1)]})


FENCE_POST = fence([4, 0, 4], [12, 16, 12], "post")
FENCES = {"post": [FENCE_POST], "side": [fence([5, 0, 0], [11, 14, 8], "side")], "side_tall": [fence([5, 0, 0], [11, 16, 8], "side")],
          "inventory": [FENCE_POST, fence([5, 0, 0], [11, 14, 4], "side"), fence([5, 0, 12], [11, 14, 16], "side")]}
for part_name, elements in FENCES.items():
    model(f"gingerbread_wall_{part_name}", elements, "bottom", side="gingerbread_wall", post="gingerbread_wall_post", icing="icing", bottom="gingerbread",
          parent="minecraft:block/wall_inventory" if part_name == "inventory" else "minecraft:block/block")
write(ASSETS / "blockstates/gingerbread_wall.json", {"multipart": [
    {"when": {"up": "true"}, "apply": shown("gingerbread_wall_post")},
    *[{"when": {side: height}, "apply": shown(f"gingerbread_wall_{piece}", y=y) | {"uvlock": True}}
      for side, y in TURNS.items() for height, piece in [("low", "side"), ("tall", "side_tall")]]]})
as_item("gingerbread_wall", "gingerbread_wall_inventory")


# Things to wear: a flat icon in the inventory and a 3D model on the head.
def worn(name, elements, **textures):
    flat(f"{name}_flat", name)
    model(f"{name}_worn", elements, next(iter(textures)), "translucent", folder="item", parent="minecraft:block/block",
          display={"head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}, **textures)
    write(ASSETS / f"models/item/{name}.json", {
        "parent": "minecraft:item/generated", "loader": "neoforge:separate_transforms", "base": {"parent": f"{MOD}:item/{name}_flat"},
        "perspectives": {"head": {"parent": f"{MOD}:item/{name}_worn"}}})


def cloth(start, end):
    """Hats reach above the block, where textures no longer follow the position."""
    height = min(end[1] - start[1], 16)
    side = {"uv": [0, 0, 16, height]}
    return cuboid(start, end, "cloth", north=side, south=side, east=side, west=side, up={"uv": [0, 0, 16, 16], "texture": "#top"},
                  down={"uv": [0, 0, 16, 16], "texture": "#top"})


# The head spans 1.6 to 14.4 in these units, and its hat layer a little more.
worn("bakers_hat", [cloth([0.4, 11.5, 0.4], [15.6, 18, 15.6]), cloth([-1, 18, -1], [17, 25, 17]), cloth([1, 25, 1], [15, 27, 15])],
     cloth="bakers_hat", top="bakers_hat_top")
RING = {side: {"uv": [0, 0, 1, 1]} for side in "north south east west up down".split()}
worn("cookie_monocle", [
    *[cuboid(start, end, "gold", **RING) for start, end in [
        ([2.4, 9, 0], [7.2, 9.8, 0.8]), ([2.4, 4.6, 0], [7.2, 5.4, 0.8]), ([1.8, 5.2, 0], [2.6, 9.2, 0.8]), ([7, 5.2, 0], [7.8, 9.2, 0.8]),
        ([1.9, 0, 0.3], [2.2, 5.2, 0.6])]],
    cuboid([2.6, 5.4, 0.4], [7, 9, 0.4], "lens", "north south", north={"uv": [0, 0, 16, 16]}, south={"uv": [0, 0, 16, 16]})],
     gold="monocle_gold", lens="monocle_lens")

# The shield loses a quarter of its bites with each model.
HOLD = {
    **dict.fromkeys(["thirdperson_righthand", "thirdperson_lefthand"], {"rotation": [0, 90, 0], "translation": [3.5, 2, 2], "scale": [1, 1, 2]}),
    **dict.fromkeys(["firstperson_righthand", "firstperson_lefthand"], {"rotation": [0, 15, 0], "translation": [1, 1, 0], "scale": [0.5, 0.5, 1]})}
BLOCK = {
    **dict.fromkeys(["thirdperson_righthand", "thirdperson_lefthand"], {"rotation": [45, 0, 0], "translation": [0, 3, -2], "scale": [1, 1, 2]}),
    **dict.fromkeys(["firstperson_righthand", "firstperson_lefthand"], {"rotation": [0, 0, 0], "translation": [-3, 3, 0], "scale": [0.6, 0.6, 1.2]})}
for quarter in range(4):
    for suffix, display in [("", HOLD), ("_blocking", BLOCK)]:
        write(ASSETS / f"models/item/cookie_shield_{quarter}{suffix}.json", {
            "parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/cookie_shield_{quarter}"}, "display": display})
write(ASSETS / "models/item/cookie_shield.json", {"parent": f"{MOD}:item/cookie_shield_0", "overrides": [
    {"predicate": {f"{MOD}:bites": quarter / 4, "minecraft:blocking": blocking},
     "model": f"{MOD}:item/cookie_shield_{quarter}{'_blocking' * blocking}"} for blocking in (0, 1) for quarter in range(4)]})


# Sounds are vanilla ones at another pitch: file or event, volume, pitch.
def sounds(names, volume, pitch, kind="sound"):
    return [{"name": f"minecraft:{name}", "volume": volume, "pitch": pitch} | ({"type": "event"} if kind == "event" else {}) for name in names]


SOUNDS = {
    "crunch": ("Cookie crunches", sounds(["random/eat1", "random/eat2", "random/eat3"], 0.35, 1.3)),
    "break": ("Cookie breaks", sounds(["random/eat1", "random/eat2", "random/eat3"], 0.9, 0.8)),
    "clink": ("Cookie jar clinks", sounds(["block.amethyst_cluster.hit"], 1, 1.3, "event") + sounds(["block.decorated_pot.hit"], 1, 1.6, "event")),
    "dunk": ("Cookie splashes", sounds(["item.bottle.fill"], 1, 1.2, "event")),
    "plop": ("Cookie falls in", sounds(["entity.player.splash.high_speed"], 0.6, 1.5, "event")),
    "wind": ("Oven timer winds", sounds(["block.comparator.click"], 1, 1.4, "event")),
    "tick": ("Oven timer ticks", sounds(["block.lever.click"], 0.7, 2, "event")),
    "ding": ("Oven timer rings", sounds(["block.bell.use"], 1, 1.9, "event"))}
write(ASSETS / "sounds.json", {id: {"subtitle": f"subtitles.{MOD}.{id}", "sounds": variants} for id, (_, variants) in SOUNDS.items()})

# English text.
NAMES = {
    "cookie_dough": "Cookie Dough", "raw_cookie": "Raw Cookie", "raw_mob_cookie": "Raw Mob Cookie", "raw_cinder_cookie": "Raw Cinder Cookie",
    "raw_cardboard_cookie": "Raw Cardboard Cookie", "raw_fortune_cookie": "Raw Fortune Cookie", "raw_study_cookie": "Raw Study Cookie",
    "raw_redstone_cookie": "Raw Redstone Cookie", "charcoal_cookie": "Charcoal Cookie", "mob_cookie": "Mob Cookie",
    "haunted_cookie": "Haunted Cookie", "soggy_cookie": "Soggy Cookie", "dipped_cookie": "Dipped Cookie", "sticky_cookie": "Sticky Cookie",
    "cinder_cookie": "Cinder Cookie", "cardboard_cookie": "Cardboard Cookie", "fortune_cookie": "Fortune Cookie", "study_cookie": "Study Cookie",
    "redstone_cookie": "Redstone Cookie", part: "Incomplete Clockwork Cookie", "clockwork_cookie": "Clockwork Cookie",
    "cookie_crumbs": "Cookie Crumbs", "crumb_cookie": "Crumb Cookie", "open_cookie_sandwich": "Open Cookie Sandwich",
    "cookie_sandwich": "Cookie Sandwich", "cream_bucket": "Cream Bucket", "dunked_cookie": "Dunked Cookie",
    "cookie_milk_bucket": "Cookie Milk Bucket", "glass_of_cookie_milk": "Glass of Cookie Milk", "gingerbread_dough": "Gingerbread Dough",
    "gingerbread": "Gingerbread", "bakers_hat": "Baker's Hat", "cookie_monocle": "Cookie Monocle", "cookie_shield": "Cookie Shield"}
BLOCK_NAMES = {
    "raw_giant_cookie": "Raw Giant Cookie", "giant_cookie": "Giant Cookie", "redstone_aura": "Air", "light_aura": "Air",
    "cookie_stand": "Cookie Stand", "cookie_jar": "Cookie Jar", "cookie_frame": "Cookie Frame", "cookie_trophy": "Cookie Trophy",
    "cookie_bricks": "Cookie Bricks", "cookie_brick_stairs": "Cookie Brick Stairs", "cookie_brick_slab": "Cookie Brick Slab",
    "cookie_tiles": "Cookie Tiles", "cookie_tile_stairs": "Cookie Tile Stairs", "cookie_tile_slab": "Cookie Tile Slab",
    "gingerbread_block": "Gingerbread Block", "iced_gingerbread_block": "Iced Gingerbread Block", "gingerbread_stairs": "Gingerbread Stairs",
    "gingerbread_slab": "Gingerbread Slab", "gingerbread_wall": "Gingerbread Wall", "icing_trim": "Icing Trim",
    "neon_cookie_sign": "Neon Cookie Sign", "cookie_cushion": "Cookie Cushion", "oven_timer": "Oven Timer", "tall_glass": "Tall Glass",
    **{f"{color}_gumdrop_lamp": f"{color.title()} Gumdrop Lamp" for color in GUMDROPS},
    **{block: block.replace("_", " ").title() for block in KINETIC + list(CASED)}}
for name in RESOURCES:
    NAMES |= {f"raw_{name}_cookie": f"Raw {name.title()} Cookie", f"{name}_cookie": f"{name.title()} Cookie"}
TOOLTIPS = {
    "charcoal_cookie": "Cures poison and burns like coal", "mob_cookie": "Shaped on a mob", "haunted_cookie": "Invisible, but not silent",
    "soggy_cookie": "Gone in one gulp", "dipped_cookie": "Twice the treat", "sticky_cookie": "Slide slowly down walls",
    "cinder_cookie": "A short burn, then fireproof", "cardboard_cookie": "Sneak and nobody will notice",
    "raw_fortune_cookie": "Use it to write the message inside", "fortune_cookie": "There's a message inside", "study_cookie": "Food for thought", "redstone_cookie": "Makes you a walking signal",
    "clockwork_cookie": "Changes with the time of day", "crumb_cookie": "Could taste of anything", "cookie_sandwich": "Two cookies in one",
    "dunked_cookie": "Soft, and eaten in no time", "glass_of_cookie_milk": "Makes helpful effects last longer",
    "bakers_hat": "Villagers greet the baker", "cookie_monocle": "Shows the cookie in everything",
    "cookie_shield": "Each hit takes a bite. Sneak to take one yourself."} | {f"{name}_cookie": text for name, (_, text, _) in RESOURCES.items()}
POWERS = {"explosive": "Goes off with a bang", "milky": "Clears every effect", "feathery": "Fall like a feather", "teleporting": "Takes you somewhere nearby",
          "climbing": "Climb up walls", "bouncy": "Bounce when you land", "trading": "Villagers give you better prices",
          "sensing": "Dims your sight, but reveals nearby mobs", "aquatic": "Breathe underwater", "graceful": "Swim like a dolphin",
          "oceanic": "Breathe, see and dig underwater", "fireproof": "Fire can't hurt you", "swift": "Run faster", "leaping": "Jump higher",
          "seeing": "See in the dark", "strong": "Hit harder", "sturdy": "Take less damage", "healing": "Heals you over time",
          "filling": "Extra filling", "digging": "Dig faster", "venomous": "Poisonous! Best served from a cannon",
          "withering": "Withers nearby monsters", "freezing": "Slows nearby monsters", "roaring": "A roar that throws monsters back",
          "collecting": "Brings nearby items to you", "magic": "A random helpful effect", "floating": "Lifts you off the ground"}
INFO = {
    "raw_mob_cookie": "Use cookie dough on a mob, by hand or with a Deployer. The mob doesn't mind.\n\nEvery mob works, even bosses. What the cookie does depends on the mob.",
    "cookie_sandwich": "1. Pour cream over a cookie with a Spout.\n2. Put a second cookie on top with a Deployer.\n3. Press it.\n\nAny two cookies work, and you get the effects of both.",
    "dipped_cookie": "Pour chocolate over a cookie with a Spout.\n\nThis works on every cookie. The coat makes it more filling, and its effects last twice as long.",
    "raw_fortune_cookie": "Press paper into cookie dough with a Deployer, then use the raw cookies to write your message. Without one, the message stays empty.\n\nTo write many at once, name the paper in an Anvil. Its name becomes the message.",
    "raw_giant_cookie": "Place it and bake it with an Encased Fan blowing through fire.",
    "giant_cookie": "Place a Raw Giant Cookie and bake it with an Encased Fan blowing through fire.",
    "charcoal_cookie": "Burn a cookie with an Encased Fan blowing through a lit Blaze Burner or lava.",
    "dunked_cookie": "Put a cookie into a glass of cookie milk and take it out again when it sparkles. Wait too long and it falls in.\n\nA Spout with cookie milk dunks every cookie just right.",
    "glass_of_cookie_milk": "Drink it, and your helpful effects last 30 seconds longer. Or put it down and dunk up to four cookies in it.",
    "cookie_jar": "Holds four stacks of cookies. Take one, or sneak to take a stack. Everyone will hear it.",
    "cookie_frame": "Hang up a cookie worth honoring. Use a named Name Tag or paper on the frame to change the words on the plaque.",
    "cookie_cogwheel": "Turns like any cogwheel, and meshes with Create's.",
    "chocolate_shaft": "Pour chocolate over a shaft with a Spout. It turns like any shaft, but belts and steam engines need a plain one.",
    "cookie_casing": "Use a cookie on a stripped log. Then use the casing on a shaft or cogwheel to wrap it up.",
    "chocolate_casing": "Use a Bar of Chocolate on a stripped log. Then use the casing on a shaft or cogwheel to wrap it up.",
    "cookie_trophy": "Awarded for holding a Mob Cookie of every vanilla mob. The advancement counts them for you.",
    "oven_timer": "Each click winds it up by five seconds, up to a minute. Sneak to turn it back to zero. When the time is up, it dings and gives a short redstone signal.",
    "cookie_monocle": "Look at a mob to see what its cookie would do, or at a cookie on display to see what is in it. It also reads the message in a Fortune Cookie.",
    "cookie_shield": "Every hit you block takes one of its twelve bites, however hard the hit is. Sneak while hungry to take a bite yourself.\n\nCookies repair it in an Anvil."}
ADVANCEMENTS = {"root": ("Create: Cookie Factory", "Mix some cookie dough"), "mob_cookie": ("Good Likeness", "Bake a cookie shaped on a mob"),
                "cookie_trophy": ("Employee of the Century", "Collect a Mob Cookie of every vanilla mob"),
                "resource_cookie": ("Part of a Balanced Breakfast", "Eat a cookie with a resource pressed into it"),
                "every_resource": ("Mineral Supplements", "Eat every resource cookie"),
                "winds": ("Winds of Change", "Make a Charcoal, a Haunted and a Soggy Cookie"),
                "dipped": ("Fully Coated", "Pour chocolate over a cookie with a Spout"),
                "sandwich": ("Double Decker", "Press two cookies into a Cookie Sandwich"),
                "fortune": ("Read the Small Print", "Eat a Fortune Cookie"),
                "clockwork": ("Like Clockwork", "Build a Clockwork Cookie on an assembly line"),
                "crumbs": ("Waste Not", "Eat a cookie made of other cookies"),
                "giant_cookie": ("Saved You a Slice", "Eat a slice of a Giant Cookie")}
EFFECTS = {"haunted": "Haunted", "sticky": "Sticky", "climbing": "Climbing", "bouncy": "Bouncy", "unnoticed": "Unnoticed", "charged": "Charged", "radiant": "Radiant",
           "blastproof": "Blastproof", "striding": "Striding", "reaching": "Reaching", "unshakable": "Unshakable"}

lang = {"itemGroup.create_cookie_factory": "Create: Cookie Factory", "itemGroup.create_cookie_factory.mobs": "Mob Cookies",
        f"tag.item.{MOD}.cookies": "Any Cookie", f"tag.item.{MOD}.plain_cookies": "Plain Cookies", f"tag.item.{MOD}.flour": "Flour",
        f"tag.fluid.{MOD}.cream": "Cream", f"tag.fluid.{MOD}.cookie_milk": "Cookie Milk", f"tag.block.{MOD}.crumbly": "Cookie Blocks"}
lang |= {f"item.{MOD}.{id}": name for id, name in NAMES.items()}
lang |= {f"item.{MOD}.raw_mob_cookie.named": "Raw %s Cookie", f"item.{MOD}.mob_cookie.named": "%s Cookie", f"item.{MOD}.dipped": "Dipped %s",
         f"item.{MOD}.dunked": "Dunked %s"}
lang |= {f"item.{MOD}.{id}.tooltip": text for id, text in TOOLTIPS.items()}
lang |= {f"mob_power.{MOD}.{id}": text for id, text in POWERS.items()}
lang |= {f"block.{MOD}.{id}": name for id, name in BLOCK_NAMES.items()}
lang |= {f"fluid.{MOD}.cream": "Cream", f"fluid.{MOD}.cookie_milk": "Cookie Milk", f"block.{MOD}.cookie_frame.title": "Employee of the Month"}
lang |= {f"{'block' if id in BLOCK_NAMES else 'item'}.{MOD}.{id}.info": text for id, text in INFO.items()}
lang |= {f"subtitles.{MOD}.{id}": text for id, (text, _) in SOUNDS.items()}
lang |= {f"monocle.{MOD}.count": "%s × %s", f"monocle.{MOD}.fortune": 'It says: "%s"'}
for id, (title, description) in ADVANCEMENTS.items():
    lang |= {f"advancement.{MOD}.{id}": title, f"advancement.{MOD}.{id}.description": description}
lang |= {f"effect.{MOD}.{id}": name for id, name in EFFECTS.items()}
lang |= {f"fortune.{MOD}": 'Your fortune: "%s"', f"screen.{MOD}.fortune": "Write the message for these cookies"}
lang |= ponder_texts()
SETTINGS = {
    "effectDuration": ("Effect duration", "How long cookie effects last. 2 is twice as long, and 0 turns them off."),
    "studyExperience": ("Study Cookie experience", "How much experience a Study Cookie gives."),
    "giantCookieFood": ("Food in a Giant Cookie slice", "How much hunger one slice fills. 2 is one drumstick."),
    "mobCookies": ("Mob Cookies", "Shape cookie dough on mobs, by hand or with a Deployer."),
    "explosions": ("Creeper Cookie explosions", "The blast never breaks blocks."),
    "lightning": ("Copper Cookie lightning", "Strikes the nearest monster."),
    "teleporting": ("Enderman Cookie teleporting", "Endermites and shulkers count too."),
    "descriptions": ("Cookie descriptions", "Show what a cookie does when you point at it.")}
lang |= {f"{MOD}.configuration.title": "Cookie Factory Settings"}
for kind, title in {"server": "Gameplay", "client": "Display"}.items():
    section = f"{MOD}.configuration.section.create.cookie.factory.{kind}.toml"
    lang |= {section: title, f"{section}.title": f"{title} Settings"}
for key, (name, text) in SETTINGS.items():
    lang |= {f"{MOD}.configuration.{key}": name, f"{MOD}.configuration.{key}.tooltip": text}
write(ASSETS / "lang/en_us.json", lang)

FLOOR = {(x, 0, z): "minecraft:snow_block" if (x + z) % 2 else "minecraft:white_concrete" for x in range(5) for z in range(5)}
SMALL_COG, LARGE_COG = "create:cogwheel", "create:large_cogwheel"
write_scene("fortune_cookie/writing", FLOOR | {
    (2, 1, 2): scene_block("create:depot", "create:depot"),
    (2, 3, 2): scene_block("create:deployer", "create:deployer", -32, facing="down", axis_along_first="false"),
    (2, 3, 3): cog(SMALL_COG, "z", -32), (2, 2, 3): cog(SMALL_COG, "z", 32), (2, 1, 3): cog(SMALL_COG, "z", -32),
    (2, 1, 4): cog("create:shaft", "z", -32), (2, 1, 5): cog(SMALL_COG, "z", -32), (3, 0, 5): cog(LARGE_COG, "z", 16)})
write_scene("fortune_cookie/baking", FLOOR | {
    (2, 0, 2): "minecraft:netherrack", (1, 1, 2): scene_block("create:depot", "create:depot"), (2, 1, 2): "minecraft:fire",
    (3, 1, 2): scene_block("create:encased_fan", "create:encased_fan", -64, facing="west"),
    (4, 1, 2): cog("create:shaft", "x", -64), (5, 1, 2): cog(SMALL_COG, "x", -64), (5, 0, 3): cog(LARGE_COG, "x", 32)})
