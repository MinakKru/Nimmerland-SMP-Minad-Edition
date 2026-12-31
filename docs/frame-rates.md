# Frames per second

[Back to the main page](../README.md) · [Client Performance Patch](../client-performance-patch)

- [Results](#results)
- [Two fixes by themselves](#two-fixes-by-themselves)
- [Setups](#setups)
- [How it was measured](#how-it-was-measured)

## Results

Frames per second, average of three runs for each setup, and how long the game stood still. The single runs are in brackets:

| | Default modpack | Client Performance Patch | Both mods + recommended settings |
|---|---:|---:|---:|
| First 15 seconds in a world | **14** (13 / 14 / 14) | **18** (16 / 19 / 18) | **21** (20 / 24 / 19) |
| Looking around | **29** (26 / 30 / 30) | **37** (31 / 39 / 40) | **40** (36 / 44 / 39) |
| Flying | **55** (55 / 54 / 56) | **65** (62 / 66 / 67) | **73** (74 / 73 / 72) |
| 60 Pokémon around you | **25** (24 / 25 / 27) | **43** (41 / 44 / 44) | **43** (42 / 45 / 43) |
| Standstills in the whole tour | **7.8 s** (8.1 / 7.3 / 8.1) | **5.4 s** (6.3 / 5.1 / 4.9) | **4.9 s** (4.6 / 4.3 / 5.9) |

Things to know about these numbers:

- **Standstills** are all frames that took longer than 0.1 seconds, added up over the whole tour of 88 seconds. You notice them as stutters.
- **No two runs are the same.** But in all four places, every run with the Client Performance Patch was faster than every run of the default modpack, and it stood still for less time.
- **The recommended settings** made a clear difference in the first 15 seconds and while flying. While looking around, the runs with and without them overlap, and among the Pokémon there is no difference.
- **Other computers.** The frame rate depends a lot on the processor, the graphics card and the view distance. The difference between the setups says more than the numbers.

## Two fixes by themselves

Two of the fixes were measured alone in longer runs, two for each number, with only their switches changed. That was with version 0.3.1 of Nimmerland Start Boost, where these two fixes came from. They have not changed since.

| | Without the fix | With the fix |
|---|---:|---:|
| `moving-pictures`: standstills between 100 and 200 seconds after joining a world | **3.0 s** (3.5 / 2.4) | **0.0 s** (0.0 / 0.0) |
| `footprint-ground`: frames per second among 60 Pokémon on planks | **44** (45 / 44) | **48** (48 / 48) |

- The freeze that `moving-pictures` ends comes 2 to 3 minutes after joining, so the tour of 88 seconds never has it. It was only seen on this one PC. With a graphics card that is not from NVIDIA, the fix does nothing.
- Three longer runs with version 0.4.0 showed the same. With the Startup Booster only, the game stood still for 2.3 seconds about 147 seconds after joining. In two runs with both mods and the recommended settings, that did not happen.
- With the shader pack Complementary Reimagined the freeze came too, and the fix ended it there as well (one run each).
- On snow, where the Pokémon do leave footprints, `footprint-ground` changes nothing. In four other runs it was 38 frames per second with and without it, standstills not counted.
- In each run, `footprint-ground` was on eight times and off eight times, for 12 seconds each. One run began with it and the other one without it, because the frame rate rises the longer you stay.
- The PC, the modpack and the settings were the same as below, with all fixes and the recommended settings. One mod was added, Just Enough Threads.

## Setups

These are the setups of the first table.

| Setup | Mods added to the modpack | Java arguments added |
|---|---|---|
| Default modpack | none | none |
| Client Performance Patch | Client Performance Patch | none |
| Both mods + recommended settings | Startup Booster and Client Performance Patch | the whole line from the [main page](../README.md#install), with both ModernFix settings and `-XX:ReservedCodeCacheSize=512m` |

## How it was measured

A small test mod plays the same 88 seconds in the same world every time:

| Part | What happens | Length |
|---|---|---:|
| First 15 seconds in a world | The player floats above a base with chests, machines, gacha machines and furniture, while the game is still loading things. | 15 s |
| Looking around | The player turns around once. | 10 s |
| Flying | A straight flight over 400 blocks of land. | 20 s |
| 60 Pokémon around you | 60 Pokémon of 20 species walk around at the base, and the player turns around slowly. | 32 s |

In the other 11 seconds the player goes back to the base and opens the inventory once. They are not in the table.

- **Modpack:** Nimmerland SMP as it was after the update from 28 December 2026, with more than 450 mods, Minecraft 1.21.1, NeoForge 21.1.269 and Java 21. Two mods were off in all setups, so that nobody sees the tests: Nimmerland Welcome Back and CraftPresence, which tells Discord what you play.
- **Mods of this collection:** version 0.4.0.
- **PC:** one Windows 11 PC with an Intel Core i7-10750H, an NVIDIA GeForce RTX 2070 Super and 16 GB of memory, 8 GB of it for the game. No other demanding program was running.
- **Order:** the setups took turns, so that a slow moment of the PC does not hit only one of them. One run for each set of mods came first and does not count, because CobbleDex draws its pictures again after a change to the mods.
- **Settings:** a window of 1920 × 1080, a view distance and simulation distance of 8 chunks (a new instance of the modpack starts with 12), no limit for the frame rate, and no shader pack.

What none of these numbers show: a server with other players, and other graphics cards. Frames per second with a shader pack were not measured either.

The values are in [frame-rates.csv](frame-rates.csv), and [graphs.py](graphs.py) draws the graph from them.
