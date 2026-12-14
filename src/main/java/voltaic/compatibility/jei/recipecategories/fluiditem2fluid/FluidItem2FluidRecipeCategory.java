package voltaic.compatibility.jei.recipecategories.fluiditem2fluid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.common.recipe.categories.fluiditem2fluid.FluidItem2FluidRecipe;
import voltaic.common.recipe.recipeutils.CountableIngredient;
import voltaic.common.recipe.recipeutils.FluidIngredient;
import voltaic.common.recipe.recipeutils.ProbableFluid;
import voltaic.compatibility.jei.recipecategories.AbstractRecipeCategory;
import voltaic.compatibility.jei.utils.gui.types.BackgroundObject;

public abstract class FluidItem2FluidRecipeCategory<T extends FluidItem2FluidRecipe> extends AbstractRecipeCategory<T> {

    /*
     * DOCUMENTATION NOTES:
     * 
     * > Items supercede bucket slots in order > All biproducts will be included
     * with the outputSlots field > All fluid bucket output slots will be incled
     * with the outputSlots field
     */

    public FluidItem2FluidRecipeCategory(IGuiHelper guiHelper, Component title, ItemStack inputMachine,
	    BackgroundObject bWrap, IRecipeType<T> recipeType, int animTime) {

	super(guiHelper, title, inputMachine, bWrap, recipeType, animTime);
    }

    @Override
    public List<List<FluidStack>> getFluidInputs(FluidItem2FluidRecipe recipe) {
	List<List<FluidStack>> ingredients = new ArrayList<>();
	for (FluidIngredient ing : recipe.getFluidIngredients()) {
	    List<FluidStack> fluids = new ArrayList<>();
	    for (FluidStack stack : ing.getMatchingFluids()) {
		if (!BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString().toLowerCase(Locale.ROOT)
			.contains("flow")) {
		    fluids.add(stack);
		}
	    }
	    ingredients.add(fluids);
	}
	return ingredients;
    }

    @Override
    public List<List<ItemStack>> getItemInputs(FluidItem2FluidRecipe recipe) {
	List<List<ItemStack>> ingredients = new ArrayList<>();

	for (CountableIngredient ing : recipe.getCountedIngredients()) {
	    ingredients.add(Arrays.asList(ing.getItemsArray()));
	}

	for (FluidIngredient ing : recipe.getFluidIngredients()) {
	    List<ItemStack> buckets = new ArrayList<>();
	    for (FluidStack stack : ing.getMatchingFluids()) {
		ItemStack bucket = new ItemStack(stack.getFluid().getBucket(), 1);
		ResourceHandler<FluidResource> fluidAccess = ItemAccess.forStack(bucket).getCapability(Capabilities.Fluid.ITEM);

		if (fluidAccess != null) {
			try (Transaction transaction = Transaction.openRoot()) {
				fluidAccess.insert(0, FluidResource.of(stack), stack.getAmount(), transaction);
				transaction.commit();
			}
		}
		buckets.add(bucket);
	    }
	    ingredients.add(buckets);
	}

	return ingredients;
    }

    @Override
    public List<ItemStack> getItemOutputs(FluidItem2FluidRecipe recipe) {
	List<ItemStack> outputItems = new ArrayList<>();

	if (recipe.hasItemBiproducts()) {
	    outputItems.addAll(Arrays.asList(recipe.getFullItemBiStacks()));
	}

	ItemStack bucket = new ItemStack(recipe.getFluidRecipeOutput().getFluid().getBucket(), 1);
	ResourceHandler<FluidResource> fluidAccess = ItemAccess.forStack(bucket).getCapability(Capabilities.Fluid.ITEM);

	if (fluidAccess != null) {
		try (Transaction transaction = Transaction.openRoot()) {
			fluidAccess.insert(0, FluidResource.of(recipe.getFluidRecipeOutput()), recipe.getFluidRecipeOutput().getAmount(), transaction);
			transaction.commit();
		}
	}
	outputItems.add(bucket);

	if (recipe.hasFluidBiproducts()) {
	    for (ProbableFluid stack : recipe.getFluidBiproducts()) {
		ItemStack temp = new ItemStack(stack.getFullStack().getFluid().getBucket(), 1);
		fluidAccess = ItemAccess.forStack(temp).getCapability(Capabilities.Fluid.ITEM);

		if (fluidAccess != null) {
			try (Transaction transaction = Transaction.openRoot()) {
				fluidAccess.insert(0, FluidResource.of(stack.getFullStack()), stack.getFullStack().getAmount(), transaction);
				transaction.commit();
			}
		}
		outputItems.add(temp);
	    }
	}
	return outputItems;
    }

    @Override
    public List<FluidStack> getFluidOutputs(FluidItem2FluidRecipe recipe) {
	List<FluidStack> outputFluids = new ArrayList<>();
	outputFluids.add(recipe.getFluidRecipeOutput());
	if (recipe.hasFluidBiproducts()) {
	    outputFluids.addAll(Arrays.asList(recipe.getFullFluidBiStacks()));
	}
	return outputFluids;
    }

}