package nimmerland.startupbooster;

import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;

/**
 * To see whether a mod is a Fabric mod, Connector opens it with {@code SecureJar jar = SecureJar.from(path)} and leaves
 * it open. So the table of contents of every mod stays in memory a second time. The jar, local variable 1, is now
 * closed before each of the three returns.
 */
final class ConnectorEdit extends Edit {
    private static final String SECURE_JAR = "cpw/mods/jarhandling/SecureJar";

    ConnectorEdit() {
        super("open-jars", "org/sinytra/connector/locator/FabricModsDiscoverer", 4);
    }

    @Override
    MethodVisitor change(int access, String method, MethodVisitor to) {
        if (!method.equals("isFabricModJar(Ljava/nio/file/Path;)Z")) return null;
        return new MethodVisitor(API, to) {
            private boolean opened;

            @Override
            public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean ofInterface) {
                opened = owner.equals(SECURE_JAR) && name.equals("from");
                super.visitMethodInsn(opcode, owner, name, descriptor, ofInterface);
            }

            @Override
            public void visitVarInsn(int opcode, int variable) {
                if (opened && opcode == Opcodes.ASTORE && variable == 1) count();
                opened = false;
                super.visitVarInsn(opcode, variable);
            }

            @Override
            public void visitInsn(int opcode) {
                if (opcode == Opcodes.IRETURN) {
                    count();
                    super.visitVarInsn(Opcodes.ALOAD, 1);
                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, SECURE_JAR, "getRootPath",
                            "()Ljava/nio/file/Path;", true);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "ZipAccess", "close",
                            "(Ljava/nio/file/Path;)V", false);
                }
                super.visitInsn(opcode);
            }
        };
    }
}
