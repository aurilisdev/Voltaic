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

	// JEI 30.18 added ITypedIngredient#normalize; this wrapper carries an
	// already-valid
	// ingredient, so this instance is the documented no-op normalized result.
	@Override
	public ITypedIngredient<GasStack> normalize(IIngredientHelper<GasStack> ingredientHelper) {
	    return this;
	}

    }

}
