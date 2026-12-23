package voltaic;

import java.util.Random;
import java.util.function.Consumer;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import voltaic.client.VoltaicClientRegister;
import voltaic.common.block.states.VoltaicBlockStates;
import voltaic.common.packet.types.client.PacketResetGuidebookPages;
import voltaic.common.reloadlistener.RadiationShieldingRegister;
import voltaic.common.reloadlistener.RadioactiveBlockRegister;
import voltaic.common.reloadlistener.RadioactiveFluidRegister;
import voltaic.common.reloadlistener.RadioactiveGasRegister;
import voltaic.common.reloadlistener.RadioactiveItemRegister;
import voltaic.common.settings.VoltaicConfig;
import voltaic.common.tags.VoltaicTags;
import voltaic.registers.UnifiedVoltaicRegister;

@Mod(Voltaic.ID)
@EventBusSubscriber(modid = Voltaic.ID)
public final class Voltaic {

    public static Logger LOGGER = LogManager.getLogger(Voltaic.ID);

    public static final Random RANDOM = new Random();

    public static final String ID = "voltaic";
    public static final String NAME = "Voltaic";

    public static final String MEKANISM_ID = "mekanism";

    private static final String ELECTRODYNAMICS_MOD_ID = "electrodynamics";

    public Voltaic(IEventBus bus, ModContainer container) {
	VoltaicBlockStates.init(); // MUST GO BEFORE BLOCKS!!!!
	UnifiedVoltaicRegister.register(bus);

	// 26.3: COMMON removed; LOCAL keeps both-sides loading without sync. Historical
	// filename preserved on purpose.
	container.registerConfig(ModConfig.Type.LOCAL, VoltaicConfig.INSTANCE.SPEC, "voltaic-local.toml");
	// MC 1.21.9 turned the FMLEnvironment.dist field into a getter.
	if (FMLEnvironment.getDist() == Dist.CLIENT) {
	    container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
	    // MC 26.4: menu screens, particle providers and the client model registries
	    // replaced their
	    // @SubscribeEvent registration events; these deferred registers must bind to
	    // the mod bus
	    // while mod construction is still running (before the registry events fire).
	    VoltaicClientRegister.registerClientRegistries(bus);
	}
    }

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
	// 26.3: the server decodes recipes and other datapack contents BEFORE
	// ReloadableServerResources binds the default data components, so any
	// codec that builds an ItemStack/FluidStack while decoding (Volt fluid
	// ingredients among them) fails with "Components not bound yet".
	// Binding once here - registration events have completed, so every item
	// initializer is known - keeps stack-constructing codecs alive. The later
	// vanilla reload rebinds with datapack-resolved values (Holder.Reference#
	// bindComponents is a plain field assignment), so this only supplies
	// temporary defaults. Not run during datagen; that path binds separately
	// in BaseRecipeProvider.
	voltaic.datagen.utils.server.DataGenComponents.bindDefaultComponents();
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
	NeoForge.EVENT_BUS.addListener(getGuidebookListener());
	VoltaicTags.init();
	RadioactiveItemRegister.initialize().subscribeAsSyncable();
	RadioactiveFluidRegister.initialize().subscribeAsSyncable();
	RadioactiveGasRegister.initialize().subscribeAsSyncable();
	RadiationShieldingRegister.initialize().subscribeAsSyncable();
	RadioactiveBlockRegister.initialize().subscribeAsSyncable();
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
	event.enqueueWork(VoltaicClientRegister::setup);
    }

    private static Consumer<OnDatapackSyncEvent> getGuidebookListener() {
	return event -> {
	    ServerPlayer player = event.getPlayer();
	    if (player == null) {
		PacketDistributor.sendToAllPlayers(PacketResetGuidebookPages.PACKET);
	    } else {
		PacketDistributor.sendToPlayer(player, PacketResetGuidebookPages.PACKET);
	    }
	};
    }

    public static Identifier rl(String path) {
	return Identifier.fromNamespaceAndPath(ID, path);
    }

    public static Identifier vanillarl(String path) {
	return Identifier.withDefaultNamespace(path);
    }

    public static Identifier forgerl(String path) {
	return Identifier.fromNamespaceAndPath("neoforge", path);
    }

    public static Identifier commonrl(String path) {
	return Identifier.fromNamespaceAndPath("c", path);
    }

    public static boolean isElectroLoaded() {
	return ModList.get().isLoaded(ELECTRODYNAMICS_MOD_ID);
    }

    /**
     * Forge Energy is the fallback when Electrodynamics is absent. When it is
     * present, external power capabilities require explicit opt-in.
     */
    public static boolean isForgeEnergyEnabled() {
	return !isElectroLoaded() || VoltaicConfig.INSTANCE.ALLOW_EXTERNAL_POWER_SOURCES.get();
    }
}
