package voltaic.client.model.block.bakerytypes;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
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
	    if (wrapper == null || !MultiblockSlaveNode.hasModel(wrapper.id()))
		return NO_GEOMETRY;

	    MultiblockModelLoader.MultiblockGeometry geometry = VoltaicClientRegister.multiblockGeometry(wrapper.id());
	    if (geometry == null)
		return null;

	    return List.of(wrapper.id(), wrapper.facing().ordinal());
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
	    ModelData data = level.getModelData(pos);
	    ModelPropertySlaveNode.SlaveNodeWrapper wrapper = data.get(ModelPropertySlaveNode.INSTANCE);
	    if (wrapper == null || !MultiblockSlaveNode.hasModel(wrapper.id()))
		return;

	    MultiblockModelLoader.MultiblockGeometry geometry = VoltaicClientRegister.multiblockGeometry(wrapper.id());
	    if (geometry == null)
		return;

	    parts.add(new Part(ambientOcclusion, geometry.get(wrapper.facing())));
	}

	/**
	 * The 1.21.4 model drew the multisubnode texture for block particles; it is a
	 * custom-atlas sprite rather than a model texture slot, so it still has to come
	 * from the atlas cache. MC 26.1 asks for the baked particle material instead of
	 * the bare sprite; nothing about this particle forces translucency, so the flag
	 * stays {@code false} and the layer derives from the sprite as everywhere else.
	 */
	@Override
	public Material.Baked particleMaterial() {
	    return new Material.Baked(VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_MULTISUBNODE),
		    false);
	}

	/**
	 * The flags are position-dependent (they follow the referenced multiblock), so
	 * the context-less overload has no meaningful value to report - matching what
	 * the EMPTY-level view reports. Level-aware callers use the override below.
	 */
	@Override
	@Deprecated
	@BakedQuad.MaterialFlags
	public int materialFlags() {
	    return 0;
	}

	/**
	 * MC 26.1 has no per-block render layer any more; the model reports the flags
	 * of whatever geometry the referenced multiblock actually contributes, so
	 * level-side checks such as {@code hasMaterialFlag} match the baked quads. The
	 * wiring is read exactly like in {@link #collectParts}; an unresolvable
	 * reference reports no flags, because it also contributes no quads.
	 */
	@Override
	public @BakedQuad.MaterialFlags int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
	    ModelData data = level.getModelData(pos);
	    ModelPropertySlaveNode.SlaveNodeWrapper wrapper = data.get(ModelPropertySlaveNode.INSTANCE);
	    if (wrapper == null || !MultiblockSlaveNode.hasModel(wrapper.id()))
		return 0;

	    MultiblockModelLoader.MultiblockGeometry geometry = VoltaicClientRegister.multiblockGeometry(wrapper.id());
	    return geometry == null ? 0 : geometry.byFacing()[wrapper.facing().ordinal()].materialFlags();
	}

	/**
	 * Sentinel key meaning "this slave points at no multiblock"; caching it is
	 * correct and cheap.
	 */
	private static final List<Object> NO_GEOMETRY = List.of();

	private record Part(boolean useAmbientOcclusion, @Nullable BlockStateModelPart geometry)
		implements BlockStateModelPart {

	    private static final List<BakedQuad> NO_QUADS = new ArrayList<>(0);

	    @Override
	    public List<BakedQuad> getQuads(@Nullable Direction side) {
		return geometry == null ? NO_QUADS : geometry.getQuads(side);
	    }

	    @Override
	    public Material.Baked particleMaterial() {
		return geometry == null
			? new Material.Baked(
				VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_MULTISUBNODE), false)
			: geometry.particleMaterial();
	    }

	    /**
	     * Forwards the referenced multiblock variant's flags: MC 26.1 derives each
	     * quad's layer from its sprite's transparency, and the part only has to report
	     * which of those flags its quads carry.
	     */
	    @Override
	    public @BakedQuad.MaterialFlags int materialFlags() {
		return geometry == null ? 0 : geometry.materialFlags();
	    }
	}
    }

}