# BlockFinder (Fabric, Minecraft 1.21.11, client-side)

Highlights chosen blocks in loaded chunks.

**Status:** written against the published 1.21.11 Yarn docs, but never compiled or run.

## Versions (gradle.properties)
Minecraft 1.21.11, Yarn 1.21.11+build.6, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11,
Loom 1.20-SNAPSHOT, Gradle 9.9.4, Java 21.

## Build
Local (needs JDK 21 or newer and internet):

    Windows:      gradlew.bat build
    macOS/Linux:  chmod +x gradlew && ./gradlew build

The mod is `build/libs/blockfinder-1.0.0.jar` (not the `-sources` jar).
First build takes a while because it downloads Minecraft.

No local setup: push this folder to a GitHub repository. The included workflow builds it;
download the jar from the run's "Artifacts".

## Install
Install Fabric Loader for 1.21.11, then put the jar and Fabric API into `.minecraft/mods`.

## Use
- **B** opens the menu, **N** toggles highlighting (rebindable in Controls).
- Click a row to enable it, click the color square to recolor it.
- To add a block, type its ID (e.g. `minecraft:beacon`) and press Enter. The x removes it.
- Settings are saved in `config/blockfinder.json`. `chunksPerTick` and `maxLabels` are edited there.

## Limits
- Only chunks your client has loaded can be searched, so range is capped by render distance.
- It finds blocks, not structures as such (spawners and chests are good hints).
- Servers with anti-xray send fake or hidden ore data. Many servers ban this kind of mod.
- Placed blocks appear on the next refresh (the Interval setting); mined ones vanish almost at once.

## Test checklist
1. Game starts; B opens the menu.
2. Place a chest: a box appears within a few seconds. Break it: the box goes.
3. Boxes and labels stay steady (no flicker) and show through walls with See-through ON.
4. Change a color, restart, confirm it was kept.
5. Fly far and change dimension: no stale boxes.
6. Reset defaults removes custom blocks and restores colors.
