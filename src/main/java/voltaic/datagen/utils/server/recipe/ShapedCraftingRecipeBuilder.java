package voltaic.datagen.utils.server.recipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.advancements.Criterion;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;

public class ShapedCraftingRecipeBuilder implements RecipeBuilder {

    private final Item item;
    private final int count;
    private final List<String> patterns = new ArrayList<>();
    private final Map<Character, Ingredient> keys = new HashMap<>();

    /**
     * MC 1.21.4 removed Ingredient.of(TagKey). A tag ingredient can only be built
     * from a resolved HolderSet, which needs a registry lookup - hence this is
     * threaded in.
     */
    private final HolderLookup.Provider registries;

    private ICondition[] recipeConditions = {};
    private String group = "";

    private @Nullable ResourceKey<Recipe<?>> id;

    private ShapedCraftingRecipeBuilder(Item item, int count, HolderLookup.Provider registries) {
	this.item = item;
	this.count = count;
	this.registries = registries;
    }

    public static ShapedCraftingRecipeBuilder start(Item item, int count, HolderLookup.Provider registries) {
	return new ShapedCraftingRecipeBuilder(item, count, registries);
    }

    public ShapedCraftingRecipeBuilder addPattern(String pattern) {
	if (pattern.length() > 3)
	    throw new UnsupportedOperationException(
		    "The pattern " + pattern + " is more than 3 characters long and is not valid!");
	if (patterns.size() > 3)
	    throw new UnsupportedOperationException("Already 3 patterns present");
	patterns.add(pattern);
	return this;
    }

    public ShapedCraftingRecipeBuilder addKey(Character key, Ingredient ing) {
	keys.put(key, ing);
	return this;
    }

    public ShapedCraftingRecipeBuilder addKey(Character key, ICustomIngredient ing) {
	keys.put(key, new Ingredient(ing));
	return this;
    }

    public ShapedCraftingRecipeBuilder addKey(Character key, TagKey<Item> ing) {
	keys.put(key, VoltaicRecipeIngredients.ofTag(ing, registries));
	return this;
    }

    public ShapedCraftingRecipeBuilder addKey(Character key, String parent, String tag) {
	return addKey(key, itemTag(ResourceLocation.fromNamespaceAndPath(parent, tag)));
    }

    public ShapedCraftingRecipeBuilder addKey(Character key, Item item) {
	return addKey(key, new ItemStack(item));
    }

    public ShapedCraftingRecipeBuilder addKey(Character key, ItemStack item) {
	keys.put(key, VoltaicRecipeIngredients.ofStack(item));
	return this;
    }

    public ShapedCraftingRecipeBuilder addConditions(ICondition... conditions) {
	recipeConditions = conditions;
	return this;
    }

    public ShapedCraftingRecipeBuilder complete(String parent, String name, RecipeOutput output) {
	for (Character character : keys.keySet()) {
	    if (isKeyNotUsed(character))
		throw new UnsupportedOperationException("The key " + character + " is defined by never used!");
	}
	id = ResourceKey.create(Registries.RECIPE, ResourceLocation.fromNamespaceAndPath(parent, name));
	save(output);
	return this;
    }

    private boolean isKeyNotUsed(char character) {
	for (String str : patterns) {
	    for (char ch : str.toCharArray()) {
		if (ch == character)
		    return false;
	    }
	}
	return true;

    }

    private static TagKey<Item> itemTag(ResourceLocation tag) {
	return TagKey.create(Registries.ITEM, tag);
    }

    @Override
    public RecipeBuilder unlockedBy(String pName, Criterion<?> pCriterion) {
	return this;
    }

    @Override
    public ShapedCraftingRecipeBuilder group(@Nullable String group) {
	this.group = group == null ? "" : group;
	return this;
    }

    @Override
    public Item getResult() {
	return item;
    }

    @Override
    public void save(RecipeOutput output, ResourceKey<Recipe<?>> key) {
	RecipeOutput target = recipeConditions.length > 0 ? output.withConditions(recipeConditions) : output;
	target.accept(key, new ShapedRecipe(group, CraftingBookCategory.MISC, ShapedRecipePattern.of(keys, patterns),
		new ItemStack(item, count)), null);
    }

    @Override
    public void save(RecipeOutput output) {
	ResourceKey<Recipe<?>> recipeId = id;
	if (recipeId == null)
	    throw new IllegalStateException("Recipe ID has not been set");

	save(output, recipeId);
    }

    @Override
    public void save(RecipeOutput output, String name) {
	save(output, ResourceKey.create(Registries.RECIPE, ResourceLocation.parse(name)));
    }
}