# Nimmerland SMP - Startup Booster

[Back to the main page](../README.md)

**The game starts faster.** This mod shortens the time from launching the Nimmerland SMP modpack to the title screen. It does nothing after that.

| | |
|---|---|
| **Download** | [nimmerland-startup-booster.jar](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest/download/nimmerland-startup-booster.jar) |
| **Where it goes** | into the game folder, **next to** the folder `mods`, with one line in the Java arguments. [Step by step](../docs/install.md#startup-booster) |
| **Who needs it** | only players, not the server |
| **Made for** | the modpack since 28 December 2026: Minecraft 1.21.1, NeoForge 21.1.269, Java 21 |

## What it brings

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../docs/images/load-time-dark.svg">
  <img src="../docs/images/load-time-light.svg" alt="Time until the title screen: 116 seconds with the default modpack, 100 with the Startup Booster, 70 with both mods and the recommended settings">
</picture>

On its own, the Startup Booster brought the title screen from 116 to **100 seconds**. Together with the Client Performance Patch and the [recommended settings](../docs/install.md#recommended-settings), it was **70 seconds**. This is where the time goes:

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../docs/images/stages-dark.svg">
  <img src="../docs/images/stages-light.svg" alt="Where the time goes. Finding and linking the mods: 29 seconds with the default modpack, 15 with the Startup Booster. Loading models and textures: 53 seconds with the default modpack, 24 with both mods and the recommended settings">
</picture>

The Startup Booster shortens the search for mods. The [recommended setting](../docs/install.md#recommended-settings) `dynamic_resources` shortens the loading of models and textures.

<sub>Measured with version 0.4.0 and the modpack from 28 December 2026 on one Windows 11 PC, three starts for each setup. Your times will differ. [All measurements](../docs/load-times.md)</sub>

## What it does

| Fix | Made for | What was slow, and what changes | Time |
|---|---|---|---|
| `module-linking` | Java 21 | Java compared all mods with each other again and again to find out which one can see which. Now it gets the same result with a faster method. | 9.1 to 1.6 s |
| `open-jars` | Java 21, Sinytra Connector 2.0.0-beta.17 | Many mods carry other mods inside them. Java unpacked such a file each time somebody opened it, about twice on average. Now each is unpacked once. Java also asks Windows less often whether it may open a file. | 3.5 to 0.8 s |
| `voxy-patch-cache` | Roxy 0.5.0, Voxy 0.2.16-beta | Roxy made a changed copy of Voxy at every start and threw it away. Now the copy is kept until a mod, the settings of Roxy or the libraries of the game change. | 2.5 to less than 0.1 s |
| `roxy-scan` | Roxy 0.5.0 | Roxy read one mod file after the other to collect the names of all packages. Now it reads several at the same time. | 2.7 to 0.5 s |
| `mixin-names` | Mixin 0.16.4 | Mixin searched for the names of the same instructions again and again. Now it remembers them. | about 1 s less (estimate) |

The times come from a profiler on one PC with 336 mod files. They are not the same at every start.

The names in the table: Java runs the game. Mixin is the tool with which most mods change it. Sinytra Connector lets mods for Fabric run on NeoForge, and Roxy does that for Voxy, the mod that draws the far terrain.

Every fix can be turned off in `config/nimmerland-startup-booster.properties`. [How](../docs/install.md#turn-off-a-single-fix)

## Why it is not in the folder mods

By the time a normal mod runs, all mods have already been found and linked, and that is the slow work this mod is about. So Java has to load it before the game, as a **Java agent**. That is what the line in the Java arguments does.

The Startup Booster changes a few classes in memory while Java loads them. It changes no file of a mod and no world, and it does not use the internet. Before each change it checks that the code is the expected one. If it is not, that fix turns itself off, and the original code runs.

Like every mod, it can do everything on your computer that the game can do. So only install what comes from a source you trust. The whole source code is in this repository.

## Good to know

- `voxy-patch-cache` saves time from the second start on, in a new instance sometimes only from the third.
- The folder `.cache/nimmerland-startup-booster` holds a changed copy of Voxy, whose license reserves all rights. Do not pass it on. Prism Launcher leaves `.cache` out when it exports an instance.
- If you export your instance for somebody else, the entry in the Java arguments goes along. The file has to be in it too, or the game does not start for them.
- Some builds of Java write `Sharing is only supported for boot loader classes because bootstrap classpath has been appended` into the log window. This is harmless.
- The unpacked files need up to 170 MB of memory during the start.
- With a version of Java newer than 21, every fix is off. With an older one, the game does not start.
- Not tested: macOS, Linux, launchers other than Prism Launcher, and other tools that speed up the start, such as Lazyyyyy or Nitro.

## More

[Troubleshooting](../docs/troubleshooting.md) · [All load times](../docs/load-times.md) · [For developers](MAINTAINING.md)
