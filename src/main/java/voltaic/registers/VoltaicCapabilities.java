package voltaic.registers;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import voltaic.Voltaic;
import voltaic.api.electricity.ICapabilityElectrodynamic;
import voltaic.api.gas.IGasHandler;
import voltaic.api.gas.IGasHandlerItem;
import voltaic.api.misc.ILocationStorage;
import voltaic.api.radiation.CapabilityRadiationRecipient;
import voltaic.api.radiation.util.IRadiationRecipient;
import voltaic.prefab.tile.GenericTile;

@EventBusSubscriber(modid = Voltaic.ID)
public class VoltaicCapabilities {

    public static final double DEFAULT_VOLTAGE = 120.0;
    public static final String LOCATION_KEY = "location";

    public static final BlockCapability<ICapabilityElectrodynamic, Direction> CAPABILITY_ELECTRODYNAMIC_BLOCK = BlockCapability
	    .createSided(Voltaic.rl("electrodynamicblock"), ICapabilityElectrodynamic.class);

    public static final ItemCapability<ILocationStorage, Void> CAPABILITY_LOCATIONSTORAGE_ITEM = ItemCapability
	    .createVoid(Voltaic.rl("locationstorageitem"), ILocationStorage.class);

    public static final ItemCapability<IGasHandlerItem, Void> CAPABILITY_GASHANDLER_ITEM = ItemCapability
	    .createVoid(Voltaic.rl("gashandleritem"), IGasHandlerItem.class);
    public static final BlockCapability<IGasHandler, Direction> CAPABILITY_GASHANDLER_BLOCK = BlockCapability
	    .createSided(Voltaic.rl("gashandlerblock"), IGasHandler.class);

    public static final EntityCapability<IRadiationRecipient, Void> CAPABILITY_RADIATIONRECIPIENT = EntityCapability
	    .createVoid(Voltaic.rl("radiationrecipient"), IRadiationRecipient.class);

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {

	VoltaicTiles.BLOCK_ENTITY_TYPES.getEntries().forEach(entry -> {
	    BlockEntityType<? extends GenericTile> type = (BlockEntityType<? extends GenericTile>) entry.get();
	    if (type == null) {
		throw new IllegalStateException("Missing block entity type: " + entry.getId());
	    }
	    event.registerBlockEntity(VoltaicCapabilities.CAPABILITY_ELECTRODYNAMIC_BLOCK,
		    type, GenericTile::getElectrodynamicCapability);
	    event.registerBlockEntity(Capabilities.Fluid.BLOCK,
		    type, GenericTile::getFluidHandlerCapability);
	    event.registerBlockEntity(VoltaicCapabilities.CAPABILITY_GASHANDLER_BLOCK,
		    type, GenericTile::getGasHandlerCapability);
	    event.registerBlockEntity(Capabilities.Item.BLOCK,
		    type, GenericTile::getItemHandlerCapability);
	    event.registerBlockEntity(Capabilities.Energy.BLOCK,
		    type, GenericTile::getForgeEnergyCapability);
	});

	BuiltInRegistries.ENTITY_TYPE.forEach(entry -> event.registerEntity(CAPABILITY_RADIATIONRECIPIENT, entry,
		(entity, context) -> new CapabilityRadiationRecipient()));

    }

}
