package voltaic.common.event;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import voltaic.Voltaic;
import voltaic.api.multiblock.assemblybased.CommandScanMultiblock;
import voltaic.common.command.CommandWipeRadiationSources;
import voltaic.common.reloadlistener.RadiationShieldingRegister;
import voltaic.common.reloadlistener.RadioactiveBlockRegister;
import voltaic.common.reloadlistener.RadioactiveFluidRegister;
import voltaic.common.reloadlistener.RadioactiveGasRegister;
import voltaic.common.reloadlistener.RadioactiveItemRegister;

@EventBusSubscriber(modid = Voltaic.ID)
public class ServerEventHandler {

    @SubscribeEvent
    public static void addReloadListeners(AddServerReloadListenersEvent event) {
	event.addListener(Voltaic.rl("radioactive_item_register"), RadioactiveItemRegister.getInstance());
	event.addListener(Voltaic.rl("radioactive_fluid_register"), RadioactiveFluidRegister.getInstance());
	event.addListener(Voltaic.rl("radioactive_gas_register"), RadioactiveGasRegister.getInstance());
	event.addListener(Voltaic.rl("radiation_shielding_register"), RadiationShieldingRegister.getInstance());
	event.addListener(Voltaic.rl("radioactive_block_register"), RadioactiveBlockRegister.getInstance());
    }

    @SubscribeEvent
    public static void serverStartedHandler(ServerStartedEvent event) {
	RadioactiveItemRegister.getInstance().generateTagValues();
	RadioactiveFluidRegister.getInstance().generateTagValues();
	RadioactiveGasRegister.getInstance().generateTagValues();
	RadiationShieldingRegister.getInstance().generateTagValues();
	RadioactiveBlockRegister.getInstance().generateTagValues();
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
	CommandScanMultiblock.register(event.getDispatcher());
	CommandWipeRadiationSources.register(event.getDispatcher());
    }

}
