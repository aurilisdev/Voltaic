package voltaic.common.recipe;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

public class VoltaicRecipeType<T extends Recipe<?>> implements RecipeType<T> {
    private final Identifier id;

    public VoltaicRecipeType(Identifier id) {
	this.id = id;
    }

    @Override
    public String toString() {
	return id.toString();
    }
}