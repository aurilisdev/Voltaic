package voltaic.compatibility.jei.recipecategories.item2item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.common.recipe.categories.item2item.Item2ItemRecipe;
import voltaic.common.recipe.recipeutils.ProbableFluid;
import voltaic.compatibility.jei.recipecategories.AbstractRecipeCategory;
import voltaic.compatibility.jei.utils.gui.types.BackgroundObject;

public abstract class Item2ItemRecipeCategory<T extends Item2ItemRecipe> extends AbstractRecipeCategory<T> {

    /*
     * DOCUMENTATION NOTES:
     * 
     * > Output items supercede buckets in position > All biproducts will be
     * included with the outputSlots field > All fluid bucket output slots will be
     * incled with the outputSlots field
     */

    public Item2ItemRecipeCategory(IGuiHelper guiHelper, Component title, ItemStack inputMachine,
	    BackgroundObject bWrap, IRecipeType<T> recipeType, int animTime) {
	super(guiHelper, title, inputMachine, bWrap, recipeType, animTime);
    }

    @Override
    public List<List<ItemStack>> getItemInputs(Item2ItemRecipe recipe) {
	List<List<ItemStack>> inputs = new ArrayList<>();
	recipe.getCountedIngredients().forEach(h -> inputs.add(Arrays.asList(h.getItemsArray())));
	return inputs;
    }

    @Override
    public List<ItemStack> getItemOutputs(Item2ItemRecipe recipe) {
	List<ItemStack> outputs = new ArrayList<>();
	outputs.add(recipe.getItemRecipeOutput());

	if (recipe.hasItemBiproducts()) {
	    outputs.addAll(Arrays.asList(recipe.getFullItemBiStacks()));
	}

	if (recipe.hasFluidBiproducts()) {
	    for (ProbableFluid fluid : recipe.getFluidBiproducts()) {
		ItemStack canister = new ItemStack(fluid.getFullStack().getFluid().getBucket(), 1);
		ResourceHandler<FluidResource> fluidAccess = ItemAccess.forStack(canister).getCapability(Capabilities.Fluid.ITEM);

		if (fluidAccess != null) {
			try (Transaction transaction = Transaction.openRoot()) {
				fluidAccess.insert(0, FluidResource.of(fluid.getFullStack()), fluid.getFullStack().getAmount(), transaction);
				transaction.commit();
			}
		}
		outputs.add(canister);
	    }
	}
	return outputs;
    }

}
