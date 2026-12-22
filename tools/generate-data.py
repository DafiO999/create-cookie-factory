#!/usr/bin/env python3
"""Writes recipes, tags, loot tables, models and the English text. Run from the repository root:
    python3 -I tools/generate-data.py
"""
import json
import shutil
from pathlib import Path

RESOURCES = Path("src/main/resources")
MOD = "create_cookie_factory"
DATA = RESOURCES / "data"
ASSETS = RESOURCES / "assets" / MOD


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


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
create("mixing", "cookie_dough", [item("#c:flours/wheat"), item("minecraft:sugar"), fluid("minecraft:water", 250)],
       [out("cookie_dough", 2)])
create("mixing", "raw_cinder_cookie", [item("cookie_dough"), item("create:cinder_flour")], [out("raw_cinder_cookie", 4)],
       heat_requirement="heated")
create("mixing", "raw_cardboard_cookie", [item("cookie_dough"), item("create:pulp")], [out("raw_cardboard_cookie", 4)])
create("mixing", "cream", [item("minecraft:sugar"), fluid("#c:milk", 250)], [{"amount": 250, "id": f"{MOD}:cream"}])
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

# Finished cookies, and how they fly out of a Potato Cannon.
SPECIAL = ["charcoal_cookie", "mob_cookie", "haunted_cookie", "soggy_cookie", "dipped_cookie", "sticky_cookie", "cinder_cookie",
           "cardboard_cookie", "fortune_cookie", "study_cookie", "redstone_cookie", "clockwork_cookie", "crumb_cookie"] + [f"{name}_cookie" for name in RESOURCES]
COOKIES = SPECIAL + ["cookie_sandwich"]


