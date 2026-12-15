package voltaic.client.model.block.bakerytypes;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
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
import voltaic.client.model.block.ModelStateRotation;
import voltaic.client.model.block.modelproperties.ModelPropertyConnections;
import voltaic.common.block.connect.EnumConnectType;

/**
 * The cable / pipe block model.
 * <p>
 * MC 1.21.5 deleted {@code BakedModel} and NeoForge's
 * {@code IDynamicBakedModel}, and moved custom models from the model file to
 * the <em>blockstate</em> file: a variant whose JSON carries a {@code "type"}
 * key decodes through {@link CustomUnbakedBlockStateModel}'s codec instead of
 * the vanilla single-model codec. This class is therefore no longer an
 * {@code UnbakedModelLoader} reached through {@code "loader"} in a model file -
 * it is a blockstate model type reached through {@code "type"} in a blockstate
 * file, registered in
 * {@link voltaic.client.VoltaicClientRegister#registerBlockStateModels}.
 * <p>
 * The emitted blockstate JSON is:
 * 
 * <pre>
 * { "variants": { "": {
 *     "type": "voltaic:voltaiccableloader",
 *     "none": "&lt;model id&gt;", "wire": "&lt;model id&gt;", "inventory": "&lt;model id&gt;"
 * } } }
 * </pre>
 * 
 * which replaces the 1.21.4 model file that carried {@code "loader"}, three
 * inline sub-model objects and a {@code render_type}. The sub-models are
 * referenced by id rather than inlined, because a blockstate codec has no
 * parent chain to resolve; the referenced files are exactly the models the
 * 1.21.4 loader used as {@code {"parent": ...}} targets, so the geometry is
 * unchanged.
 * <p>
 * Render types need no longer be chosen here: MC 26.1 removed
 * {@code ItemBlockRenderTypes} and the per-part render-type question entirely. Each
 * baked quad now carries its own layer, derived from its sprite's transparency
 * (alpha-0 pixels give CUTOUT, partial alpha TRANSLUCENT, otherwise SOLID), so a
 * cable inherits whatever its wire/inventory textures already say and nothing has
 * to be registered per block.
 */
public final class CableModelLoader {

    /**
     * The blockstate model type id. Kept identical to the old model-loader id so
     * existing wiring and documentation stay meaningful; only the JSON key it is
     * read from changed.
     */
    public static final Identifier ID = Voltaic.rl("voltaiccableloader");

    private CableModelLoader() {
    }

