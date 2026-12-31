# Install, update and remove

[Back to the main page](../README.md)

- [Before you begin](#before-you-begin)
- [Client Performance Patch](#client-performance-patch)
- [Startup Booster](#startup-booster)
- [Recommended settings](#recommended-settings)
- [Check that they work](#check-that-they-work)
- [Update](#update)
- [Turn off a single fix](#turn-off-a-single-fix)
- [Remove](#remove)
- [Coming from Nimmerland Start Boost](#coming-from-nimmerland-start-boost)

## Before you begin

You need the [Nimmerland SMP modpack](https://github.com/eslithquinn-ux/Nimmerland-Modpack), ready to play. **Close the game** before you change anything.

Both mods go into the **game folder**. That is the folder with `mods`, `config` and `logs` in it. In Prism Launcher, select the Nimmerland instance, click **Folder**, and open `minecraft` (or `.minecraft`).

```
minecraft                                         the game folder
├── mods
│   └── nimmerland-client-performance-patch.jar   inside the folder mods
└── nimmerland-startup-booster.jar                next to the folder mods
```

You can install one of them or both. Neither needs the other.

Your browser may ask whether you want to keep the files, as it does with every `.jar`. Do not open them. They only have to lie in the right folder.

## Client Performance Patch

1. Download **[nimmerland-client-performance-patch.jar](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest/download/nimmerland-client-performance-patch.jar)**.
2. Put it into the folder `mods`.

It is a normal mod, so that is all.

## Startup Booster

This one has to be at work before the game looks for its mods. So it does not go into the folder `mods`, and Java has to be told about it.

1. Download **[nimmerland-startup-booster.jar](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest/download/nimmerland-startup-booster.jar)**.
2. Put it into the game folder, **next to** the folder `mods`, not inside it.
3. Open the **Java arguments** of the instance. In Prism Launcher, select the instance, click **Edit**, then **Settings**, then the tab **Java**, and tick **Java Arguments** if it is not ticked.
4. Add one of these lines at the end. If there is something in the field already, put a space in between.

   With all [recommended settings](#recommended-settings):

   ```
   -javaagent:nimmerland-startup-booster.jar -Dmodernfix.config.mixin.perf.dynamic_resources=true -Dmodernfix.config.mixin.perf.lazy_search_tree_registry=false -XX:ReservedCodeCacheSize=512m
   ```

   Without the recommended settings:

   ```
   -javaagent:nimmerland-startup-booster.jar
   ```
5. Close the window. Prism Launcher then saves the change by itself.

> [!IMPORTANT]
> With this line, the game only starts if the file is there. **To remove the Startup Booster, take out the line first and then the file.**

Good to know about Prism Launcher:

- Once **Java Arguments** is ticked, this instance no longer uses the Java arguments from the general settings of Prism Launcher. If you have any there, copy them over first.
- Add the line only to this instance, not to the general settings. Otherwise your other instances will not start.
- The button **Test Settings** now reports an error, because Prism runs that test in another folder. The game starts anyway.

**Another launcher?** Every launcher has a field for Java arguments or JVM arguments, but only Prism Launcher was tried. If the game does not start with the short entry, write the full path. It needs quotation marks if there is a space in it. Write `/` in the path and not `\`, because some launchers remove the `\`:

```
"-javaagent:C:/My Games/Nimmerland/nimmerland-startup-booster.jar"
```

## Recommended settings

These three settings belong to Java and to ModernFix, which is already in the modpack. They go into the Java arguments too. Each one works on its own, also without these mods, and none of them is required.

| Setting | Goes with | Effect | Good to know |
|---|---|---|---|
| `-Dmodernfix.config.mixin.perf.dynamic_resources=true` | Startup Booster | Loads models when they are first needed, not all at the start. This saves the most time of all. | Best together with the Client Performance Patch. Without it, ModernFix makes some models, such as those of Poké Balls, again for every frame. The setting is off by default in ModernFix, because it does not fit every mod. If models are missing or purple and black, remove it. |
| `-Dmodernfix.config.mixin.perf.lazy_search_tree_registry=false` | Client Performance Patch | Prevents a freeze of more than a second at the first search in the recipe book. | |
| `-XX:ReservedCodeCacheSize=512m` | Client Performance Patch | Gives Java more room for compiled code, which avoids some short stutters. | This is not the memory of the game. |

If you use only the Client Performance Patch, the line for its two settings is:

```
-Dmodernfix.config.mixin.perf.lazy_search_tree_registry=false -XX:ReservedCodeCacheSize=512m
```

**One more, if you like:** in `config/xaero/lib/common.cfg`, set `allow_internet_access = false`. Xaero's maps then no longer wait for the internet at the start, but they also no longer tell you about updates. This was not used for the graphs.

## Check that they work

Start the game, and then look into the folder `logs`. Each mod writes a short file that a normal text editor can open:

| Mod | File |
|---|---|
| Startup Booster | `logs/nimmerland-startup-booster.log` |
| Client Performance Patch | `logs/nimmerland-client-performance-patch.log` |

The second line lists every fix that is switched on. If a line says `is off`, or if there is no such file, see [Troubleshooting](troubleshooting.md).

The first start after a change to the mods is always a little slower.

## Update

Close the game and replace the files with the [newest ones](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest). They always have the same names, so the line in the Java arguments stays as it is. Your settings stay too. The first line of each log shows which version you have.

**After an update of the modpack,** you have a new instance next to the old one. Install both mods there again.

## Turn off a single fix

The first start writes a settings file for each mod. It explains every fix in one line:

| Mod | File |
|---|---|
| Startup Booster | `config/nimmerland-startup-booster.properties` |
| Client Performance Patch | `config/nimmerland-client-performance-patch.properties` |

Remove the `#` in front of a switch and restart the game:

```properties
gacha-drawing=false
```

`all=false` turns off every fix of that mod.

## Remove

**Client Performance Patch:** delete `nimmerland-client-performance-patch.jar` from the folder `mods`.

**Startup Booster:** first remove `-javaagent:nimmerland-startup-booster.jar` from the Java arguments, and then delete the file.

If you like, also delete what they have written: the two settings files, the two logs, and the folders `.cache/nimmerland-startup-booster` and `.cache/nimmerland-client-performance-patch`. The recommended settings can stay in the Java arguments. If you remove only the Client Performance Patch, better take out `-Dmodernfix.config.mixin.perf.dynamic_resources=true` too, for the reason in the [table above](#recommended-settings).

## Coming from Nimmerland Start Boost

Start Boost was one file for both jobs. It has been divided into these two mods, with the same fixes and the same recommended settings. To change over, close the game, and then:

1. Put both new files into their places, as shown at the top of this page.
2. In the Java arguments, change `-javaagent:nimmerland-start-boost.jar` to `-javaagent:nimmerland-startup-booster.jar`. The rest of the line stays.
3. Delete `nimmerland-start-boost.jar`.
4. If you had turned off a fix, turn it off again in the new settings files. The names of the fixes are the same.
5. If you like, also delete `config/nimmerland_start_boost.properties`, `logs/nimmerland-start-boost.log` and the folder `.cache/nimmerland-start-boost`.

As long as the old file is still at work, the new mods stay off, so that nothing is done twice. Their logs then say so.
