package voltaic.compatibility.jei;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import voltaic.Voltaic;
import voltaic.api.fluid.FluidStackComponent;
import voltaic.api.gas.Gas;
import voltaic.api.gas.GasStack;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.client.screen.ScreenDO2OProcessor;
import voltaic.client.screen.ScreenO2OProcessor;
import voltaic.client.screen.ScreenO2OProcessorDouble;
import voltaic.client.screen.ScreenO2OProcessorTriple;
import voltaic.compatibility.jei.screenhandlers.ScreenHandlerGuidebook;
import voltaic.compatibility.jei.screenhandlers.ScreenHandlerMaterialScreen;
import voltaic.compatibility.jei.utils.ingredients.IngredientHelperGasStack;
import voltaic.compatibility.jei.utils.ingredients.IngredientRendererGasStack;
import voltaic.compatibility.jei.utils.ingredients.VoltaicJeiTypes;
import voltaic.prefab.screen.types.GenericMaterialScreen;
import voltaic.registers.VoltaicDataComponentTypes;
import voltaic.registers.VoltaicGases;

@JeiPlugin
public class VoltaicJEIPlugin implements IModPlugin {

    public static final Identifier ID = Voltaic.rl("jei");

    private static final List<IRecipeType<?>> O2O_CLICK_AREAS = new ArrayList<>();
    private static final List<IRecipeType<?>> DO2O_CLICK_AREAS = new ArrayList<>();

    @Override
    public Identifier getPluginUid() {
	return ID;
    }

    // Snapshot creative variants, not mutable stacks or continuously changing fill levels.
    private record ItemVariant(boolean charged, Gas gas, Fluid fluid, int plates) {
    }

    public static void registerItemVariants(ISubtypeRegistration registration, Item item) {
	registration.registerSubtypeInterpreter(item, VoltaicJEIPlugin::getItemVariant);
    }

    @Nullable
    private static ItemVariant getItemVariant(ItemStack stack, UidContext context) {
	// Recipes match the base item regardless of its charge or contents.
	if (context != UidContext.Ingredient)
	    return null;

	boolean charged = stack.has(VoltaicDataComponentTypes.ELECTRIC_ITEM_DATA)
		&& stack.get(VoltaicDataComponentTypes.ELECTRIC_ITEM_DATA).joulesStored() > 0;
	GasStack gas = stack.getOrDefault(VoltaicDataComponentTypes.GAS_STACK, GasStack.EMPTY);
	var fluid = stack.getOrDefault(VoltaicDataComponentTypes.FLUID_STACK, FluidStackComponent.EMPTY).fluid;
	return new ItemVariant(charged, gas.getGas(), fluid.getFluid(),
		stack.getOrDefault(VoltaicDataComponentTypes.PLATES, 0));
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
	registration.register(VoltaicJeiTypes.GAS_STACK, new ArrayList<>(), new IngredientHelperGasStack(),
		IngredientRendererGasStack.LIST_RENDERER, GasStack.CODEC);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registry) {
	registry.addGenericGuiContainerHandler(ScreenGuidebook.class, new ScreenHandlerGuidebook());
	registry.addGenericGuiContainerHandler(GenericMaterialScreen.class, new ScreenHandlerMaterialScreen());
	registry.addRecipeClickArea(ScreenO2OProcessor.class, 48, 35, 22, 15,
		O2O_CLICK_AREAS.toArray(new IRecipeType[O2O_CLICK_AREAS.size()]));
	registry.addRecipeClickArea(ScreenO2OProcessorDouble.class, 48, 25, 22, 35,
		O2O_CLICK_AREAS.toArray(new IRecipeType[O2O_CLICK_AREAS.size()]));
	registry.addRecipeClickArea(ScreenO2OProcessorTriple.class, 48, 25, 22, 55,
		O2O_CLICK_AREAS.toArray(new IRecipeType[O2O_CLICK_AREAS.size()]));
	registry.addRecipeClickArea(ScreenDO2OProcessor.class, 48, 35, 22, 15,
		DO2O_CLICK_AREAS.toArray(new IRecipeType[DO2O_CLICK_AREAS.size()]));
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {

	List<GasStack> gases = new ArrayList<>();
	for (DeferredHolder<Gas, ? extends Gas> gas : VoltaicGases.GASES.getEntries()) {
	    if (gas.get() == VoltaicGases.EMPTY.value()) {
		continue;
	    }

	    gases.add(new GasStack(gas.get(), 1000, Gas.ROOM_TEMPERATURE, Gas.PRESSURE_AT_SEA_LEVEL));
	}
	registration.addExtraIngredients(VoltaicJeiTypes.GAS_STACK, gases);
    }

    public static void addO2OCategory(IRecipeType<?> category) {
	O2O_CLICK_AREAS.add(category);
    }

    public static void addDO2OCategory(IRecipeType<?> category) {
	DO2O_CLICK_AREAS.add(category);
    }

}
