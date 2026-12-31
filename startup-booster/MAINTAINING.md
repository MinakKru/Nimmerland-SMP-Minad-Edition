# Maintaining the Startup Booster

[Back to the guide for the whole repository](../AGENTS.md)

- [Its log](#its-log)
- [How it is built](#how-it-is-built)
- [The fixes, one by one](#the-fixes-one-by-one): [Roxy](#roxy), [Sinytra Connector](#sinytra-connector), [Mixin](#mixin), [NeoForge](#neoforge), [Java](#java), [Minecraft](#minecraft)
- [Tests](#tests)

## Its log

This is how `logs/nimmerland-startup-booster.log` looks when all is well (version 0.4.0, second start). The time at the start of each line is left out here:

```
Nimmerland SMP - Startup Booster 0.4.0
Switched on: module-linking, open-jars, roxy-scan, voxy-patch-cache, mixin-names
module-linking: changed java.lang.module.Resolver
open-jars: changed jdk.nio.zipfs.ZipFileSystem
voxy-patch-cache: changed net.rasanovum.roxy.loader.RoxyFabricModReader
roxy-scan: changed net.rasanovum.roxy.loader.RoxyDependencyLocator
voxy-patch-cache: used roxy-patched-voxy-528b867fd60f459eef0d.jar
roxy-scan: read 513 mod files, Roxy waited 415 ms for them
open-jars: changed org.sinytra.connector.locator.FabricModsDiscoverer
open-jars: unpacked 266 jars inside mods once and used them 300 times again
module-linking: 482 modules, 482 links added in 219 ms
mixin-names: changed org.spongepowered.asm.util.Bytecode
```

The first start after a change says `voxy-patch-cache: kept ...` instead of `used ...`. The numbers differ from pack to pack.

| Line | What it means | What to do |
|---|---|---|
| `In this version of Roxy, ... is not the tested one`, then `is off: this is not the tested version of Roxy` | Roxy has a new version | [Roxy](#roxy) |
| `... is off: found 1 places instead of 2 in ...` | the class exists, but its code has changed | the section for that class below |
| no line `changed` for a class | the class was never loaded: the mod is gone, or the class has another name | look for it in the new JAR |
| `left to Roxy`, `a file is left to Roxy`, `left to Java`, `voxy-patch-cache: not used` | something failed while it ran, and the original code did the work | the reason is in the same line |
| `voxy-patch-cache: could not keep the file` | the folder `.cache` cannot be written to | the start works, but the fix saves no time |
| `Every fix is off: they were made for Java 21` | the pack uses another Java | [Java](#java) |
| `Every fix is off: Nimmerland Start Boost, ...` | the former mod is still in the Java arguments | nothing: the player has to remove it |
| `open-jars: ... used them 0 times again` | nobody opens the jars inside mods a second time any more | the fix has lost its use, think about removing that part |
| there is no log | the entry in the Java arguments is missing, or the game started in a folder without `mods` | see [docs/install.md](../docs/install.md) |

## How it is built

| File | Task |
|---|---|
| `Agent` | Java calls `premain` before the game. It puts the whole JAR on the boot class path, because Java's own classes will call it. Nothing else of this mod may be loaded before that. |
| `Start` | Stops if there is no folder `mods`, if Java is not 21, or if the former mod is at work. Opens the ASM copy inside Java to this mod. |
| `Fixes` | The list of all changes. Gets each class while it loads and hands it to the right `Edit`. |
| `Edit` | One change to one class. It counts the places it has changed. If the count is not the expected one, the class stays as it is. |
| `RememberEdit` | An `Edit` that lets a static method keep its results. Used for Voxy's copy and for Mixin. |
| `TestedRoxy` | Compares all classes in `nimmerland-startup-booster.roxy.txt` with those of the running game, before one of Roxy's classes is changed. |
| `runtime/` | The code that the changed classes call. It is on the boot class path, so **it cannot see any class of NeoForge, of a mod or of a library**. That is why `RoxyScan` looks for `getFilePath` by its name and gets Roxy's method as a `MethodHandle`. |
| `runtime/Settings` | The names of the fixes. A new fix needs an entry here, in `StartupBoosterTest.ALL` and in the [README](README.md) of this mod. |

To remove a fix, take out its `Edit`, its class in `runtime`, its line in `Fixes` and in `Settings`, its tests, and its row in the README.

## The fixes, one by one

The statements about other projects are true for the versions in the [README](README.md) of this mod. After an update, bring them up to date here too.

### Roxy

Class files: `net/rasanovum/roxy/loader/`. Both fixes rely on more than the two methods they change, so they run only if every class in `src/main/resources/nimmerland-startup-booster.roxy.txt` is the tested one.

For a new version of Roxy, decompile the old and the new JAR (for example with [Vineflower](https://github.com/Vineflower/vineflower)) and compare `RoxyDependencyLocator`, `RoxyFabricModReader`, `RoxyMappings` and `RoxyBytecodeRemapper` in the package `loader`, `RoxyCompatConfig` in `compat`, and the classes with `Patch` in their names in `core`. Then answer these questions.

**`roxy-scan`** (`RoxyScanEdit`, `RoxyScan`). In 0.5.0, `scanMods` walks through all mod files and calls `collectProvided(mod, packages, modules)` for each, which calls `collectProvidedFromPath(path, packages, modules)`. That last method takes the time: it reads the table of contents of the file and unpacks the jars inside it (those in `META-INF/jarjar` or named in its `metadata.json`). The first `List.iterator()` in `scanMods` now starts Roxy's own `collectProvidedFromPath` for all files on up to six threads, each with two empty sets. The call in `collectProvided` takes the finished sets.

- Is `collectProvidedFromPath` still static, and does it depend on nothing but the path?
- Does it only add to the two sets, and never read or remove what is in them? Only then the order makes no difference.
- Is the first `List.iterator()` in `scanMods` still the one that walks through all mod files?
- Are files that start with `roxy-patched-voxy-` and `roxy-metadata-` still left out by Roxy? `RoxyScan.isRead` leaves them out too, to save work.

**`voxy-patch-cache`** (`RememberEdit`, `VoxyCache`). `patchJar(Path, JsonObject)` makes a changed copy of Voxy in the folder for temporary files. The copy is now kept in `.cache/nimmerland-startup-booster` and used again. The danger is a copy that is too old, so its name holds a checksum of everything that it can depend on.

- What can the result of `patchJar` depend on? In 0.5.0 it is: the JARs in `mods` (Voxy, Roxy itself, and whether some classes of other mods exist), `config/roxy-compat.json`, the game's libraries, and the system properties `roxy.neoformMappings` and `roxy.intermediaryMapping`. `VoxyCache.key` covers all of them. Look for anything new: search the decompiled classes for `System.getProperty`, `getenv`, `Class.forName`, `getResource`, `FMLPaths`, `ModList`, `Files.` and `RoxyCompatConfig`. Put what is missing into `VoxyCache.key`. Only what `patchJar` can reach counts: the rest of `RoxyFabricModReader`, `RoxyBytecodeRemapper`, `RoxyMappings`, `RoxyCompatConfig` and the `Patch` classes. Most of what you find is in `RoxyDependencyLocator` and has nothing to do with it.
- What does `RoxyMappings` read if none of the two properties is set? In 0.5.0 it is only what is inside Roxy's own JAR. For a property that is set, `VoxyCache.key` holds the path and not the content of the file. An older version, 0.4.2.1, looked into the Gradle folder in `user.home` first. If that comes back, the files there belong into the key.
- Does Roxy still know its own copy by the start of its name, `roxy-patched-voxy-`? The kept file has to begin with the same text.
- Does `patchJar` still have exactly one `return`, and is the path its only result?

If all answers are good for both fixes:

1. Put the new JAR of Roxy into the folder `libs/` (make it if it is missing) and take the old one out. There must be only one.
2. Make the list new, from this folder: `java src/test/java/nimmerland/startupbooster/RoxyList.java libs/roxy-....jar > src/main/resources/nimmerland-startup-booster.roxy.txt`. In PowerShell 5, `>` writes another encoding. Use a Bash shell or `cmd /c` there. The tool finds by itself which classes of Roxy run before the mods. If `java` is not found, use the full path of a Java 21, for example the one that your launcher has downloaded.
3. Compare the new list with the old one. If a class is new, read it too: can it change the answers above?
4. Run both tests.

One list holds one version. With an older Roxy, the two fixes are then off. Players with the older pack stay with the older release, so say in the table "Compatibility" of the README and in the changelog which one that is.

If the answers are good for one fix only, release that one and leave the other one out for now: remove its line in `Fixes`, its entries in `Settings` and `StartupBoosterTest.ALL`, and what `StartupBoosterTest.gameClasses` expects from it. Then follow the four steps. One list decides about both fixes, so never make it new while the other fix is still in and does not fit.

If the answers are bad, write the fix new for the new code. That happened from Roxy 0.4.2.1 to 0.5.0: before, Roxy asked four questions about each file (`containsVoxy` and others), and `roxy-scan` gave it shorter lists.

### Sinytra Connector

`ConnectorEdit`, part of `open-jars`. `FabricModsDiscoverer.isFabricModJar(Path)` opens every mod with `SecureJar.from(path)` and never closes it. The fix closes it before each `return`. It expects the jar in local variable 1 and three returns (four places with the opening). Check that nobody keeps the opened jar. `ZipAccess.close` does no harm if closing fails.

### Mixin

`mixin-names`: `org.spongepowered.asm.util.Bytecode.getOpcodeName(int)` gives the name of an instruction and searches for it each time. The results are kept in `OpcodeNames`. Check that the answer still depends on the number alone.

### NeoForge

- `Fixes.MOD_CONTAINER`: when `net/neoforged/fml/ModContainer` loads, all mods have been found, and `JarCache` lets go of the unpacked jars. If that class has another name, the log has no line `open-jars: unpacked ...`, and up to 170 MB stay in memory.
- Since 21.1.269, NeoForge unpacks the jars inside mods to the disk itself ([change 477](https://github.com/neoforged/FancyModLoader/pull/477)). `open-jars` is still useful, because other code opens them again: they were used 300 times again in the pack from 28 December 2026.

### Java

`module-linking` changes `java.lang.module.Resolver.makeGraph`, and `open-jars` changes `jdk.nio.zipfs.ZipFileSystem`. Both are code of Java 21 itself, so an update of the pack does not touch them. An update inside Java 21 can. For a newer Java:

- Read both classes in the source of that Java ([JDK 21 as a start](https://github.com/openjdk/jdk21u)). `ModuleLinkingEdit` and `ZipFileSystemEdit` describe in their comments which code they expect, with the numbers of the local variables.
- Check that the ASM copy `jdk.internal.org.objectweb.asm` is still there. Newer versions of Java replace it with another tool.
- Then change `Start.TESTED_JAVA` and the version of Java in the `build.gradle` of the main folder.

### Minecraft

This mod does not depend on the code of Minecraft itself. But a new version of it brings new versions of nearly everything above, so go through all sections.

## Tests

| Command | What it does |
|---|---|
| `./gradlew :startup-booster:build` | Makes the file and runs the first test. Small programs link 470 made-up modules and open, read and change jars in about 3,000 steps, once with the finished JAR and once without. Both have to give the same results. It also tests the settings file and the life of the kept copy of Voxy. |
| `./gradlew gameClassesTest` | The second test, with the real classes of Roxy, Connector and Mixin. It lets Roxy search a set of difficult mod files with and without the fix and compares what it finds and makes. It also changes one byte of Roxy and expects both fixes to be off. **It does not make a copy of Voxy,** only the game can show that. With a new version of Roxy, the tests of Roxy fail until the list and the fixes fit. Those of Connector and Mixin still have to pass. |

The versions of the game's libraries for the second test are in the `build.gradle` of this folder. After an update of NeoForge, set them to those that the game really uses. Prism Launcher lists them in `meta/net.neoforged/VERSION.json` in its own folder, and the version of the loader is also in the first lines of `logs/latest.log` (`--fml.fmlVersion`).

Both tests run without the game. They cannot show whether the game starts, so try the finished file in the game too:

- two starts until the title screen, one that makes the copy of Voxy and one that uses it
- open a world on the second start, and look at the far terrain that Voxy draws
- the log has a line `changed` for every fix
- compare the errors and warnings in `logs/latest.log` with those of a start without the mod

Things that are known and look like mistakes:

- If `config/roxy-compat.json` is missing, Roxy writes it during the first start. The second start then makes one more copy of Voxy, and the third is the first that uses it.
- Roxy 0.5.0 itself fails with a mod file inside another file (`hasForgifiedFabricLoaderNestedJar` calls `toFile()`), so the test leaves that case out of the full search.
