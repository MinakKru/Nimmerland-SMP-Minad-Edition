package nimmerland.clientperformance;

import nimmerland.shared.Switches;

/** The names of this mod and of its fixes. */
final class Settings {
    /** The name of the JAR without its ending. The log, the settings and the cache have the same name. */
    static final String NAME = "nimmerland-client-performance-patch";
    static final String TITLE = "Nimmerland SMP - Client Performance Patch";
    static final String MOD_ID = "nimmerland_client_performance_patch";
    /** Unlike the others, this fix works without a mixin. */
    static final String LIGHT_COMPILE = "light-compile";

    static final Switches FIXES = new Switches(NAME, TITLE, new String[][] {
        {"cobblemon-looks", "Cobblemon remembers which looks of a species fit, such as shiny, forms and outfits."},
        {"cobblemon-parts", "Cobblemon asks its formula engine less often whether a part of a model is seen."},
        {"cobblemon-calculations", "Cobblemon's formulas are worked out with plain numbers."},
        {"footprint-boxes", "Soft Imprints measures a creature completely only when it leaves a footprint."},
        {"footprint-cells", "Soft Imprints compares each spot of a footprint only with the parts above it."},
        {"footprint-settings", "Soft Imprints does not search for its settings again and again."},
        {"footprint-ground", "Soft Imprints looks at the ground first. Only a few blocks take footprints."},
        {"own-footprints", "Soft Imprints measures you less often while you stand still or are in the air."},
        {"gacha-drawing", "CobbleGacha's machines are drawn from flat lists."},
        {"built-models", "With dynamic_resources, ModernFix keeps a model for a minute after its last use."},
        {"voxy-stop", "Voxy cannot miss the call to stop any more. The game could wait for it forever."},
        {"moving-pictures", "Moving block pictures, such as water, cannot stop the game for seconds any more."},
        {LIGHT_COMPILE, "Java compiles a few very long methods in the background only the quick way."},
    });

    private Settings() { }
}
