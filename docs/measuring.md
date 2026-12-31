# Measuring a change

[Back to the guide for the whole repository](../AGENTS.md)

## Load times

The graphs of the load times come from [load-times.csv](load-times.csv). To measure again, for example for a new version of the pack:

1. Take a copy of the instance and start it until the title screen, without other programs at work. Do it at least three times for each setup: the pack as it is, with the Startup Booster, and with both mods and all recommended settings. Change the order of the setups, so that a slow moment of the PC does not hit only one of them.
2. After each start, `python docs/graphs.py read logs/latest.log` prints the seconds of the four stages. Put them into `docs/load-times.csv`. It uses four lines of the log, which are at the top of the script. ModernFix writes the last one, `Game took ... seconds to start`.
3. `python docs/graphs.py draw` draws the graphs again, for the light and the dark theme of GitHub. `python docs/graphs.py table` prints the tables for [load-times.md](load-times.md) and [frame-rates.md](frame-rates.md).
4. Bring the numbers in the texts and in the `alt` texts of the graphs up to date, on the front page and on the page of the mod.

The Startup Booster keeps a copy of Voxy that depends on the files in `mods`. So a start after a change in that folder is slower than usual and does not count. That also goes for changing between two setups with other mods: start twice then, or keep a copy of `.cache/nimmerland-startup-booster` for each setup.

## Frames per second

The graph comes from [frame-rates.csv](frame-rates.csv), and `docs/graphs.py` draws it together with the others. A test mod played the same tour through the same world in every run. [frame-rates.md](frame-rates.md) describes the tour. The test mod is not part of this repository. Any other way is as good if it repeats every step exactly, in a fresh copy of the same world, with the same window size and settings. The starts of these runs can be used for the load times too.

## Worth knowing

- Never mix setups: say with every number which settings were on. Do not write a number that is not in a CSV file or measured in another way that you describe.
- Starts of the same setup can differ by several seconds. Frames per second differ even more, above all in the first minute in a world. So never judge by one run.
- **Do not count the first start** after a change to the mods or after an update of Windows Defender. It then checks every file once, which took 8 s in one measurement.
- Windows Defender scans the running game once per start, for 6 to 7 seconds. In some starts that is before the title screen, in others after it. In `logs/latest.log` it shows as a pause.
- To see where the time goes, record a start with Java's own recorder: `-XX:StartFlightRecording=filename=start.jfr` as a second Java argument, then `jfr view hot-methods start.jfr`.

## Tried and left out

So that nobody has to try it again:

| Idea | Result |
|---|---|
| `ConnectorLoaderService$1.updateModuleReads` takes 5 s of the start | It loads the first class of the game, and with it Mixin prepares all mixins of all mods (4.1 s). That work is needed. |
| An archive of loaded classes (`-XX:ArchiveClassesAtExit`) | 7 to 10 s less, but not in every pair of starts. It takes about 9 minutes to make, needs 467 MB, and has to be made again after every update. |
| More threads for Java's compiler (`-XX:CICompilerCount=6` and `8`) | No gain. |
| Read pictures from the resource packs without a temporary file | No measurable gain. |
| Sort the worn items of a player only once per frame, and check the radar of Cobblemon less often | No measurable gain. |
| Let Sable go through the layers of a moving build only once | No measurable gain, and it was never tried with a build that moves. |
| Keep CobbleDex from reading its data twice after joining | No measurable gain. |
| Load the classes that a world needs already at the title screen, in the background | No measurable gain in the first seconds in a world. |
