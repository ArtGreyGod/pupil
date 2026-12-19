# Pupil

Makes **Minecraft 1.16.1** on Fabric faster, on both Windows and macOS (Apple Silicon). Use it alone, or with
[Cornea](https://github.com/ArtGreyGod/cornea), which adds shader packs and already contains Pupil. It started as a backport of
[Sodium](https://github.com/CaffeineMC/sodium) 0.2.0.

![Settings](https://raw.githubusercontent.com/ArtGreyGod/cornea/main/docs/evidence/m5/general.jpg)

> Pupil is **not affiliated with or endorsed by CaffeineMC or IrisShaders**. Please don't report problems with it to them.

## Speed

Average FPS on a MacBook Pro (M4) at 2560x1440 pixels, without other mods. Not measured on Windows yet.

| | Minecraft | With Pupil |
| --- | --- | --- |
| Standing | 255 | 525 |
| Turning around | 256 | 485 |
| Flying | 282 | 598 |
| 240 mobs | 124 | 535 |
| 240 chests, signs, banners, ... | 225 | 640 |
| Campfires and particles | 296 | 642 |

[How this was measured](https://github.com/ArtGreyGod/cornea/blob/main/docs/evidence/0.2.0/README.md).

## Installing

1. Make an instance with Minecraft **1.16.1** and **Fabric**, for example in [Prism Launcher](https://prismlauncher.org).
2. Put the Pupil jar into its `mods` folder. Nothing else is needed. With Cornea 0.2.0 or newer, you don't need a separate Pupil.
   It doesn't work together with Sodium, OptiFine or Cornea 0.1.0.
3. The settings are in **Options → Video Settings**.

**Macs with Apple Silicon:** in Prism, change the version of LWJGL 3 to **3.3.1** (Edit → Version), and use a Java 8 for ARM, such as
[Azul Zulu](https://www.azul.com/downloads/?version=java-8-lts&os=macos&architecture=arm-64-bit&package=jdk).

**Avoid chunk-generation stutters (Java garbage collection):** if you use **Java 8** in a launcher that leaves Java arguments empty (such as Prism Launcher), Java 8 defaults to its older Parallel garbage collector, which can cause noticeable 250–500 ms pauses while generating new chunks. You can fix this in either of two ways:

- **Add G1GC flags** in your launcher's Java arguments (in Prism: **Edit → Settings → Java → Java arguments**):
  ```text
  -XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:MaxGCPauseMillis=50 -XX:G1HeapRegionSize=32M
  ```
- **Or use a newer Java version** (Java 11 or newer, such as Java 17; in Prism, enable **Skip Java compatibility checks** under **Settings → Java** if prompted). Newer Java versions use G1GC by default and have significantly better garbage collection out of the box without needing custom flags.

**Same download for macOS and Windows:** `cornea-glcore` is bundled inside Pupil and used on both systems. It requires a graphics card supporting **OpenGL 4.1 or newer** (macOS uses OpenGL 4.1 Core; Windows and Linux automatically use up to OpenGL 4.6 Core). Nobody has played it on Windows yet.

## What it does

- **Terrain:** all visible chunks of an area are drawn with one call, with Sodium's faster chunk building and culling.
- **Chunk loading & lighting:** batches lighting queue cleanup, budgets client-side lighting work per frame, and keeps nearby lighting rebuilds asynchronous so loading new chunks doesn't stall frames or block actions.
- **Mobs, chests and signs:** drawn in batches instead of one by one, with the batched entity rendering of Iris.
- **Glowing outlines:** Minecraft draws a second full-screen picture for them in every frame. Pupil only does it if something glows.
- **Everything else:** small shaders made for what is being drawn, a faster sort for see-through things, less garbage for Java, and a Resolution setting that also works while filling or maximizing the window.

## Speedrun F3

Pupil skips mobs behind walls and chunks behind the fog, so the `E:` and `C:` numbers on the F3 screen are lower than in Minecraft,
and the pie chart has other parts. **Options → Video Settings → Performance → Speedrun F3** makes them like in Minecraft. It is off by
default, and only does something while F3 is open.

| | FPS with it, compared with it off |
| --- | --- |
| F3 closed | the same |
| F3 open | about 5 to 15% less |
| Pie chart open | about 10% less, with 240 mobs in view about half |

This is for practice. **Pupil and Cornea are not on the [list of allowed mods](https://mc.sr/mods/) for leaderboard runs.**

## Problems

If something looks wrong, single parts can be turned off in `config/pupil-mixins.properties`, for example with
`mixin.features.framebuffer=false`.

## Building

You need a Java 21 JDK to run Gradle and a Java 8 JDK to compile, and
[cornea-glcore](https://github.com/ArtGreyGod/cornea-glcore) next to this repository:

```sh
git clone https://github.com/ArtGreyGod/cornea-glcore
git clone https://github.com/ArtGreyGod/pupil
cd pupil
./gradlew build
```

## License

[LGPL-3.0-only](LICENSE). See [NOTICE](NOTICE) for credits.
