package nimmerland.clientperformance.minecraft;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import nimmerland.shared.Log;
import org.lwjgl.opengl.ARBBufferStorage;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL21C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.system.MemoryUtil;

/**
 * Minecraft keeps the pictures of all blocks on one large sheet. In every game tick it sends the moving ones, such as
 * water, straight from its own memory to the graphics card. With a very large sheet, NVIDIA's driver sometimes takes
 * that badly: for a while it seems to copy all of the sheet for every single picture, and the game stands still for
 * seconds. This puts the pictures into a buffer first, and the card fetches them from there when it is ready. The
 * pictures and their places stay the same.
 */
public final class MovingPictures {
    /** Bytes. A part of the buffer that is full is not touched again until the graphics card has read all of it. */
    private static final int PART = 4 << 20;
    private static final int PARTS = 4;
    /** Nanoseconds. No graphics card is that far behind, unless something is wrong. */
    private static final long LONGEST_WAIT = 5_000_000_000L;
    private static final int PIXEL = 4;
    private static final int TARGET = GL21C.GL_PIXEL_UNPACK_BUFFER;
    /** The buffer stays open for writing, because opening it takes much longer than writing a picture. */
    private static final int ACCESS = GL30C.GL_MAP_WRITE_BIT | ARBBufferStorage.GL_MAP_PERSISTENT_BIT
            | ARBBufferStorage.GL_MAP_COHERENT_BIT;

    /** The game is sending the moving pictures of a sheet. */
    private static boolean running;
    /** With other drivers and after an error, the game sends the pictures itself. */
    private static boolean off;
    private static int buffer;
    /** Where the buffer begins in memory. */
    private static long memory;
    private static int part;
    private static int used;
    /** For each part, what tells whether the graphics card has read it, or 0 if there is nothing to read. */
    private static final long[] FENCES = new long[PARTS];

    private MovingPictures() { }

    /** Everything that is sent while this runs is a moving picture. */
    public static void during(Runnable sending) {
        boolean before = running;
        running = RenderSystem.isOnRenderThread();
        try {
            sending.run();
        } finally {
            running = before;
        }
    }

    /**
     * Returns true if the picture was sent. The first eight numbers are those of glTexSubImage2D.
     *
     * @param from the first pixel of the image that contains the picture
     * @param rowLength the width of that image in pixels
     */
    public static boolean send(int target, int level, int x, int y, int width, int height, int format, int type,
            long from, int skipPixels, int skipRows, int rowLength) {
        if (!running || off || format != GL11C.GL_RGBA || type != GL11C.GL_UNSIGNED_BYTE) return false;
        if (width <= 0 || height <= 0 || (long) width * height * PIXEL > PART) return false;
        try {
            if (memory == MemoryUtil.NULL && !start()) return false;
            int at = put(from + ((long) skipRows * rowLength + skipPixels) * PIXEL, width, height, rowLength);
            GL15C.glBindBuffer(TARGET, buffer);
            try {
                // The pictures are packed in the buffer.
                setPlace(0, 0, 0);
                GlStateManager._texSubImage2D(target, level, x, y, width, height, format, type, at);
            } finally {
                // As the game set it.
                setPlace(width == rowLength ? 0 : rowLength, skipPixels, skipRows);
                GL15C.glBindBuffer(TARGET, 0);
            }
            return true;
        } catch (RuntimeException | LinkageError e) {
            off = true;
            GL15C.glBindBuffer(TARGET, 0);
            Log.write("moving-pictures is off after an error", e);
            return false;
        }
    }

    /** Where in an image the next picture begins. */
    private static void setPlace(int rowLength, int skipPixels, int skipRows) {
        GlStateManager._pixelStore(GL11C.GL_UNPACK_ROW_LENGTH, rowLength);
        GlStateManager._pixelStore(GL11C.GL_UNPACK_SKIP_PIXELS, skipPixels);
        GlStateManager._pixelStore(GL11C.GL_UNPACK_SKIP_ROWS, skipRows);
    }

    /** Only NVIDIA's driver is known to be slow here. */
    private static boolean start() {
        var maker = GL11C.glGetString(GL11C.GL_VENDOR);
        if (maker == null || !maker.startsWith("NVIDIA") || !GL.getCapabilities().GL_ARB_buffer_storage) {
            off = true;
            Log.write("moving-pictures does nothing with this graphics driver: " + maker);
            return false;
        }
        buffer = GL15C.glGenBuffers();
        GL15C.glBindBuffer(TARGET, buffer);
        ARBBufferStorage.glBufferStorage(TARGET, (long) PART * PARTS, ACCESS);
        memory = GL30C.nglMapBufferRange(TARGET, 0L, (long) PART * PARTS, ACCESS);
        GL15C.glBindBuffer(TARGET, 0);
        if (memory == MemoryUtil.NULL) throw new IllegalStateException("The driver has no memory for the pictures");
        return true;
    }

    /** Copies a picture into the buffer and returns its place there. */
    private static int put(long from, int width, int height, int rowLength) {
        int row = width * PIXEL;
        int bytes = row * height;
        if (used + bytes > PART) next();
        int at = part * PART + used;
        if (width == rowLength) {
            MemoryUtil.memCopy(from, memory + at, bytes);
        } else {
            for (int y = 0; y < height; y++) {
                MemoryUtil.memCopy(from + (long) y * rowLength * PIXEL, memory + at + (long) y * row, row);
            }
        }
        used += bytes;
        return at;
    }

    /**
     * Goes on with the next part, and waits if the graphics card has not read all of it yet. To send the picture
     * straight would not be quicker: the driver would have to wait too, and it could begin to copy the sheet.
     */
    private static void next() {
        int next = (part + 1) % PARTS;
        if (FENCES[next] != MemoryUtil.NULL) {
            int answer = GL32C.glClientWaitSync(FENCES[next], GL32C.GL_SYNC_FLUSH_COMMANDS_BIT, LONGEST_WAIT);
            if (answer != GL32C.GL_ALREADY_SIGNALED && answer != GL32C.GL_CONDITION_SATISFIED) {
                throw new IllegalStateException("The graphics card does not get done with the pictures");
            }
            GL32C.glDeleteSync(FENCES[next]);
            FENCES[next] = MemoryUtil.NULL;
        }
        FENCES[part] = GL32C.glFenceSync(GL32C.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        if (FENCES[part] == MemoryUtil.NULL) throw new IllegalStateException("The driver does not say what was read");
        part = next;
        used = 0;
    }
}
