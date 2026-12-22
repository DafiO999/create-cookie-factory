Launch Minecraft clients through `./tools/hidden-client`. Keep graphical tests, screenshots, and input on that client's private Xvfb display. Use its DISPLAY and XAUTHORITY for any X11 tools. If `Xvfb`, `xdotool` or `scrot` are missing, the copies in `../witchcraft/.minecraft-qa/tools/usr/bin` work with `LD_LIBRARY_PATH=../witchcraft/.minecraft-qa/tools/usr/lib`.

Tested from the repository root with Minecraft 1.21.1, NeoForge 21.1.265, Create: Cookie Factory 0.1.0 and Create 6.0.10:

```sh
JAVA_HOME=/usr/lib/jvm/java-25-openjdk ./tools/hidden-client
```

Create and JEI come from Modrinth's Maven at the versions in `gradle.properties`. `runClient` copies both into `run/client/mods/`; `runServer` copies only Create into `run/server/mods/`.

Item textures and the icon are drawn by `tools/make-art.py`. Edit it, then run `python3 -I tools/make-art.py` from the repository root.
