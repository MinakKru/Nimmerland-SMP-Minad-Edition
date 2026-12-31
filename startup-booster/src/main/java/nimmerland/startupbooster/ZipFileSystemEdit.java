package nimmerland.startupbooster;

import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;

/**
 * Java opens a zip file as a file system. Two questions that it asks before that are left out or put off (see
 * {@code ZipAccess}), and a jar inside a zip file is unpacked only once (see {@code JarCache}).
 */
final class ZipFileSystemEdit extends Edit {
    static final String TARGET = "jdk/nio/zipfs/ZipFileSystem";
    private static final String CONSTRUCTOR =
            "<init>(Ljdk/nio/zipfs/ZipFileSystemProvider;Ljava/nio/file/Path;Ljava/util/Map;)V";

    ZipFileSystemEdit() {
        super("open-jars", TARGET, 5);
    }

    @Override
    MethodVisitor change(int access, String method, MethodVisitor to) {
        if (method.equals(CONSTRUCTOR)) return new Opening(to);
        if (method.equals("checkWritable()V") || method.equals("isReadOnly()Z")) return new ReadOnlyQuestion(to);
        if (method.startsWith("newByteChannel([BLjava/util/Set;")) return new Reading(to);
        return null;
    }

    /** "May this file be read?" and "may it be written to?" in the constructor. The file is local variable 2. */
    private final class Opening extends MethodVisitor {
        Opening(MethodVisitor to) {
            super(API, to);
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean ofInterface) {
            if (owner.equals("java/nio/file/spi/FileSystemProvider") && name.equals("checkAccess")) {
                count();
                super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "ZipAccess", "checkRead",
                        "(Ljava/nio/file/spi/FileSystemProvider;Ljava/nio/file/Path;[Ljava/nio/file/AccessMode;)V",
                        false);
            } else if (owner.equals("java/security/AccessController")
                    && descriptor.equals("(Ljava/security/PrivilegedAction;)Ljava/lang/Object;")) {
                // The action asks Files.isWritable(file).
                count();
                super.visitInsn(Opcodes.POP);
                super.visitVarInsn(Opcodes.ALOAD, 2);
                super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "ZipAccess", "mayWrite",
                        "(Ljava/nio/file/Path;)Ljava/lang/Object;", false);
            } else {
                super.visitMethodInsn(opcode, owner, name, descriptor, ofInterface);
            }
        }
    }

    /** {@code readOnly} becomes {@code ZipAccess.isReadOnly(readOnly, hasUpdate, zfpath)}. */
    private final class ReadOnlyQuestion extends MethodVisitor {
        ReadOnlyQuestion(MethodVisitor to) {
            super(API, to);
        }

        @Override
        public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
            super.visitFieldInsn(opcode, owner, name, descriptor);
            if (opcode != Opcodes.GETFIELD || !name.equals("readOnly")) return;
            count();
            super.visitVarInsn(Opcodes.ALOAD, 0);
            super.visitFieldInsn(Opcodes.GETFIELD, TARGET, "hasUpdate", "Z");
            super.visitVarInsn(Opcodes.ALOAD, 0);
            super.visitFieldInsn(Opcodes.GETFIELD, TARGET, "zfpath", "Ljava/nio/file/Path;");
            super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "ZipAccess", "isReadOnly",
                    "(ZZLjava/nio/file/Path;)Z", false);
        }
    }

    /**
     * {@code getInputStream(entry).readAllBytes()} becomes
     * {@code JarCache.read(getInputStream(entry), path, entry.size(), entry.crc(), hasUpdate)}.
     */
    private final class Reading extends MethodVisitor {
        private int loaded = -1;
        private int entry = -1;

        Reading(MethodVisitor to) {
            super(API, to);
        }

        @Override
        public void visitVarInsn(int opcode, int variable) {
            loaded = opcode == Opcodes.ALOAD ? variable : -1;
            super.visitVarInsn(opcode, variable);
        }

        @Override
        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean ofInterface) {
            if (name.equals("getInputStream") && descriptor.startsWith("(L" + TARGET + "$Entry;)")) entry = loaded;
            if (entry < 0 || !owner.equals("java/io/InputStream") || !name.equals("readAllBytes")) {
                super.visitMethodInsn(opcode, owner, name, descriptor, ofInterface);
                return;
            }
            count();
            super.visitVarInsn(Opcodes.ALOAD, 1);
            for (var number : new String[] {"size", "crc"}) {
                super.visitVarInsn(Opcodes.ALOAD, entry);
                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET + "$Entry", number, "()J", false);
            }
            super.visitVarInsn(Opcodes.ALOAD, 0);
            super.visitFieldInsn(Opcodes.GETFIELD, TARGET, "hasUpdate", "Z");
            super.visitMethodInsn(Opcodes.INVOKESTATIC, RUNTIME + "JarCache", "read",
                    "(Ljava/io/InputStream;[BJJZ)[B", false);
        }
    }
}
