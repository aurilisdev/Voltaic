package voltaic.client;

import java.util.HashMap;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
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
import voltaic.common.fluid.SimpleWaterBasedFluidType;
import voltaic.registers.VoltaicMenuTypes;
import voltaic.registers.VoltaicParticles;

@EventBusSubscriber(modid = Voltaic.ID, value = { Dist.CLIENT })
public class VoltaicClientRegister {

    public static final Identifier ON = Voltaic.vanillarl("on");

    // Custom Textures
    public static final Identifier TEXTURE_WHITE = Voltaic.forgerl("white");
    public static final Identifier TEXTURE_MERCURY = Voltaic.rl("component/mercury");
    public static final Identifier TEXTURE_GAS = Voltaic.rl("block/custom/gastexture");
    public static final Identifier TEXTURE_MULTISUBNODE = Voltaic.rl("block/multisubnode");

    private static final String MULTIBLOCK_API_MODEL_FOLDER = "multiblockmodels";

    private static final HashMap<Identifier, TextureAtlasSprite> CACHED_TEXTUREATLASSPRITES = new HashMap<>();
    // Rebuilt on every model reload: standalone keys are compared by identity, so
    // the same key instance
    // has to be used for both registration and lookup.
    private static final HashMap<Identifier, StandaloneModelKey<MultiblockGeometry>> MULTIBLOCK_MODELS = new HashMap<>();
    // for registration purposes only!
    private static final List<Identifier> CUSTOM_TEXTURES = List.of(VoltaicClientRegister.TEXTURE_WHITE,
	    VoltaicClientRegister.TEXTURE_GAS, VoltaicClientRegister.TEXTURE_MULTISUBNODE);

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
	    Identifier id = converter.fileToId(location).withPrefix(MULTIBLOCK_API_MODEL_FOLDER + "/");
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
    public static MultiblockGeometry multiblockGeometry(Identifier id) {
	StandaloneModelKey<MultiblockGeometry> key = MULTIBLOCK_MODELS.get(id);
	return key == null ? null : Minecraft.getInstance().getModelManager().getStandaloneModel(key);
    }

    // MC 26.1 removed ItemBlockRenderTypes and with it the old
    // VoltaicClientRegister#registerRenderLayer helper: each baked quad now carries
    // its own chunk layer, derived from its sprite's transparency (alpha-0 pixels
    // CUTOUT, partial alpha TRANSLUCENT, otherwise SOLID), and a model JSON Material
    // can force translucency. Transparent geometry therefore needs no per-block
    // registration any more; see PORTING_NOTES_26.1.md for the in-game checks that
    // replaced the old render-layer gates.

    /**
     * MC 26.1 replaced the {@code IClientFluidTypeExtensions} texture/tint overrides with a
     * per-fluid baked model in the model pipeline. {@link SimpleWaterBasedFluidType} still
     * carries its texture and colour as plain fields, so every fluid using that type - in
     * Voltaic or a downstream mod - gets its old look back here without any per-fluid
     * registration code.
     */
    @SubscribeEvent
    public static void registerFluidModels(RegisterFluidModelsEvent event) {
	for (Fluid fluid : BuiltInRegistries.FLUID) {
	    if (fluid.getFluidType() instanceof SimpleWaterBasedFluidType waterBased) {
		Material still = new Material(waterBased.texture);
		event.register(new FluidModel.Unbaked(still, still, null,
			FluidTintSources.constant(waterBased.color.color())), fluid);
	    }
	}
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
	    for (Identifier loc : CUSTOM_TEXTURES) {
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
	// The voltaic_atlas listener was removed with AtlasHolderVoltaicCustom in the
	// 1.21.11 port: its source texture (textures/voltaic/electrodynamics_custom.png)
	// does not exist in any campaign repo, no code ever read a sprite from it, and
	// vanilla TextureAtlasHolder is gone in 1.21.11. See PORTING_NOTES_1.21.11.md.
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

    public static TextureAtlasSprite getSprite(Identifier sprite) {
	return CACHED_TEXTUREATLASSPRITES.getOrDefault(sprite, CACHED_TEXTUREATLASSPRITES.get(TEXTURE_WHITE));
    }

    public static final TextureAtlasSprite whiteSprite() {
	return CACHED_TEXTUREATLASSPRITES.get(TEXTURE_WHITE);
    }

}
