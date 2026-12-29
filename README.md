<h1 align="center">Create: Cookie Factory</h1>

<p align="center">
  A <a href="https://modrinth.com/mod/create">Create</a> addon that turns cookie dough into more than thirty kinds of cookies on your production lines, most of them with an effect of their own.
</p>

<p align="center">
  <a href="https://github.com/DafiO999/create-cookie-factory/actions/workflows/build.yml"><img alt="Build" src="https://github.com/DafiO999/create-cookie-factory/actions/workflows/build.yml/badge.svg"></a>
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A">
  <img alt="NeoForge" src="https://img.shields.io/badge/loader-NeoForge-E68C37">
  <img alt="Create 6.0.0 to 6.0.10" src="https://img.shields.io/badge/Create-6.0.0%20to%206.0.10-C59A4A">
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue"></a>
</p>

<p align="center">
  <img src="images/screenshots/cookie-line.jpg" alt="A cookie production line: a Mechanical Mixer for dough, then a belt that passes a Deployer with cocoa beans, two fans blowing through campfires and a Spout of chocolate" width="100%">
</p>

Mix the dough, press something into it, bake it in the wind of a fan, and dip it in chocolate. What you press in, blow through or pour over decides which cookie comes out and what it does to whoever eats it.

<table>
  <tr>
    <td><img src="images/screenshots/mob-cookies.jpg" alt="Ten mobs lined up below a wall of thirty mob cookies, each with the face of its mob"></td>
    <td><img src="images/screenshots/resource-cookies.jpg" alt="Sixteen resource cookies, each floating above a block of its resource"></td>
  </tr>
  <tr>
    <td><img src="images/screenshots/three-winds.jpg" alt="Fans blowing through a Blaze Burner, soul fire and water, making Charcoal, Haunted and Soggy Cookies"></td>
    <td><img src="images/screenshots/giant-cookies.jpg" alt="Giant Cookies with different numbers of slices left on a table under cherry trees, next to one still baking"></td>
  </tr>
  <tr>
    <td><img src="images/screenshots/bakery.jpg" alt="A villager in a Baker's Hat behind a counter of cookie bricks, with cookie stands, jars, glasses of Cookie Milk, an Oven Timer, a golden trophy, framed cookies and neon signs"></td>
    <td><img src="images/screenshots/gingerbread-house.jpg" alt="A gingerbread house in the snow, with a roof of cookie tiles, dripping icing and gumdrop lamps"></td>
  </tr>
</table>

## Features

