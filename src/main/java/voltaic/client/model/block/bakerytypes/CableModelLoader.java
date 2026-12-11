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
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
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
 * Render types need no longer be chosen here: 1.21.5 derives a part's render
 * type from {@code BlockModelPart#getRenderType(state)} (a NeoForge extension),
 * which defaults to the per-block layer in {@code ItemBlockRenderTypes}. Cables
 * therefore have to be registered there instead - see
 * {@link voltaic.client.VoltaicClientRegister#registerCutout}.
 */
public final class CableModelLoader {

    /**
     * The blockstate model type id. Kept identical to the old model-loader id so
     * existing wiring and documentation stay meaningful; only the JSON key it is
     * read from changed.
     */
    public static final ResourceLocation ID = Voltaic.rl("voltaiccableloader");

    private CableModelLoader() {
    }

    /**
     * Unbaked cable model: bakes one rotated variant of the wire and inventory
     * model per {@link Direction}, plus a single unrotated "nothing connected"
     * model.
     */
    public record Unbaked(ResourceLocation none, ResourceLocation wire, ResourceLocation inventory,
	    boolean ambientOcclusion) implements CustomUnbakedBlockStateModel {

	public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder
		.mapCodec(instance -> instance
			.group(ResourceLocation.CODEC.fieldOf("none").forGetter(Unbaked::none),
				ResourceLocation.CODEC.fieldOf("wire").forGetter(Unbaked::wire),
				ResourceLocation.CODEC.fieldOf("inventory").forGetter(Unbaked::inventory), Codec.BOOL
					.optionalFieldOf("ambientocclusion", true).forGetter(Unbaked::ambientOcclusion))
			.apply(instance, Unbaked::new));

	@Override
	public BlockStateModel bake(ModelBaker baker) {
	    SimpleModelWrapper noneModel = SimpleModelWrapper.bake(baker, none, BlockModelRotation.X0_Y0);

	    SimpleModelWrapper[] wires = new SimpleModelWrapper[6];
	    SimpleModelWrapper[] inventories = new SimpleModelWrapper[6];

	    for (Direction dir : Direction.values()) {
		ModelState transform = ModelStateRotation.ROTATIONS.get(dir);
		wires[dir.ordinal()] = SimpleModelWrapper.bake(baker, wire, transform);
		inventories[dir.ordinal()] = SimpleModelWrapper.bake(baker, inventory, transform);
	    }

	    return new CableModel(ambientOcclusion, resolveParticle(noneModel, wires, inventories),
		    resolveRenderType(noneModel, wires, inventories), noneModel, wires, inventories);
	}

	/**
	 * Picks the render type the cable should be drawn with.
	 * <p>
	 * MC 1.21.5 no longer derives a chunk render type from
	 * {@code ChunkRenderTypeSet}; each part answers its own render type and a plain
	 * block's default is the layer registered for that {@code Block} in
	 * {@code ItemBlockRenderTypes}. NeoForge's {@link SimpleModelWrapper#bake}
	 * still carries over a model file's {@code render_type} property, so reading it
	 * off the already-baked sub models keeps every cable transparent exactly as its
	 * 1.21.4 JSON said, without asking dependants to register anything per block.
	 */
	private static @Nullable ChunkSectionLayer resolveRenderType(SimpleModelWrapper none,
		SimpleModelWrapper[] wires, SimpleModelWrapper[] inventories) {
	    for (SimpleModelWrapper model : new SimpleModelWrapper[] { none, wires[0], inventories[0] })
		if (model != null && model.renderType() != null)
		    return model.renderType();
	    return null;
	}

	/**
	 * Resolves the sprite used for this cable's block particles.
	 * <p>
	 * A blockstate model carries no texture slots of its own, so there is no root
	 * {@code particle} slot to ask for - asking a model that declares none made MC
	 * 1.21.4 log {@code Missing texture references in model &lt;root&gt;: particle}
	 * and hand back the missing-texture sprite, so cable break particles rendered
	 * as that placeholder. The sub models do declare a {@code particle} slot
	 * (Electrodynamics sets it to their conductor or insulation texture) and each
	 * is baked unconditionally above, which already resolved that slot against its
	 * own parent chain. Reusing the icon they baked therefore costs nothing extra,
	 * introduces no further missing-reference reports, and gives every cable the
	 * texture it actually renders with.
	 * 
	 * @return the {@code none} sub model's icon, falling back to a directional
	 *         wire, an inventory variant, or finally the {@code none} model's own
	 *         sprite
	 */
	private static TextureAtlasSprite resolveParticle(SimpleModelWrapper none, SimpleModelWrapper[] wires,
		SimpleModelWrapper[] inventories) {
	    for (SimpleModelWrapper model : new SimpleModelWrapper[] { none, wires[0], inventories[0] })
		if (model != null && model.particleIcon() != null)
		    return model.particleIcon();

	    // Nothing declares a particle anywhere: report it as before rather than
	    // guessing a texture.
	    return none.particleIcon();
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

	/**
	 * The render type the sub models declare through their {@code render_type}
	 * model property, or {@code null} when none of them does - in which case parts
	 * fall back to the per-block layer.
	 */
	private final @Nullable ChunkSectionLayer renderType;

	private final boolean ambientOcclusion;
	private final TextureAtlasSprite particle;
	private final SimpleModelWrapper none;
	private final SimpleModelWrapper[] wires;
	private final SimpleModelWrapper[] inventories;

	public CableModel(boolean ambientOcclusion, TextureAtlasSprite particle, @Nullable ChunkSectionLayer renderType,
		SimpleModelWrapper none, SimpleModelWrapper[] wires, SimpleModelWrapper[] inventories) {
	    this.ambientOcclusion = ambientOcclusion;
	    this.particle = particle;
	    this.renderType = renderType;
	    this.none = none;
	    this.wires = wires;
	    this.inventories = inventories;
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
		List<BlockModelPart> parts) {
	    parts.add(new Part(renderType, ambientOcclusion, none, wires, inventories, connections(level, pos),
		    particle));
	}

	@Override
	public TextureAtlasSprite particleIcon() {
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
	// BlockModelPartExtension declares an
	// ambientOcclusion() returning a TriState, so a record component of that name
	// would collide with it.
	private record Part(@Nullable ChunkSectionLayer renderType, boolean useAmbientOcclusion,
		SimpleModelWrapper none, SimpleModelWrapper[] wires, SimpleModelWrapper[] inventories,
		EnumConnectType[] connections, TextureAtlasSprite particle) implements BlockModelPart {

	    /**
	     * Forwards the sub models' declared render type; {@code null} keeps NeoForge's
	     * default of the per-block layer, which is solid unless somebody registered
	     * something for this block.
	     */
	    @Override
	    public ChunkSectionLayer getRenderType(BlockState state) {
		return renderType != null ? renderType : BlockModelPart.super.getRenderType(state);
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
	    public TextureAtlasSprite particleIcon() {
		return particle;
	    }
	}
    }

}