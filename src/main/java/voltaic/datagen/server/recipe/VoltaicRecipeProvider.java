package voltaic.datagen.server.recipe;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import voltaic.datagen.utils.server.recipe.BaseRecipeProvider;

/**
 * MC 1.21.4: RecipeProvider is no longer a DataProvider, so DataGenerators can
 * no longer add it directly. RecipeProvider.Runner is the DataProvider now - it
 * owns the PackOutput and creates the real provider once the registry lookup
 * future completes. This mirrors NeoForge's own NeoForgeRecipeProvider.Runner.
 */
public class VoltaicRecipeProvider extends RecipeProvider.Runner {

    public VoltaicRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
	super(output, lookupProvider);
    }

    @Override
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
	return new VoltaicRecipes(registries, output);
    }

    @Override
    public String getName() {
	return "Voltaic Recipes";
    }

    private static class VoltaicRecipes extends BaseRecipeProvider {

	protected VoltaicRecipes(HolderLookup.Provider registries, RecipeOutput output) {
	    super(registries, output);
	}

	@Override
	public void addRecipes() {
	    generators.add(new VoltaicCraftingTableRecipes());
	}
    }
}