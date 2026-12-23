package voltaic.datagen.server.recipe;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;
import voltaic.datagen.utils.server.recipe.BaseRecipeProvider;

/**
 * MC 26.3: RecipeProvider.Runner is gone and providers are no longer
 * DataProviders - the gatherer builds this one via
 * DatapackRegistryGatherer.recipe(...) with the recipe and advancement
 * bootstrap contexts, wired in DataGenerators.
 */
public class VoltaicRecipeProvider extends BaseRecipeProvider {

    public VoltaicRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
	super(recipes, advancements);
    }

    @Override
    public void addRecipes() {
	generators.add(new VoltaicCraftingTableRecipes());
    }
}