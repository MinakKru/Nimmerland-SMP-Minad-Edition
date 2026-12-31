# Maintaining this repository

For everyone who works on it, people and AI assistants alike. The [README](README.md) and the pages in [docs](docs) are for players.

The usual reason to be here: the Nimmerland SMP modpack got an update, and somebody wants to know whether these mods still fit. Begin with [After an update of the modpack](#after-an-update-of-the-modpack).

## In short

- This is a collection of independent mods for one modpack, [Nimmerland SMP](https://github.com/eslithquinn-ux/Nimmerland-Modpack). The modpack belongs to somebody else and does not contain these mods. So nobody else takes care of them when it changes.
- Players download them as an option. The server does not need them.
- The two mods of today only save work. They must never change what the game or another mod shows or does.
- Their code is made for exact versions of other mods. Where the code is not the expected one, the fix switches itself off and says so in the log of the mod.

## Where things are

| Place | What it is |
|---|---|
| [startup-booster](startup-booster) | A Java agent: Java loads it before the game. It changes a few classes in memory while they load, for a faster start. [MAINTAINING.md](startup-booster/MAINTAINING.md) explains the code and every fix |
| [client-performance-patch](client-performance-patch) | A normal mod for NeoForge, made with Mixin, with the fixes for playing. [MAINTAINING.md](client-performance-patch/MAINTAINING.md) explains the code and every fix |
| [shared/src](shared/src) | The log and the settings file. Each mod is built with its own copy of them, because it also has to work without the other |
| [docs](docs) | For players: how to install, how to solve problems, all measurements. [graphs.py](docs/graphs.py) draws the graphs. [measuring.md](docs/measuring.md) is for you: how to measure a change, and what was tried without success |
| `gradle.properties` | The version. All mods have the same one and are released together |

Each mod has the same name everywhere: `nimmerland-startup-booster` is the name of the JAR, of the log in `logs/`, of the settings in `config/`, of the folder in `.cache/`, and of its switches in the Java arguments. The same goes for `nimmerland-client-performance-patch`.

## Rules

1. **The game must always start.** Every change is checked before it is used, and every failure leads back to the original code. Keep it that way in new code: catch `Throwable`, write one line to the log, go on without the fix.
2. **Never make a check pass without reading the new code.** The number of places in an `Edit`, the list in `nimmerland-startup-booster.roxy.txt` and the fingerprints in `nimmerland_client_performance_patch.fixes.json` are there to stop a fix when the code around it has changed. Change them only after you know that the fix is still right.
3. **The names of the files stay,** without a version. The players' Java argument names one of them, and the game does not start if that file is missing. The download links name both.
4. **The names of the fixes stay.** They are the switches in the players' settings files.
5. **No library and no internet access.** The Startup Booster uses the copy of ASM inside Java. The Client Performance Patch uses what NeoForge brings along: Mixin and MixinExtras.
6. **Do not commit or upload:** other people's JARs (the folders `libs/` are ignored, and the Gradle wrapper is the only exception), decompiled code, the kept copy of Voxy from `.cache/nimmerland-startup-booster` (its license reserves all rights), and logs of the game (they hold player names and addresses of servers).
7. **Publishing is up to the owner of the repository.** Prepare everything, show it, and ask before you push, make a release or answer an issue.
8. The texts are in plain English, for players who may not know Java. The front page stays short: what there is, what it brings, how to install it. Details belong on the page of the mod or into `docs/`.
9. **A number always says which setup it belongs to,** and only numbers that were measured are written down.

## After an update of the modpack

### 1. Look whether anything is wrong

You need the updated pack in a launcher, best in a copy of the instance, with both mods installed as [docs/install.md](docs/install.md) says. Start the game until the title screen, close it, and start it once more. Open a world, meet a few Pokémon, and look at a gacha machine. Then read the two logs in the folder `logs`:

- `nimmerland-startup-booster.log`: [how it looks when all is well, and what each line means](startup-booster/MAINTAINING.md#its-log)
- `nimmerland-client-performance-patch.log`: [the same for the other mod](client-performance-patch/MAINTAINING.md#its-log)

Each is written new at every start. **The words to look for are `is off`, `left to`, `not used` and `could not`.** Also look into `latest.log` for errors that are not there without the mods.

### 2. If nothing is wrong

No new release is needed. If you have really tried the new versions, bring the table "Compatibility" in the README and everything under "Made for" on the page of each mod up to date. That is one row at the top and one column in the table of the fixes.

### 3. If something is off

The log names the fix and the class that has changed. Go to that fix in the `MAINTAINING.md` of the mod: it says what the fix relies on, as questions about the new code. Work on one fix at a time. A fix that no longer fits may stay off for a while: the game works without it. Release what works.

If a fix has become useless because the other mod is fast by itself now, remove it.

### 4. Check the recommended settings

The pages recommend three settings that belong to ModernFix and to Java. Start once with the long line from [docs/install.md](docs/install.md) and look into `logs/latest.log`:

- ModernFix names each option that was changed, with `mixin.perf.dynamic_resources` and `mixin.perf.lazy_search_tree_registry` in the line. If they are missing there, ModernFix has renamed or removed the option. All options and their defaults are in `config/modernfix-mixins.properties`.
- Open a world and look at blocks and items. Missing or purple and black models mean that `dynamic_resources` does not fit a mod. Then take it out of the pages.
- If the pack sets one of them itself by now, take it out of the pages too.

## Build and tests

You need Java 21. Gradle comes with the wrapper (`./gradlew`, on Windows `gradlew.bat`), which downloads Gradle 8.12.1 and NeoForge the first time.

**First put a few JARs of other mods into place,** because the code is compiled and tested against them. They come from the pack's folder `mods`:

| Folder | JARs |
|---|---|
| `client-performance-patch/libs` | Cobblemon, CobbleGacha Expanded, ModernFix, Nimmermore, Soft Imprints, and Sodium. For Sodium, take the JAR `net.caffeinemc.sodium-neoforge-…-mod.jar` out of the folder `META-INF/jarjar` inside its JAR |
| `startup-booster/libs` | Roxy and Connector, only for `gameClassesTest` |

The Client Performance Patch is compiled against NeoForge 21.1.265, a little older than the one in the pack. That does no harm: it uses only four classes of NeoForge itself, and Minecraft is the same. The number is in its `build.gradle`.

| Command | What it does |
|---|---|
| `./gradlew build` | Makes both files and runs their tests: `startup-booster/build/libs/nimmerland-startup-booster.jar` and `client-performance-patch/build/libs/nimmerland-client-performance-patch.jar` |
| `./gradlew gameClassesTest` | Tests the Startup Booster with the real classes of Roxy, Connector and Mixin |

What these tests cover, and what only the game can show, is in the `MAINTAINING.md` of each mod. The same sources always give the same files, byte for byte. A changed line number in a source file changes them too.

## A new mod for this collection

1. Give it a folder of its own next to the others, and add it to `settings.gradle`. It gets the version and the shared code by itself.
2. Name it `nimmerland-…` in the same way as the others.
3. Add a `README.md` for players and a `MAINTAINING.md`, in the same order as in the other folders.
4. Add it to the README (the table "The mods", "Install" and "Compatibility"), to [docs/install.md](docs/install.md) and [docs/troubleshooting.md](docs/troubleshooting.md), to the form for problems in `.github/ISSUE_TEMPLATE`, to the changelog, and to the table "Where things are" above.

## Release

1. Set `version` in `gradle.properties`. New mods or a new version of Roxy or NeoForge raise the second number, a few more fixes only the last one.
2. Bring the pages up to date: the table "Compatibility", "Made for" on the page of each mod, and the numbers if you have measured them. Never write a version or a number that was not tried.
3. Add an entry to [CHANGELOG.md](CHANGELOG.md). Say which mods have changed.
4. Bring this file and the two `MAINTAINING.md` up to date: the examples of the logs, the versions, and what you had to find out yourself.
5. Run all tests, and try both files in the game.
6. Search all files for paths of your own computer, names and addresses.
7. Ask the owner. After the yes: commit, push `main`, and make one release with the tag `v0.0.0` (with the real numbers) and the title `Mina'd Edition 0.0.0`. Attach the tested files of all mods under their exact names, also of those that have not changed. The links on the pages lead to the newest release, so it has to hold everything.
8. Download the files from the release and compare their checksums with those you have tested.
