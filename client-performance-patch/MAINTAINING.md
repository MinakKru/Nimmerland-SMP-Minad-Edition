# Maintaining the Client Performance Patch

[Back to the guide for the whole repository](../AGENTS.md)

- [Its log](#its-log)
- [How it is built](#how-it-is-built)
- [When a mod has changed](#when-a-mod-has-changed)
- [The fixes, one by one](#the-fixes-one-by-one): [Cobblemon](#cobblemon), [Soft Imprints](#soft-imprints), [CobbleGacha](#cobblegacha), [ModernFix](#modernfix), [Voxy](#voxy), [Minecraft](#minecraft), [Java](#java)
- [Tests](#tests)

## Its log

This is how `logs/nimmerland-client-performance-patch.log` looks when all is well (version 0.4.0, after a few minutes in a world). The time at the start of each line is left out here:

```
Nimmerland SMP - Client Performance Patch 0.4.0
Switched on: cobblemon-looks, cobblemon-parts, cobblemon-calculations, footprint-boxes, footprint-cells, footprint-settings, footprint-ground, own-footprints, gacha-drawing, built-models, voxy-stop, moving-pictures, light-compile
light-compile: 6 very long methods are only compiled the quick way
moving-pictures: changed net.minecraft.client.renderer.texture.TextureAtlas
cobblemon-looks: changed com.cobblemon.mod.common.client.render.models.blockbench.PosableState
moving-pictures: changed com.mojang.blaze3d.platform.NativeImage
built-models: changed net.minecraft.client.resources.model.ModelBakery
gacha-drawing: changed com.cobbleserverutils.machine.client.MachineRenderer
footprint-ground: changed com.nine.softimprints.core.contact.model.ModelContactSnapshotCache
cobblemon-calculations: changed com.cobblemon.mod.common.util.MoLangExtensionsKt
cobblemon-calculations: changed com.bedrockk.molang.StringHolder
footprint-boxes: changed net.minecraft.client.model.geom.ModelPart$Cube
cobblemon-parts: changed com.cobblemon.mod.common.client.render.models.blockbench.pose.ModelPartTransformation
cobblemon-looks: changed com.cobblemon.mod.common.client.render.VaryingRenderableResolver
footprint-settings: changed com.nine.softimprints.config.ConfigValue
voxy-stop: changed me.cortex.voxy.client.core.model.ModelBakerySubsystem
own-footprints: changed com.nine.softimprints.core.contact.model.render.FirstPersonContactCapturer
footprint-ground: changed com.nine.softimprints.core.contact.model.render.FirstPersonContactCapturer
footprint-boxes: changed com.nine.softimprints.core.contact.model.capture.ModelContactCaptureSession
footprint-boxes: changed com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshot
footprint-boxes: changed com.nine.softimprints.core.contact.model.capture.ModelContactMeshVertexConsumer
footprint-ground: changed com.nine.softimprints.core.contact.model.area.ModelContactAreaAdapter
footprint-boxes: changed com.nine.softimprints.core.contact.model.area.ModelContactAreaAdapter
footprint-cells: changed com.nine.softimprints.core.contact.model.area.ModelContactAreaAdapter
```

The game loads many classes only when they are needed. So most lines with `changed` come when a world opens, and those of the gacha machines and the footprints only when one is near.

| Line | What it means | What to do |
|---|---|---|
| `... is off: not the tested version. CLASS in MOD is now 0123456789abcdef` | a class that the fix relies on has changed | [When a mod has changed](#when-a-mod-has-changed). The new fingerprint is already in the line |
| `... is off: MOD is not installed` | the mod is gone from the pack | think about removing the fix |
| `... is off after an error` | the fix itself has failed while it ran. From then on, the original code does the work | the error is below that line. Correct the fix |
| `light-compile is off: ...` | Java did not accept the rules for its compiler | the reason is in the same line. See [Java](#java) |
| `Every fix is off, because this mod could not start` | something failed before any fix was chosen | the error is below that line |
| `Every fix is off: they were made for Minecraft 1.21.1, ...` | the pack has moved to another version of Minecraft | go through all fixes, then change `FixList.TESTED_MINECRAFT` |
| `Every fix is off: this is a server, ...` | the file is on a dedicated server | nothing: it is only for players |
| `Every fix is off: Nimmerland Start Boost, ...` | the former mod is still there. It has the same fixes, and they must not be in the game twice | nothing: the player has to remove it |
| no line `changed` for a fix | mostly nothing, see above | open a world, meet a few Pokémon and a gacha machine, and look again |
| `moving-pictures does nothing with this graphics driver` | the graphics card is not from NVIDIA | nothing |
| there is no log | the file is not in the folder `mods` | see [docs/install.md](../docs/install.md) |

If a mixin does not fit, `logs/latest.log` names `nimmerland_client_performance_patch.mixins.json`.

## How it is built

| File | Task |
|---|---|
| `PatchPlugin` | The start of the mod. Mixin asks it which mixins it may apply: only those of a fix that is switched on and fits. |
| `FixList` | Decides which fixes run. |
| `nimmerland_client_performance_patch.fixes.json` | The fixes: the mixins of each one, and the fingerprints of all classes it relies on. |
| `Settings` | The names of the fixes. A new fix needs an entry here, in the two lists in `src/main/resources`, and in the [README](README.md) of this mod. |
| `mixin/`, and the other packages next to it | The mixins, sorted by the mod that they change, and the code that they call. |

The mod asks NeoForge for no version of the game or of another mod. NeoForge would stop the game if one did not fit. `FixList` looks at the versions instead and leaves out what does not fit.

To remove a fix, take out its mixins and helper classes, its entries in the two lists, its line in `Settings`, and its row in the README.

## When a mod has changed

Each fix relies on the exact code of other mods. So `nimmerland_client_performance_patch.fixes.json` names every class that a fix changes, calls, imitates or relies on, with a fingerprint: the first 16 digits of the SHA-256 of the class file. If one of them differs, the fix is off.

When the log says so after an update:

1. Put the new JAR of the mod into the folder `libs/` and take the old one out. [The guide for the repository](../AGENTS.md#build-and-tests) lists what belongs there.
2. Decompile the old and the new version of the classes that the log names, for example with [Vineflower](https://github.com/Vineflower/vineflower), and compare them. Then answer the questions for the fix below.
3. If the fix is still right, put the fingerprints from the log into `nimmerland_client_performance_patch.fixes.json`. If it needs a class now that is not in the list, add it.
4. If it is not right, change it, or take it out of the list and out of `Settings` for this release.
5. Build, run the tests, and try the game as described in [Tests](#tests).

The fingerprints of Voxy belong to the copy that Roxy makes. So a new version of Roxy can change them too. With the Startup Booster, that copy is in `.cache/nimmerland-startup-booster`.

## The fixes, one by one

The statements about other projects are true for the versions in the [README](README.md) of this mod. After an update, bring them up to date here too.

### Cobblemon

**`cobblemon-looks`** (`VaryingRenderableResolverMixin`, `PosableStateMixin`, `MatchingLooks`). In 1.8.4, `getVariationValue` goes through all looks of a species from the last to the first, and `getResolvedLayers` from the first to the last. Both skip every look with an aspect that the Pokémon does not have. They now get a short list that holds only the others, in the same order. The state of the Pokémon keeps it for the last two lists of looks, until its aspects change.

- Does a look still count only if the Pokémon has all of its aspects? Every other condition is still asked by Cobblemon itself.
- Does a reload of the resources still make a new list for each species, instead of changing the old one?
- Are `listIterator(int)` in the first method and the first `iterator()` in the second still those over the looks?

**`cobblemon-parts`** (`ModelPartTransformationMixin`). `set` and `apply` ask the formula engine for each part of a model whether it is seen. If the formula is only a number, or only `true` or `false`, the answer is taken from it directly.

- Is the value of `NumberExpression` and `BooleanExpression` still the same whatever they are given?
- Does `resolveBoolean` still mean "not 0"?

**`cobblemon-calculations`** (`MoLangExtensionsKtMixin`, `StringHolderMixin`, `QuickFormulas`). The library for formulas, `com.bedrockk.molang`, is inside Cobblemon's JAR. After 20 uses, a formula is taken apart once into small parts that calculate with plain numbers. They ask for the same values in the same order as the library. A formula with anything else in it, such as a loop or an assignment, stays with the library, and so does one that fails.

- The list has all classes of the library's packages `ast` and `runtime`. If one of them has changed, compare it with the part of `QuickFormulas` that does the same.
- If you are not sure about one kind of expression, let `QuickFormulas.take` give back `LEFT` for it. Such formulas then stay with the library.
- Compare results with those of the library for many formulas, digit by digit. For this version, 100,788 formulas of the pack and 60,000 made-up ones were compared.

### Soft Imprints

**`footprint-boxes`** (`LaterBoxes`, `PartTaker`, the mixins for `ModelContactCaptureSession`, `ModelContactSnapshot`, `ModelContactMeshVertexConsumer`, `ModelContactAreaAdapter` and Minecraft's `ModelPart.Cube`). In 2.8.0, a creature is measured by drawing it into a target that nobody sees, and each face becomes a box. Only `ModelContactAreaAdapter.adapt` looks at the boxes, for a footprint. The fix notes which parts are drawn and where, and makes the boxes in `adapt`, with the code of the mod and of the game.

- Is `adapt` still the only place that looks at the boxes and at the size of a measurement? Everything else may only ask whether there is any box. That is why the first one is still made at once.
- Nimmermore can leave out faces of a part (`LayerCut`). A part is measured at once while it does so. Is that still the only way?

**`footprint-cells`** (`CoveredCells`, `ModelContactAreaAdapterSearchMixin`). `passesCoverageThreshold` says whether enough of the nine parts of a cell are below a box. The fix does the same calculation, but first sorts out the boxes that are too far away. Is the calculation still the same?

**`footprint-settings`** (`ConfigValueMixin`) replaces `ConfigValue.get()`. Does it still only read the value from the loaded file and hand it to `cast`?

**`own-footprints`** (`RestingFeet`, `FirstPersonContactCapturerMixin`). In first person, the player is drawn once more to measure the feet. The fix leaves that out in two cases: in the air for 10 ticks with a measurement at hand, and on the ground after 70 ticks without any movement, as long as the last measurement is not older than 10 ticks.

- In 2.8.0, `ImprintEntityTracker.classifyTrigger` knows four reasons for a footprint: a landing, a step, a turn of the body, and another pose, which makes more of them for 60 ticks. Is there a new one? Does the pose still count for less than 70 ticks?
- Does `ModelContactCaptureDriver` still throw the old measurement away after a landing? Otherwise a footprint could have the shape of a jump.

**`footprint-ground`** (`PrintableGround`, `LaterBoxes.reach`, and the mixins `ModelContactAreaAdapterGroundMixin`, `ModelContactSnapshotCacheMixin` and `FirstPersonContactCapturerGroundMixin`). Only sand, red sand, snow, snow blocks and what a resource pack adds take footprints (`ImprintProfiles.supportsBlock`). In 2.8.0, the mod looks at the ground last. The fix looks at it first, in two places:

1. For every step, `adapt` works out the shape of the feet, and `ProfileShapesResolver` then looks for such blocks right below that shape: in the layer of the ground and in the one below it. The fix asks for the same two layers before `adapt` does its work, as far around as any part of the creature reaches. If nothing there takes footprints, the shape gets no area. The mod then leaves nothing, and the step is done.
2. In every tick, a creature is drawn once more to measure it. Now it waits with that until its measurement is 10 to 17 ticks old, as long as no such block is within 8 blocks.

- Does `ProfileShapesResolver` still look at these two layers only, and only below the shape?
- Is a step without any area still done (`ImprintProcessor`, `ImprintEntityTracker.ackApplied`)? If the mod kept it for later, the footprint would come in another place.
- Is a measurement still good for 40 ticks (`MAX_USABLE_SNAPSHOT_AGE_TICKS`), and is the last one still used for up to 80? The waiting time has to stay far below that.
- `LaterBoxes.reach` works out how far a creature reaches from the notes of `footprint-boxes`, without making the boxes. If you change those notes, change it too.

One small difference is known. A creature that nobody sees is not drawn, so its last measurement gets older. With the fix, it can be up to 17 ticks older than without it. If the creature then comes to sand or snow from more than 8 blocks away, or if such ground is laid next to it, its first footprints there can have the shape of an earlier moment of its walk. After 63 to 80 ticks out of sight, they can be missing.

### CobbleGacha

**`gacha-drawing`** (`MachinePainter`, `FlatPart`, `MachineRendererPaintMixin`). The id of the mod is `cobbleserverutils`. In 4.3, `MachineRenderer.render` draws a machine corner by corner. `MachinePainter` writes the same corners from flat lists straight into the buffer, and the loop of the mod then gets an empty list. That only happens with Minecraft's plain buffer. A shader pack uses another one, and then nothing changes.

- `MachineRendererPaintMixin` takes local variables of `render` by their number. The numbers are only right for exactly this class file. `javap -l` shows them.
- Are the calculations of light, colour, glow and of the picture on the screen still those in `MachinePainter`?
- Are the 36 bytes of a corner still in the same order (`DefaultVertexFormat.NEW_ENTITY`), and does Sodium still take them with `VertexBufferWriter`?

### ModernFix

**`built-models`** (`KeptModels`, `ModelBakeryMixin`). With `dynamic_resources`, ModernFix adds `loadBakedModelDynamic`, `mfix$finishLoading` and `mfix$tick` to Minecraft's `ModelBakery`. The first one makes a model each time somebody asks for it. The fix keeps the models: for about a minute after the last use, and never more than 1,500 of them.

- Do the three methods still exist, and do they still do the same? None of them is required, because they are missing without the setting. So only the fingerprints protect this fix.
- Does ModernFix keep the models itself by now? Then the fix can go.

### Voxy

**`voxy-stop`** (`ModelBakerySubsystemMixin`). `ModelBakerySubsystem.shutdown` tells its thread to end, wakes it once and waits for it with `Thread.join()`. The fix goes on waking it while it waits. Does `shutdown` still tell the thread to end before it waits?

The game stood still there once, in one of 43 reloads of the resource packs. It has not happened with the fix, but once is too rare to prove anything.

### Minecraft

**`moving-pictures`** (`MovingPictures`, `TextureAtlasMixin`, `NativeImageMixin`). The pictures of all blocks are on one large sheet, 8192 x 8192 in the pack of 28 December 2026. In 1.21.1, `TextureAtlas.cycleAnimationFrames` sends the moving ones again in every tick, each with `glTexSubImage2D` straight from the memory of the game. With NVIDIA's driver (seen with a GeForce RTX 2070 Super), that got very slow once per session, 2 to 3 minutes after joining a world: each picture then took as long as a copy of the whole sheet, and the game stood still for 2 to 4 seconds. It began after about 90,000 calls with 36 MB of pictures. The fix writes the pictures into a buffer that stays open (`GL_PIXEL_UNPACK_BUFFER`), and the graphics card fetches them from there. The buffer has four parts. A part is only used again when the card has read all of it.

- Does `NativeImage._upload` still set the row length and the two skip values right before `_texSubImage2D`? The fix sets them to 0 for its own call, because the pictures are packed in the buffer, and back again afterwards.
- Are the fourth and the fifth `int` of `_upload` still the place in the image where the picture begins? `NativeImageMixin` takes them by their number.
- Do all moving pictures still go through `cycleAnimationFrames` and `_upload`, also those that Sodium blends? With the pack's settings, Sodium sends only those in sight, 20 to 40 calls in a tick.
- Is the sheet still that large, and does the driver still need the fix? To see it without waiting, send 1,000 small pictures of the sheet again in every tick, each to its own place (`TextureAtlasSprite.uploadFirstFrame`). Without the fix, the game stood still within seconds. Two million calls through `MovingPictures.during` did no harm.

Never send some of the pictures through the buffer and others straight. In a test, the first picture that was sent straight after the others took a quarter of a second.

With another graphics driver than NVIDIA's, the fix does nothing and says so in the log: `moving-pictures does nothing with this graphics driver`. Nobody has tried it there.

### Java

**`light-compile`** (`LightCompile`). Java translates busy code twice: quickly (C1), and once more with much more effort (C2). The fix tells Java to leave six very long methods of Xaero's World Map and CobbleDex at the quick version. It does so with a file of [compiler directives](https://docs.oracle.com/en/java/javase/21/vm/compiler-control1.html), which `jcmd` can add to a running game too. This is the only fix without a mixin: `PatchPlugin` starts it.

There is no check of versions: if a method has another name, the rule finds nothing and does no harm. To see which methods take long, record a few minutes in a world (`-XX:StartFlightRecording=filename=play.jfr`) and add up the `duration` of the events `jdk.Compilation` with `compileLevel = 4` for each method.

## Tests

`./gradlew :client-performance-patch:build` makes the file and runs two small tests:

- The list of fixes, the list for Mixin, the classes and the switches have to fit each other. In a game that does not fit, nothing may run.
- `light-compile`: Java has to leave a method from the list at the quick version, and compile every other one as before.

**No test in this repository runs the other fixes themselves,** because that needs the classes of Minecraft and of the mods. So try the finished file in the game: several kinds of Pokémon close by, also a shiny one and one in the air, footprints on snow in first and in third person, a gacha machine, and a reload of the resource packs with F3 + T. The log has a line `changed` for every fix by then, except for `light-compile`, which has a line of its own. `changed` only says that Mixin has put the mixin on the class, not that the mixin has found its places there. Use the test below for that. Compare the errors and warnings in `logs/latest.log` with those of a start without the mod.

A mixin that does not find its place does nothing, and the game goes on. That is right for players, but it hides mistakes. **While you work on a fix,** set `defaultRequire` to 1 in `nimmerland_client_performance_patch.mixins.json` and build with `./gradlew assemble`. A missing place then stops the game with an error that names the mixin. `./gradlew build` reminds you to set it back to 0.

Before their first release, ten of the thirteen fixes were compared with the original code in a test program outside the game:

| Fix | Compared |
|---|---|
| `cobblemon-looks` | the looks of 1,229 species, 720,000 times |
| `cobblemon-parts` | 120,000 parts of models, seen and hidden |
| `cobblemon-calculations` | 100,788 formulas of the pack and 60,000 made-up ones |
| `footprint-boxes`, `footprint-cells` | 3,000 made-up creatures with 493,319 boxes, and 1.19 million cells |
| `footprint-settings` | 2,000 changes of settings |
| `footprint-ground` | 6,000 steps of made-up creatures on made-up ground, and two walks of 60 creatures over a meadow with sand and snow, every footprint. With all of them in sight, all footprints were the same |
| `gacha-drawing` | 400 random moments of the 20 machines, 3.6 million corners |
| `moving-pictures` | every pixel of two equal sheets after each of 280 ticks, one with and one without the fix. Also with a graphics card that is far behind, with errors, and with other drivers |
| `built-models` | one model asked for 1,000 times, 50 models asked for by 8 threads at once, models that are let go and made again |

Do the same after a change to one of them. Run the old and the new way on the same input and compare every result.

Of the other three, `light-compile` has the test above, and `own-footprints` was tried in the game, as the next part says. `voxy-stop` could not be compared, because the freeze that it is for came only once.

`own-footprints` was tried in the game itself. It was the same walk through snow with steps, turns, sneaking, jumps and landings, six times with and six times without it. About 9,100 small cells of the snow were pressed in each time, in the same places. If you repeat that:

- The shape of a single landing varies a little, with and without the fix. It depends on which leg is in front, and on the frame in which Soft Imprints measures the legs. So compare only landings with the same leg in front.
- After a landing, Soft Imprints waits for the next frame. In one round with the fix, the game stood still for half a second several times during the jumps, and two prints were about a block further along for that reason.

`footprint-ground` was tried on such a walk too, twice with and twice without it. It began on planks, 11 blocks away from the snow, so that the fix was at work, and then led over the snow. The trail began in the same place each time, and the rounds with the fix differed from the others no more than those did from each other.

`moving-pictures` was tried in the game with all moving pictures of the pack. A test mod sent them through the fix, first a full picture each and then mixtures of two, and read all levels of the sheet back from the graphics card. All 2,393 parts were as they should be, both times.
