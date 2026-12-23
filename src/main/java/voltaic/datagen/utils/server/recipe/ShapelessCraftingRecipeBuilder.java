package voltaic.datagen.utils.server.recipe;

import org.jspecify.annotations.Nullable;

import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.worldgen.BootstrapContextAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;

public class ShapelessCraftingRecipeBuilder implements RecipeBuilder {

    private final Item item;
    private final int count;
    private final NonNullList<Ingredient> ingredients = NonNullList.create();

    /**
     * MC 1.21.4 removed Ingredient.of(TagKey). A tag ingredient can only be built
     * from a resolved HolderSet, which needs a registry lookup - hence this is
     * threaded in.
     */
    private final BootstrapContextAccess registries;

    private ICondition[] recipeConditions = {};
    private String group = "";

    private @Nullable ResourceKey<Recipe<?>> id;

    private ShapelessCraftingRecipeBuilder(Item item, int count, BootstrapContextAccess registries) {
	this.item = item;
	this.count = count;
	this.registries = registries;
    }

    public static ShapelessCraftingRecipeBuilder start(Item item, int count, BootstrapContextAccess registries) {
	return new ShapelessCraftingRecipeBuilder(item, count, registries);
    }

    public ShapelessCraftingRecipeBuilder addIngredient(Ingredient ing) {
	ingredients.add(ing);
	return this;
    }

    public ShapelessCraftingRecipeBuilder addIngredient(ICustomIngredient ing) {
	ingredients.add(new Ingredient(ing));
	return this;
    }

    public ShapelessCraftingRecipeBuilder addIngredient(String parent, String tag) {
	return addIngredient(itemTag(Identifier.fromNamespaceAndPath(parent, tag)));
    }

    public ShapelessCraftingRecipeBuilder addIngredient(TagKey<Item> tag) {
	ingredients.add(VoltaicRecipeIngredients.ofTag(tag, registries));
	return this;
    }

    public ShapelessCraftingRecipeBuilder addIngredient(Item item) {
	// MC 26.1: the ItemStack(Item) constructor reads the holder's default data
	// components,
	// which are not bound during datagen. Ingredient.of(ItemLike) stores only the
	// holder.
	return addIngredient(Ingredient.of(item));
    }

    public ShapelessCraftingRecipeBuilder addIngredient(ItemStack item) {
	ingredients.add(VoltaicRecipeIngredients.ofStack(item));
	return this;
    }

    public ShapelessCraftingRecipeBuilder addConditions(ICondition... conditions) {
	recipeConditions = conditions;
	return this;
    }

    public ShapelessCraftingRecipeBuilder complete(String parent, String name, RecipeOutput output) {
	id = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(parent, name));
	save(output);
	return this;
    }

    private static TagKey<Item> itemTag(Identifier tag) {
	return TagKey.create(Registries.ITEM, tag);
    }

    @Override
    public RecipeBuilder unlockedBy(String pName, Criterion<?> pCriterion) {
	return this;
    }

    @Override
    public ShapelessCraftingRecipeBuilder group(@Nullable String group) {
	this.group = group == null ? "" : group;
	return this;
    }

    public Item getResult() {
	return item;
    }

    /**
     * MC 26.1 made {@code RecipeBuilder.defaultId()} abstract. This builder only
     * ever saves through an id set by {@link #complete}, so that is the default and
     * an unset id is the same error {@link #save(RecipeOutput)} always reported.
     */
    @Override
    public ResourceKey<Recipe<?>> defaultId() {
	ResourceKey<Recipe<?>> recipeId = id;
	if (recipeId == null)
	    throw new IllegalStateException("Recipe ID has not been set");
	return recipeId;
    }

    @Override
    public void save(RecipeOutput output, ResourceKey<Recipe<?>> key) {
	RecipeOutput target = recipeConditions.length > 0 ? output.withConditions(recipeConditions) : output;

	target.accept(key,
		new ShapelessRecipe(new Recipe.CommonInfo(true),
			new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, group),
			new ItemStackTemplate(item, count), ingredients),
		null);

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
	save(output);
    }

}