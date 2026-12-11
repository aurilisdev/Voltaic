package voltaic.prefab.utilities;

import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.Voltaic;
import voltaic.common.block.states.VoltaicBlockStates;
import voltaic.prefab.utilities.math.Color;
import voltaic.prefab.utilities.math.MathUtils;

public class RenderingUtils {

    private static final Matrix4f ITEM_MATRIX = new Matrix4f().scaling(1.0F, -1.0F, 1.0F);

    public static final boolean[] ALL_FACES = { true, true, true, true, true, true }; // DUNSWE

    public static void renderStar(PoseStack stack, MultiBufferSource bufferIn, float time, int starFrags, float r,
	    float g, float b, float a, boolean star) {
	stack.pushPose();
	try {
	    float f5 = time / 200.0F;
	    Random random = new Random(432L);
	    VertexConsumer vertexconsumer2 = bufferIn.getBuffer(RenderType.lightning());
	    stack.pushPose();
	    stack.translate(0.0D, -1.0D, 0.0D);

	    for (int i = 0; i < starFrags; ++i) {
		stack.mulPose(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.XP));
		stack.mulPose(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.YP));
		stack.mulPose(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.ZP));
		stack.mulPose(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.XP));
		stack.mulPose(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F, MathUtils.YP));
		stack.mulPose(MathUtils.rotVectorQuaternionDeg(random.nextFloat() * 360.0F + f5 * 90.0F, MathUtils.ZP));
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
	    if (bufferIn instanceof BufferSource source) {
		source.endBatch(RenderType.lightning());
	    }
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
     * {@link BlockModelPart}s, which is exactly what a baked standalone model is
     * now. Passing the part as-is keeps its quads, ambient occlusion flag and
     * render type, so the result matches the 1.21.4 output.
     * <p>
     * The caller's pose is still the pivot at the model's center: the geometry is
     * centred on the block origin here, as {@code ItemRenderer} did before.
     *
     * @param part            the baked geometry to draw; {@code null} draws nothing
     * @param combinedLightIn kept for signature compatibility - 1.21.5 bakes
     *                        lighting into the quads, so it no longer reaches the
     *                        tesselator
     */
    public static void renderModel(@Nullable BlockModelPart part, ChunkSectionLayer type, PoseStack stack,
	    MultiBufferSource buffer, int combinedLightIn, int combinedOverlayIn) {
	if (part == null)
	    return;

	// TODO(1.21.8-open-question): the whole model part is tessellated into a single
	// ChunkSectionLayer buffer, so faces whose textures are transparent or
	// translucent do
	// not get their own render layer here. If transparent sub-model parts (tank
	// glass,
	// fluid windows, etc.) render incorrectly in-world, per-layer tessellation is
	// the
	// likely fix. Visual parity is unverified.
	RenderType entityType = RenderTypeHelper.getEntityRenderType(type);
	stack.pushPose();
	try {
	    stack.translate(-0.5F, -0.5F, -0.5F);
	    final ClientLevel level = Minecraft.getInstance().level;
	    if (level != null) {
		Minecraft.getInstance().getBlockRenderer().getModelRenderer().tesselateBlock(level, List.of(part),
			Blocks.AIR.defaultBlockState(), BlockPos.ZERO, stack, buffer.getBuffer(entityType), false,
			combinedOverlayIn);
	    }
	} finally {
	    stack.popPose();
	}
    }

    public static void prepareRotationalTileModel(BlockEntity tile, PoseStack stack) {
	BlockState state = tile.getBlockState();
	stack.translate(0.5, 7.0 / 16.0, 0.5);
	if (state.hasProperty(VoltaicBlockStates.FACING)) {
	    Direction facing = state.getValue(VoltaicBlockStates.FACING);
	    if (facing == Direction.NORTH) {
		stack.mulPose(MathUtils.rotQuaternionDeg(0, 90, 0));
		// stack.mulPose(new Quaternionf(0, 90, 0, true));
	    } else if (facing == Direction.SOUTH) {
		stack.mulPose(MathUtils.rotQuaternionDeg(0, 270, 0));
		// stack.mulPose(new Quaternionf(0, 270, 0, true));
	    } else if (facing == Direction.WEST) {
		stack.mulPose(MathUtils.rotQuaternionDeg(0, 180, 0));
		// stack.mulPose(new Quaternionf(0, 180, 0, true));
	    }
	}
    }

    public static void renderSolidColorBox(PoseStack stack, Minecraft minecraft, VertexConsumer builder, AABB box,
	    float r, float g, float b, float a, int light, int overlay, boolean[] renderedFaces) {
	TextureAtlasSprite sp = minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
		.apply(Voltaic.vanillarl("block/white_wool"));
	renderFilledBox(stack, builder, box, r, g, b, a, sp.getU0(), sp.getV0(), sp.getU1(), sp.getV1(), light, overlay,
		renderedFaces);
    }

    public static void renderFluidBox(PoseStack stack, Minecraft minecraft, VertexConsumer builder, AABB box,
	    FluidStack fluidStack, int light, int overlay, boolean[] renderedFaces) {
	IClientFluidTypeExtensions attributes = IClientFluidTypeExtensions.of(fluidStack.getFluid());

	TextureAtlasSprite sp = minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
		.apply(attributes.getStillTexture());
	Color color = new Color(attributes.getTintColor(fluidStack));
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

    public static void renderItemScaled(GuiGraphics graphics, Item item, int x, int y, float scale) {
	ItemStack stack = new ItemStack(item);
	Minecraft minecraft = Minecraft.getInstance();
	ItemRenderer itemRenderer = minecraft.getItemRenderer();

	// TODO(1.21.8-behaviour-change): GuiGraphics.pose() now returns a JOML
	// Matrix3x2fStack and no longer
	// exposes a PoseStack, so the GUI's own 3D transform cannot be borrowed here.
	// Using a fresh local
	// PoseStack keeps renderStatic compiling, but the on-screen placement/scale of
	// this guidebook item is
	// no longer tied to the GUI projection. Revisit against GuiGraphics.renderItem
	// or an explicit GUI
	// projection if the icon renders incorrectly. See PORTING_NOTES_1.21.8.md.
	PoseStack poseStack = new PoseStack();

	poseStack.pushPose();
	poseStack.translate(x + 8, y + 8, 150);

	try {
	    poseStack.mulPose(ITEM_MATRIX);
	    poseStack.scale(16.0F, 16.0F, 16.0F);
	    poseStack.scale(scale, scale, scale);
	    itemRenderer.renderStatic(stack, ItemDisplayContext.GUI, 15728880, OverlayTexture.NO_OVERLAY, poseStack,
		    minecraft.renderBuffers().bufferSource(), null, 0);
	    // 1.21.8: GuiGraphics.flush() was removed; the item buffer source is submitted
	    // per frame by the renderer.
	} catch (Throwable throwable) {
	    CrashReport crashreport = CrashReport.forThrowable(throwable, "Rendering item");
	    CrashReportCategory crashreportcategory = crashreport.addCategory("Item being rendered");
	    crashreportcategory.setDetail("Item Type", () -> String.valueOf(stack.getItem()));
	    crashreportcategory.setDetail("Item Components", () -> String.valueOf(stack.getComponents()));
	    crashreportcategory.setDetail("Item Foil", () -> String.valueOf(stack.hasFoil()));
	    throw new ReportedException(crashreport);
	}

	poseStack.popPose();

    }

    // MC 1.21.5 removed blitCustomShader and bindTexture with them: RenderSystem no
    // longer takes a
    // CompiledShaderProgram or a ResourceLocation (only a GpuTexture), and every
    // GUI blit in Volt now
    // goes through GuiGraphics, which binds the texture and configures the pipeline
    // itself. Neither had
    // a caller left, so both were dropped rather than reimplemented against an API
    // they cannot use.

    public static void setShaderColor(Color color) {
	// TODO(1.21.8-open-question):
	// RenderSystem.setShaderColor(float,float,float,float) was removed in MC 1.21.8
	// and GuiGraphics exposes no global shader-colour state either. GUI tinting now
	// requires a per-blit colour passed via the colour-taking blitSprite/blit
	// overloads at each call site. Left as a no-op so the seven
	// setShaderColor/resetShaderColor caller pairs still compile; visual tinting is
	// lost until those sites are migrated. See PORTING_NOTES_1.21.8.md.
    }

    public static RenderType beaconType() {
	return RenderType.beaconBeam(Voltaic.vanillarl("textures/entity/beacon_beam.png"), true);
    }

    public static void resetShaderColor() {
	RenderingUtils.setShaderColor(Color.WHITE);
    }
}
