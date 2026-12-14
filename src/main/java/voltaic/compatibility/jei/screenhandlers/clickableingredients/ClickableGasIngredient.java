package voltaic.compatibility.jei.screenhandlers.clickableingredients;

import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.renderer.Rect2i;
import voltaic.api.gas.GasStack;
import voltaic.compatibility.jei.utils.ingredients.VoltaicJeiTypes;

public class ClickableGasIngredient extends AbstractClickableIngredient<GasStack> {

    private final GasIngredientType typedIngredient;

    public ClickableGasIngredient(Rect2i rect, GasStack gasStack) {
	super(rect);
	typedIngredient = new GasIngredientType(gasStack);
    }

    @Override
    public ITypedIngredient<GasStack> getTypedIngredient() {
	return typedIngredient;
    }

    private record GasIngredientType(GasStack gasStack) implements ITypedIngredient<GasStack> {

	@Override
	public IIngredientType<GasStack> getType() {
	    return VoltaicJeiTypes.GAS_STACK;
	}

	@Override
	public GasStack getIngredient() {
	    return gasStack;
	}
	/**
	 * Fixed display snapshot (gauge / recipe click-through) with no mutable data to strip, so JEI's contract allows returning this instance.
	 */
	@Override
	public ITypedIngredient<GasStack> normalize(IIngredientHelper<GasStack> ingredientHelper) {
	    return this;
	}

    }

}
