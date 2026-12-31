package nimmerland.startupbooster;

import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;

/**
 * {@code Resolver.makeGraph} ends with a loop that runs over {@code g1.values()} until nothing changes any more. The
 * loop gets the answer of {@code ModuleLinks.complete(g1, g2)} instead: that method does the whole work, and what it
 * returns is empty. g1 and g2 are the local variables 3 and 4.
 */
final class ModuleLinkingEdit extends Edit {
    static final String TARGET = "java/lang/module/Resolver";

    ModuleLinkingEdit() {
        super("module-linking", TARGET, 1);
    }

    @Override
    MethodVisitor change(int access, String method, MethodVisitor to) {
        if (!method.equals("makeGraph(Ljava/lang/module/Configuration;)Ljava/util/Map;")) return null;
        return new MethodVisitor(API, to) {
            private boolean atLoop;
            private int loaded = -1;

            @Override
            public void visitTypeInsn(int opcode, String type) {
                // The method makes one ArrayList, right before the loop.
                if (opcode == Opcodes.NEW && type.equals("java/util/ArrayList")) atLoop = true;
                super.visitTypeInsn(opcode, type);
            }

            @Override
            public void visitVarInsn(int opcode, int variable) {
                loaded = opcode == Opcodes.ALOAD ? variable : -1;
                super.visitVarInsn(opcode, variable);
            }

            @Override
            public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean ofInterface) {
                if (atLoop && loaded == 3 && owner.equals("java/util/Map") && name.equals("values")) {
                    count();
                    super.visitVarInsn(Opcodes.ALOAD, 4);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "ModuleLinks", "complete",
                            "(Ljava/util/Map;Ljava/util/Map;)Ljava/util/Collection;", false);
                } else {
                    super.visitMethodInsn(opcode, owner, name, descriptor, ofInterface);
                }
                loaded = -1;
            }
        };
    }
}
