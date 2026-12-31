package nimmerland.startupbooster;

import jdk.internal.org.objectweb.asm.Handle;
import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;

/**
 * Roxy's method scanMods goes through all mod files and calls collectProvided for each, which reads the file with
 * collectProvidedFromPath. Now scanMods first begins to read all files on other threads, and collectProvided takes what
 * they have found.
 */
final class RoxyScanEdit extends Edit {
    private static final String READ = "collectProvidedFromPath";
    private static final String READ_DESCRIPTOR = "(Ljava/nio/file/Path;Ljava/util/Set;Ljava/util/Set;)V";
    private static final String HANDLE = "Ljava/lang/invoke/MethodHandle;";

    RoxyScanEdit(String target) {
        super("roxy-scan", target, 2);
    }

    @Override
    MethodVisitor change(int access, String method, MethodVisitor to) {
        boolean goesThroughFiles = method.startsWith("scanMods(");
        if (!goesThroughFiles && !method.startsWith("collectProvided(")) return null;
        return new MethodVisitor(API, to) {
            private boolean begun;

            @Override
            public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean ofInterface) {
                // A second list further down holds only the few mods with other jars inside them.
                if (goesThroughFiles && !begun && owner.equals("java/util/List") && name.equals("iterator")) {
                    begun = true;
                    call("begin", "(Ljava/util/List;" + HANDLE + ")Ljava/util/Iterator;");
                } else if (!goesThroughFiles && owner.equals(target) && name.equals(READ)
                        && descriptor.equals(READ_DESCRIPTOR)) {
                    call("provide", READ_DESCRIPTOR.replace(")", HANDLE + ")"));
                } else {
                    super.visitMethodInsn(opcode, owner, name, descriptor, ofInterface);
                }
            }

            /** Calls a method of RoxyScan. Its last argument is Roxy's own method that reads a file. */
            private void call(String name, String descriptor) {
                count();
                super.visitLdcInsn(new Handle(Opcodes.H_INVOKESTATIC, target, READ, READ_DESCRIPTOR, false));
                super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "RoxyScan", name, descriptor, false);
            }
        };
    }
}
