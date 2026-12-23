package voltaic.datagen.utils.server.recipe;

import org.jspecify.annotations.Nullable;

import net.minecraft.advancements.triggers.Criterion;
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
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.neoforged.neoforge.common.conditions.ICondition;

public abstract class CustomCookingRecipe<T extends CustomCookingRecipe<T, A>, A extends AbstractCookingRecipe>
	implements RecipeBuilder {

    private final String group;
    private final ResourceKey<Recipe<?>> id;
    private final CookingBookCategory category;
    private final Item result;
    private final float experience;
    private final int cookingTime;

    /**
     * MC 1.21.4: Ingredient.of(TagKey) is gone, tag inputs need a registry lookup.
     */
    private final BootstrapContextAccess registries;

    private @Nullable Ingredient ingredient;
    private ICondition[] conditions = {};

    protected final Ingredient getIngredient() {
	Ingredient ingredient = this.ingredient;
	if (ingredient == null)
	    throw new IllegalStateException("No ingredient defined for recipe " + id);
	return ingredient;
    }

    private CustomCookingRecipe(Identifier id, String group, Item result, float experience, int cookingTime,
	    BootstrapContextAccess registries) {
	this.id = ResourceKey.create(Registries.RECIPE, id);
	this.group = group;
	category = CookingBookCategory.MISC;
	this.result = result;
	this.experience = experience;
	this.cookingTime = cookingTime;
	this.registries = registries;
    }

    @Override
    public RecipeBuilder unlockedBy(String pName, Criterion<?> pCriterion) {
	return this;
    }

    @Override
    public RecipeBuilder group(@Nullable String pGroupName) {
	return this;
    }

    /**
     * MC 26.1 made {@code RecipeBuilder.defaultId()} abstract; cooking builders are
     * always created with an explicit id, so that is the default.
     */
    @Override
    public ResourceKey<Recipe<?>> defaultId() {
	return id;
    }

    public Item getResult() {
	return result;
    }

    @Override
    public void save(RecipeOutput output, ResourceKey<Recipe<?>> key) {
	// NOTE: the 1.21.1 version of this method called accept() unconditionally after
	// the
	// conditional one, which would have thrown "Duplicate recipe" whenever
	// conditions were
	// set. Collapsed into a single accept.
	RecipeOutput target = conditions.length > 0 ? output.withConditions(conditions) : output;
	target.accept(key, makeRecipe(), null);
    }

    @Override
    public void save(RecipeOutput output) {
	this.save(output, id);
    }

    @Override
    public void save(RecipeOutput output, String name) {
	this.save(output, id);
    }

    public T input(Item item) {
	// MC 26.1: the ItemStack(Item) constructor reads the holder's default data
	// components,
	// which are not bound during datagen. Ingredient.of(ItemLike) stores only the
	// holder.
	return input(Ingredient.of(item));
    }

    public T input(ItemStack item) {
	return input(VoltaicRecipeIngredients.ofStack(item));
    }

    public T input(TagKey<Item> tag) {
	return input(VoltaicRecipeIngredients.ofTag(tag, registries));
    }

    public T input(Ingredient item) {
	ingredient = item;
	return (T) this;
    }

    public T addConditions(ICondition... conditions) {
	this.conditions = conditions;
	return (T) this;
    }

    public abstract A makeRecipe();

    public static SmeltingBuilder smeltingRecipe(Identifier id, String group, Item result, float experience,
	    int smeltTime, BootstrapContextAccess registries) {
	return new SmeltingBuilder(id, group, result, experience, smeltTime, registries);
    }

    public static SmokingBuilder smokingRecipe(Identifier id, String group, Item result, float experience,
	    int smeltTime, BootstrapContextAccess registries) {
	return new SmokingBuilder(id, group, result, experience, smeltTime, registries);
    }

    public static BlastingBuilder blastingRecipe(Identifier id, String group, Item result, float experience,
	    int smeltTime, BootstrapContextAccess registries) {
	return new BlastingBuilder(id, group, result, experience, smeltTime, registries);
    }

    public static class SmeltingBuilder extends CustomCookingRecipe<SmeltingBuilder, SmeltingRecipe> {

	private SmeltingBuilder(Identifier id, String group, Item result, float experience, int smeltTime,
		BootstrapContextAccess registries) {
	    super(id, group, result, experience, smeltTime, registries);
	}

	@Override
	public SmeltingRecipe makeRecipe() {
	    return new SmeltingRecipe(new Recipe.CommonInfo(true),
		    new AbstractCookingRecipe.CookingBookInfo(super.category, super.group), getIngredient(),
		    new ItemStackTemplate(super.result), super.experience, super.cookingTime);
	}

    }

    public static class SmokingBuilder extends CustomCookingRecipe<SmokingBuilder, SmokingRecipe> {

	private SmokingBuilder(Identifier id, String group, Item result, float experience, int smeltTime,
		BootstrapContextAccess registries) {
	    super(id, group, result, experience, smeltTime, registries);
	}

	@Override
	public SmokingRecipe makeRecipe() {
	    return new SmokingRecipe(new Recipe.CommonInfo(true),
		    new AbstractCookingRecipe.CookingBookInfo(super.category, super.group), getIngredient(),
		    new ItemStackTemplate(super.result), super.experience, super.cookingTime);
	}

    }

    public static class BlastingBuilder extends CustomCookingRecipe<BlastingBuilder, BlastingRecipe> {

	private BlastingBuilder(Identifier id, String group, Item result, float experience, int smeltTime,
		BootstrapContextAccess registries) {
	    super(id, group, result, experience, smeltTime, registries);
	}

	@Override
	public BlastingRecipe makeRecipe() {
	    return new BlastingRecipe(new Recipe.CommonInfo(true),
		    new AbstractCookingRecipe.CookingBookInfo(super.category, super.group), getIngredient(),
		    new ItemStackTemplate(super.result), super.experience, super.cookingTime);
	}

    }

}
