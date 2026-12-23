package voltaic.datagen.utils.server.recipe;

import org.jspecify.annotations.Nullable;

import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe.Factory;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Imagine mojank providing a working data generator that didn't have the recipe
 * book hard-coded into it
 * 
 * @author skip999
 *
 */
public class SingleItemRecipeBuilder implements RecipeBuilder {

    private final Item result;
    private final Ingredient ingredient;
    private final int count;
    private final SingleItemRecipe.Factory<?> factory;
    private ICondition[] conditions = {};

    private @Nullable ResourceKey<Recipe<?>> id;

    public SingleItemRecipeBuilder(Factory<?> factory, Ingredient ing, Item result, int count) {
	this.factory = factory;
	ingredient = ing;
	this.result = result;
	this.count = count;
    }

    public static SingleItemRecipeBuilder stonecuttingRecipe(Ingredient input, Item output, int count) {
	return new SingleItemRecipeBuilder(StonecutterRecipe::new, input, output, count);
    }

    public SingleItemRecipeBuilder complete(String parent, String name) {
	id = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(parent, name));
	return this;
    }

    @Override
    public RecipeBuilder unlockedBy(String pName, Criterion<?> pCriterion) {
	return this;
    }

    @Override
    public SingleItemRecipeBuilder group(@Nullable String group) {
	// Like vanilla, single-item recipes do not store a group in 26.1.
	return this;
    }

    public SingleItemRecipeBuilder conditions(ICondition... conditions) {
	this.conditions = conditions;
	return this;
    }

    public Item getResult() {
	return result;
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
	RecipeOutput target = conditions.length > 0 ? output.withConditions(conditions) : output;
	target.accept(key,
		factory.create(new Recipe.CommonInfo(true), ingredient, new ItemStackTemplate(result, count)), null);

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
	save(output, ResourceKey.create(Registries.RECIPE, Identifier.parse(name)));
    }

}