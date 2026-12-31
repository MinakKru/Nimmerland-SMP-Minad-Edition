package nimmerland.startupbooster.runtime;

/** Mixin looks for the name of an instruction among the fields of a class, and does so again for each instruction. */
public final class OpcodeNames {
    private static final String[] NAMES = new String[256];

    private OpcodeNames() {}

    public static String find(int opcode) {
        return opcode >= 0 && opcode < NAMES.length ? NAMES[opcode] : null;
    }

    public static String keep(String name, int opcode) {
        if (opcode >= 0 && opcode < NAMES.length) NAMES[opcode] = name;
        return name;
    }
}
