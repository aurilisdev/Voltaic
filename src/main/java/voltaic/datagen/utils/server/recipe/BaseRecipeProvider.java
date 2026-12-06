package voltaic.datagen.utils.server.recipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;

/**
 * MC 1.21.4 port.
 *
 * RecipeProvider changed shape in three ways that matter here:
 *   - it is no longer a DataProvider, so it cannot be handed to DataGenerator.addProvider
 *     directly; a RecipeProvider.Runner wrapper has to own the PackOutput instead.
 *   - the constructor takes (HolderLookup.Provider, RecipeOutput) instead of PackOutput.
 *   - buildRecipes() lost its argument; the output is the inherited protected field.
 */
public abstract class BaseRecipeProvider extends RecipeProvider {

    public final List<AbstractRecipeGenerator> generators = new ArrayList<>();

    protected BaseRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
	super(registries, output);
	addRecipes();
    }

    public abstract void addRecipes();

    @Override
    protected void buildRecipes() {

	for (AbstractRecipeGenerator generator : generators) {
	    generator.addRecipes(output, registries);
	}
    }

}