package voltaic.datagen.utils.server.recipe.builders;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.HolderLookup;
import net.minecraft.tags.TagKey;
import voltaic.datagen.utils.server.recipe.VoltaicRecipeIngredients;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.api.gas.GasStack;
import voltaic.common.recipe.categories.fluid2gas.Fluid2GasRecipe;
import voltaic.common.recipe.recipeutils.FluidIngredient;

public class Fluid2GasBuilder<T extends Fluid2GasRecipe> extends BaseRecipeBuilder<T, Fluid2GasBuilder<T>> {

    private final Fluid2GasRecipe.Factory<T> factory;

    private final GasStack output;

    private final List<FluidStack> fluidIngredients = new ArrayList<>();
    private final List<Pair<TagKey<Fluid>, Integer>> tagFluidIngredients = new ArrayList<>();

    public Fluid2GasBuilder(Fluid2GasRecipe.Factory<T> factory, GasStack output, RecipeCategory category, String parent,
	    String name, String group, double experience, int processTime, double usagePerTick, HolderLookup.Provider registries) {
	super(category, parent, name, group, experience, processTime, usagePerTick, registries);
	this.factory = factory;
	this.output = output;
    }

    @Override
    public Item getResult() {
	return Items.AIR;
    }

    @Override
    public T makeRecipe() {
	List<FluidIngredient> ings = new ArrayList<>();
	for (FluidStack fluid : fluidIngredients) {
	    ings.add(new FluidIngredient(fluid));
	}
	for (Pair<TagKey<Fluid>, Integer> pair : tagFluidIngredients) {
	    ings.add(new FluidIngredient(pair.getFirst(), pair.getSecond()));
	}
	return factory.create(group, ings, output, experience, processTime, usagePerTick, itemBiproducts,
		fluidBiproducts, gasBiproducts);
    }

    public Fluid2GasBuilder<T> addFluidStackInput(FluidStack stack) {
	fluidIngredients.add(stack);
	return this;
    }

    public Fluid2GasBuilder<T> addFluidTagInput(TagKey<Fluid> tag, int count) {
	tagFluidIngredients.add(Pair.of(tag, count));
	return this;
    }

}
