package voltaic.client.render;

import java.util.Random;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.SimpleModelWrapper;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import voltaic.prefab.tile.GenericTile;

/**
 * A basic abstract class for BlockEntityRenderer that allows for the storage of
 * utility methods amongst other things
 * 
 * @author skip999
 *
 * @param <T>
 */
public abstract class AbstractTileRenderer<T extends GenericTile> implements BlockEntityRenderer<T> {

    protected BlockEntityRendererProvider.Context context;
    protected final Random random;

    public AbstractTileRenderer(BlockEntityRendererProvider.Context context) {
	this.context = context;
	random = new Random();
    }

    public long getGameTime() {
	Level level = level();
	return level != null ? level.getGameTime() : 0;
    }

    public Minecraft minecraft() {
	return Minecraft.getInstance();
    }

    public @Nullable ClientLevel level() {
	return minecraft().level;
    }

    /**
     * A decorative block model that is not bound to any blockstate, e.g. the
     * windmill blades.
     * <p>
     * MC 1.21.5 deleted {@code BakedModel} and
     * {@code ModelManager#getModel(ResourceLocation)}. Such a model is now a
     * <em>standalone</em> model: register it once in
     * {@code ModelEvent.RegisterStandalone} under a {@link StandaloneModelKey} you
     * keep, then fetch the baked {@link SimpleModelWrapper} with that same key.
     * Keys are compared by identity, so the field holding the key has to be the one
     * used for both registration and lookup.
     *
     * @return the baked geometry, or {@code null} when the model was never
     *         registered or failed to bake
     */
    public @Nullable SimpleModelWrapper getModel(StandaloneModelKey<SimpleModelWrapper> key) {
	return Minecraft.getInstance().getModelManager().getStandaloneModel(key);
    }

    /**
     * The id of a standalone model, i.e. the {@code models/<folder>/<path>.json}
     * file behind it.
     */
    public static StandaloneModelKey<SimpleModelWrapper> standaloneKey(ResourceLocation modelId) {
	return new StandaloneModelKey<>(() -> modelId.toString());
    }

    public void renderItem(ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack poseStack,
	    MultiBufferSource bufferSource, @Nullable Level world, int seed) {
	Minecraft.getInstance().getItemRenderer().renderStatic(stack, context, light, overlay, poseStack, bufferSource,
		world, seed);
    }

    /**
     * MC 1.21.5 appended a {@code Vec3 cameraPos} argument to
     * {@code BlockEntityRenderer#render}. It is the camera position in world
     * coordinates, which replaces the old pattern of deriving it from
     * {@code Minecraft#hitResult} or the level; pass it on when a renderer needs
     * billboarding, distance fading or view-dependent offsets.
     */
    @Override
    public abstract void render(T tile, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
	    int packedLight, int packedOverlay, Vec3 cameraPos);

    public AABB aabb(double x0, double y0, double z0, double x1, double y1, double z1) {
	return new AABB(x0 / 16.0F, y0 / 16.0F, z0 / 16.0F, x1 / 16.0F, y1 / 16.0F, z1 / 16.0F);
    }

}
