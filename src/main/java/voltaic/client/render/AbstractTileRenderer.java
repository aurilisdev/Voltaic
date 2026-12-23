package voltaic.client.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import voltaic.prefab.tile.GenericTile;

/**
 * A basic abstract class for BlockEntityRenderer that allows for the storage of
 * utility methods amongst other things.
 * <p>
 * MC 1.21.9 split {@code BlockEntityRenderer#render} into an extract/submit
 * pair: live geometry may no longer be emitted while the block entity is at
 * hand, only captured data drawn later from submit nodes. This class keeps the
 * old shape for subclasses: {@link #render} still runs with the tile, a pose
 * stack and a buffer source, but it now runs during extraction and the buffer
 * source only records. Recorded vertices live in block-local space (the hook
 * receives a fresh identity pose stack; the camera-relative offset is applied
 * again at submit time), only the attributes actually set on a vertex are
 * replayed, and nothing mutable is retained: item stacks are copied and
 * resolved into immutable render states while the tile is still loaded.
 * 
 * @author skip999
 *
 * @param <T>
 */
public abstract class AbstractTileRenderer<T extends GenericTile>
	implements BlockEntityRenderer<T, AbstractTileRenderer.TileRenderState> {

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
     * {@code ModelManager#getModel(Identifier)}. Such a model is now a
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
    public static StandaloneModelKey<SimpleModelWrapper> standaloneKey(Identifier modelId) {
	return new StandaloneModelKey<>(() -> modelId.toString());
    }

    /**
     * The old {@code BlockEntityRenderer#render} hook, now invoked during render
     * state extraction instead of drawing. Draw through the given {@code poseStack}
     * and {@code bufferSource} as before: everything emitted is recorded and
     * replayed from submit nodes once extraction has finished. Do not retain the
     * tile, the stack or the buffer source beyond this call.
     */
    public abstract void render(@NonNull T tile, float partialTick, PoseStack poseStack,
	    GeometryBufferSource bufferSource, int packedLight, int packedOverlay, Vec3 cameraPos);

    /**
     * Draws an item stack at the current pose of {@code poseStack}, replacing the
     * deleted {@code ItemRenderer#renderStatic}. The stack is copied and resolved
     * into an immutable {@link ItemStackRenderState} right away - like vanilla's
     * shelf renderer - and submitted through the recorded buffer source, so it
     * follows the same extract/submit lifetime as the geometry above.
     */
    public void renderItem(ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack poseStack,
	    GeometryBufferSource bufferSource, @Nullable Level world, int seed) {
	if (stack.isEmpty())
	    return;
	if (!(bufferSource instanceof RecordingMultiBufferSource recording))
	    throw new IllegalStateException(
		    "renderItem must be called with the buffer source handed to AbstractTileRenderer#render");
	ItemStackRenderState itemState = new ItemStackRenderState();
	Minecraft.getInstance().getItemModelResolver().updateForTopItem(itemState, stack.copy(), context,
		world != null ? world : level(), null, seed);
	recording.state.items.add(new RecordedItem(itemState, poseStack.last().copy(), light, overlay));
    }

    @Override
    public TileRenderState createRenderState() {
	return new TileRenderState();
    }

    @Override
    public void extractRenderState(@SuppressWarnings("null") @NonNull T tile, @SuppressWarnings("null")     TileRenderState state, float partialTick, Vec3 cameraPos,
	    ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
	BlockEntityRenderState.extractBase(tile, state, crumblingOverlay);
	state.geometry.clear();
	state.items.clear();
	render(tile, partialTick, new PoseStack(), new RecordingMultiBufferSource(state), state.lightCoords,
		OverlayTexture.NO_OVERLAY, cameraPos);
    }

    @Override
    public void submit(@SuppressWarnings("null")     TileRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
	    CameraRenderState camera) {
	for (RecordedGeometry geometry : state.geometry.values()) {
	    if (geometry.count == 0)
		continue;
	    collector.submitCustomGeometry(poseStack, geometry.type, (last, out) -> geometry.replay(last, out));
	}
	for (RecordedItem item : state.items) {
	    poseStack.pushPose();
	    // The recorded pose is block-local; keep the dispatcher's camera-relative
	    // translation.
	    poseStack.mulPose(item.pose.pose());
	    item.state.submit(poseStack, collector, item.light, item.overlay, 0);
	    poseStack.popPose();
	}
    }

    /** The render state: block entity base data plus everything recorded above. */
    public static class TileRenderState extends BlockEntityRenderState {
	final Map<RenderType, RecordedGeometry> geometry = new LinkedHashMap<>();
	final List<RecordedItem> items = new ArrayList<>();
    }

    private record RecordedItem(ItemStackRenderState state, PoseStack.Pose pose, int light, int overlay) {
    }

    /**
     * A {@link GeometryBufferSource} that records vertices per render type instead
     * of drawing them. Storage is a flat float array, one 16-float slot per vertex:
     * position, normal, colour and the three UV pairs, plus a per-vertex flag word
     * saying which attributes were actually set, so replaying never touches an
     * attribute a format does not have.
     */
    static final class RecordingMultiBufferSource implements GeometryBufferSource {
	// 26.3: STRIDE widened for UV3 (slots 15-16); slot 17 reserved to keep the
	// stride even.
	static final int STRIDE = 18;
	static final int OFF_X = 0, OFF_NX = 3, OFF_COLOR = 6, OFF_UV0 = 7, OFF_UV1 = 9, OFF_UV2 = 11, OFF_FLAGS = 13,
		OFF_WIDTH = 14, OFF_UV3 = 15;
	static final int FLAG_COLOR = 1, FLAG_UV0 = 2, FLAG_UV1 = 4, FLAG_UV2 = 8, FLAG_NORMAL = 16, FLAG_WIDTH = 32,
		FLAG_UV3 = 64;

	final TileRenderState state;

	RecordingMultiBufferSource(TileRenderState state) {
	    this.state = state;
	}

	@Override
	public VertexConsumer getBuffer(RenderType type) {
	    RecordedGeometry geometry = state.geometry.computeIfAbsent(type, RecordedGeometry::new);
	    return new RecordingVertexConsumer(geometry);
	}
    }

    static final class RecordedGeometry {
	static final Vector3f POS = new Vector3f();
	static final Vector3f NRM = new Vector3f();

	final RenderType type;
	float[] data = new float[RecordingMultiBufferSource.STRIDE * 64];
	int count;

	RecordedGeometry(RenderType type) {
	    this.type = type;
	}

	void ensureCapacity(int vertices) {
	    if (vertices * RecordingMultiBufferSource.STRIDE > data.length) {
		float[] grown = new float[data.length * 2];
		System.arraycopy(data, 0, grown, 0, data.length);
		data = grown;
	    }
	}

	int startVertex() {
	    ensureCapacity(count + 1);
	    return count++ * RecordingMultiBufferSource.STRIDE;
	}

	void replay(PoseStack.Pose last, VertexConsumer out) {
	    Matrix4f pose = last.pose();
	    Matrix3f normal = last.normal();
	    for (int i = 0; i < count; i++) {
		int base = i * RecordingMultiBufferSource.STRIDE;
		float[] data = this.data;
		int flags = (int) data[base + RecordingMultiBufferSource.OFF_FLAGS];
		pose.transformPosition(data[base], data[base + 1], data[base + 2], POS);
		out.addVertex(POS.x(), POS.y(), POS.z());
		if ((flags & RecordingMultiBufferSource.FLAG_COLOR) != 0) {
		    // Packed ARGB values such as white are NaNs as floats; preserve their payload.
		    out.setColor(Float.floatToRawIntBits(data[base + RecordingMultiBufferSource.OFF_COLOR]));
		}
		if ((flags & RecordingMultiBufferSource.FLAG_UV0) != 0) {
		    out.setUv(data[base + RecordingMultiBufferSource.OFF_UV0],
			    data[base + RecordingMultiBufferSource.OFF_UV0 + 1]);
		}
		if ((flags & RecordingMultiBufferSource.FLAG_UV1) != 0) {
		    out.setUv1((int) data[base + RecordingMultiBufferSource.OFF_UV1],
			    (int) data[base + RecordingMultiBufferSource.OFF_UV1 + 1]);
		}
		if ((flags & RecordingMultiBufferSource.FLAG_UV2) != 0) {
		    out.setUv2((int) data[base + RecordingMultiBufferSource.OFF_UV2],
			    (int) data[base + RecordingMultiBufferSource.OFF_UV2 + 1]);
		}
		if ((flags & RecordingMultiBufferSource.FLAG_UV3) != 0) {
		    out.setUv3(data[base + RecordingMultiBufferSource.OFF_UV3],
			    data[base + RecordingMultiBufferSource.OFF_UV3 + 1]);
		}
		if ((flags & RecordingMultiBufferSource.FLAG_NORMAL) != 0) {
		    normal.transform(data[base + RecordingMultiBufferSource.OFF_NX],
			    data[base + RecordingMultiBufferSource.OFF_NX + 1],
			    data[base + RecordingMultiBufferSource.OFF_NX + 2], NRM);
		    out.setNormal(NRM.x(), NRM.y(), NRM.z());
		}
		if ((flags & RecordingMultiBufferSource.FLAG_WIDTH) != 0) {
		    out.setLineWidth(data[base + RecordingMultiBufferSource.OFF_WIDTH]);
		}
	    }
	}
    }

    static final class RecordingVertexConsumer implements VertexConsumer {
	private final RecordedGeometry geometry;
	private int base = -1;

	RecordingVertexConsumer(RecordedGeometry geometry) {
	    this.geometry = geometry;
	}

	@Override
	public VertexConsumer addVertex(float x, float y, float z) {
	    base = geometry.startVertex();
	    float[] data = geometry.data;
	    data[base] = x;
	    data[base + 1] = y;
	    data[base + 2] = z;
	    data[base + RecordingMultiBufferSource.OFF_FLAGS] = 0;
	    return this;
	}

	@Override
	public VertexConsumer setColor(int r, int g, int b, int a) {
	    return setColor((a << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF));
	}

	@Override
	public VertexConsumer setColor(int color) {
	    if (base >= 0) {
		geometry.data[base + RecordingMultiBufferSource.OFF_COLOR] = Float.intBitsToFloat(color);
		geometry.data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) geometry.data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_COLOR;
	    }
	    return this;
	}

	@Override
	public VertexConsumer setUv(float u, float v) {
	    if (base >= 0) {
		geometry.data[base + RecordingMultiBufferSource.OFF_UV0] = u;
		geometry.data[base + RecordingMultiBufferSource.OFF_UV0 + 1] = v;
		geometry.data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) geometry.data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_UV0;
	    }
	    return this;
	}

	@Override
	public VertexConsumer setUv1(int u, int v) {
	    if (base >= 0) {
		geometry.data[base + RecordingMultiBufferSource.OFF_UV1] = u;
		geometry.data[base + RecordingMultiBufferSource.OFF_UV1 + 1] = v;
		geometry.data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) geometry.data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_UV1;
	    }
	    return this;
	}

	@Override
	public VertexConsumer setUv2(int u, int v) {
	    if (base >= 0) {
		geometry.data[base + RecordingMultiBufferSource.OFF_UV2] = u;
		geometry.data[base + RecordingMultiBufferSource.OFF_UV2 + 1] = v;
		geometry.data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) geometry.data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_UV2;
	    }
	    return this;
	}

	@Override
	public VertexConsumer setUv3(float u, float v) {
	    if (base >= 0) {
		geometry.data[base + RecordingMultiBufferSource.OFF_UV3] = u;
		geometry.data[base + RecordingMultiBufferSource.OFF_UV3 + 1] = v;
		geometry.data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) geometry.data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_UV3;
	    }
	    return this;
	}

	@Override
	public VertexConsumer setNormal(float x, float y, float z) {
	    if (base >= 0) {
		float[] data = geometry.data;
		data[base + RecordingMultiBufferSource.OFF_NX] = x;
		data[base + RecordingMultiBufferSource.OFF_NX + 1] = y;
		data[base + RecordingMultiBufferSource.OFF_NX + 2] = z;
		data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_NORMAL;
	    }
	    return this;
	}

	@Override
	public VertexConsumer setLineWidth(float width) {
	    if (base >= 0) {
		geometry.data[base + RecordingMultiBufferSource.OFF_WIDTH] = width;
		geometry.data[base + RecordingMultiBufferSource.OFF_FLAGS] = (int) geometry.data[base
			+ RecordingMultiBufferSource.OFF_FLAGS] | RecordingMultiBufferSource.FLAG_WIDTH;
	    }
	    return this;
	}
    }

    public AABB aabb(double x0, double y0, double z0, double x1, double y1, double z1) {
	return new AABB(x0 / 16.0F, y0 / 16.0F, z0 / 16.0F, x1 / 16.0F, y1 / 16.0F, z1 / 16.0F);
    }

}