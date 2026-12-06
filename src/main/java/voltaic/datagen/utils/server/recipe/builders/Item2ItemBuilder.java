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
import voltaic.common.recipe.categories.item2item.Item2ItemRecipe;
import voltaic.common.recipe.recipeutils.CountableIngredient;

public class Item2ItemBuilder<T extends Item2ItemRecipe> extends BaseRecipeBuilder<T, Item2ItemBuilder<T>> {

    private final Item2ItemRecipe.Factory<T> factory;

    private final ItemStack output;

    private final List<ItemStack> itemIngredients = new ArrayList<>();
    private final List<Pair<TagKey<Item>, Integer>> tagItemIngredients = new ArrayList<>();

    public Item2ItemBuilder(Item2ItemRecipe.Factory<T> factory, ItemStack output, RecipeCategory category,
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
	return factory.create(group, itemIngs, output, experience, processTime, usagePerTick, itemBiproducts,
		fluidBiproducts, gasBiproducts);
    }

    public Item2ItemBuilder<T> addItemStackInput(ItemStack stack) {
	itemIngredients.add(stack);
	return this;
    }

    public Item2ItemBuilder<T> addItemTagInput(TagKey<Item> tag, int count) {
	tagItemIngredients.add(Pair.of(tag, count));
	return this;
    }

}
