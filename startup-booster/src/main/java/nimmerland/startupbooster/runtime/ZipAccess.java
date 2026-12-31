package nimmerland.startupbooster.runtime;

import java.io.IOException;
import java.nio.file.AccessMode;
import java.nio.file.ClosedFileSystemException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;

/**
 * Before Java opens a zip file, it asks the system whether it may read the file and whether it may write to it. On
 * Windows both answers take a while, and a start of the game opens jars more than a thousand times.
 */
public final class ZipAccess {
    private ZipAccess() {}

    /** Left out for a jar on the disk. Right after this Java opens the file, and that fails in the same way. */
    public static void checkRead(FileSystemProvider provider, Path file, AccessMode... modes) throws IOException {
        if (!isOnDisk(file) || !JarCache.isJar(file.toString())) provider.checkAccess(file, modes);
    }

    /** Yes for now if the question can wait. {@link #isReadOnly} asks it when somebody needs to know. */
    public static Object mayWrite(Path file) {
        return canWait(file) || Files.isWritable(file);
    }

    /**
     * @param readOnly what Java has noted about the zip file
     * @param changed  somebody has written into the zip file, so it was allowed
     */
    public static boolean isReadOnly(boolean readOnly, boolean changed, Path file) {
        if (readOnly || changed || !canWait(file)) return readOnly;
        try {
            return !Files.isWritable(file);
        } catch (ClosedFileSystemException e) {
            // The jar around this one is closed already. It still knows whether it could be written to.
            return file.getFileSystem().isReadOnly();
        }
    }

    /** For a jar inside a jar, Java passes the question on to the outer one, so it can wait there too. */
    private static boolean canWait(Path file) {
        return !isOnDisk(file) || JarCache.isJar(file.toString());
    }

    private static boolean isOnDisk(Path file) {
        return file.getFileSystem() == FileSystems.getDefault();
    }

    /** Called for each jar that Connector has looked into. */
    public static void close(Path root) {
        try {
            root.getFileSystem().close();
        } catch (Throwable t) {
            // Then it stays open, as it does without this fix.
        }
    }
}
