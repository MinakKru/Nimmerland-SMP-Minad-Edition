package nimmerland.clientperformance.softimprints;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nine.softimprints.core.contact.model.snapshot.ModelContactSnapshotBox;
import java.util.List;

/**
 * For a footprint, Soft Imprints 2.8.0 asks for each cell of 1/32 block below the whole creature whether one of its
 * boxes is there, and goes through all boxes each time. This first sorts out the boxes that are not in the row and not
 * in the cell. The test of Soft Imprints still decides about the others.
 */
public final class CoveredCells {
    /** The ninth part of a cell can be a rounding error larger than the cell. */
    private static final double ROOM = 1e-6;

    private static List<ModelContactSnapshotBox> boxes;
    private static ModelContactSnapshotBox[] all = {};
    private static ModelContactSnapshotBox[] inRow = {};
    private static ModelContactSnapshotBox[] inCell = {};
    private static int rowSize;
    private static double rowMin;
    private static double rowMax;

    private CoveredCells() { }

    /** All of this is made for one thread, the one on which the game draws and makes footprints. */
    public static boolean canAnswer() {
        return RenderSystem.isOnRenderThread();
    }

    /** Whether at least that many of the nine parts of the cell are covered. */
    public static boolean isCovered(List<ModelContactSnapshotBox> of, double minX, double maxX, double minZ,
            double maxZ, double minY, double maxY, int enough) {
        if (boxes != of) take(of);
        if (rowMin != minZ || rowMax != maxZ) takeRow(minZ, maxZ);
        int cellSize = 0;
        for (int i = 0; i < rowSize; i++) {
            var box = inRow[i];
            if (box.maxX() >= minX - ROOM && box.minX() <= maxX + ROOM) inCell[cellSize++] = box;
        }
        if (cellSize == 0 || !any(cellSize, minX, minY, minZ, maxX, maxY, maxZ)) return false;
        double width = (maxX - minX) / 3.0;
        double depth = (maxZ - minZ) / 3.0;
        int covered = 0;
        for (int part = 0; part < 9; part++) {
            double fromX = minX + (double) (part % 3) * width;
            double fromZ = minZ + (double) (part / 3) * depth;
            if (any(cellSize, fromX, minY, fromZ, fromX + width, maxY, fromZ + depth)) covered++;
            if (covered >= enough) return true;
            if (covered + (8 - part) < enough) return false;
        }
        return false;
    }

    private static void take(List<ModelContactSnapshotBox> of) {
        all = of.toArray(ModelContactSnapshotBox[]::new);
        if (inRow.length < all.length) {
            inRow = new ModelContactSnapshotBox[all.length];
            inCell = new ModelContactSnapshotBox[all.length];
        }
        rowMin = Double.NaN;
        boxes = of;
    }

    private static void takeRow(double minZ, double maxZ) {
        rowSize = 0;
        for (var box : all) {
            if (box.maxZ() >= minZ - ROOM && box.minZ() <= maxZ + ROOM) inRow[rowSize++] = box;
        }
        rowMin = minZ;
        rowMax = maxZ;
    }

    private static boolean any(int cellSize, double minX, double minY, double minZ, double maxX, double maxY,
            double maxZ) {
        for (int i = 0; i < cellSize; i++) {
            if (inCell[i].intersectsAabb(minX, minY, minZ, maxX, maxY, maxZ)) return true;
        }
        return false;
    }
}
