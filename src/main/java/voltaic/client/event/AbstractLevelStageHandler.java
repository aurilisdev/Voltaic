package voltaic.client.event;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;

/**
 * A note about using this event: It is IMPERATIVE that the event be as
 * efficient as possible. The more work the event must do in a single tick, the
 * more tiny inefficient solutions start to add up. This really doens't play out
 * much in the marker lines renderer for example, but it definitely has an
 * impact in the quarry renderer
 * 
 * @author skip999
 *
 */
public abstract class AbstractLevelStageHandler {

    // TODO(1.21.8-open-question): RenderLevelStageEvent.Stage was removed in
    // 1.21.8; the
    // render stages are now distinct event subclasses (AfterSky, AfterOpaqueBlocks,
    // AfterTranslucentBlocks, ...). Stage gating therefore happens by subscribing
    // to a
    // specific subclass rather than filtering on an enum value, so the parameter is
    // gone.
    // Dependants that overrode shouldRender(Stage) must drop the parameter; see
    // PORTING_NOTES_1.21.8.md §Voltaic.
    public abstract boolean shouldRender();

    public abstract void render(Camera camera, Frustum frustum, LevelRenderer renderer, PoseStack stack,
	    Matrix4f projectionMatrix, Minecraft minecraft, int renderTick, DeltaTracker deltaTracker);

    public void clear() {

    }

}
