# Nimmerland SMP - Client Performance Patch

[Back to the main page](../README.md)

**The game runs smoother.** This mod gives you more frames per second in the Nimmerland SMP modpack, most of all with many Pokémon around you, and it removes some freezes.

| | |
|---|---|
| **Download** | [nimmerland-client-performance-patch.jar](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest/download/nimmerland-client-performance-patch.jar) |
| **Where it goes** | into the folder `mods`, like any other mod. [Step by step](../docs/install.md#client-performance-patch) |
| **Who needs it** | only players, not the server |
| **Made for** | the modpack since 28 December 2026: Minecraft 1.21.1, NeoForge 21.1.269 |
| **Optional** | two of the [recommended settings](../docs/install.md#recommended-settings) for the Java arguments go with this mod |

## What it brings

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="../docs/images/frame-rates-dark.svg">
  <img src="../docs/images/frame-rates-light.svg" alt="Frames per second with the default modpack, with the Client Performance Patch, and with both mods and the recommended settings. First 15 seconds in a world: 14, 18 and 21. Looking around: 29, 37 and 40. Flying: 55, 65 and 73. 60 Pokémon around you: 25, 43 and 43.">
</picture>

With 60 Pokémon around you, this mod alone brings **43 frames per second instead of 25**. In the other parts of the test it brings 17 to 29 percent more. The [recommended settings](../docs/install.md#recommended-settings) help once more while flying and right after joining a world, but not among the Pokémon.

**No more freeze after joining a world.** On the test PC, the game stood still once in every session, for 2 to 4 seconds, 2 to 3 minutes after joining. With this fix it did not. The fix is for graphics cards from NVIDIA. It was measured by itself, with version 0.3.1 of Nimmerland Start Boost, where it comes from. [More](../docs/frame-rates.md#two-fixes-by-themselves)

<sub>The graph was measured with version 0.4.0 and the modpack from 28 December 2026 on one Windows 11 PC with an NVIDIA graphics card, in singleplayer, three runs for each setup. Your numbers will differ. [All measurements](../docs/frame-rates.md)</sub>

## What it does

| Fix | Made for | What was slow, and what changes |
|---|---|---|
| **Pokémon** | | |
| `cobblemon-looks` | Cobblemon 1.8.4 | For every Pokémon in every frame, Cobblemon went through all looks of the species several times, such as shiny, forms and outfits. Now it remembers which of them the Pokémon has, until that changes. |
| `cobblemon-parts` | Cobblemon 1.8.4 | A formula decides whether a part of a model is seen. Nearly always it is just "true". Such a formula no longer starts the formula engine. |
| `cobblemon-calculations` | Cobblemon 1.8.4 | The formulas behind the animations made new objects for every number. Now a formula that is used often is taken apart once and then worked out with plain numbers. |
| **Footprints** | | |
| `footprint-boxes` | Soft Imprints 2.8.0, Nimmermore 0.5.0-alpha | About 20 times a second, every face of every creature nearby was measured, in case it leaves a footprint. Now only the parts are noted, and they are measured when there is a footprint. |
| `footprint-cells` | Soft Imprints 2.8.0 | For every small spot of a footprint, the whole creature was searched again. Now only the parts above that spot are. |
| `footprint-settings` | Soft Imprints 2.8.0 | The mod searched for its own settings several times per creature and frame. Now it knows where they are. A changed setting still works at once. |
| `footprint-ground` | Soft Imprints 2.8.0 | Only sand and snow take footprints, but the mod looked at the ground last. Before that, it had measured every creature again and worked out the shape of its feet for every step. Now it looks at the ground first. Far from sand and snow, creatures are only measured once or twice a second. |
| `own-footprints` | Soft Imprints 2.8.0 | In first person, you were drawn a second time out of sight about 20 times a second, to measure your feet. Now this happens only twice a second when you have stood still for a few seconds, and only every few seconds while you fly or fall. No footprint can come from it then. |
| **Blocks and pictures** | | |
| `gacha-drawing` | CobbleGacha Expanded 4.3 (Nimm-v5), Sodium 0.8.15 | A gacha machine has up to 11,000 corners, and each one was collected from several objects in every frame. Now they come from flat lists. With a shader pack, the machines are drawn as before. |
| `built-models` | ModernFix 5.29.1 with [`dynamic_resources`](../docs/install.md#recommended-settings) | That setting makes models only when they are needed, but it forgot many of them right away, such as those of Poké Balls, and made them again for every frame. Now a model stays for about a minute after its last use. Without the setting, this fix has nothing to do. |
| `moving-pictures` | Minecraft 1.21.1, graphics cards from NVIDIA | The pictures of animated blocks, such as water, are sent to the graphics card again and again. With the many blocks of this pack, the driver got very slow at it once in every session, 2 to 3 minutes after joining a world, and the game stood still for 2 to 4 seconds. That was seen with a GeForce RTX 2070 Super. Now the card fetches these pictures from a buffer. With other graphics cards, this fix does nothing. |
| **In the background** | | |
| `voxy-stop` | Voxy 0.2.16-beta with Roxy 0.5.0 | When you leave a world or reload the resource packs, Voxy tells one of its threads to end, wakes it once and waits for it. If the thread misses that one call, the game waits forever. That is rare: it was seen once in 43 reloads. Now the thread is woken until it has ended. |
| `light-compile` | Java 21 | Java translates busy code a second time, with much more effort. A few very long methods of Xaero's World Map and CobbleDex kept it busy for a good part of the first minute in a world, and all other code had to wait. They now stay with the quick translation. |

Every fix can be turned off in `config/nimmerland-client-performance-patch.properties`. [How](../docs/install.md#turn-off-a-single-fix)

## How it works

The mod changes a few classes of the game and of other mods in memory while Java loads them, with Mixin, as many mods do. It changes no file of a mod and no world, and it does not use the internet.

Before each change it compares the code with the version that the fix was made for. If a mod was updated and its code is different now, that fix turns itself off, and the original code runs. What the game shows and does stays the same, with one small exception that is named below.

## Good to know

- The game lists it among the mods as "Nimmerland SMP - Client Performance Patch". The staff of a server can have tools that show the mods of a player. There it is called `nimmerland_client_performance_patch`. If a server only allows certain mods, ask its staff first.
- One small difference is known. If a creature was out of sight for a few seconds and then comes to sand or snow, its first footprints there can have a slightly older shape or be missing.
- Only `moving-pictures` depends on the maker of the graphics card. The other fixes save work for the processor.
- CobbleDex draws its pictures of all Pokémon again when the list of mods changes, so also once after you install this mod. That goes on in the background during your first minutes in a world.
- With any version of Minecraft other than 1.21.1, every fix is off.
- Not tested: a server with other players, graphics cards that are not from NVIDIA, macOS and Linux, and shader packs other than Complementary Reimagined r5.9.3.

## More

[Troubleshooting](../docs/troubleshooting.md) · [All frame rates](../docs/frame-rates.md) · [For developers](MAINTAINING.md)
