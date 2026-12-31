package nimmerland.clientperformance.softimprints;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;

/** Added to the target that Soft Imprints draws a creature into while it measures the creature. */
public interface PartTaker {
    /** Returns true if the part was noted, so that it does not have to be drawn. */
    boolean nimmerland$take(ModelPart.Cube part, PoseStack.Pose pose);
}
