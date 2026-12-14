package voltaic.client.model.block.bakerytypes;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.block.model.SimpleModelWrapper;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import voltaic.Voltaic;
import voltaic.api.multiblock.assemblybased.MultiblockSlaveNode;
import voltaic.client.VoltaicClientRegister;
import voltaic.client.model.block.modelproperties.ModelPropertySlaveNode;

/**
 * The multiblock slave node block model.
 * <p>
 * MC 1.21.5 deleted {@code BakedModel} and NeoForge's
 * {@code IDynamicBakedModel}, and moved custom models from the model file to
 * the <em>blockstate</em> file, so this is now a
 * {@link CustomUnbakedBlockStateModel} reached through a {@code "type"} key in
 * a blockstate variant rather than an {@code UnbakedModelLoader} reached
 * through {@code "loader"} in a model file. It is registered in
 * {@link VoltaicClientRegister#registerBlockStateModels}.
 * <p>
 * The emitted blockstate JSON is:
 *
 * <pre>
 * { "variants": { "": { "type": "voltaic:volltaicslavenodeloader" } } }
 * </pre>
 *
 * which replaces the 1.21.4 model file carrying {@code "loader"}, an inline
 * {@code "model"} object and a {@code render_type}. The referenced multiblock
 * geometry is no longer a parent: which of the six baked variants to draw is
 * decided per block position, from the slave node tile's own model id and
 * facing, which 1.21.5 hands to geometry collection through the level argument.
 */
public final class SlaveNodeModelLoader {

    /**
     * The blockstate model type id. Kept - typo included - identical to the old
     * model-loader id, so existing wiring and documentation stay meaningful; only
     * the JSON key it is read from changed.
     */
    public static final Identifier ID = Voltaic.rl("volltaicslavenodeloader");

    private SlaveNodeModelLoader() {
    }

    /**
     * Unbaked slave node model: nothing to resolve, because all geometry is baked
     * separately.
     */
    public record Unbaked(boolean ambientOcclusion) implements CustomUnbakedBlockStateModel {

	public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance
		.group(Codec.BOOL.optionalFieldOf("ambientocclusion", true).forGetter(Unbaked::ambientOcclusion))
		.apply(instance, Unbaked::new));

	@Override
	public BlockStateModel bake(ModelBaker baker) {
	    return new SlaveNodeModel(ambientOcclusion);
	}

	@Override
	public void resolveDependencies(Resolver resolver) {
	    // The multiblock geometry is looked up by id at render time, not parented here:
	    // the id is tile
	    // data, so there is no single dependency this model file could declare.
	}

	@Override
	public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
	    return MAP_CODEC;
	}
    }

    /**
     * The baked slave node model: forwards to whichever multiblock variant the tile
     * points at.
     */
    public static class SlaveNodeModel implements DynamicBlockStateModel {

	private final boolean ambientOcclusion;

	public SlaveNodeModel(boolean ambientOcclusion) {
	    this.ambientOcclusion = ambientOcclusion;
	}

	/**
	 * Re-collects whenever the referenced model or facing changes. The key is
	 * value-based so a rewired slave re-meshes, and {@code null} while the tile has
	 * not reported yet so the placeholder does not get cached as "draws nothing".
	 */
	@Override
	@Nullable
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
	    ModelData data = level.getModelData(pos);
	    if (!data.has(ModelPropertySlaveNode.INSTANCE))
		return null;

	    ModelPropertySlaveNode.SlaveNodeWrapper wrapper = data.get(ModelPropertySlaveNode.INSTANCE);
	    if (!MultiblockSlaveNode.hasModel(wrapper.id()))
		return NO_GEOMETRY;

	    MultiblockModelLoader.MultiblockGeometry geometry = VoltaicClientRegister.multiblockGeometry(wrapper.id());
	    if (geometry == null)
		return null;

	    return List.of(wrapper.id(), wrapper.facing().ordinal());
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockModelPart> parts) {
	    ModelData data = level.getModelData(pos);
	    if (!data.has(ModelPropertySlaveNode.INSTANCE))
		return;

	    ModelPropertySlaveNode.SlaveNodeWrapper wrapper = data.get(ModelPropertySlaveNode.INSTANCE);
	    if (!MultiblockSlaveNode.hasModel(wrapper.id()))
		return;

	    MultiblockModelLoader.MultiblockGeometry geometry = VoltaicClientRegister.multiblockGeometry(wrapper.id());
	    if (geometry == null)
		return;

	    parts.add(new Part(ambientOcclusion, geometry.get(wrapper.facing())));
	}

	/**
	 * The 1.21.4 model drew the multisubnode texture for block particles; it is a
	 * custom-atlas sprite rather than a model texture slot, so it still has to come
	 * from the atlas cache.
	 */
	@Override
	public TextureAtlasSprite particleIcon() {
	    return VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_MULTISUBNODE);
	}

	/**
	 * Sentinel key meaning "this slave points at no multiblock"; caching it is
	 * correct and cheap.
	 */
	private static final List<Object> NO_GEOMETRY = List.of();

	private record Part(boolean useAmbientOcclusion, BlockModelPart geometry) implements BlockModelPart {

	    private static final List<BakedQuad> NO_QUADS = new ArrayList<>(0);

	    @Override
	    public List<BakedQuad> getQuads(@Nullable Direction side) {
		return geometry == null ? NO_QUADS : geometry.getQuads(side);
	    }

	    @Override
	    public TextureAtlasSprite particleIcon() {
		return geometry == null ? null : geometry.particleIcon();
	    }

	    /**
	     * The multiblock model files declare no render type, so keep the per-block
	     * layer (cutout).
	     */
	    @Override
	    public ChunkSectionLayer getRenderType(BlockState state) {
		return geometry instanceof SimpleModelWrapper wrapper && wrapper.renderType() != null ? wrapper.renderType()
			: BlockModelPart.super.getRenderType(state);
	    }
	}
    }

}