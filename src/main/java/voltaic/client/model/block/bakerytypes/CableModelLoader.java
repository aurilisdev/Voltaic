package voltaic.client.model.block.bakerytypes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.AbstractUnbakedModel;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.data.ModelData;
import voltaic.Voltaic;
import voltaic.client.model.block.ModelStateRotation;
import voltaic.client.model.block.modelproperties.ModelPropertyConnections;
import voltaic.common.block.connect.EnumConnectType;
import voltaic.prefab.tile.types.IConnectTile;

/**
 * Loader for cable models.
 * <p>
 * Ported from the removed {@code IGeometryLoader}/{@code IUnbakedGeometry} API
 * to the MC 1.21.4 / NeoForge 21.4 {@link UnbakedModelLoader} +
 * {@link AbstractUnbakedModel} API.
 */
public class CableModelLoader implements UnbakedModelLoader<CableModelLoader.WirePartModel> {

    public static final ResourceLocation ID = Voltaic.rl("voltaiccableloader");

    public static final CableModelLoader INSTANCE = new CableModelLoader();

    @Override
    public WirePartModel read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {

	BlockModel none = context.deserialize(GsonHelper.getAsJsonObject(json, EnumConnectType.NONE.toString()),
		BlockModel.class);
	BlockModel wire = context.deserialize(GsonHelper.getAsJsonObject(json, EnumConnectType.WIRE.toString()),
		BlockModel.class);
	BlockModel inventory = context
		.deserialize(GsonHelper.getAsJsonObject(json, EnumConnectType.INVENTORY.toString()), BlockModel.class);
	return new WirePartModel(none, wire, inventory, StandardModelParameters.parse(json, context));
    }

    /**
     * The unbaked cable model. Holds the three sub models (none / wire / inventory)
     * and bakes one rotated variant of the wire and inventory model per
     * {@link Direction}.
     */
    public static class WirePartModel extends AbstractUnbakedModel {

	private final BlockModel none;
	private final BlockModel wire;
	private final BlockModel inventory;

	public WirePartModel(BlockModel none, BlockModel wire, BlockModel inventory,
		StandardModelParameters parameters) {
	    super(parameters);
	    this.none = none;
	    this.wire = wire;
	    this.inventory = inventory;

	}

	@Override
	public BakedModel bake(TextureSlots slots, ModelBaker baker, ModelState state, boolean useAmbientOcclusion,
		boolean usesBlockLight, ItemTransforms transforms, ContextMap additionalProperties) {

	    BakedModel none = UnbakedModel.bakeWithTopModelValues(this.none, baker, state);

	    BakedModel[] wires = new BakedModel[6];
	    BakedModel[] inventories = new BakedModel[6];

	    for (Direction dir : Direction.values()) {

		ModelState transform = ModelStateRotation.ROTATIONS.get(dir);

		wires[dir.ordinal()] = UnbakedModel.bakeWithTopModelValues(this.wire, baker, transform);
		inventories[dir.ordinal()] = UnbakedModel.bakeWithTopModelValues(this.inventory, baker, transform);

	    }

	    return new CableModel(useAmbientOcclusion, true, usesBlockLight, resolveParticle(baker, slots, none, wires,
		    inventories), none, wires, inventories, transforms);
	}