    /**
     * Unbaked cable model: bakes one rotated variant of the wire and inventory
     * model per {@link Direction}, plus a single unrotated "nothing connected"
     * model.
     */
    public record Unbaked(Identifier none, Identifier wire, Identifier inventory,
	    boolean ambientOcclusion) implements CustomUnbakedBlockStateModel {

	public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder
		.mapCodec(instance -> instance
			.group(Identifier.CODEC.fieldOf("none").forGetter(Unbaked::none),
				Identifier.CODEC.fieldOf("wire").forGetter(Unbaked::wire),
				Identifier.CODEC.fieldOf("inventory").forGetter(Unbaked::inventory), Codec.BOOL
					.optionalFieldOf("ambientocclusion", true).forGetter(Unbaked::ambientOcclusion))
			.apply(instance, Unbaked::new));

	@Override
	public BlockStateModel bake(ModelBaker baker) {
	    BlockStateModelPart noneModel = SimpleModelWrapper.bake(baker, none, BlockModelRotation.IDENTITY);

	    BlockStateModelPart[] wires = new BlockStateModelPart[6];
	    BlockStateModelPart[] inventories = new BlockStateModelPart[6];

	    for (Direction dir : Direction.values()) {
		ModelState transform = ModelStateRotation.ROTATIONS.get(dir);
		wires[dir.ordinal()] = SimpleModelWrapper.bake(baker, wire, transform);
		inventories[dir.ordinal()] = SimpleModelWrapper.bake(baker, inventory, transform);
	    }

	    return new CableModel(ambientOcclusion, resolveParticle(noneModel, wires, inventories), noneModel, wires,
		    inventories);
	}

	/**
	 * Resolves the material used for this cable's block particles.
	 * <p>
	 * A blockstate model carries no texture slots of its own, so there is no root
	 * {@code particle} slot to ask for - asking a model that declares none made MC
	 * 1.21.4 log {@code Missing texture references in model &lt;root&gt;: particle}
	 * and hand back the missing-texture sprite, so cable break particles rendered
	 * as that placeholder. The sub models do declare a {@code particle} slot
	 * (Electrodynamics sets it to their conductor or insulation texture) and each
	 * is baked unconditionally above, which already resolved that slot against its
	 * own parent chain. Reusing the material they baked therefore costs nothing
	 * extra, introduces no further missing-reference reports, and gives every cable
	 * the texture it actually renders with.
	 * 
	 * @return the {@code none} sub model's particle material, falling back to a
	 *         directional wire, an inventory variant, or finally the {@code none}
	 *         model's own material
	 */
	private static Material.Baked resolveParticle(BlockStateModelPart none, BlockStateModelPart[] wires,
		BlockStateModelPart[] inventories) {
	    for (BlockStateModelPart model : new BlockStateModelPart[] { none, wires[0], inventories[0] })
		if (model != null && model.particleMaterial() != null)
		    return model.particleMaterial();

	    // Nothing declares a particle anywhere: report it as before rather than
	    // guessing a texture.
	    return none.particleMaterial();
	}

	@Override
	public void resolveDependencies(Resolver resolver) {
	    resolver.markDependency(none);
	    resolver.markDependency(wire);
	    resolver.markDependency(inventory);
	}

	@Override
	public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
	    return MAP_CODEC;
	}
    }

    /**
     * The baked cable model. Which of the six rotated wire / inventory variants is
     * drawn - and whether the bare "nothing connected" model is added - is decided
     * per block position from the connect tile's wiring, which 1.21.5 hands to
     * geometry collection through the level argument of
     * {@link DynamicBlockStateModel#collectParts}.
     */
    public static class CableModel implements DynamicBlockStateModel {

	/**
	 * Fallback for a position whose snapshot carries no cable yet: draws nothing.
	 */
	private static final EnumConnectType[] NO_CONNECTIONS = new EnumConnectType[0];

	private final boolean ambientOcclusion;
	private final Material.Baked particle;
	private final BlockStateModelPart none;
	private final BlockStateModelPart[] wires;
	private final BlockStateModelPart[] inventories;

	/**
	 * OR of every sub model's material flags. MC 26.1 has no per-block render layer
	 * any more; a model reports the union of its quads' flags (translucent /
	 * animated) so level-side checks like {@code hasMaterialFlag} see the same value
	 * the baked quads carry. Computed once because the sub models never change after
	 * baking.
	 */
	private final @BakedQuad.MaterialFlags int materialFlags;

	public CableModel(boolean ambientOcclusion, Material.Baked particle, BlockStateModelPart none,
		BlockStateModelPart[] wires, BlockStateModelPart[] inventories) {
	    this.ambientOcclusion = ambientOcclusion;
	    this.particle = particle;
	    this.none = none;
	    this.wires = wires;
	    this.inventories = inventories;
	    int flags = none.materialFlags();
	    for (BlockStateModelPart part : wires)
		flags |= part.materialFlags();
	    for (BlockStateModelPart part : inventories)
		flags |= part.materialFlags();
	    this.materialFlags = flags;
	}

	@Override
	public @BakedQuad.MaterialFlags int materialFlags() {
	    return materialFlags;
	}

	/**
	 * Re-collects the geometry whenever the wiring changes. The connection array is
	 * copied into a list so the key compares by value: without it every chunk
	 * rebuild would re-read the tile, and with a value-insensitive key a rewired
	 * cable would keep drawing its old shape.
	 */
	@Override
	@Nullable
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
	    // No data at all (tile not in the snapshot yet) must not be cached as "draws
	    // nothing", or the
	    // cable would stay invisible until an unrelated change forces a re-mesh.
	    if (!level.getModelData(pos).has(ModelPropertyConnections.INSTANCE))
		return null;
	    return List.of(connections(level, pos));
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
	    parts.add(new Part(ambientOcclusion, none, wires, inventories, connections(level, pos), particle));
	}

	@Override
	public Material.Baked particleMaterial() {
	    return particle;
	}

	/**
	 * Reads the wiring through the block's {@link ModelData} rather than the block
	 * entity itself.
	 * <p>
	 * NeoForge documents {@code collectParts} as runnable on any of the client's
	 * meshing threads and prescribes {@code ModelData} as the only thread-safe
	 * channel; querying the level for a block entity here is exactly what that
	 * warning forbids. The cable tiles publish a supplier through
	 * {@link ModelPropertyConnections}, and {@code RenderChunkRegion#getModelData}
	 * answers from a snapshot taken on the main thread before meshing starts, so
	 * the read is safe without copying or synchronising anything.
	 * <p>
	 * The returned array is never {@code null}: an unknown position yields no data
	 * and therefore an empty array, which draws nothing - the same as 1.21.4 did
	 * when it found no tile. A {@code null} geometry key instead means "no data at
	 * all", which disables caching for that model so the shape appears as soon as a
	 * snapshot carries it.
	 */
	private static EnumConnectType[] connections(BlockAndTintGetter level, BlockPos pos) {
	    ModelData data = level.getModelData(pos);
	    if (data.has(ModelPropertyConnections.INSTANCE))
		return data.get(ModelPropertyConnections.INSTANCE).get();
	    return NO_CONNECTIONS;
	}

	// The component is deliberately named useAmbientOcclusion:
	// BlockStateModelPartExtension declares an
	// ambientOcclusion() returning a TriState, so a record component of that name
	// would collide with it.
	private record Part(boolean useAmbientOcclusion, BlockStateModelPart none, BlockStateModelPart[] wires,
		BlockStateModelPart[] inventories, EnumConnectType[] connections, Material.Baked particle)
		implements BlockStateModelPart {

	    /**
	     * OR of the material flags of exactly the sub models this wiring draws: each
	     * connection contributes its wire or inventory part, and any unconnected side
	     * contributes the bare "nothing connected" model. This mirrors what
	     * {@link #getQuads} returns, so translucent / animated quads are never hidden
	     * from a consumer that asks before collecting.
	     */
	    @Override
	    public @BakedQuad.MaterialFlags int materialFlags() {
		int flags = 0;
		for (int i = 0; i < connections.length; i++) {
		    switch (connections[i]) {
		    case WIRE -> flags |= wires[i].materialFlags();
		    case INVENTORY -> flags |= inventories[i].materialFlags();
		    default -> flags |= none.materialFlags();
		    }
		}
		return flags;
	    }

	    @Override
	    public List<BakedQuad> getQuads(@Nullable Direction side) {
		boolean drawNone = false;
		List<BakedQuad> quads = new ArrayList<>();

		for (int i = 0; i < connections.length; i++) {
		    switch (connections[i]) {
		    case NONE -> drawNone = true;
		    case WIRE -> quads.addAll(wires[i].getQuads(side));
		    case INVENTORY -> quads.addAll(inventories[i].getQuads(side));
		    default -> drawNone = true;
		    }
		}

		if (drawNone) {
		    quads.addAll(none.getQuads(side));
		}

		return quads;
	    }

	    @Override
	    public Material.Baked particleMaterial() {
		return particle;
	    }
	}
    }

}