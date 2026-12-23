package voltaic.client;

import java.util.HashMap;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.registries.NeoForgeClientRegistries;
import net.neoforged.neoforge.registries.DeferredRegister;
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
import voltaic.common.fluid.FluidNonPlaceable;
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

    // MC 26.4 removed the registration events that used to carry menu screens,
    // particle
    // providers and the two client model registries; these deferred registers
    // replace them and
    // are bound to the mod bus from the Voltaic constructor via
    // registerClientRegistries below.
    private static final DependentDeferredRegister.MenuScreen MENUS = DependentDeferredRegister
	    .createMenuScreens(Voltaic.ID);
    private static final DependentDeferredRegister.ParticleProviders PARTICLES = DependentDeferredRegister
	    .createParticleProviders(Voltaic.ID);
    private static final DeferredRegister<MapCodec<? extends CustomUnbakedBlockStateModel>> BLOCK_STATE_MODELS = DeferredRegister
	    .create(NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE, Voltaic.ID);
    private static final DeferredRegister<UnbakedModelLoader<?>> UNBAKED_MODEL_LOADERS = DeferredRegister
	    .create(NeoForgeClientRegistries.Keys.UNBAKED_MODEL_LOADER, Voltaic.ID);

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
    // CUTOUT, partial alpha TRANSLUCENT, otherwise SOLID), and a model JSON
    // Material
    // can force translucency. Transparent geometry therefore needs no per-block
    // registration any more; see PORTING_NOTES_26.1.md for the in-game checks that
    // replaced the old render-layer gates.

    /**
     * MC 26.1 replaced the {@code IClientFluidTypeExtensions} texture/tint
     * overrides with a per-fluid baked model in the model pipeline; MC 26.4 removed
     * FluidType itself, so the look holder is discovered through
     * {@link FluidNonPlaceable#getFluidAppearance()} instead. Every fluid built on
     * that pair - in Voltaic or a downstream mod - gets its old look back here
     * without any per-fluid registration code. Note the 26.4 argument order: fluid
     * first, model second.
     */
    @SubscribeEvent
    public static void registerFluidModels(RegisterFluidModelsEvent event) {
	for (Fluid fluid : BuiltInRegistries.FLUID) {
	    if (fluid instanceof FluidNonPlaceable nonPlaceable
		    && nonPlaceable.getFluidAppearance() instanceof SimpleWaterBasedFluidType waterBased) {
		Material still = new Material(waterBased.texture);
		event.register(fluid, new FluidModel.Unbaked(still, still, null,
			FluidTintSources.constant(waterBased.color.color())));
	    }
	}
    }

    /**
     * MC 26.4 removed RegisterMenuScreensEvent, RegisterParticleProvidersEvent,
     * RegisterBlockStateModels and ModelEvent.RegisterLoaders. Everything they
     * carried is now a plain registration into client-side registries, driven by
     * the deferred registers above. This must run while the mod is still being
     * constructed (from the Voltaic constructor), so the entries are collected
     * before the registry events fire.
     */
    public static void registerClientRegistries(IEventBus bus) {
	MENUS.register(bus);
	PARTICLES.register(bus);
	BLOCK_STATE_MODELS.register(bus);
	UNBAKED_MODEL_LOADERS.register(bus);

	// Replaces RegisterBlockStateModels (blockstate model "type" keys).
	BLOCK_STATE_MODELS.register(CableModelLoader.ID.getPath(), () -> CableModelLoader.Unbaked.MAP_CODEC);
	BLOCK_STATE_MODELS.register(SlaveNodeModelLoader.ID.getPath(), () -> SlaveNodeModelLoader.Unbaked.MAP_CODEC);

	// Replaces ModelEvent.RegisterLoaders (model file "loader" keys).
	UNBAKED_MODEL_LOADERS.register(MultiblockModelLoader.ID.getPath(), MultiblockModelLoader.Loader::new);

	// Replaces RegisterMenuScreensEvent.
	MENUS.registerScreen(VoltaicMenuTypes.CONTAINER_GUIDEBOOK, ScreenGuidebook::new);
	MENUS.registerScreen(VoltaicMenuTypes.CONTAINER_O2OPROCESSOR, ScreenO2OProcessor::new);
	MENUS.registerScreen(VoltaicMenuTypes.CONTAINER_O2OPROCESSORDOUBLE, ScreenO2OProcessorDouble::new);
	MENUS.registerScreen(VoltaicMenuTypes.CONTAINER_O2OPROCESSORTRIPLE, ScreenO2OProcessorTriple::new);
	MENUS.registerScreen(VoltaicMenuTypes.CONTAINER_DO2OPROCESSOR, ScreenDO2OProcessor::new);

	// Replaces RegisterParticleProvidersEvent; the factories already implement
	// ParticleResources.SpriteParticleRegistration, so they register as sprite
	// registrations.
	PARTICLES.registerSpriteRegistration(VoltaicParticles.PARTICLE_PLASMA_BALL, ParticlePlasmaBall.Factory::new);
	PARTICLES.registerSpriteRegistration(VoltaicParticles.PARTICLE_LAVAWITHPHYSICS,
		ParticleLavaWithPhysics.Factory::new);
	PARTICLES.registerSpriteRegistration(VoltaicParticles.PARTICLE_FLUIDDROP, ParticleFluidDrop.Factory::new);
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

    // Particle providers moved to PARTICLES in registerClientRegistries above (MC
    // 26.4 removed
    // RegisterParticleProvidersEvent).

    @SubscribeEvent
    public static void registerClientReloadListeners(AddClientReloadListenersEvent event) {
	// The voltaic_atlas listener was removed with AtlasHolderVoltaicCustom in the
	// 1.21.11 port: its source texture
	// (textures/voltaic/electrodynamics_custom.png)
	// does not exist in any campaign repo, no code ever read a sprite from it, and
	// vanilla TextureAtlasHolder is gone in 1.21.11. See PORTING_NOTES_1.21.11.md.
	event.addListener(Voltaic.rl("reset_guidebook"), new ReloadListenerResetGuidebook());
    }

    // The multiblock model files still go through a model loader (registered via
    // UNBAKED_MODEL_LOADERS in registerClientRegistries above), so their "loader"
    // key keeps
    // resolving; the cable and slave node models are selected by a "type" key
    // instead, which
    // 1.21.5+ resolves through BLOCK_STATE_MODELS - also registered in
    // registerClientRegistries.

    public static TextureAtlasSprite getSprite(Identifier sprite) {
	return CACHED_TEXTUREATLASSPRITES.getOrDefault(sprite, CACHED_TEXTUREATLASSPRITES.get(TEXTURE_WHITE));
    }

    public static final TextureAtlasSprite whiteSprite() {
	return CACHED_TEXTUREATLASSPRITES.get(TEXTURE_WHITE);
    }

}
