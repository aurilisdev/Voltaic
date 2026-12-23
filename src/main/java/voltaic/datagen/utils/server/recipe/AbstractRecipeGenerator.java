package voltaic.datagen.utils.server.recipe;

import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.worldgen.BootstrapContextAccess;

public abstract class AbstractRecipeGenerator {

    public AbstractRecipeGenerator() {
    }

    /**
     * MC 1.21.4: generators now also receive the registry lookup, because
     * Ingredient can no longer be built straight from a TagKey - see
     * BaseRecipeProvider.
     */
    public abstract void addRecipes(RecipeOutput output, BootstrapContextAccess registries);

}
