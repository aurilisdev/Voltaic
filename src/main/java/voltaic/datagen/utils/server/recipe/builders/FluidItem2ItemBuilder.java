package voltaic.datagen.utils.server.recipe.builders;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.TagKey;
import voltaic.datagen.utils.server.recipe.VoltaicRecipeIngredients;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.common.recipe.categories.fluiditem2item.FluidItem2ItemRecipe;
import voltaic.common.recipe.recipeutils.CountableIngredient;
import voltaic.common.recipe.recipeutils.FluidIngredient;

public class FluidItem2ItemBuilder<T extends FluidItem2ItemRecipe>
	extends BaseRecipeBuilder<T, FluidItem2ItemBuilder<T>> {

    private final FluidItem2ItemRecipe.Factory<T> factory;

    private final ItemStack output;

    private final List<ItemStack> itemIngredients = new ArrayList<>();
    private final List<Pair<TagKey<Item>, Integer>> tagItemIngredients = new ArrayList<>();

    private final List<FluidStack> fluidIngredients = new ArrayList<>();
    private final List<Pair<TagKey<Fluid>, Integer>> tagFluidIngredients = new ArrayList<>();

    public FluidItem2ItemBuilder(FluidItem2ItemRecipe.Factory<T> factory, ItemStack output, RecipeCategory category,
	    String parent, String name, String group, double experience, int processTime, double usagePerTick, HolderLookup.Provider registries) {
	super(category, parent, name, group, experience, processTime, usagePerTick, registries);
	this.factory = factory;
	this.output = output;
    }

    @Override
    public Item getResult() {
	return output.getItem();
    }

    @Override
    public T makeRecipe() {
	List<CountableIngredient> itemIngs = new ArrayList<>();
	for (ItemStack item : itemIngredients) {
	    itemIngs.add(new CountableIngredient(VoltaicRecipeIngredients.ofStack(item), item.getCount()));
	}
	for (Pair<TagKey<Item>, Integer> pair : tagItemIngredients) {
	    itemIngs.add(new CountableIngredient(VoltaicRecipeIngredients.ofTag(pair.getFirst(), registries), pair.getSecond()));
	}

	List<FluidIngredient> fluidIngs = new ArrayList<>();
	for (FluidStack fluid : fluidIngredients) {
	    fluidIngs.add(new FluidIngredient(fluid));
	}
	for (Pair<TagKey<Fluid>, Integer> pair : tagFluidIngredients) {
	    fluidIngs.add(new FluidIngredient(pair.getFirst(), pair.getSecond()));
	}
	return factory.create(group, itemIngs, fluidIngs, output, experience, processTime, usagePerTick, itemBiproducts,
		fluidBiproducts, gasBiproducts);
    }

    public FluidItem2ItemBuilder<T> addItemStackInput(ItemStack stack) {
	itemIngredients.add(stack);
	return this;
    }

    public FluidItem2ItemBuilder<T> addItemTagInput(TagKey<Item> tag, int count) {
	tagItemIngredients.add(Pair.of(tag, count));
	return this;
    }

    public FluidItem2ItemBuilder<T> addFluidStackInput(FluidStack stack) {
	fluidIngredients.add(stack);
	return this;
    }

    public FluidItem2ItemBuilder<T> addFluidTagInput(TagKey<Fluid> tag, int count) {
	tagFluidIngredients.add(Pair.of(tag, count));
	return this;
    }

}
