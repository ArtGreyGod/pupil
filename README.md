# Pupil

A backport of [Sodium](https://github.com/CaffeineMC/sodium) 0.2.0 to **Minecraft 1.16.1** on Fabric, running on an OpenGL 4.1
core context. It is part of [Cornea](https://github.com/ArtGreyGod/cornea), which adds shader packs.

![Settings](https://raw.githubusercontent.com/ArtGreyGod/cornea/main/docs/evidence/m5/general.jpg)

> Pupil is **not affiliated with or endorsed by CaffeineMC or IrisShaders**. Please don't report problems with it to them.

Differences from Sodium 0.2.0: it works on macOS with Apple Silicon, the settings are redesigned, and there is a Resolution
option. It is included in the [downloads of Cornea](https://github.com/ArtGreyGod/cornea/releases).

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
