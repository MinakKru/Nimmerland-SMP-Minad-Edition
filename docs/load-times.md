# Load times

[Back to the main page](../README.md) · [Startup Booster](../startup-booster)

- [Results](#results)
- [Setups](#setups)
- [How it was measured](#how-it-was-measured)

## Results

Average of three starts for each setup:

| Setup | Find and link mods | Start Minecraft | Set up mods | Load models and textures | **Total** |
|---|---:|---:|---:|---:|---:|
| Default modpack | 28.8 s | 17.3 s | 17.6 s | 52.6 s | **116.3 s** |
| Startup Booster | 15.2 s | 16.0 s | 17.6 s | 51.2 s | **100.0 s** |
| Both mods + recommended settings | 14.4 s | 15.5 s | 16.4 s | 23.7 s | **70.1 s** |

Every single start, from launching the game to the title screen:

| Setup | Start 1 | Start 2 | Start 3 |
|---|---:|---:|---:|
| Default modpack | 121.1 s | 112.5 s | 115.4 s |
| Startup Booster | 109.8 s | 99.4 s | 90.7 s |
| Both mods + recommended settings | 70.8 s | 69.3 s | 70.1 s |

Things to know about these numbers:

- **What the Startup Booster does** happens in the first stage, which got about 14 seconds shorter. In the other stages, the differences between the first two setups are mostly chance.
- **The virus scanner.** In five starts, Windows Defender scanned the game right before the title screen, which took 6 to 7 seconds: all three of the default modpack, and starts 1 and 2 with the Startup Booster. In the other four it had not come by then. The numbers above include it. Without it, the averages are about 110, 96 and 70 seconds.
- **The Client Performance Patch alone** does not change the start. With it, the title screen came after 116 seconds on average (123.7 / 114.5 / 108.8).
- **Other computers.** The times depend a lot on the processor, the disk and the virus scanner. The difference between the setups says more than the seconds.

## Setups

| Setup | Mods added to the modpack | Java arguments added |
|---|---|---|
| Default modpack | none | none |
| Startup Booster | Startup Booster | `-javaagent:nimmerland-startup-booster.jar` |
| Both mods + recommended settings | Startup Booster and Client Performance Patch | the whole line from the [main page](../README.md#install), with both ModernFix settings and `-XX:ReservedCodeCacheSize=512m` |

## How it was measured

- **Modpack:** Nimmerland SMP as it was after the update from 28 December 2026, with more than 450 mods, Minecraft 1.21.1, NeoForge 21.1.269 and Java 21. Two mods were off in all setups, so that nobody sees the tests: Nimmerland Welcome Back and CraftPresence, which tells Discord what you play.
- **Mods of this collection:** version 0.4.0.
- **PC:** one Windows 11 PC with an Intel Core i7-10750H, an NVIDIA GeForce RTX 2070 Super and 16 GB of memory, 8 GB of it for the game. No other demanding program was running.
- **Order:** the setups took turns, so that a slow moment of the PC does not hit only one of them. One start for each set of mods came first and does not count.
- **Time:** the line `Game took ... seconds to start` that ModernFix writes into `logs/latest.log`. The stages come from the times of other lines in that log.

| Stage | Ends with this line in the log |
|---|---|
| Find and link mods | `Launching target 'forgeclient'` |
| Start Minecraft | `Backend library: LWJGL ...` |
| Set up mods | `Reloading ResourceManager: ...` |
| Load models and textures | `Game took ... seconds to start` |

The values are in [load-times.csv](load-times.csv), and [graphs.py](graphs.py) draws the graphs from them.
