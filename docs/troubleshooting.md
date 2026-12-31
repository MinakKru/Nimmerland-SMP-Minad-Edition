# Troubleshooting

[Back to the main page](../README.md)

- [The game does not start](#the-game-does-not-start)
- [The start is not faster](#the-start-is-not-faster)
- [A log says that a fix is off](#a-log-says-that-a-fix-is-off)
- [Something looks wrong while playing, or the game crashes](#something-looks-wrong-while-playing-or-the-game-crashes)
- [Models are missing, or purple and black](#models-are-missing-or-purple-and-black)
- [Report a problem](#report-a-problem)

## The game does not start

**First remove `-javaagent:nimmerland-startup-booster.jar` from the Java arguments.** If the game then starts, it was the Startup Booster. The log window of the launcher shows the reason:

| Message | Reason |
|---|---|
| `Error opening zip file or JAR manifest missing` | The file is missing, damaged, in the wrong folder, or has another name. It has to be called exactly `nimmerland-startup-booster.jar` and lie next to the folder `mods`. A second download is often called `nimmerland-startup-booster (1).jar`. If Windows hides the ending `.jar`, do not add it a second time. |
| `Unable to add nimmerland-startup-booster.jar to system class path` | The path of the game folder has letters that the language setting of your Windows does not know, for example Japanese letters on an English Windows. Move the instance to another folder. |

**If it still does not start,** take `nimmerland-client-performance-patch.jar` out of the folder `mods` and try again.

If the game starts without one of the mods but not with it, and the table does not help, please [report it](#report-a-problem).

## The start is not faster

Open `logs/nimmerland-startup-booster.log`.

| What you see | What it means |
|---|---|
| There is no such file | The entry is missing in the Java arguments of this instance. An update of the modpack that makes a new instance does not bring it along. |
| A line with `is off` | [See below](#a-log-says-that-a-fix-is-off). |
| Lines with `changed` for `module-linking`, `open-jars`, `roxy-scan`, `voxy-patch-cache` and `mixin-names` | Everything works. The first start after a change to the mods is always a little slower. After an update, Windows Defender also checks every mod file once. |

To see whether the ModernFix setting for the start is active, look in `logs/latest.log` for lines with `mixin.perf.dynamic_resources`.

## A log says that a fix is off

| What you see | What it means |
|---|---|
| `... is off: not the tested version`, `... is off: this is not the tested version of Roxy`, or `... is off: found 1 places instead of 2` | A mod was updated, and that fix no longer fits. The game works without it. Look for a [newer version](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/releases/latest). If there is none, please [report it](#report-a-problem). |
| `... is off: ... is not installed` | The mod that this fix is for is not in your game. |
| `... is off after an error` | The fix had a problem and has stopped. The game goes on without it. Please [report it](#report-a-problem). |
| `Every fix is off: they were made for Java 21` | The instance uses another version of Java. Choose Java 21. |
| `Every fix is off: Nimmerland Start Boost, ...` | The former version of these mods is still there. [Remove it](install.md#coming-from-nimmerland-start-boost). |
| `Every fix is off, because config/... cannot be read` | There is a mistake in the settings file. Delete it, and the next start writes a new one. |
| Any other text after `is off` | Something that was not expected. The game works without the fix. Please [report it](#report-a-problem). |
| There is no `nimmerland-client-performance-patch.log` | The file is not in the folder `mods` of this instance. |

If a fix has no line with `changed` yet, that does not mean that it is off. The game loads many classes only when they are needed, for example those of the gacha machines.

## Something looks wrong while playing, or the game crashes

First find out whether it comes from the Client Performance Patch. Turn off all of its fixes: open `config/nimmerland-client-performance-patch.properties`, remove the `#` in front of this line, and restart the game:

```properties
all=false
```

- **The problem is gone:** please [report it](#report-a-problem). If you like, find out which fix it is: put the `#` back, and [turn off one fix](install.md#turn-off-a-single-fix) after the other.
- **The problem is still there:** it comes from something else. Put the `#` back. Also try it without the [recommended settings](install.md#recommended-settings).

The Startup Booster is rarely the reason, because its work is done when the title screen appears. If only the far terrain looks wrong, close the game and delete the folder `.cache/nimmerland-startup-booster`. The next start makes it again.

## Models are missing, or purple and black

Remove `-Dmodernfix.config.mixin.perf.dynamic_resources=true` from the Java arguments. This setting belongs to ModernFix and does not fit every mod.

## Report a problem

[Open an issue](https://github.com/MinakKru/Nimmerland-SMP-Minad-Edition/issues/new/choose), say what happens, and attach these files from the folder `logs`:

- `nimmerland-startup-booster.log` and `nimmerland-client-performance-patch.log`. Both are short and hold no player names and no addresses of servers.
- `latest.log`, if the game crashes or does not start. **It can hold your player name and the addresses of servers.** Remove them first if you do not want to show them.
- The text from the log window of the launcher, if the game does not start at all. The files in `logs` can still be from the start before. In Prism Launcher, select the instance and click **Edit**, then **Minecraft Log**. This text can hold your player name too.

Issues are public. If a file shows a folder with your own name in it, you can replace that too.

**A problem with the modpack itself?** These mods only add to it. If the problem is also there without them, it belongs to the [modpack](https://github.com/eslithquinn-ux/Nimmerland-Modpack).