- **Mob Cookies.** Use dough on any mob, even a boss, and the cookie takes its shape. All 80 vanilla mobs give theirs a power, from a creeper's bang to a dragon's roar. Ten biscuit shapes show what kind of mob it is.
- **Resource Cookies.** Sixteen metals, gems and dusts, from coal to netherite. Copper calls down lightning, and brass walks you straight up full blocks.
- **Fortune Cookies.** Write your own message, bake it in and give the cookie to someone. An in-game guide shows how.
- **Winds.** Blow a finished cookie through a Blaze Burner, soul fire or water to burn, haunt or soak it.
- **Chocolate and cream.** Dip any cookie to make its effects last twice as long, or press two into a sandwich to get the effects of both.
- **Giant Cookies.** Built in Mechanical Crafters, baked where they lie and shared by the slice.
- **Cookie Milk.** Dunk a cookie in a glass of it, but don't wait too long.
- **A bakery to show off.** Stands, jars, frames, neon signs and a trophy for your cookies, and cookie bricks, gingerbread, icing and gumdrop lamps to build with.
- **Dress like a baker.** A hat villagers greet, a monocle that sees what a mob's cookie would do, and a shield you can eat.
- **Potato Cannon ammunition.** Every finished cookie can be fired.
- **Friendly to other mods.** Cookies, milk, flour and chocolate from other mods work on your production lines. See [Other mods](#other-mods).

## Download

Every push to `main` builds the mod: open the latest [build](https://github.com/DafiO999/create-cookie-factory/actions/workflows/build.yml) and download `jars`. It holds one file per Create version. Put the one that matches your Create in your `mods` folder, on the server and on every client.

All files are for Minecraft 1.21.1, NeoForge 21.1 and Java 21.

| Create | File |
| --- | --- |
| 6.0.10 or a later 6.0 release | `create-cookie-factory-neoforge-1.21.1-create-6.0.10-0.1.0.jar` |
| 6.0.9 | `create-cookie-factory-neoforge-1.21.1-create-6.0.9-0.1.0.jar` |
| 6.0.8 | `create-cookie-factory-neoforge-1.21.1-create-6.0.8-0.1.0.jar` |
| 6.0.7 | `create-cookie-factory-neoforge-1.21.1-create-6.0.7-0.1.0.jar` |
| 6.0.6 | `create-cookie-factory-neoforge-1.21.1-create-6.0.6-0.1.0.jar` |
| 6.0.5 | `create-cookie-factory-neoforge-1.21.1-create-6.0.5-0.1.0.jar` |
| 6.0.4 | `create-cookie-factory-neoforge-1.21.1-create-6.0.4-0.1.0.jar` |
| 6.0.3 | `create-cookie-factory-neoforge-1.21.1-create-6.0.3-0.1.0.jar` |
| 6.0.2 | `create-cookie-factory-neoforge-1.21.1-create-6.0.2-0.1.0.jar` |
| 6.0.1 | `create-cookie-factory-neoforge-1.21.1-create-6.0.1-0.1.0.jar` |
| 6.0.0 | `create-cookie-factory-neoforge-1.21.1-create-6.0.0-0.1.0.jar` |

A file made for another Create version stops the game at startup and names the version it needs.

[JEI](https://modrinth.com/mod/jei) is optional and shows the recipes.

## All cookies

### Dough and raw cookies

A Mechanical Mixer turns 1 wheat flour, 1 sugar and 250 mB of water into 2 **cookie dough**, without heat. Every raw cookie starts from 1 dough:

| Raw cookie | Machine | Added to the dough | Makes |
| --- | --- | --- | --- |
| Raw Cookie | Deployer | cocoa beans | 8 |
| Raw Mob Cookie | Deployer or by hand, used on a mob | nothing, and the mob is unharmed | 4 |
| Raw Fortune Cookie | Deployer | paper, see below for the message | 4 |
| Raw Redstone Cookie | Deployer | redstone dust | 4 |
| Raw Study Cookie | Deployer | experience nugget | 1 |
| Raw Cinder Cookie | heated Mixer | cinder flour | 4 |
| Raw Cardboard Cookie | Mixer | pulp | 4 |
| Raw resource cookies, 16 kinds | Deployer | a nugget, gem or dust, see below | 4 |

Use Raw Fortune Cookies to write the message inside. It goes into the whole stack in your hand, and if you write nothing, it stays empty. To write many at once, name the paper in an Anvil: its name becomes the message. Hold W while pointing at a Fortune Cookie in your inventory to watch how it's made.

Bake raw cookies with an Encased Fan blowing through fire, or in a furnace, a smoker or a campfire. Like other food, raw cookies burn away in the wind of lava or a lit Blaze Burner.

### Cookies

| Cookie | How to make it | What it does |
| --- | --- | --- |
| Mob Cookie | bake | depends on the mob, see below |
| Fortune Cookie | bake | tells you the message inside |
| Redstone Cookie | bake | you give off a redstone signal for 30 seconds |
| Study Cookie | bake | gives the experience of its nugget |
| Cinder Cookie | bake | burns you briefly, then a minute of fire resistance |
| Cardboard Cookie | bake | for a minute, mobs don't notice you while you sneak |
| Charcoal Cookie | blow a cookie through a lit Blaze Burner or lava | cures poison; also fuel for one item |
| Haunted Cookie | blow a cookie through soul fire | 45 seconds of invisibility, with ghostly footsteps |
| Soggy Cookie | blow a cookie through water | eaten at once, barely filling; bake it to dry it |
| Sticky Cookie | pour 100 mB of honey over a cookie with a Spout | for a minute, you slide slowly down walls |
| Dipped Cookie | pour 100 mB of chocolate over *any* cookie with a Spout | more filling, and effects last twice as long |
| Cookie Sandwich | cream from a Spout, a second cookie from a Deployer, then a Press | the effects of both cookies |
| Clockwork Cookie | cogwheel, gold nugget and Press, twice over; makes 2, and 15% break into crumbs | two minutes of haste in the morning, speed in the afternoon, night vision in the evening, resistance late at night |
| Crumb Cookie | crush any cookie into 2 crumbs, then press 4 crumbs in a Basin | a random effect |
| Giant Cookie | 5 dough and 4 cocoa beans in a 3×3 of Mechanical Crafters, placed and baked by a fan | seven slices to share |

Cream comes from a Mixer: 1 sugar and 250 mB of milk make 250 mB. A sandwich takes 100 mB.

### Resource cookies

Press the resource into cookie dough with a Deployer, then bake.

| Cookie | Pressed into the dough | What it does |
| --- | --- | --- |
| Coal | coal | a minute of speed; also fuel for two items |
| Iron | iron nugget | 45 seconds of resistance |
| Copper | copper nugget | lightning strikes the nearest monster |
| Gold | gold nugget | extra golden hearts for 90 seconds |
| Zinc | zinc nugget | clears harmful effects and keeps the good ones |
| Brass | brass nugget | for 90 seconds, you walk straight up full blocks |
| Andesite | andesite alloy | very filling, but slow to eat |
| Lapis | lapis lazuli | three minutes of luck |
| Quartz | nether quartz | for 90 seconds, you reach two blocks further |
| Amethyst | amethyst shard | nearby monsters glow |
| Prismarine | prismarine crystals | two minutes of water breathing |
| Glowstone | glowstone dust | for 90 seconds, you light up your surroundings |
| Emerald | emerald | three minutes of better prices from villagers |
| Diamond | diamond | 90 seconds of much faster digging |
| Obsidian | powdered obsidian | for 90 seconds, explosions don't hurt you |
| Netherite | netherite scrap | for three minutes, neither fire nor knockback affects you |

Redstone has its own cookie above.

### Mob cookies

Every mob works, bosses and mobs from other mods included. The biscuit's shape shows what kind of mob it is:

| Shape | Mobs |
| --- | --- |
| Crimped circle | farm animals, mounts and mobs from other mods |
| Heart | pets and wild animals |
| Shell | water creatures |
| Tombstone | the undead |
| Toothed square | creepers, spiders, slimes and other monsters |
| Sunburst | mobs of the Nether |
| Hexagon | mobs of the End |
| House | villagers and golems |
| Shield | raiders and witches |
| Crown | bosses |

Every vanilla mob has a power:

| Mobs | Power |
| --- | --- |
| Creeper | an explosion that hurts others, not you or your blocks |
| Cow, mooshroom, goat | clears all effects |
| Chicken, parrot, phantom, bat | slow falling |
| Enderman, endermite, shulker | a short random teleport |
| Spider, cave spider | climb walls |
| Slime, magma cube | bouncy landings without fall damage |
| Villager, wandering trader | better prices from villagers |
| Warden | darkness, but nearby mobs glow |
| Cod, salmon, tropical fish, squid, tadpole, drowned | water breathing |
| Dolphin, turtle | faster swimming |
| Guardian, elder guardian | conduit power |
| Blaze, strider, zombified piglin | fire resistance |
| Horse, donkey, mule, camel, wolf, ocelot, skeleton horse, zombie horse | speed |
| Rabbit, frog, breeze | higher jumps |
| Cat, fox, glow squid | night vision |
| Zombie, husk, zombie villager, vindicator, pillager, llama, trader llama, zoglin, piglin brute | strength |
| Iron golem, armadillo, skeleton | resistance |
| Axolotl | regeneration |
| Pig, sheep, panda, hoglin | more filling |
| Silverfish, sniffer | faster digging |
| Bee, pufferfish, bogged | poison, so fire it at someone else |
| Wither, wither skeleton | withers nearby monsters |
| Snow golem, stray, polar bear | slows nearby monsters |
| Ender dragon, ravager | a roar that throws monsters back |
| Allay, piglin | brings nearby items to you |
| Witch, evoker | a random helpful effect |
| Ghast, vex | a short levitation |

Data packs can give more mobs a power through the entity type tags in `create_cookie_factory:mob_cookies/`, and exclude mobs with `create_cookie_factory:no_mob_cookies`.

### Cookie Milk

A Mixer turns 2 cookie crumbs and 250 mB of milk into 250 mB of **Cookie Milk**. Fill a **Tall Glass** with a Spout, or craft four glasses with a bucket of it. Drinking a glass makes the helpful effects you have last 30 seconds longer.

Put the glass down and use a cookie on it to dunk it. Take the cookie out when it sparkles, after a second and a half: a dunked cookie is more filling and quicker to eat. Leave it for five and a half seconds and it falls in and comes out as a Soggy Cookie. A full glass is enough for four cookies. A Spout with 100 mB of Cookie Milk dunks cookies on a belt.

### Cookie machines

Cogwheels, a shaft and casings that work together with Create's own.

| Block | How to make it |
| --- | --- |
| Chocolate Shaft | pour 50 mB of chocolate over a shaft with a Spout |
| Cookie Cogwheel | a Chocolate Shaft and a cookie |
| Large Cookie Cogwheel | a Chocolate Shaft and 2 cookies, or a Cookie Cogwheel and a cookie with a Deployer |
| Cookie Casing | use a cookie on a stripped log |
| Chocolate Casing | use a Bar of Chocolate on a stripped log |

Use either casing on a shaft or cogwheel, Create's or a cookie one, to wrap it up. Sneak and use a Wrench to take the casing off again. Casings next to each other join into one large panel. Belts and steam engines only take Create's plain shaft.

### The bakery

| Block | How to make it | What it does |
| --- | --- | --- |
| Cookie Stand | 3 iron sheets and 3 glass | shows one cookie, slowly turning under glass |
| Cookie Jar | 5 glass and a wooden slab | holds four stacks; villagers stare at whoever takes one |
| Framed Cookie | 7 sticks and a brass sheet | honors the Employee of the Month; use a named Name Tag or paper to change the plaque |
| Cookie Trophy | collect a cookie of all 80 vanilla mobs | proves you did |
| Neon Cookie Sign | 7 glass panes, a cookie and an electron tube | flickers, and loses a bite while it has a redstone signal |
| Oven Timer | cogwheel, 2 copper sheets, a cookie and redstone dust | each click adds 5 seconds, up to a minute; ends with a loud ding and a redstone signal |
| Cookie Cushion | a cookie, wool and a wooden slab | a soft seat that also works on contraptions |
| Cookie Bricks and Tiles | 4 cookies make 4 bricks, 4 bricks make 4 tiles | crunch underfoot and drop crumbs; also stairs and slabs |
| Gingerbread | 4 baked gingerbread make 4 blocks | also stairs, slabs and walls |
| Iced Gingerbread | pour 100 mB of cream over gingerbread with a Spout | gingerbread with icing on top |
| Icing Trim | press 1 sugar and 100 mB of cream in a Basin; makes 4 | drips down walls and roof edges |
| Gumdrop Lamps | 3 sugar, a dye and glowstone dust; makes 4 | sticks to any side of a block, in red, orange, yellow, green and purple |

For gingerbread, mix 2 cookie dough and 100 mB of honey into 4 gingerbread dough, then bake it. Belts, funnels and hoppers can fill and empty the Stand, the Jar and the Frame, and comparators read them.

### Things to wear

| Item | How to make it | What it does |
| --- | --- | --- |
| Baker's Hat | 3 white wool and 2 paper | villagers greet you |
| Cookie Monocle | 4 gold nuggets, a glass pane and string | shows what a mob's cookie would do, what is in a jar and what a fortune says |
| Cookie Shield | a Giant Cookie, 2 leather and an iron ingot | blocks twelve hits, losing a bite each time; sneak and use it to eat it instead, and repair it with cookies |

### Potato Cannon

Every finished cookie is ammunition. Charcoal and Cinder Cookies set targets on fire, Sticky ones slow them, Haunted ones blind them, Glowstone and Amethyst Cookies make them glow, metal and hard gem cookies hit harder, and Mob Cookies use their power on whoever they hit.

## Other mods

All of these are optional. Cookies from the mods below, and from any mod that lists its own under a common cookie tag, can be dipped, dunked, sandwiched, crushed into crumbs, put on display and fired from a Potato Cannon.

| Mod | What works together |
| --- | --- |
| [Create Mechanical Cow](https://modrinth.com/mod/create-mechanical-cow) | its milk makes cream |
| [Create: Cheese Factory](https://modrinth.com/mod/create-cheese) | shares milk with your cream line |
| [Create Confectionery](https://modrinth.com/mod/create-confectionery) | dip cookies in its black chocolate, make Sticky Cookies with its caramel, and use its gingerbread like any cookie |
| [Create Cafe](https://modrinth.com/mod/create-cafe) | make Sticky Cookies with its caramel syrup |
| [Create: Garnished](https://modrinth.com/mod/create-garnished) | its cookies, and its nut flour makes cookie dough |
| [Farmer's Delight](https://modrinth.com/mod/farmers-delight) | bake its two cookies from cookie dough, and fill and empty its milk bottles by machine |
| [Crispy!](https://modrinth.com/mod/crispy) | press raisins, dates, jam, peanut butter or glow berries into cookie dough for its raw cookies |
| [Cookielicious](https://modrinth.com/mod/cookielicious) | bake six of its cookies from cookie dough and a flavor |
| [[Let's Do] Bakery](https://modrinth.com/mod/lets-do-bakery-farmcharm-compat) | bake its glazed cookies from cookie dough and jam, and use Farm & Charm flour in the dough |
| [Kaf's Valentine Special](https://modrinth.com/mod/kafs-valentine-special) | all of its cookies |

Farmer's Delight, Cookielicious and Bakery cookies bake in a heated Basin under a Mechanical Press, 4 from each dough.

## Settings

Open **Mods**, pick Create: Cookie Factory and press **Config**. The gameplay settings can be changed while you are in a world. On a server, its own settings count for everyone and are in `config/create_cookie_factory-server.toml`.

| Setting | Normally | What it changes |
| --- | --- | --- |
| Effect duration | 1 | how long cookie effects last, from 0 (none) to 10 times as long |
| Study Cookie experience | 3 | experience from one Study Cookie, up to 100 |
| Food in a Giant Cookie slice | 6 | hunger filled by one slice, up to 20 |
| Mob Cookies | on | shaping dough on mobs |
| Creeper Cookie explosions | on | the blast of Creeper Cookies |
| Copper Cookie lightning | on | the lightning of Copper Cookies |
| Enderman Cookie teleporting | on | the teleport of Enderman, Endermite and Shulker Cookies |
| Cookie descriptions | on | the line under a cookie's name; each player sets their own |

## For modpacks

These tags in the `create_cookie_factory` namespace can be extended by a data pack:

| Tag | Kind | Meaning |
| --- | --- | --- |
| `cookies` | item | counts as a finished cookie; it also needs to be food to take chocolate, milk or cream |
| `plain_cookies` | item | ordinary Potato Cannon ammunition |
| `flour` | item | makes cookie dough |
| `chocolate`, `cream`, `cookie_milk` | fluid | can be poured over cookies |
| `mob_cookies/<power>` | entity type | mobs whose cookie has that power |
| `no_mob_cookies` | entity type | mobs that can't be shaped into cookies |

## Build

Use JDK 25 as the Gradle JVM; the toolchain downloads JDK 21 if needed.

```sh
./gradlew releaseJars
```

One JAR per Create version lands in `build/release/`. The versions are listed in `gradle/create-versions.properties`, and Create itself comes from Modrinth.

`./gradlew runClient` and `./gradlew runServer` start the game with the Create version in `gradle.properties`. `./gradlew runGameTestServer` makes every cookie on real Create machines and checks what eating it does. Add `-PcreateVersion=6.0.6` to any of them to use another Create version, and `-PwithMods` to the client or the tests to load the mods listed under [Other mods](#other-mods).

Code that differs between Create versions is in `src/compat`. The build rewrites the recipes for versions that use an older recipe format.

`python3 -I tools/generate-data.py` rewrites the recipes, tags, models and English text. `python3 -I tools/make-art.py` redraws the textures and the icon and needs Pillow.

## License

[MIT](LICENSE), by **BuildWithoutreason**.
