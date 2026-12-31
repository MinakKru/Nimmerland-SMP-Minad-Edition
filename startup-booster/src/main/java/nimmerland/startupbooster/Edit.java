package nimmerland.startupbooster;

import jdk.internal.org.objectweb.asm.ClassReader;
import jdk.internal.org.objectweb.asm.ClassVisitor;
import jdk.internal.org.objectweb.asm.ClassWriter;
import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;
import nimmerland.shared.Log;

/** One change to one class. */
abstract class Edit {
    static final int API = Opcodes.ASM9;
    /** Where the methods are that changed classes call. */
    static final String RUNTIME = "nimmerland/startupbooster/runtime/";

    final String fix;
    final String target;
    private final int places;
    private int found;

    /**
     * @param fix    its name in the settings
     * @param target the class, written with slashes
     * @param places how many places this changes in the version it was made for
     */
    Edit(String fix, String target, int places) {
        this.fix = fix;
        this.target = target;
        this.places = places;
    }

    /**
     * @param method name and descriptor
     * @return what the code of the method goes through on its way to {@code to}, or null if it stays as it is
     */
    abstract MethodVisitor change(int access, String method, MethodVisitor to);

    /** Has to be called once for each place that is changed. */
    final void count() {
        found++;
    }

    /** The changed class, or null if this is not the version that the change was made for. */
    final synchronized byte[] apply(byte[] code) {
        found = 0;
        var reader = new ClassReader(code);
        var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(API, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions) {
                var to = super.visitMethod(access, name, descriptor, signature, exceptions);
                var through = change(access, name + descriptor, to);
                return through == null ? to : through;
            }
        }, ClassReader.EXPAND_FRAMES);
        if (found == places) return writer.toByteArray();
        Log.write(fix + " is off: found " + found + " places instead of " + places + " in " + target.replace('/', '.'));
        return null;
    }
}