	/**
	 * Resolves the sprite used for this cable's block particles.
	 *
	 * <p>
	 * The root model only carries the {@code voltaic:voltaiccableloader}; it is parented to a bare cube and
	 * normally declares no textures of its own, so its {@code particle} slot is usually absent. Asking
	 * {@link ModelBaker#findSprite} for a slot that has no material makes MC 1.21.4 log
	 * {@code Missing texture references in model <root>: particle} and hands back the missing-texture sprite,
	 * so cable break particles rendered as that placeholder.
	 *
	 * <p>
	 * The sub models do declare a {@code particle} slot (Electrodynamics sets it to their conductor or
	 * insulation texture) and each is baked unconditionally above, which already resolved that slot against
	 * its own parent chain. Reusing the icon they baked therefore costs nothing extra, introduces no further
	 * missing-reference reports, and gives every cable the texture it actually renders with.
	 *
	 * @return the root model's own {@code particle} sprite when it declares one, otherwise the icon baked into
	 *         the {@code none} sub model, falling back to a directional wire, an inventory variant or the
	 *         missing-texture sprite in that order
	 */
	private static TextureAtlasSprite resolveParticle(ModelBaker baker, TextureSlots slots, BakedModel none,
		BakedModel[] wires, BakedModel[] inventories) {

	    if (slots.getMaterial(TextureSlot.PARTICLE.getId()) != null)
		return baker.findSprite(slots, TextureSlot.PARTICLE.getId());

	    for (BakedModel model : new BakedModel[] { none, wires[0], inventories[0] })
		if (model != null && model.getParticleIcon(ModelData.EMPTY) != null)
		    return model.getParticleIcon(ModelData.EMPTY);

	    // Nothing declares a particle anywhere: report it as before rather than guessing a texture.
	    return baker.findSprite(slots, TextureSlot.PARTICLE.getId());
	}

	@Override
	public void resolveDependencies(Resolver resolver) {
	    super.resolveDependencies(resolver);
	    none.resolveDependencies(resolver);
	    wire.resolveDependencies(resolver);
	    inventory.resolveDependencies(resolver);
	}

    }

    public static class CableModel implements IDynamicBakedModel {

	private static final List<BakedQuad> NO_QUADS = ImmutableList.of();

	private final boolean isAmbientOcclusion;
	private final boolean isGui3d;
	private final boolean isSideLit;
	private final TextureAtlasSprite particle;
	private final ItemTransforms transforms;
	// render type for general model defined by this one
	private final BakedModel none;
	private final BakedModel[] wires;
	private final BakedModel[] inventories;

	public CableModel(boolean isAmbientOcclusion, boolean isGui3d, boolean isSideLit, TextureAtlasSprite particle,
		BakedModel none, BakedModel[] wires, BakedModel[] inventories, ItemTransforms transforms) {
	    this.isAmbientOcclusion = isAmbientOcclusion;
	    this.isGui3d = isGui3d;
	    this.isSideLit = isSideLit;
	    this.particle = particle;
	    this.none = none;
	    this.wires = wires;
	    this.inventories = inventories;
	    this.transforms = transforms;
	}

	@Override
	public boolean useAmbientOcclusion() {
	    return isAmbientOcclusion;
	}

	@Override
	public boolean isGui3d() {
	    return isGui3d;
	}

	@Override
	public boolean usesBlockLight() {
	    return isSideLit;
	}

	@Override
	public TextureAtlasSprite getParticleIcon() {
	    return particle;
	}

	@Override
	public ItemTransforms getTransforms() {
	    return transforms;
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {

	    return none.getRenderTypes(state, rand, data);

	}

	@Override
	public List<BakedQuad> getQuads(@org.jetbrains.annotations.Nullable BlockState state,
		@org.jetbrains.annotations.Nullable Direction side, RandomSource rand, ModelData extraData,
		@org.jetbrains.annotations.Nullable RenderType renderType) {
	    @Nullable
	    Supplier<EnumConnectType[]> m = extraData.get(ModelPropertyConnections.INSTANCE);
	    if (m == null)
		return NO_QUADS;
	    EnumConnectType[] data = m.get();
	    if (data == null)
		return NO_QUADS;

	    boolean none = false;

	    List<BakedQuad> quads = new ArrayList<>();

	    for (int i = 0; i < data.length; i++) {

		switch (data[i]) {
		case NONE -> none = true;
		case WIRE -> quads.addAll(wires[i].getQuads(state, side, rand, extraData, renderType));
		case INVENTORY -> quads.addAll(inventories[i].getQuads(state, side, rand, extraData, renderType));
		default -> none = true;
		}
	    }

	    if (none) {
		quads.addAll(this.none.getQuads(state, side, rand, extraData, renderType));
	    }

	    return quads;
	}

	@Override
	public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
	    if (level.getBlockEntity(pos) instanceof IConnectTile tile)
		return ModelData.builder().with(ModelPropertyConnections.INSTANCE, () -> tile.readConnections())
			.build();
	    return modelData;
	}

    }

}