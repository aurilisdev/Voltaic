package voltaic.client;

import java.util.HashMap;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import voltaic.Voltaic;
import voltaic.client.guidebook.ReloadListenerResetGuidebook;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.client.model.block.bakerytypes.CableModelLoader;
import voltaic.client.model.block.bakerytypes.MultiblockModelLoader;
import voltaic.client.model.block.bakerytypes.MultiblockModelLoader.MultiblockGeometry;
import voltaic.client.model.block.bakerytypes.SlaveNodeModelLoader;
import voltaic.client.particle.fluiddrop.ParticleFluidDrop;
import voltaic.client.particle.lavawithphysics.ParticleLavaWithPhysics;
import voltaic.client.particle.plasmaball.ParticlePlasmaBall;
import voltaic.client.screen.ScreenDO2OProcessor;
import voltaic.client.screen.ScreenO2OProcessor;
import voltaic.client.screen.ScreenO2OProcessorDouble;
import voltaic.client.screen.ScreenO2OProcessorTriple;
import voltaic.client.texture.atlas.AtlasHolderVoltaicCustom;
import voltaic.registers.VoltaicBlocks;
import voltaic.registers.VoltaicMenuTypes;
import voltaic.registers.VoltaicParticles;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Voltaic.ID, value = { Dist.CLIENT })
public class VoltaicClientRegister {

    public static final ResourceLocation ON = Voltaic.vanillarl("on");

    // Custom Textures
    public static final ResourceLocation TEXTURE_WHITE = Voltaic.forgerl("white");
    public static final ResourceLocation TEXTURE_MERCURY = Voltaic.rl("block/custom/mercury");
    public static final ResourceLocation TEXTURE_GAS = Voltaic.rl("block/custom/gastexture");
    public static final ResourceLocation TEXTURE_MULTISUBNODE = Voltaic.rl("block/multisubnode");

    private static final String MULTIBLOCK_API_MODEL_FOLDER = "multiblockmodels";

    private static final HashMap<ResourceLocation, TextureAtlasSprite> CACHED_TEXTUREATLASSPRITES = new HashMap<>();
    // Rebuilt on every model reload: standalone keys are compared by identity, so
    // the same key instance
    // has to be used for both registration and lookup.
    private static final HashMap<ResourceLocation, StandaloneModelKey<MultiblockGeometry>> MULTIBLOCK_MODELS = new HashMap<>();
    // for registration purposes only!
    private static final List<ResourceLocation> CUSTOM_TEXTURES = List.of(VoltaicClientRegister.TEXTURE_WHITE,
	    VoltaicClientRegister.TEXTURE_MERCURY, VoltaicClientRegister.TEXTURE_GAS,
	    VoltaicClientRegister.TEXTURE_MULTISUBNODE);

    public static void setup() {

    }

    /**
     * MC 1.21.5 replaced {@code ModelEvent.RegisterAdditional} with
     * {@link ModelEvent.RegisterStandalone}, which no longer loads a model file for
     * you: it takes an unbaked model that declares its own dependencies and returns
     * whatever it bakes. The folder scan is unchanged, so the derived ids - and
     * therefore every multiblock definition JSON that names one - stay exactly as
     * they were.
     * <p>
     * {@link StandaloneModelKey} is compared by identity rather than by model id,
     * so the keys created here are remembered and reused for lookup; rebuilding
     * them on every reload is what keeps a slave node from drawing geometry baked
     * by a previous resource load.
     */
    @SubscribeEvent
    public static void onRegisterStandalone(ModelEvent.RegisterStandalone event) {

	MULTIBLOCK_MODELS.clear();

	ResourceManager manager = Minecraft.getInstance().getResourceManager();
	FileToIdConverter converter = FileToIdConverter.json("models/" + MULTIBLOCK_API_MODEL_FOLDER);
	converter.listMatchingResources(manager).forEach((location, resource) -> {
	    ResourceLocation id = converter.fileToId(location).withPrefix(MULTIBLOCK_API_MODEL_FOLDER + "/");
	    StandaloneModelKey<MultiblockGeometry> key = MultiblockModelLoader.Unbaked.key(id);
	    MULTIBLOCK_MODELS.put(id, key);
	    event.register(key, new MultiblockModelLoader.Unbaked(id));
	});
    }

    /**
     * @return the baked geometry for a multiblock model id, or {@code null} when no
     *         such model was discovered or its bake failed
     */
    @Nullable
    public static MultiblockGeometry multiblockGeometry(ResourceLocation id) {
	StandaloneModelKey<MultiblockGeometry> key = MULTIBLOCK_MODELS.get(id);
	return key == null ? null : Minecraft.getInstance().getModelManager().getStandaloneModel(key);
    }

