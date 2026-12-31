<div align="center">

<img src="docs/images/banner.png" alt="Nimmerland SMP - Mina'd Edition" width="820">

# Nimmerland SMP - Mina'd Edition

**Custom mods and patches for the [Nimmerland SMP modpack](https://github.com/eslithquinn-ux/Nimmerland-Modpack)**

[![Latest version](https://img.shields.io/github/v/release/MinakKru/Nimmerland-SMP-Minad-Edition?label=version&color=257de0)](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest)
![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-257de0)
![NeoForge](https://img.shields.io/badge/loader-NeoForge-257de0)
![Java 21](https://img.shields.io/badge/Java-21-257de0)
[![MIT license](https://img.shields.io/badge/license-MIT-257de0)](LICENSE)

[**The mods**](#the-mods) ·
[Results](#results) ·
[Install](#install) ·
[Compatibility](#compatibility) ·
[Help](#help)

</div>

This is a small collection of mods made for one modpack: Nimmerland SMP. Right now there are two of them, and both have the same goal: **less waiting and a smoother game**. You can use one of them or both.

They are only for players, and the server does not need them. They do not change how the game looks or plays. They only save your computer unnecessary work.

> [!NOTE]
> **This is an unofficial add-on by [MinakKru](https://github.com/MinakKru), not the modpack itself.** The modpack is made by [eslithquinn-ux](https://github.com/eslithquinn-ux) and is actively being developed: **[Nimmerland-Modpack](https://github.com/eslithquinn-ux/Nimmerland-Modpack)**. You need it first. These mods go on top of it.

## The mods

| | What it does | In numbers | Download |
|---|---|---|---|
| **[Nimmerland&nbsp;SMP&nbsp;-<br>Startup&nbsp;Booster](startup-booster)** | **The game starts faster.** It speeds up five slow steps between launching the game and the title screen. | Title screen after 100 instead of 116 seconds | [**Download**](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest/download/nimmerland-startup-booster.jar)<br>goes **next to** the folder `mods` |
| **[Nimmerland&nbsp;SMP&nbsp;-<br>Client&nbsp;Performance&nbsp;Patch](client-performance-patch)** | **The game runs smoother.** It has thirteen fixes for Pokémon, footprints, gacha machines, animated blocks and more. | 43 instead of 25 frames per second with 60 Pokémon around you | [**Download**](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest/download/nimmerland-client-performance-patch.jar)<br>goes **into** the folder `mods` |

**Which one should you take?** For the best result, take both. If you do not want to touch the Java arguments, take only the Client Performance Patch.

Click the name of a mod to see everything it does. All versions are under [Releases](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases).

## Results

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/load-time-dark.svg">
  <img src="docs/images/load-time-light.svg" alt="Time until the title screen: 116 seconds with the default modpack, 100 with the Startup Booster, 70 with both mods and the recommended settings">
</picture>

With both mods and the [recommended settings](docs/install.md#recommended-settings), the title screen appears after **70 seconds instead of 116**. The Startup Booster alone brings it to 100 seconds.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/frame-rates-dark.svg">
  <img src="docs/images/frame-rates-light.svg" alt="Frames per second with the default modpack, with the Client Performance Patch, and with both mods and the recommended settings. First 15 seconds in a world: 14, 18 and 21. Looking around: 29, 37 and 40. Flying: 55, 65 and 73. 60 Pokémon around you: 25, 43 and 43.">
</picture>

The Client Performance Patch helps most where many Pokémon are around you: with 60 of them, it brings **43 frames per second instead of 25**. On the test PC, it also ended a freeze of 2 to 4 seconds that came 2 to 3 minutes after joining a world.

<sub>Measured with version 0.4.0 and the modpack from 28 December 2026 on one Windows 11 PC with an NVIDIA graphics card, in singleplayer, three runs for each setup. Your numbers will differ. All measurements: [load times](docs/load-times.md) and [frames per second](docs/frame-rates.md)</sub>

## Install

Close the game first. Both files go into the game folder of your Nimmerland instance, but to different places:

```
minecraft                                         the game folder
├── mods
│   └── nimmerland-client-performance-patch.jar   inside the folder mods
└── nimmerland-startup-booster.jar                next to the folder mods
```

1. **Client Performance Patch:** put it into the folder `mods`. That is all.
2. **Startup Booster:** put it **next to** the folder `mods`. Then add this line at the end of the **Java arguments** of your instance:

   ```
   -javaagent:nimmerland-startup-booster.jar -Dmodernfix.config.mixin.perf.dynamic_resources=true -Dmodernfix.config.mixin.perf.lazy_search_tree_registry=false -XX:ReservedCodeCacheSize=512m
   ```

   The first part starts the Startup Booster. The other three are the [recommended settings](docs/install.md#recommended-settings), and each of them can be left out.
3. **Start the game.** Each mod writes a short log into the folder `logs`, so that you can [check that it works](docs/install.md#check-that-they-work).

**[Step by step, with Prism Launcher](docs/install.md)**: where to find the folder and the Java arguments, how to update, and how to remove everything again.

> [!IMPORTANT]
> With that line, the game only starts if `nimmerland-startup-booster.jar` is there. **To remove the Startup Booster, take out the line first and then the file.**

## Compatibility

| Modpack | Startup Booster | Client Performance Patch |
|---|---|---|
| Since the update from 28 December 2026 (NeoForge 21.1.269) | **0.4.0** | **0.4.0** |
| Older | not supported | not supported |

- **Which modpack do you have?** In Prism Launcher, select the instance and click **Edit**, then **Version**. The list shows the number of NeoForge.
- **After an update of the modpack,** a fix that no longer fits turns itself off, and the game still starts. Look here for a newer version then.
- **Tested** in singleplayer on Windows with Java 21 and Prism Launcher. **Not tested:** a server with other players, macOS, Linux, other launchers, and graphics cards that are not from NVIDIA.
- **Other modpacks:** these mods are made for the exact mods of Nimmerland SMP. Elsewhere most of the fixes stay off.

## Help

- **The game does not start, or something looks wrong?** See [Troubleshooting](docs/troubleshooting.md).
- **Still a problem, or an idea?** [Open an issue](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/issues/new/choose).
- **Did you use Nimmerland Start Boost before?** These two mods replace it. [How to change over](docs/install.md#coming-from-nimmerland-start-boost)
- **What is new?** See the [changelog](CHANGELOG.md).
- **Working on the code?** [AGENTS.md](AGENTS.md) explains the code, how to build it, and how to bring it up to date for a new version of the modpack.

## Credits

- **The Nimmerland SMP modpack** is the work of [eslithquinn-ux](https://github.com/eslithquinn-ux). This collection would not exist without it.
- **Already in the modpack:** Client Boost, Relics Boost, Create Guard and MoreCulling Boost, four other performance patches that [MinakKru](https://github.com/MinakKru) has contributed to it. You do not have to download them. They are looked after in [NIMM Patches](https://github.com/eslithquinn-ux/NIMM-Patches), the modpack's own collection of fixes.
- **The mods that these fixes are for** belong to their authors. None of their files are in here. Please report problems with this collection here and not to them.

## License

[MIT](LICENSE). This is an unofficial project. It is not part of the Nimmerland SMP modpack or of any mod named here, and it is not connected to Mojang, Microsoft or Nintendo.
