Launch Minecraft clients through `./tools/hidden-client`. Keep graphical tests, screenshots, and input on that client's private Xvfb display. Use its DISPLAY and XAUTHORITY for any X11 tools. If `Xvfb`, `xdotool` or `scrot` are missing, the copies in `../witchcraft/.minecraft-qa/tools/usr/bin` work with `LD_LIBRARY_PATH=../witchcraft/.minecraft-qa/tools/usr/lib`.

Tested from the repository root with Minecraft 1.21.1, NeoForge 21.1.265, Create: Cookie Factory 0.1.0 and Create 6.0.10:

```sh
JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./tools/hidden-client
```

Create and JEI come from Modrinth's Maven at the versions in `gradle.properties`. `runClient` copies both into `run/client/mods/`; `runServer` copies only Create into `run/server/mods/`.

Everything under `src/main/resources/data`, and the models, blockstates and English text under `assets`, is generated. Edit `tools/generate-data.py`, then run `python3 -I tools/generate-data.py` from the repository root. Textures and the icon are drawn by `tools/make-art.py` the same way.

Run the game tests with `JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./gradlew runGameTestServer`. They live in `src/gametest`, run Create's real machines and stay out of the released JAR. They can't see client-side movement (climbing, sliding, bouncing), so check that in the hidden client.

A resource cookie is listed in three places that must match: `Resource.java` (effect), `RESOURCES` in `tools/generate-data.py` (recipe and text) and `STUDS` in `tools/make-art.py` (texture). A mob's power comes from the `MOBS` table in `tools/generate-data.py`; a game test fails if a vanilla mob has none.

Create's machines only read a recipe's fixed result. Recipes that must keep what is in the input, such as a mob or a fortune, implement `KeepsContents`.
