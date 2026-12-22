package voltaic.datagen.utils.server.recipe.builders;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.data.worldgen.BootstrapContextAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import voltaic.common.recipe.VoltaicRecipe;
import voltaic.common.recipe.recipeutils.ProbableFluid;
import voltaic.common.recipe.recipeutils.ProbableGas;
import voltaic.common.recipe.recipeutils.ProbableItem;

public abstract class BaseRecipeBuilder<T extends VoltaicRecipe, A extends BaseRecipeBuilder<?, ?>>
	implements RecipeBuilder {

    /**
     * MC 1.21.4: RecipeBuilder.save is now keyed by
     * ResourceKey&lt;Recipe&lt;?&gt;&gt; rather than Identifier, and
     * RecipeOutput.accept takes the same key. The advancement argument stays
     * nullable - passing null simply writes no advancement, exactly as before.
     */
    public final ResourceKey<Recipe<?>> id;

    public final String group;

    public final double experience;
    public final int processTime;
    public final double usagePerTick;

    public ICondition @Nullable [] conditions;

    /**
     * MC 1.21.4: Ingredient.of(TagKey) is gone, so tag ingredients need a registry
     * lookup. Threaded in here so every subclass can reach it from makeRecipe().
     */
    protected final BootstrapContextAccess registries;

    public final List<ProbableItem> itemBiproducts = new ArrayList<>();
    public final List<ProbableFluid> fluidBiproducts = new ArrayList<>();
    public final List<ProbableGas> gasBiproducts = new ArrayList<>();

    public BaseRecipeBuilder(RecipeCategory category, String parent, String name, String group, double experience,
	    int processTime, double usagePerTick, BootstrapContextAccess registries) {
	id = ResourceKey.create(Registries.RECIPE,
		Identifier.fromNamespaceAndPath(parent, category.category() + "/" + name));
	this.group = group;
	this.experience = experience;
	this.processTime = processTime;
	this.usagePerTick = usagePerTick;
	this.registries = registries;
    }

    public A addItemBiproduct(ProbableItem biproudct) {
	itemBiproducts.add(biproudct);
	return (A) this;
    }

    public A addFluidBiproduct(ProbableFluid biproduct) {
	fluidBiproducts.add(biproduct);
	return (A) this;
    }

    public A addGasBiproduct(ProbableGas biproduct) {
	gasBiproducts.add(biproduct);
	return (A) this;
    }

    public A conditions(ICondition... conditions) {
	this.conditions = conditions;
	return (A) this;
    }

    public abstract T makeRecipe();

    /**
     * MC 26.1 made {@code RecipeBuilder.defaultId()} abstract. Machine recipes have
     * no result-item-derived default the way vanilla crafting recipes do; every
     * builder here carries an explicit id from its (parent, category, name)
     * coordinates, so that is the default.
     */
    @Override
    public ResourceKey<Recipe<?>> defaultId() {
	return id;
    }

    @Override
    public void save(RecipeOutput output, ResourceKey<Recipe<?>> key) {
	if (conditions != null) {
	    output.withConditions(conditions).accept(key, makeRecipe(), null);
	} else {
	    output.accept(key, makeRecipe(), null);
	}

    }

    @Override
    public void save(RecipeOutput output) {
	this.save(output, id);
    }

    @Override
    public void save(RecipeOutput output, String group) {
	this.save(output, id);
    }

    @Override
    public RecipeBuilder unlockedBy(String pName, Criterion<?> pCriterion) {
	return this;
    }

    @Override
    public RecipeBuilder group(@Nullable String pGroupName) {
	return this;
    }

    public enum RecipeCategory {
	ITEM_2_ITEM,
	ITEM_2_FLUID,
	FLUID_ITEM_2_ITEM,
	FLUID_ITEM_2_FLUID,
	FLUID_2_ITEM,
	FLUID_2_FLUID,
	FLUID_2_GAS,
	FLUID_ITEM_2_GAS,
	CHEMICAL_REACTOR;

	public String category() {
	    return toString().toLowerCase(Locale.ROOT).replaceAll("_", "");
	}
    }

    public static record GasIngWrapper(int amt, int temp, int pressure) {

    }

}