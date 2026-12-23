package voltaic.prefab.utilities;

import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.Voltaic;
import voltaic.client.misc.FluidClientInfo;
import voltaic.client.render.GeometryBufferSource;
import voltaic.common.block.states.VoltaicBlockStates;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderingUtils {

    public static final boolean[] ALL_FACES = { true, true, true, true, true, true }; // DUNSWE

    public static void renderStar(PoseStack stack, GeometryBufferSource bufferIn, float time, int starFrags, float r,
	    float g, float b, float a, boolean star) {
	stack.pushPose();
	try {
	    float f5 = time / 200.0F;
	    Random random = new Random(432L);
	    VertexConsumer vertexconsumer2 = bufferIn.getBuffer(RenderTypes.lightning());
	    stack.pushPose();
	    stack.translate(0.0D, -1.0D, 0.0D);

	    for (int i = 0; i < starFrags; ++i) {
		stack.rotate(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.XP));
		stack.rotate(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.YP));
		stack.rotate(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.ZP));
		stack.rotate(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.XP));
		stack.rotate(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.YP));
		stack.rotate(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F + f5 * 90.0F, MathUtils.ZP));
		// stack.mulPose(XP.rotationDegrees(random.nextFloat() * 360.0F));
		// stack.mulPose(YP.rotationDegrees(random.nextFloat() * 360.0F));
		// stack.mulPose(ZP.rotationDegrees(random.nextFloat() * 360.0F));
		// stack.mulPose(XP.rotationDegrees(random.nextFloat() * 360.0F));
		// stack.mulPose(YP.rotationDegrees(random.nextFloat() * 360.0F));
		// stack.mulPose(ZP.rotationDegrees(random.nextFloat() * 360.0F + f5 * 90.0F));
		float f3 = random.nextFloat() * 20.0F + 1.0F;
		float f4 = random.nextFloat() * 2.0F + 1.0F + (star ? 0 : 100);
		Matrix4f matrix4f = stack.last().pose();
		vertexconsumer2.addVertex(matrix4f, 0.0F, 0.0F, 0.0F).setColor((int) (255 * r), (int) (255 * g),
			(int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, -0.866f * f4, f3, -0.5F * f4).setColor((int) (255 * r),
			(int) (255 * g), (int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, -0.866f * f4, f3, -0.5F * f4).setColor((int) (255 * r),
			(int) (255 * g), (int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, 0.0F, 0.0F, 0.0F).setColor((int) (255 * r), (int) (255 * g),
			(int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, -0.866f * f4, f3, -0.5F * f4).setColor((int) (255 * r),
			(int) (255 * g), (int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, 0.0F, f3, 1.0F * f4).setColor((int) (255 * r), (int) (255 * g),
			(int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, 0.0F, 0.0F, 0.0F).setColor((int) (255 * r), (int) (255 * g),
			(int) (255 * b), (int) (255 * a));
		vertexconsumer2.addVertex(matrix4f, -0.866f * f4, f3, -0.5F * f4).setColor((int) (255 * r),
			(int) (255 * g), (int) (255 * b), (int) (255 * a));
	    }

	    stack.popPose();
	    // MC 26.2: the BufferSource end-batch flush is gone with MultiBufferSource;
	    // a geometry buffer source records for replay, so nothing has to be flushed.
	} catch (Exception e) {
	    e.printStackTrace();
	}
	stack.popPose();
    }

    /**
     * Draws an arbitrary baked block model - one that is not bound to a blockstate,
     * i.e. a standalone model such as the windmill blades or a lathe part.
     * <p>
     * MC 1.21.5 deleted {@code BakedModel} and the {@code ItemRenderer.renderItem}
     * overload that took one, so the geometry is handed to vanilla's own block
     * tesselator instead: {@code ModelBlockRenderer#tesselateBlock} consumes
     * {@link BlockStateModelPart}s, which is exactly what a baked standalone model
     * is now. Passing the part as-is keeps its quads, ambient occlusion flag and
     * render type, so the result matches the 1.21.4 output.
     * <p>
     * The caller's pose is still the pivot at the model's center: the geometry is
     * centred on the block origin here, as {@code ItemRenderer} did before.
     *
     * @param part            the baked geometry to draw; {@code null} draws nothing
     * @param combinedLightIn packed light at the machine, not the model's local
     *                        origin
     */
    public static void renderModel(@Nullable BlockStateModelPart part, ChunkSectionLayer type, PoseStack stack,
	    GeometryBufferSource buffer, int combinedLightIn, int combinedOverlayIn) {
	renderModel(part, type, stack, buffer, combinedLightIn, combinedOverlayIn, true);
    }

    /**
     * Draws a model whose coordinates are already centred on its origin, without
     * the additional block-model recentring.
     */
    public static void renderModelAtOrigin(@Nullable BlockStateModelPart part, ChunkSectionLayer type,
	    PoseStack stack, GeometryBufferSource buffer, int combinedLightIn, int combinedOverlayIn) {
	renderModel(part, type, stack, buffer, combinedLightIn, combinedOverlayIn, false);
    }

    private static void renderModel(@Nullable BlockStateModelPart part, ChunkSectionLayer type, PoseStack stack,
	    GeometryBufferSource buffer, int combinedLightIn, int combinedOverlayIn, boolean centerModel) {
	if (part == null)
	    return;

	// MC 26.1: ModelBlockRenderer#tesselateBlock is driven by a BlockStateModel and
	// reports each quad through a BlockQuadOutput. The standalone part is wrapped
	// as
	// a single-part model, exactly like vanilla's BlockFeatureRenderer does for its
	// block-model submits, and every quad lands in the buffer matching its own
	// baked
	// layer - which also settles the old TODO about transparent faces sharing one
	// render type. The `type` argument only documented the intended layer before;
	// per-quad layers now decide, so it is unused but kept for binary compatibility
	// with downstream callers.
	final ClientLevel level = Minecraft.getInstance().level;
	if (level == null)
	    return;

	// The synthetic air block at the origin has no meaningful neighbours for
	// ambient occlusion.
	ModelBlockRenderer tesselator = new ModelBlockRenderer(false, false, Minecraft.getInstance().getBlockColors());
	stack.pushPose();
	try {
	    if (centerModel) {
		stack.translate(-0.5F, -0.5F, -0.5F);
	    }
	    tesselator.tesselateBlock((x, y, z, quad, instance) -> {
		VertexConsumer consumer = buffer.getBuffer(switch (quad.materialInfo().layer()) {
		case SOLID -> RenderTypes.solidMovingBlock();
		case CUTOUT -> RenderTypes.cutoutMovingBlock();
		case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
		});
		instance.setLightCoords(combinedLightIn);
		instance.setOverlayCoords(combinedOverlayIn);
		consumer.putBakedQuad(stack.last(), quad, instance);
	    }, 0.0F, 0.0F, 0.0F, level, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), new SinglePartModel(part), 0L);
	} finally {
	    stack.popPose();
	}
    }

    /**
     * Exposes a single baked geometry part as the model contract
     * {@code ModelBlockRenderer} expects.
     */
    private record SinglePartModel(BlockStateModelPart part) implements BlockStateModel {

	@Override
	@Deprecated
	public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
	    output.add(part);
	}

	@Override
	@Deprecated
	public Material.Baked particleMaterial() {
	    return part.particleMaterial();
	}

	@Override
	@Deprecated
	@BakedQuad.MaterialFlags
	public int materialFlags() {
	    return part.materialFlags();
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos,
		net.minecraft.world.level.block.state.BlockState state, RandomSource random,
		List<BlockStateModelPart> output) {
	    output.add(part);
	}
    }

    public static void prepareRotationalTileModel(BlockEntity tile, PoseStack stack) {
	BlockState state = tile.getBlockState();
	stack.translate(0.5, 7.0 / 16.0, 0.5);
	if (state.hasProperty(VoltaicBlockStates.FACING)) {
	    Direction facing = state.getValue(VoltaicBlockStates.FACING);
	    if (facing == Direction.NORTH) {
		stack.rotate(MathUtils.rotQuaternionDeg(0, 90, 0));
		// stack.mulPose(new Quaternionf(0, 90, 0, true));
	    } else if (facing == Direction.SOUTH) {
		stack.rotate(MathUtils.rotQuaternionDeg(0, 270, 0));
		// stack.mulPose(new Quaternionf(0, 270, 0, true));
	    } else if (facing == Direction.WEST) {
		stack.rotate(MathUtils.rotQuaternionDeg(0, 180, 0));
		// stack.mulPose(new Quaternionf(0, 180, 0, true));
	    }
	}
    }

    public static void renderSolidColorBox(PoseStack stack, Minecraft minecraft, VertexConsumer builder, AABB box,
	    float r, float g, float b, float a, int light, int overlay, boolean[] renderedFaces) {
	TextureAtlasSprite sp = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
		.getSprite(Voltaic.vanillarl("block/white_wool"));
	renderFilledBox(stack, builder, box, r, g, b, a, sp.getU0(), sp.getV0(), sp.getU1(), sp.getV1(), light, overlay,
		renderedFaces);
    }

    public static void renderFluidBox(PoseStack stack, Minecraft minecraft, VertexConsumer builder, AABB box,
	    FluidStack fluidStack, int light, int overlay, boolean[] renderedFaces) {
	// MC 26.1: texture id and tint come from the fluid type's fields / the baked
	// FluidModel's tint source instead of IClientFluidTypeExtensions.
	TextureAtlasSprite sp = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
		.getSprite(FluidClientInfo.getStillTexture(fluidStack.getFluid()));
	Color color = new Color(FluidClientInfo.getTintColor(fluidStack));
	renderFilledBox(stack, builder, box, color.rFloat(), color.gFloat(), color.bFloat(), color.aFloat(), sp.getU0(),
		sp.getV0(), sp.getU1(), sp.getV1(), light, overlay, renderedFaces);
    }

    public static void renderFilledBox(PoseStack stack, VertexConsumer builder, AABB box, float r, float g, float b,
	    float a, float uMin, float vMin, float uMax, float vMax, int light, int overlay, boolean[] renderedFaces) {
	Matrix4f matrix4f = stack.last().pose();
	PoseStack.Pose pose = stack.last();

	float minX = (float) box.minX;
	float minY = (float) box.minY;
	float minZ = (float) box.minZ;
	float maxX = (float) box.maxX;
	float maxY = (float) box.maxY;
	float maxZ = (float) box.maxZ;

	// Down
	if (renderedFaces[0]) {
	    builder.addVertex(matrix4f, minX, minY, minZ).setColor(r, g, b, a).setUv(uMin, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, -1, 0);
	    builder.addVertex(matrix4f, maxX, minY, minZ).setColor(r, g, b, a).setUv(uMax, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, -1, 0);
	    builder.addVertex(matrix4f, maxX, minY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, -1, 0);
	    builder.addVertex(matrix4f, minX, minY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, -1, 0);
	}

	// Up
	if (renderedFaces[1]) {
	    builder.addVertex(matrix4f, maxX, maxY, minZ).setColor(r, g, b, a).setUv(uMin, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 1, 0);
	    builder.addVertex(matrix4f, minX, maxY, minZ).setColor(r, g, b, a).setUv(uMax, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 1, 0);
	    builder.addVertex(matrix4f, minX, maxY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 1, 0);
	    builder.addVertex(matrix4f, maxX, maxY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 1, 0);
	}

	// North
	if (renderedFaces[2]) {
	    builder.addVertex(matrix4f, minX, maxY, minZ).setColor(r, g, b, a).setUv(uMin, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, -1);
	    builder.addVertex(matrix4f, maxX, maxY, minZ).setColor(r, g, b, a).setUv(uMax, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, -1);
	    builder.addVertex(matrix4f, maxX, minY, minZ).setColor(r, g, b, a).setUv(uMax, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, -1);
	    builder.addVertex(matrix4f, minX, minY, minZ).setColor(r, g, b, a).setUv(uMin, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, -1);
	}

	// South
	if (renderedFaces[3]) {
	    builder.addVertex(matrix4f, maxX, maxY, maxZ).setColor(r, g, b, a).setUv(uMin, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, 1);
	    builder.addVertex(matrix4f, minX, maxY, maxZ).setColor(r, g, b, a).setUv(uMax, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, 1);
	    builder.addVertex(matrix4f, minX, minY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, 1);
	    builder.addVertex(matrix4f, maxX, minY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 0, 0, 1);
	}

	// West
	if (renderedFaces[4]) {
	    builder.addVertex(matrix4f, minX, maxY, maxZ).setColor(r, g, b, a).setUv(uMin, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, -1, 0, 0);
	    builder.addVertex(matrix4f, minX, maxY, minZ).setColor(r, g, b, a).setUv(uMax, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, -1, 0, 0);
	    builder.addVertex(matrix4f, minX, minY, minZ).setColor(r, g, b, a).setUv(uMax, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, -1, 0, 0);
	    builder.addVertex(matrix4f, minX, minY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, -1, 0, 0);
	}

	// East
	if (renderedFaces[5]) {
	    builder.addVertex(matrix4f, maxX, maxY, minZ).setColor(r, g, b, a).setUv(uMin, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 1, 0, 0);
	    builder.addVertex(matrix4f, maxX, maxY, maxZ).setColor(r, g, b, a).setUv(uMax, vMin).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 1, 0, 0);
	    builder.addVertex(matrix4f, maxX, minY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 1, 0, 0);
	    builder.addVertex(matrix4f, maxX, minY, minZ).setColor(r, g, b, a).setUv(uMin, vMax).setOverlay(overlay)
		    .setLight(light).setNormal(pose, 1, 0, 0);
	}

    }

    public static void renderFilledBoxNoOverlay(PoseStack stack, VertexConsumer builder, AABB box, float r, float g,
	    float b, float a, float uMin, float vMin, float uMax, float vMax, int light, boolean[] renderedFaces) {
	Matrix4f matrix4f = stack.last().pose();
	PoseStack.Pose pose = stack.last();

	float minX = (float) box.minX;
	float minY = (float) box.minY;
	float minZ = (float) box.minZ;
	float maxX = (float) box.maxX;
	float maxY = (float) box.maxY;
	float maxZ = (float) box.maxZ;

	// Down
	if (renderedFaces[0]) {
	    builder.addVertex(matrix4f, minX, minY, minZ).setColor(r, g, b, a).setUv(uMin, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
	    builder.addVertex(matrix4f, maxX, minY, minZ).setColor(r, g, b, a).setUv(uMax, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
	    builder.addVertex(matrix4f, maxX, minY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
	    builder.addVertex(matrix4f, minX, minY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, -1, 0);
	}

	// Up
	if (renderedFaces[1]) {
	    builder.addVertex(matrix4f, maxX, maxY, minZ).setColor(r, g, b, a).setUv(uMin, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
	    builder.addVertex(matrix4f, minX, maxY, minZ).setColor(r, g, b, a).setUv(uMax, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
	    builder.addVertex(matrix4f, minX, maxY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
	    builder.addVertex(matrix4f, maxX, maxY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
	}

	// North
	if (renderedFaces[2]) {
	    builder.addVertex(matrix4f, minX, maxY, minZ).setColor(r, g, b, a).setUv(uMin, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, -1);
	    builder.addVertex(matrix4f, maxX, maxY, minZ).setColor(r, g, b, a).setUv(uMax, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, -1);
	    builder.addVertex(matrix4f, maxX, minY, minZ).setColor(r, g, b, a).setUv(uMax, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, -1);
	    builder.addVertex(matrix4f, minX, minY, minZ).setColor(r, g, b, a).setUv(uMin, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, -1);
	}

	// South
	if (renderedFaces[3]) {
	    builder.addVertex(matrix4f, maxX, maxY, maxZ).setColor(r, g, b, a).setUv(uMin, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
	    builder.addVertex(matrix4f, minX, maxY, maxZ).setColor(r, g, b, a).setUv(uMax, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
	    builder.addVertex(matrix4f, minX, minY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
	    builder.addVertex(matrix4f, maxX, minY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
	}

	// West
	if (renderedFaces[4]) {
	    builder.addVertex(matrix4f, minX, maxY, maxZ).setColor(r, g, b, a).setUv(uMin, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, -1, 0, 0);
	    builder.addVertex(matrix4f, minX, maxY, minZ).setColor(r, g, b, a).setUv(uMax, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, -1, 0, 0);
	    builder.addVertex(matrix4f, minX, minY, minZ).setColor(r, g, b, a).setUv(uMax, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, -1, 0, 0);
	    builder.addVertex(matrix4f, minX, minY, maxZ).setColor(r, g, b, a).setUv(uMin, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, -1, 0, 0);
	}

	// East
	if (renderedFaces[5]) {
	    builder.addVertex(matrix4f, maxX, maxY, minZ).setColor(r, g, b, a).setUv(uMin, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
	    builder.addVertex(matrix4f, maxX, maxY, maxZ).setColor(r, g, b, a).setUv(uMax, vMin)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
	    builder.addVertex(matrix4f, maxX, minY, maxZ).setColor(r, g, b, a).setUv(uMax, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
	    builder.addVertex(matrix4f, maxX, minY, minZ).setColor(r, g, b, a).setUv(uMin, vMax)
		    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
	}

    }

    public static void renderItemScaled(GuiGraphicsExtractor graphics, Item item, int x, int y, float scale) {
	ItemStack stack = new ItemStack(item);

	// MC 1.21.11 removed ItemRenderer#renderStatic; GuiGraphicsExtractor.renderItem
	// captures
	// the current GUI pose transform, so the legacy centre-based scaling is
	// restored
	// properly here: translate to the 16px icon centre, scale about it, draw at
	// -8,-8.
	// This also resolves the 1.21.8 TODO that flagged placement as unverified.
	graphics.pose().pushMatrix();
	graphics.pose().translate(x + 8.0F, y + 8.0F);
	graphics.pose().scale(scale, scale);
	graphics.item(stack, -8, -8);
	graphics.pose().popMatrix();

    }

    // MC 1.21.5 removed blitCustomShader and bindTexture with them: RenderSystem no
    // longer takes a
    // CompiledShaderProgram or a Identifier (only a GpuTexture), and every
    // GUI blit in Volt now
    // goes through GuiGraphicsExtractor, which binds the texture and configures the
    // pipeline
    // itself. Neither had
    // a caller left, so both were dropped rather than reimplemented against an API
    // they cannot use.

    public static void setShaderColor(Color color) {
	// TODO(1.21.8-open-question):
	// RenderSystem.setShaderColor(float,float,float,float) was removed in MC 1.21.8
	// and GuiGraphicsExtractor exposes no global shader-colour state either. GUI
	// tinting now
	// requires a per-blit colour passed via the colour-taking blitSprite/blit
	// overloads at each call site. Left as a no-op so the seven
	// setShaderColor/resetShaderColor caller pairs still compile; visual tinting is
	// lost until those sites are migrated. See PORTING_NOTES_1.21.8.md.
    }

    public static RenderType beaconType() {
	return RenderTypes.beaconBeam(Voltaic.vanillarl("textures/entity/beacon_beam.png"), true);
    }

    public static void resetShaderColor() {
	RenderingUtils.setShaderColor(Color.WHITE);
    }
}
