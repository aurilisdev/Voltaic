package voltaic.client.model.block.bakerytypes;

import java.util.List;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.NamedRenderTypeManager;
import net.neoforged.neoforge.client.model.AbstractUnbakedModel;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.data.ModelData;
import voltaic.Voltaic;
import voltaic.api.multiblock.assemblybased.MultiblockSlaveNode;
import voltaic.client.model.block.ModelStateRotation;
import voltaic.client.model.block.modelproperties.ModelPropertySlaveNode;

/**
 * Loader for multiblock slave models.
 * <p>
 * Ported from the removed {@code IGeometryLoader}/{@code IUnbakedGeometry} API
 * to the MC 1.21.4 / NeoForge 21.4 {@link UnbakedModelLoader} +
 * {@link AbstractUnbakedModel} API. The former
 * {@code ExtendedBlockModelDeserializer} is replaced by
 * {@code context.deserialize(json, UnbakedModel.class)}, which dispatches on
 * the {@code loader} field itself.
 */
public class MultiblockModelLoader implements UnbakedModelLoader<MultiblockModelLoader.MultiblockModelUnbaked> {

    public static final ResourceLocation ID = Voltaic.rl("voltaicmultiblockmodelloader");

    public static final MultiblockModelLoader INSTANCE = new MultiblockModelLoader();

    @Override
    public MultiblockModelUnbaked read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {

	json.remove("loader");
	if (json.has("modelloader")) {
	    json.addProperty("loader", json.get("modelloader").getAsString());
	    json.remove("modelloader");
	}

	ResourceLocation loc = null;

	if (json.has("render_type")) {
	    loc = ResourceLocation.parse(json.get("render_type").getAsString());
	}

	StandardModelParameters parameters = StandardModelParameters.parse(json, context);
	UnbakedModel model = context.deserialize(json, UnbakedModel.class);

	return new MultiblockModelUnbaked(model, loc, parameters);
    }

    /**
     * The unbaked multiblock model. Bakes one rotated variant of the wrapped model
     * per {@link Direction} and selects between them at render time using the slave
     * node data.
     */
    public static class MultiblockModelUnbaked extends AbstractUnbakedModel {

	private final UnbakedModel model;
	@Nullable
	private final ResourceLocation renderType;

	public MultiblockModelUnbaked(UnbakedModel model, @Nullable ResourceLocation renderType,
		StandardModelParameters parameters) {
	    super(parameters);
	    this.model = model;
	    this.renderType = renderType;
	}

	@Override
	public BakedModel bake(TextureSlots slots, ModelBaker baker, ModelState state, boolean useAmbientOcclusion,
		boolean usesBlockLight, ItemTransforms transforms, ContextMap additionalProperties) {

	    BakedModel[] models = new BakedModel[6];

	    for (Direction dir : Direction.values()) {

		ModelState transform = ModelStateRotation.ROTATIONS.get(dir);

		models[dir.ordinal()] = UnbakedModel.bakeWithTopModelValues(model, baker, transform);

	    }

	    return new MultiblockModel(models,
		    renderType == null ? null : ChunkRenderTypeSet.of(NamedRenderTypeManager.get(renderType).block()),
		    transforms);
	}

	@Override
	public void resolveDependencies(Resolver resolver) {
	    super.resolveDependencies(resolver);
	    model.resolveDependencies(resolver);
	}

    }

    public static class MultiblockModel implements IDynamicBakedModel {

	private static final List<BakedQuad> NO_QUADS = ImmutableList.of();

	private final BakedModel[] models;
	@Nullable
	private final ChunkRenderTypeSet renderType;
	private final ItemTransforms transforms;

	public MultiblockModel(BakedModel[] models, @Nullable ChunkRenderTypeSet renderType,
		ItemTransforms transforms) {
	    this.models = models;
	    this.renderType = renderType;
	    this.transforms = transforms;
	}

	@Override
	public boolean useAmbientOcclusion() {
	    return models[0].useAmbientOcclusion();
	}

	@Override
	public boolean isGui3d() {
	    return models[0].isGui3d();
	}

	@Override
	public boolean usesBlockLight() {
	    return models[0].usesBlockLight();
	}

	@Override
	public TextureAtlasSprite getParticleIcon() {
	    return models[0].getParticleIcon();
	}

	@Override
	public ItemTransforms getTransforms() {
	    return transforms;
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
	    return renderType == null ? models[0].getRenderTypes(state, rand, data) : renderType;

	}

	@Override
	public List<BakedQuad> getQuads(@org.jetbrains.annotations.Nullable BlockState state,
		@org.jetbrains.annotations.Nullable Direction side, RandomSource rand, ModelData extraData,
		@org.jetbrains.annotations.Nullable RenderType renderType) {
	    ModelPropertySlaveNode.SlaveNodeWrapper data = extraData.get(ModelPropertySlaveNode.INSTANCE);

	    if (data == null || !MultiblockSlaveNode.hasModel(data.id()))
		return NO_QUADS;

	    return models[data.facing().ordinal()].getQuads(state, side, rand, extraData, renderType);
	}

    }
}