def shot(name, cookies, **extra):
    write(DATA / MOD / "create/potato_projectile/type" / f"{name}.json", {
        "items": [full(cookie) for cookie in cookies], "damage": 4, "knockback": 0.3, "reload_ticks": 10,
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
shot("cookie", plain)

write(DATA / "neoforge/data_maps/item/furnace_fuels.json", {"values": {f"{MOD}:charcoal_cookie": {"burn_time": 200}, f"{MOD}:coal_cookie": {"burn_time": 400}}})


def tag(namespace, kind, name, values):
    write(DATA / namespace / "tags" / kind / f"{name}.json", {"values": values})


tag(MOD, "item", "cookies", ["#c:foods/cookie"] + [full(cookie) for cookie in COOKIES])
tag("c", "item", "foods/cookie", [full(cookie) for cookie in SPECIAL])
tag(MOD, "fluid", "cream", [f"{MOD}:cream"])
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


# Item models.
def flat(name, *layers, overrides=None):
    model = {"parent": "minecraft:item/generated", "textures": {f"layer{i}": f"{MOD}:item/{layer}" for i, layer in enumerate(layers)}}
    if overrides:
        model["overrides"] = overrides
    write(ASSETS / "models/item" / f"{name}.json", model)


def when(property, model):
    return [{"predicate": {f"{MOD}:{property}": 1}, "model": f"{MOD}:item/{model}"}]


MOB_LAYERS = ["_base", "_spots", "_face"]
for name in ["cookie_dough", "raw_cookie", "raw_cinder_cookie", "raw_cardboard_cookie", "raw_fortune_cookie", "raw_study_cookie",
             "raw_redstone_cookie", *[f"raw_{name}_cookie" for name in RESOURCES], part, "cookie_crumbs", "raw_giant_cookie", "giant_cookie", "dipped_cookie"]:
    flat(name, name)
flat("raw_mob_cookie", *["raw_mob_cookie" + layer for layer in MOB_LAYERS])
SANDWICH = ["cookie_sandwich_bottom", "cookie_sandwich_top", "cookie_sandwich_cream"]
for name in COOKIES:
    if name == "dipped_cookie":
        continue
    layers = [name + layer for layer in MOB_LAYERS] if name == "mob_cookie" else SANDWICH if name == "cookie_sandwich" else [name]
    flat(name, *layers, overrides=when("dipped", f"{name}_dipped"))
    flat(f"{name}_dipped", *layers, f"{name}_dip")
flat("open_cookie_sandwich", "open_cookie_sandwich_bottom", "open_cookie_sandwich_cream", overrides=when("full", "open_cookie_sandwich_full"))
flat("open_cookie_sandwich_full", "open_cookie_sandwich_bottom", "open_cookie_sandwich_top", "open_cookie_sandwich_filling")
write(ASSETS / "models/item/cream_bucket.json", {"parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container",
                                               "fluid": f"{MOD}:cream"})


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

# English text.
NAMES = {
    "cookie_dough": "Cookie Dough", "raw_cookie": "Raw Cookie", "raw_mob_cookie": "Raw Mob Cookie", "raw_cinder_cookie": "Raw Cinder Cookie",
    "raw_cardboard_cookie": "Raw Cardboard Cookie", "raw_fortune_cookie": "Raw Fortune Cookie", "raw_study_cookie": "Raw Study Cookie",
    "raw_redstone_cookie": "Raw Redstone Cookie", "charcoal_cookie": "Charcoal Cookie", "mob_cookie": "Mob Cookie",
    "haunted_cookie": "Haunted Cookie", "soggy_cookie": "Soggy Cookie", "dipped_cookie": "Dipped Cookie", "sticky_cookie": "Sticky Cookie",
    "cinder_cookie": "Cinder Cookie", "cardboard_cookie": "Cardboard Cookie", "fortune_cookie": "Fortune Cookie", "study_cookie": "Study Cookie",
    "redstone_cookie": "Redstone Cookie", part: "Incomplete Clockwork Cookie", "clockwork_cookie": "Clockwork Cookie",
    "cookie_crumbs": "Cookie Crumbs", "crumb_cookie": "Crumb Cookie", "open_cookie_sandwich": "Open Cookie Sandwich",
    "cookie_sandwich": "Cookie Sandwich", "cream_bucket": "Cream Bucket"}
for name in RESOURCES:
    NAMES |= {f"raw_{name}_cookie": f"Raw {name.title()} Cookie", f"{name}_cookie": f"{name.title()} Cookie"}
TOOLTIPS = {
    "charcoal_cookie": "Cures poison and burns like coal", "mob_cookie": "Shaped on a mob", "haunted_cookie": "Invisible, but not silent",
    "soggy_cookie": "Gone in one gulp", "dipped_cookie": "Twice the treat", "sticky_cookie": "Slide slowly down walls",
    "cinder_cookie": "A short burn, then fireproof", "cardboard_cookie": "Sneak and nobody will notice",
    "fortune_cookie": "There's a message inside", "study_cookie": "Food for thought", "redstone_cookie": "Makes you a walking signal",
    "clockwork_cookie": "Changes with the time of day", "crumb_cookie": "Could taste of anything", "cookie_sandwich": "Two cookies in one"} | {f"{name}_cookie": text for name, (_, text, _) in RESOURCES.items()}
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
    "raw_fortune_cookie": "Name the paper in an Anvil first to put your own message in the cookies.\n\nThis needs a Deployer.",
    "raw_giant_cookie": "Place it and bake it with an Encased Fan blowing through fire.",
    "giant_cookie": "Place a Raw Giant Cookie and bake it with an Encased Fan blowing through fire.",
    "charcoal_cookie": "Burn a cookie with an Encased Fan blowing through a lit Blaze Burner or lava."}
EFFECTS = {"haunted": "Haunted", "sticky": "Sticky", "climbing": "Climbing", "bouncy": "Bouncy", "unnoticed": "Unnoticed", "charged": "Charged", "radiant": "Radiant",
           "blastproof": "Blastproof", "striding": "Striding", "reaching": "Reaching", "unshakable": "Unshakable"}
FORTUNES = [
    "A gear that turns alone turns for nothing.", "Someone is thinking of you. It is a creeper.", "Your next belt will run the wrong way.",
    "Good things come to those who overstress.", "The missing cogwheel is in your other chest.", "You will soon meet a tall, dark stranger. Don't look up.",
    "A watched basin never mixes.", "Count your cookies before they are crushed.", "Today is a good day to label your chests.",
    "The train you wait for has left without you.", "Trust the villager. Check the price.", "Your storage is one item away from full.",
    "Great wealth lies below. So does lava.", "A small leak will empty a great tank.", "He who digs straight down eats alone.",
    "The answer is more shafts.", "Your sheep have seen everything.", "Beware of gravel bearing gifts.",
    "One day you will finish that build.", "Sleep. The phantoms are talking about you.", "The cake was never the point.",
    "You will find what you seek in the last place you mine.", "Every contraption was once a single block.", "This cookie knows what you did to the last one."]

lang = {"itemGroup.create_cookie_factory": "Create: Cookie Factory", "itemGroup.create_cookie_factory.mobs": "Mob Cookies",
        f"tag.item.{MOD}.cookies": "Any Cookie",
        f"tag.fluid.{MOD}.cream": "Cream"}
lang |= {f"item.{MOD}.{id}": name for id, name in NAMES.items()}
lang |= {f"item.{MOD}.raw_mob_cookie.named": "Raw %s Cookie", f"item.{MOD}.mob_cookie.named": "%s Cookie", f"item.{MOD}.dipped": "Dipped %s"}
lang |= {f"item.{MOD}.{id}.tooltip": text for id, text in TOOLTIPS.items()}
lang |= {f"mob_power.{MOD}.{id}": text for id, text in POWERS.items()}
lang |= {f"block.{MOD}.raw_giant_cookie": "Raw Giant Cookie", f"block.{MOD}.giant_cookie": "Giant Cookie", f"block.{MOD}.redstone_aura": "Air",
         f"block.{MOD}.light_aura": "Air",
         f"fluid.{MOD}.cream": "Cream"}
lang |= {f"{'block' if 'giant' in id else 'item'}.{MOD}.{id}.info": text for id, text in INFO.items()}
lang |= {f"effect.{MOD}.{id}": name for id, name in EFFECTS.items()}
lang |= {f"fortune.{MOD}": "Your fortune: %s"} | {f"fortune.{MOD}.{i}": text for i, text in enumerate(FORTUNES, 1)}
write(ASSETS / "lang/en_us.json", lang)
assert len(FORTUNES) == 24, "CookieEffect.FORTUNES"
