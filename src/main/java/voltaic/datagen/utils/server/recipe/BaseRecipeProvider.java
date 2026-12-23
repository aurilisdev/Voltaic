package voltaic.datagen.utils.server.recipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;

/**
 * MC 26.3 port.
 *
 * RecipeProvider.Runner is gone: recipe providers are no longer DataProviders
 * at all. They are constructed through the datapack registry gatherer (see
 * voltaic.datagen.DataGenerators#gatherDataRegistryEntries) with the recipe and
 * advancement bootstrap contexts, and this class keeps that plumbing in one
 * place so concrete providers stay small: subclasses only override addRecipes()
 * to collect generators.
 */
public abstract class BaseRecipeProvider extends RecipeProvider {

    public final List<AbstractRecipeGenerator> generators = new ArrayList<>();

    /**
     * The recipe bootstrap context. BootstrapContext extends
     * BootstrapContextAccess, so this doubles as the registry lookup source for
     * tag-based ingredients.
     */
    protected final BootstrapContext<Recipe<?>> recipeRegistries;

    protected BaseRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
	super(recipes, advancements);
	this.recipeRegistries = recipes;
	addRecipes();
    }

    public abstract void addRecipes();

    @Override
    protected void buildRecipes() {

	// MC 26.3: nothing in the datagen pipeline binds the default item
	// components, and generators that build ItemStacks (vanilla or modded)
	// throw "Components not bound yet" otherwise. Bind once up front; see
	// voltaic.datagen.utils.server.DataGenComponents.
	voltaic.datagen.utils.server.DataGenComponents.bindDefaultComponents();

	for (AbstractRecipeGenerator generator : generators) {
	    generator.addRecipes(output, recipeRegistries);
	}
    }

}