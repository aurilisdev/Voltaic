package voltaic.compatibility.jei.screenhandlers;

import java.util.Optional;

import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.runtime.IClickableIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.api.gas.GasStack;
import voltaic.api.gas.utils.IGasTank;
import voltaic.compatibility.jei.screenhandlers.clickableingredients.ClickableFluidIngredient;
import voltaic.compatibility.jei.screenhandlers.clickableingredients.ClickableGasIngredient;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentFluidGauge;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentGasGauge;
import voltaic.prefab.screen.types.GenericMaterialScreen;

public class ScreenHandlerMaterialScreen implements IGuiContainerHandler<GenericMaterialScreen<?>> {

    @Override
    public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory,
	    @SuppressWarnings("null")     GenericMaterialScreen<?> screen, double mouseX, double mouseY) {

	double xAxis = mouseX - screen.getGuiWidth();
	double yAxis = mouseY - screen.getGuiHeight();

	for (ScreenComponentFluidGauge gauge : screen.getFluidGauges()) {

	    if (gauge.isMouseOver(xAxis, yAxis)) {
		PropertyFluidTank tank = gauge.fluidInfoHandler.getTank();
		if (tank == null) {
		    continue;
		}
		FluidStack stack = tank.getFluid();

		if (stack.isEmpty()) {
		    continue;
		}
		return Optional.of(new ClickableFluidIngredient(gauge.getClickArea(), stack));
	    }
	}

	for (ScreenComponentGasGauge gauge : screen.getGasGauges()) {
	    if (gauge.isMouseOver(xAxis, yAxis)) {
		IGasTank tank = gauge.gasTank.get();
		if (tank == null) {
		    continue;
		}
		GasStack stack = tank.getGas();
		if (stack.isEmpty()) {
		    continue;
		}
		return Optional.of(new ClickableGasIngredient(gauge.getClickArea(), stack));
	    }
	}

	return Optional.empty();
    }

}
