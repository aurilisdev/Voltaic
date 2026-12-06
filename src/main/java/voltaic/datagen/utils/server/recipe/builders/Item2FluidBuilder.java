package voltaic.datagen.utils.server.recipe.builders;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.TagKey;
import voltaic.datagen.utils.server.recipe.VoltaicRecipeIngredients;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.common.recipe.categories.item2fluid.Item2FluidRecipe;
import voltaic.common.recipe.recipeutils.CountableIngredient;

public class Item2FluidBuilder<T extends Item2FluidRecipe> extends BaseRecipeBuilder<T, Item2FluidBuilder<T>> {

    private final Item2FluidRecipe.Factory<T> factory;

    private final FluidStack output;

    private final List<ItemStack> itemIngredients = new ArrayList<>();
    private final List<Pair<TagKey<Item>, Integer>> tagItemIngredients = new ArrayList<>();

    public Item2FluidBuilder(Item2FluidRecipe.Factory<T> factory, FluidStack output, RecipeCategory category,
	    String parent, String name, String group, double experience, int processTime, double usagePerTick, HolderLookup.Provider registries) {
	super(category, parent, name, group, experience, processTime, usagePerTick, registries);
	this.factory = factory;
	this.output = output;
    }

    @Override
    public Item getResult() {
	return Items.AIR;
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
	return factory.create(group, itemIngs, output, experience, processTime, usagePerTick, itemBiproducts,
		fluidBiproducts, gasBiproducts);
    }

    public Item2FluidBuilder<T> addItemStackInput(ItemStack stack) {
	itemIngredients.add(stack);
	return this;
    }

    public Item2FluidBuilder<T> addItemTagInput(TagKey<Item> tag, int count) {
	tagItemIngredients.add(Pair.of(tag, count));
	return this;
    }

}
