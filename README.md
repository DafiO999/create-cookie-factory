# Create: Cookie Factory

A [Create](https://modrinth.com/mod/create) addon by **BuildWithoutreason** about baking all kinds of cookies on production lines. Licensed under the [MIT License](LICENSE).

## Requirements

| Minecraft | Loader | Create |
| --- | --- | --- |
| 1.21.1 | NeoForge 21.1 | 6.0.10 or a later 6.0 release |

Install it on the server and on every client.

## What it adds

### Dough and raw cookies

A Mechanical Mixer turns 1 wheat flour, 1 sugar and 250 mB of water into 2 **cookie dough**, without heat. Every raw cookie starts from 1 dough:

| Raw cookie | Machine | Added to the dough | Makes |
| --- | --- | --- | --- |
| Raw Cookie | Deployer | cocoa beans | 8 |
| Raw Mob Cookie | Deployer or by hand, used on a mob | nothing, and the mob is unharmed | 4 |
| Raw Fortune Cookie | Deployer | paper, named in an Anvil for your own message | 4 |
| Raw Redstone Cookie | Deployer | redstone dust | 4 |
| Raw Study Cookie | Deployer | experience nugget | 1 |
| Raw Cinder Cookie | heated Mixer | cinder flour | 4 |
| Raw Cardboard Cookie | Mixer | pulp | 4 |
| Raw resource cookies, 16 kinds | Deployer | a nugget, gem or dust, see below | 4 |

Bake them with an Encased Fan blowing through fire, or in a furnace, a smoker or a campfire. Like other food, raw cookies burn away in the wind of lava or a lit Blaze Burner.

### Cookies

| Cookie | How to make it | What it does |
| --- | --- | --- |
| Mob Cookie | bake | depends on the mob, see below |
| Fortune Cookie | bake | tells your fortune, or the message on the paper |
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

Every mob works, bosses and mobs from other mods included. Every vanilla mob has a power:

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

### Potato Cannon

Every finished cookie is ammunition. Charcoal and Cinder Cookies set targets on fire, Sticky ones slow them, Haunted ones blind them, Glowstone and Amethyst Cookies make them glow, metal and hard gem cookies hit harder, and Mob Cookies use their power on whoever they hit.

## Build

Use JDK 25 as the Gradle JVM; the toolchain downloads JDK 21 if needed.

```sh
./gradlew build
```

The JAR lands in `build/libs/`. Create and JEI come from Modrinth at the versions in `gradle.properties`. `./gradlew runClient` and `./gradlew runServer` copy them into the run folders.

`./gradlew runGameTestServer` makes every cookie on real Create machines and checks what eating it does.

`python3 -I tools/generate-data.py` rewrites the recipes, tags, models and English text. `python3 -I tools/make-art.py` redraws the textures and the icon and needs Pillow.
