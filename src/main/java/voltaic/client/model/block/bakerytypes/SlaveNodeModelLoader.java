package voltaic.client.model.block.bakerytypes;

import java.util.HashMap;
import java.util.List;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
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
import voltaic.api.multiblock.assemblybased.MultiblockSlaveNode;
import voltaic.api.multiblock.assemblybased.TileMultiblockSlave;
import voltaic.client.VoltaicClientRegister;
import voltaic.client.model.block.modelproperties.ModelPropertySlaveNode;

/**
 * Loader for multiblock slave nodes.
 * <p>
 * Ported from the removed {@code IGeometryLoader}/{@code IUnbakedGeometry} API
 * to the MC 1.21.4 / NeoForge 21.4 {@link UnbakedModelLoader} +
 * {@link AbstractUnbakedModel} API.
 */
public class SlaveNodeModelLoader implements UnbakedModelLoader<SlaveNodeModelLoader.SlaveNodeModelUnbaked> {

    public static final ResourceLocation ID = Voltaic.rl("volltaicslavenodeloader");

    public static final SlaveNodeModelLoader INSTANCE = new SlaveNodeModelLoader();

    @Override
    public SlaveNodeModelUnbaked read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {

	return new SlaveNodeModelUnbaked(StandardModelParameters.parse(json, context));
    }

    public static class SlaveNodeModelUnbaked extends AbstractUnbakedModel {

	public SlaveNodeModelUnbaked(StandardModelParameters parameters) {
	    super(parameters);
	}

	@Override
	public BakedModel bake(TextureSlots slots, ModelBaker baker, ModelState state, boolean useAmbientOcclusion,
		boolean usesBlockLight, ItemTransforms transforms, ContextMap additionalProperties) {
	    return new SlaveNodeModel(useAmbientOcclusion, true, usesBlockLight, transforms);
	}

    }

    public static class SlaveNodeModel implements IDynamicBakedModel {

	private static final List<BakedQuad> NO_QUADS = ImmutableList.of();

	private final HashMap<ResourceLocation, BakedModel> modelMap = new HashMap<>();

	private final boolean useAmbientOcclusion;
	private final boolean isGui3d;
	private final boolean usesBlockLight;
	private final ItemTransforms transforms;

	public SlaveNodeModel(boolean useAmbientOcclusion, boolean isGui3d, boolean usesBlockLight,
		ItemTransforms transforms) {
	    this.useAmbientOcclusion = useAmbientOcclusion;
	    this.isGui3d = isGui3d;
	    this.usesBlockLight = usesBlockLight;
	    this.transforms = transforms;
	}

	@Override
	public boolean useAmbientOcclusion() {
	    return useAmbientOcclusion;
	}

	@Override
	public boolean isGui3d() {
	    return isGui3d;
	}

	@Override
	public boolean usesBlockLight() {
	    return usesBlockLight;
	}

	@Override
	public TextureAtlasSprite getParticleIcon() {
	    return VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_MULTISUBNODE);
	}

	@Override
	public ItemTransforms getTransforms() {
	    return transforms;
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
	    if (data.has(ModelPropertySlaveNode.INSTANCE)) {
		BakedModel model = modelMap.get(data.get(ModelPropertySlaveNode.INSTANCE).id());
		return model == null ? ChunkRenderTypeSet.none() : model.getRenderTypes(state, rand, data);
	    }
	    return ChunkRenderTypeSet.none();
	}

	@Override
	public List<BakedQuad> getQuads(@org.jetbrains.annotations.Nullable BlockState state,
		@org.jetbrains.annotations.Nullable Direction side, RandomSource rand, ModelData extraData,
		@org.jetbrains.annotations.Nullable RenderType renderType) {
	    ModelPropertySlaveNode.SlaveNodeWrapper data = extraData.get(ModelPropertySlaveNode.INSTANCE);
	    if (data == null || !MultiblockSlaveNode.hasModel(data.id()))
		return NO_QUADS;
	    BakedModel model = modelMap.get(data.id());
	    if (model instanceof MultiblockModelLoader.MultiblockModel slave)
		return slave.getQuads(state, side, rand, extraData, renderType);

	    return NO_QUADS;
	}

	@Override
	public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
	    if (level.getBlockEntity(pos) instanceof TileMultiblockSlave slave
		    && MultiblockSlaveNode.hasModel(slave.renderModel.getValue())) {
		if (modelMap.get(slave.renderModel.getValue()) == null) {
		    modelMap.put(slave.renderModel.getValue(),
			    Minecraft.getInstance().getModelManager().getStandaloneModel(slave.renderModel.getValue()));
		}
		return slave.getModelData();
	    }
	    return modelData;
	}

    }

}