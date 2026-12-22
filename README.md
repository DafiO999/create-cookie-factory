# Create: Cookie Factory

A [Create](https://modrinth.com/mod/create) addon by **BuildWithoutreason** about baking all kinds of cookies on production lines. Licensed under the [MIT License](LICENSE).

## Requirements

| Minecraft | Loader | Create |
| --- | --- | --- |
| 1.21.1 | NeoForge 21.1 | 6.0.10 or a later 6.0 release |

Install it on the server and on every client.

## What it adds

**Cookie Dough.** A Mechanical Mixer turns 1 wheat flour, 1 sugar and 250 mB of water into 2 cookie dough. No heat needed.

**Cookies.**

1. A Deployer presses 1 cocoa beans into 1 cookie dough and makes 8 raw cookies.
2. An Encased Fan blowing through fire bakes raw cookies into vanilla cookies. A furnace, a smoker or a campfire works too.

One batch of dough makes 16 cookies.

## Build

Use JDK 25 as the Gradle JVM; the toolchain downloads JDK 21 if needed.

```sh
./gradlew build
```

The JAR lands in `build/libs/`. Create and JEI come from Modrinth at the versions in `gradle.properties`. `./gradlew runClient` and `./gradlew runServer` copy them into the run folders.

`python3 -I tools/make-art.py` redraws the item textures and the icon.
