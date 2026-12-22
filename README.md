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

### Mob cookies

Every mob works except bosses, mobs from other mods included. Some have a power:

| Mobs | Power |
| --- | --- |
| Creeper | an explosion that hurts others, not you or your blocks |
| Cow, mooshroom, goat | clears all effects |
| Chicken, parrot, phantom | slow falling |
| Enderman, endermite, shulker | a short random teleport |
| Spider, cave spider | climb walls |
| Slime, magma cube | bouncy landings without fall damage |
| Villager, wandering trader | better prices from villagers |
| Warden | darkness, but nearby mobs glow |

Data packs can give more mobs a power through the entity type tags in `create_cookie_factory:mob_cookies/`, and exclude mobs with `create_cookie_factory:no_mob_cookies`.

### Potato Cannon

Every finished cookie is ammunition. Charcoal and Cinder Cookies set targets on fire, Sticky ones slow them, Haunted ones blind them, and Mob Cookies use their power on whoever they hit.

## Build

Use JDK 25 as the Gradle JVM; the toolchain downloads JDK 21 if needed.

```sh
./gradlew build
```

The JAR lands in `build/libs/`. Create and JEI come from Modrinth at the versions in `gradle.properties`. `./gradlew runClient` and `./gradlew runServer` copy them into the run folders.

`./gradlew runGameTestServer` makes every cookie on real Create machines and checks what eating it does.

`python3 -I tools/generate-data.py` rewrites the recipes, tags, models and English text. `python3 -I tools/make-art.py` redraws the textures and the icon and needs Pillow.