    /**
     * Registers a chunk render layer for a block whose geometry is transparent.
     * <p>
     * MC 1.21.5 stopped deriving a block's render type from its model: each
     * {@code BlockModelPart} answers its own, and a plain block's default is the
     * layer registered for that {@code Block} in {@code ItemBlockRenderTypes}. A
     * model file's {@code render_type} property still counts when the geometry goes
     * through {@code SimpleModelWrapper}, which is how the cable models keep their
     * transparency, but a blockstate model that builds its own parts - or a block
     * whose geometry comes from somewhere else entirely - needs an explicit layer
     * here. Dependants should call this during client setup for every transparent
     * block they register.
     */
    public static void registerRenderLayer(Block block, ChunkSectionLayer renderType) {
	ItemBlockRenderTypes.setRenderLayer(block, renderType);
    }

    @SubscribeEvent
    public static void registerMenus(RegisterMenuScreensEvent event) {
	event.register(VoltaicMenuTypes.CONTAINER_GUIDEBOOK.get(), ScreenGuidebook::new);
	event.register(VoltaicMenuTypes.CONTAINER_O2OPROCESSOR.get(), ScreenO2OProcessor::new);
	event.register(VoltaicMenuTypes.CONTAINER_O2OPROCESSORDOUBLE.get(), ScreenO2OProcessorDouble::new);
	event.register(VoltaicMenuTypes.CONTAINER_O2OPROCESSORTRIPLE.get(), ScreenO2OProcessorTriple::new);
	event.register(VoltaicMenuTypes.CONTAINER_DO2OPROCESSOR.get(), ScreenDO2OProcessor::new);
    }

    @SubscribeEvent
    public static void cacheCustomTextureAtlases(TextureAtlasStitchedEvent event) {
	if (event.getAtlas().location().equals(TextureAtlas.LOCATION_BLOCKS)) {
	    CACHED_TEXTUREATLASSPRITES.clear();
	    for (ResourceLocation loc : CUSTOM_TEXTURES) {
		VoltaicClientRegister.CACHED_TEXTUREATLASSPRITES.put(loc, event.getAtlas().getSprite(loc));
	    }
	}
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
	event.registerSpriteSet(VoltaicParticles.PARTICLE_PLASMA_BALL.get(), ParticlePlasmaBall.Factory::new);
	event.registerSpriteSet(VoltaicParticles.PARTICLE_LAVAWITHPHYSICS.get(), ParticleLavaWithPhysics.Factory::new);
	event.registerSpriteSet(VoltaicParticles.PARTICLE_FLUIDDROP.get(), ParticleFluidDrop.Factory::new);
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(AddClientReloadListenersEvent event) {
	event.addListener(Voltaic.rl("voltaic_atlas"),
		AtlasHolderVoltaicCustom.initialize(Minecraft.getInstance().getTextureManager()));
	event.addListener(Voltaic.rl("reset_guidebook"), new ReloadListenerResetGuidebook());
    }

    /**
     * The multiblock model files still go through a model loader, so their
     * {@code "loader"} key keeps resolving; the cable and slave node models no
     * longer do, because 1.21.5 moved custom models into the blockstate file where
     * they are selected by a {@code "type"} key instead.
     */
    @SubscribeEvent
    public static void registerLoaders(final ModelEvent.RegisterLoaders event) {
	event.register(MultiblockModelLoader.ID, new MultiblockModelLoader.Loader());
    }

    /**
     * The 1.21.5 replacement for a model file's {@code "loader"} key: blockstate
     * variants now name a blockstate model type here. See {@link CableModelLoader}
     * and {@link SlaveNodeModelLoader}.
     */
    @SubscribeEvent
    public static void registerBlockStateModels(RegisterBlockStateModels event) {
	event.registerModel(CableModelLoader.ID, CableModelLoader.Unbaked.MAP_CODEC);
	event.registerModel(SlaveNodeModelLoader.ID, SlaveNodeModelLoader.Unbaked.MAP_CODEC);
    }

    /**
     * Volt's own transparent blocks. Multiblock geometry arrives as parts of a
     * custom blockstate model with no render type of its own, so without these the
     * slave nodes would draw in the solid batch.
     * {@code ItemBlockRenderTypes.setRenderLayer} insists on running while the
     * client is still loading.
     */
    @SubscribeEvent
    public static void registerRenderTypes(FMLClientSetupEvent event) {
	event.enqueueWork(() -> {
	    registerRenderLayer(VoltaicBlocks.BLOCK_MULTISUBNODE.get(), ChunkSectionLayer.CUTOUT);
	    registerRenderLayer(VoltaicBlocks.BLOCK_MULTIBLOCK_SLAVE.get(), ChunkSectionLayer.CUTOUT);
	});
    }

    public static TextureAtlasSprite getSprite(ResourceLocation sprite) {
	return CACHED_TEXTUREATLASSPRITES.getOrDefault(sprite, CACHED_TEXTUREATLASSPRITES.get(TEXTURE_WHITE));
    }

    public static final TextureAtlasSprite whiteSprite() {
	return CACHED_TEXTUREATLASSPRITES.get(TEXTURE_WHITE);
    }

}
