package nimmerland.startupbooster;

import jdk.internal.org.objectweb.asm.Label;
import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;
import jdk.internal.org.objectweb.asm.Type;

/**
 * Lets a static method keep its results. With {@code first} as its first argument, it now starts with
 * {@code var known = Helper.find(first); if (known != null) return known;} and its {@code return result;} becomes
 * {@code return Helper.keep(result, first);}. The arguments have to be objects or of type int.
 */
final class RememberEdit extends Edit {
    private final String method;
    private final String helper;

    /** @param helper a class of the package runtime with the methods find and keep */
    RememberEdit(String fix, String target, String method, String helper) {
        super(fix, target, 2);
        this.method = method;
        this.helper = RUNTIME + helper;
    }

    @Override
    MethodVisitor change(int access, String method, MethodVisitor to) {
        if (!method.equals(this.method) || (access & Opcodes.ACC_STATIC) == 0) return null;
        var descriptor = method.substring(method.indexOf('('));
        var arguments = Type.getArgumentTypes(descriptor);
        var first = arguments[0];
        var result = Type.getReturnType(descriptor);
        var locals = new Object[arguments.length];
        for (int i = 0; i < locals.length; i++) {
            locals[i] = arguments[i].getSort() == Type.INT ? Opcodes.INTEGER : arguments[i].getInternalName();
        }
        return new MethodVisitor(API, to) {
            @Override
            public void visitCode() {
                super.visitCode();
                count();
                var unknown = new Label();
                super.visitVarInsn(first.getOpcode(Opcodes.ILOAD), 0);
                super.visitMethodInsn(Opcodes.INVOKESTATIC, helper, "find",
                        Type.getMethodDescriptor(result, first), false);
                super.visitInsn(Opcodes.DUP);
                super.visitJumpInsn(Opcodes.IFNULL, unknown);
                super.visitInsn(Opcodes.ARETURN);
                super.visitLabel(unknown);
                super.visitFrame(Opcodes.F_NEW, locals.length, locals, 1, new Object[] {result.getInternalName()});
                super.visitInsn(Opcodes.POP);
            }

            @Override
            public void visitInsn(int opcode) {
                if (opcode == Opcodes.ARETURN) {
                    count();
                    super.visitVarInsn(first.getOpcode(Opcodes.ILOAD), 0);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, helper, "keep",
                            Type.getMethodDescriptor(result, result, first), false);
                }
                super.visitInsn(opcode);
            }
        };
    }
}
