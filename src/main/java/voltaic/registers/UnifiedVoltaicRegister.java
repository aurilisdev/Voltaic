package voltaic.registers;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

public class UnifiedVoltaicRegister {

    public static void register(IEventBus bus) {
	// MC 26.4: DeferredRegister.makeRegistry was removed; custom registries are
	// created here on
	// the mod bus' NewRegistryEvent, which fires after all mod constructors and
	// before any
	// RegisterEvent, so GASES entries always find their registry.
	bus.addListener(NewRegistryEvent.class, event -> VoltaicGases.GAS_REGISTRY = event
		.create(new RegistryBuilder<voltaic.api.gas.Gas>(VoltaicGases.GAS_REGISTRY_KEY).sync(true)));
	VoltaicBlocks.BLOCKS.register(bus);
	VoltaicTiles.BLOCK_ENTITY_TYPES.register(bus);
	VoltaicItems.ITEMS.register(bus);
	VoltaicMenuTypes.MENU_TYPES.register(bus);
	VoltaicGases.GASES.register(bus);
	VoltaicParticles.PARTICLES.register(bus);
	VoltaicCreativeTabs.CREATIVE_TABS.register(bus);
	VoltaicIngredients.INGREDIENT_TYPES.register(bus);
	VoltaicSounds.SOUNDS.register(bus);
	VoltaicEffects.EFFECTS.register(bus);
	VoltaicDataComponentTypes.DATA_COMPONENT_TYPES.register(bus);
	VoltaicAttachmentTypes.ATTACHMENT_TYPES.register(bus);
	VoltaicConditions.CONDITIONS.register(bus);
    }

}
