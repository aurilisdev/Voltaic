package voltaic.prefab.screen.types;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import voltaic.prefab.inventory.container.GenericContainer;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentFluidGauge;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentGasGauge;
import voltaic.prefab.screen.component.utils.AbstractScreenComponent;

/**
 * 
 * This is a simple addon class that allows for a clean integration for fluid
 * and gas lookups with JEI
 * 
 * Note the tile does not need to be a GenericMaterialTile to use this class
 * 
 * @author skip999
 *
 * @param <T>
 */
public class GenericMaterialScreen<T extends GenericContainer> extends GenericScreen<T> {

    private final Set<ScreenComponentFluidGauge> fluidGauges = new HashSet<>();
    private final Set<ScreenComponentGasGauge> gasGauges = new HashSet<>();

    public GenericMaterialScreen(T container, Inventory inv, Component titleIn) {
	super(container, inv, titleIn);
    }

    // MC 26.1: imageWidth/imageHeight are final constructor parameters of
    // AbstractContainerScreen; screens with an enlarged panel pass the size
    // through.
    protected GenericMaterialScreen(T container, Inventory inv, Component titleIn, int imageWidth, int imageHeight) {
	super(container, inv, titleIn, imageWidth, imageHeight);
    }

    @Override
    public AbstractScreenComponent addComponent(AbstractScreenComponent component) {
	super.addComponent(component);

	if (component instanceof ScreenComponentFluidGauge gauge) {
	    fluidGauges.add(gauge);
	} else if (component instanceof ScreenComponentGasGauge gauge) {
	    gasGauges.add(gauge);
	}
	return component;
    }

    public Set<ScreenComponentFluidGauge> getFluidGauges() {
	return fluidGauges;
    }

    public Set<ScreenComponentGasGauge> getGasGauges() {
	return gasGauges;
    }

}
