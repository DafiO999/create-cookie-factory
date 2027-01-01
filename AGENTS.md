Launch Minecraft clients through `./tools/hidden-client`. Keep graphical tests, screenshots, and input on that client's private Xvfb display. Use its DISPLAY and XAUTHORITY for any X11 tools. If `Xvfb`, `xdotool` or `scrot` are missing, the copies in `../witchcraft/.minecraft-qa/tools/usr/bin` work with `LD_LIBRARY_PATH=../witchcraft/.minecraft-qa/tools/usr/lib`.

Tested from the repository root with Minecraft 1.21.1, NeoForge 21.1.265, Create: Cookie Factory 0.1.0 and Create 6.0.10:

```sh
JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./tools/hidden-client
```

One JAR runs on every Create 6.0 release. `gradle/create-versions.properties` lists the tested ones with their Modrinth version numbers; `./gradlew releaseJar` puts the JAR into `build/release/`. To support a new Create release, add it there, to the README's Download section and to the badge, and make it `createVersion` in `gradle.properties`. CI reads the same file.

`-PcreateVersion=6.0.6` makes `runClient`, `runServer`, `runGameTestServer` and `./tools/hidden-client` use another Create release. Code that compiles against every release can still fail at runtime, so run the game tests on each one a change could affect.

`src/main` is compiled against the newest Create. `./gradlew checkCreateVersions`, part of `build`, compiles it against every other release too and fails if a class comes out different. Put such a class in `src/compat/<Create version>/`, which is compiled against that release, and load it by name after asking `CreateVersion`, as `CookieRecipes.sandwichPressing` does. The generated recipes use the format of Create 6.0.7 and later; `writeRecipesFor` in `build.gradle` also writes them in the older formats, and `pack.mcmeta` picks the right ones when the game starts.

Create and JEI come from Modrinth's Maven, JEI at the version in `gradle.properties`. `runClient` copies both into `run/client/mods/`; `runServer` copies only Create into `run/server/mods/`.

Everything under `src/main/resources/data`, and the models, blockstates, `sounds.json` and English text under `assets`, is generated. Edit `tools/generate-data.py`, then run `python3 -I tools/generate-data.py` from the repository root. Textures and the icon are drawn by `tools/make-art.py` the same way.

Run the game tests with `JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./gradlew runGameTestServer`. They live in `src/gametest`, run Create's real machines and stay out of the released JAR. They can't see client-side movement (climbing, sliding, bouncing), so check that in the hidden client.

A resource cookie is listed in three places that must match: `Resource.java` (effect), `RESOURCES` in `tools/generate-data.py` (recipe and text) and `STUDS` in `tools/make-art.py` (texture). A mob's power comes from the `MOBS` table in `tools/generate-data.py`; a game test fails if a vanilla mob has none. Its face comes from `MOBS` in `tools/make-art.py`, and `tools/generate-data.py` stops if a mob has no picture. There, the mob's group decides the shape of the biscuit (`SHAPES`), and its face is pressed in and filled with jam and icing; keep the biscuit's rim visible. An asterisk before the colors means cocoa dough, for mobs that would get lost on golden dough. Each picture's folder is its shape, which is how `tools/generate-data.py` and `MobCookieModel` know it. Each face should be recognizable as the vanilla mob's: its eyes, nose and markings in the right places, with two or three shades of its colors. Draw it by hand from how the mob looks in the game; don't copy Minecraft's textures. Mobs from other mods get a round biscuit filled with jam in their spawn egg's colors.

Support for other mods is data in the "Other mods" part of `tools/generate-data.py`: recipes under `recipe/<kind>/compat/<mod ID>/` that load only next to their mod, and optional tag entries. No code names another mod. Test it with `./gradlew runGameTestServer -PwithMods`, which loads the mods in `gradle/compat-mods.properties`; without it, `CompatTests` only checks that nothing breaks. `-PwithMods` works for `runClient` too. Errors about those mods' own recipes in the log are theirs.

A block that hangs on or lies on another one goes in the `create:brittle` tag in `tools/generate-data.py` and in `CookieBlocks.holdsOnTo`; without both, moving contraptions drop or destroy it. `ContraptionTests` rides such blocks on a bearing.

In-game guides are Ponder scenes in `CookiePonder`. `tools/generate-data.py` builds their blocks and copies their texts from the Java code into the language file, so run it after changing a scene. The game tests can't see them, so watch them in the hidden client.

The cogwheels, shaft and casings are in `CookieKinetics`, and `KineticParts` draws them. Their models only put our textures on Create's models, so `kinetics()` in `tools/make-art.py` lays each texture out the way Create's model reads it. `ChocolateShaftBlock` is not a `ShaftBlock` on purpose: Create would swap it for its own shaft. That is why belts and steam engines don't take it.

Settings are in `CookieConfig`, with their names and hints in `SETTINGS` in `tools/generate-data.py`. An effect from a cookie goes through `MobPower.give`, which applies the duration setting.

Create's machines only read a recipe's fixed result. Recipes that must keep what is in the input, such as a mob or a fortune, implement `KeepsContents`.

Releases: set `modVersion` in `gradle.properties`, add its `## X.Y.Z` section to `CHANGELOG.md` and merge to `main`. Once the maintainer says the version is ready, push the tag `vX.Y.Z` on the merge commit. CI then publishes the file on GitHub Releases and CurseForge. Check the JAR locally with `.github/scripts/curseforge_upload.py --verify` after `./gradlew releaseJar`. The CurseForge token is kept in the ignored `.env` as `CURSEFORGE_TOKEN`; never commit it or print it.
