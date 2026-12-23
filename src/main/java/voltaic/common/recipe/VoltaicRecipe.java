package voltaic.common.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.api.gas.GasStack;
import voltaic.api.gas.GasTank;
import voltaic.common.recipe.recipeutils.CountableIngredient;
import voltaic.common.recipe.recipeutils.FluidIngredient;
import voltaic.common.recipe.recipeutils.GasIngredient;
import voltaic.common.recipe.recipeutils.ProbableFluid;
import voltaic.common.recipe.recipeutils.ProbableGas;
import voltaic.common.recipe.recipeutils.ProbableItem;
import voltaic.prefab.tile.components.type.ComponentProcessor;

public abstract class VoltaicRecipe implements Recipe<VoltaicRecipe>, RecipeInput {

    private final String group;

    private final double xp;
    private final int ticks;
    private final double usagePerTick;

    private final List<ProbableItem> itemBiproducts;
    private final List<ProbableFluid> fluidBiproducts;

    private final List<ProbableGas> gasBiproducts;

    private final HashMap<Integer, List<Integer>> itemArrangements = new HashMap<>();
    @Nullable
    private List<Integer> fluidArrangement;
    @Nullable
    private List<Integer> gasArrangement;

    public VoltaicRecipe(String recipeGroup, double experience, int ticks, double usagePerTick,
	    List<ProbableItem> itemBiproducts, List<ProbableFluid> fluidBiproducts, List<ProbableGas> gasBiproducts) {
	group = recipeGroup;
	xp = experience;
	this.ticks = ticks;
	this.usagePerTick = usagePerTick;
	this.itemBiproducts = itemBiproducts;
	this.fluidBiproducts = fluidBiproducts;
	this.gasBiproducts = gasBiproducts;
    }

    /**
     * NEVER USE THIS METHOD!
     */
    @Override
    public boolean matches(@SuppressWarnings("null")     VoltaicRecipe recipe, Level world) {
	return false;
    }

    public boolean canCraftInDimensions(int width, int height) {
	return false;
    }

    @Override
    public boolean isSpecial() {
	return true;
    }

    /**
     * Machine recipes are not placeable in the vanilla crafting grid.
     */
    @Override
    public PlacementInfo placementInfo() {
	return PlacementInfo.NOT_PLACEABLE;
    }

    /**
     * 1.21.4 added this as an abstract member. These recipes never appear in the
     * recipe book, so the misc category is used as an inert label.
     */
    @Override
    public RecipeBookCategory recipeBookCategory() {
	return RecipeBookCategories.CRAFTING_MISC;
    }

    public String getGroup() {
	return group;
    }

    /**
     * MC 26.1 made {@code Recipe#group()} an abstract member. The constructor
     * argument is exactly the recipe group, so it is returned unchanged.
     */
    @Override
    public String group() {
	return group;
    }

    /**
     * MC 26.1 added {@code Recipe#showNotification()} (backing the optional JSON
     * field "show_notification", default true). Custom machine recipes have no
     * recipe-book notification gating, so the vanilla default applies.
     */
    @Override
    public boolean showNotification() {
	return true;
    }

    public boolean hasItemBiproducts() {
	return itemBiproducts.size() != 0;
    }

    public boolean hasFluidBiproducts() {
	return fluidBiproducts.size() != 0;
    }

    public boolean hasGasBiproducts() {
	return gasBiproducts.size() != 0;
    }

    public List<ProbableItem> getItemBiproducts() {
	return itemBiproducts;
    }

    public List<ProbableFluid> getFluidBiproducts() {
	return fluidBiproducts;
    }

    public List<ProbableGas> getGasBiproducts() {
	return gasBiproducts;
    }

    public ItemStack[] getFullItemBiStacks() {
	ItemStack[] items = new ItemStack[getItemBiproductCount()];
	for (int i = 0; i < getItemBiproductCount(); i++) {
	    items[i] = itemBiproducts.get(i).getFullStack();
	}
	return items;
    }

    public FluidStack[] getFullFluidBiStacks() {
	FluidStack[] fluids = new FluidStack[getFluidBiproductCount()];
	for (int i = 0; i < getFluidBiproductCount(); i++) {
	    fluids[i] = fluidBiproducts.get(i).getFullStack();
	}
	return fluids;
    }

    public GasStack[] getFullGasBiStacks() {
	GasStack[] gases = new GasStack[getGasBiproductCount()];
	for (int i = 0; i < getGasBiproductCount(); i++) {
	    gases[i] = gasBiproducts.get(i).getFullStack();
	}
	return gases;
    }

    public int getItemBiproductCount() {
	return itemBiproducts.size();
    }

    public int getFluidBiproductCount() {
	return fluidBiproducts.size();
    }

    public int getGasBiproductCount() {
	return gasBiproducts.size();
    }

    public double getXp() {
	return xp;
    }

    public int getTicks() {
	return ticks;
    }

    public double getUsagePerTick() {
	return usagePerTick;
    }

    public void setItemArrangement(Integer procNumber, List<Integer> arrangement) {
	itemArrangements.put(procNumber, arrangement);
    }

    public List<Integer> getItemArrangment(Integer procNumber) {
	return itemArrangements.get(procNumber);
    }

    public void setFluidArrangement(List<Integer> arrangement) {
	fluidArrangement = arrangement;
    }

    public @Nullable List<Integer> getFluidArrangement() {
	return fluidArrangement;
    }

    public void setGasArrangement(List<Integer> arrangement) {
	gasArrangement = arrangement;
    }

    public @Nullable List<Integer> getGasArrangement() {
	return gasArrangement;
    }

    public static List<RecipeHolder<VoltaicRecipe>> findRecipesbyType(RecipeType<? extends VoltaicRecipe> typeIn,
	    @Nullable Level level) {
	if (level == null || !(level.recipeAccess() instanceof RecipeManager recipeManager))
	    return Collections.emptyList();
	List<RecipeHolder<VoltaicRecipe>> recipes = new ArrayList<>();
	for (RecipeHolder<?> holder : recipeManager.getRecipes()) {
	    RecipeType<?> holderType = holder.value().getType();
	    if (holderType == typeIn)
		recipes.add((RecipeHolder<VoltaicRecipe>) holder);
	}
	return recipes;
    }

    @Nullable
    public static VoltaicRecipe getRecipe(ComponentProcessor pr, List<RecipeHolder<VoltaicRecipe>> cachedRecipes,
	    int index) {
	for (RecipeHolder<VoltaicRecipe> recipe : cachedRecipes) {
	    if (recipe.value().matchesRecipe(pr, index))
		return recipe.value();
	}
	return null;
    }

    public static Pair<List<Integer>, Boolean> areItemsValid(List<CountableIngredient> ingredients,
	    List<ItemStack> stacks) {
	Boolean valid = true;
	List<Integer> slotOreintation = new ArrayList<>();
	for (int i = 0; i < ingredients.size(); i++) {
	    CountableIngredient ing = ingredients.get(i);
	    int slotNum = -1;
	    for (int j = 0; j < stacks.size(); j++) {
		if (ing.test(stacks.get(j))) {
		    slotNum = j;
		    break;
		}
	    }
	    if (slotNum > -1 && !slotOreintation.contains(slotNum)) {
		slotOreintation.add(slotNum);
	    }
	}
	if (slotOreintation.size() < ingredients.size()) {
	    valid = false;
	}
	return Pair.of(slotOreintation, valid);
    }

    public static Pair<List<Integer>, Boolean> areFluidsValid(List<FluidIngredient> ingredients,
	    PropertyFluidTank[] fluidTanks) {
	Boolean valid = true;
	List<Integer> tankOrientation = new ArrayList<>();
	for (int i = 0; i < ingredients.size(); i++) {
	    FluidIngredient ing = ingredients.get(i);
	    int tankNum = -1;
	    for (int j = 0; j < fluidTanks.length; j++) {
		if (ing.test(fluidTanks[j].getFluid())) {
		    tankNum = j;
		    break;
		}
	    }
	    if (tankNum > -1 && !tankOrientation.contains(tankNum)) {
		tankOrientation.add(tankNum);
	    }
	}
	if (tankOrientation.size() < ingredients.size()) {
	    valid = false;
	}
	return Pair.of(tankOrientation, valid);
    }

    public static Pair<List<Integer>, Boolean> areGasesValid(List<GasIngredient> ingredients, GasTank[] gasTanks) {
	Boolean valid = true;
	List<Integer> tankOrientation = new ArrayList<>();
	for (int i = 0; i < ingredients.size(); i++) {
	    GasIngredient ing = ingredients.get(i);
	    int tankNum = -1;
	    for (int j = 0; j < gasTanks.length; j++) {
		if (ing.testGas(gasTanks[j].getGas(), true, true)) {
		    tankNum = j;
		    break;
		}
	    }
	    if (tankNum > -1 && !tankOrientation.contains(tankNum)) {
		tankOrientation.add(tankNum);
	    }
	}
	if (tankOrientation.size() < ingredients.size()) {
	    valid = false;
	}
	return Pair.of(tankOrientation, valid);
    }

    public abstract boolean matchesRecipe(ComponentProcessor pr, int index);

    @Override
    public boolean isEmpty() {
	return false;
    }

    @Override
    public ItemStack getItem(int p_346128_) {
	return ItemStack.EMPTY;
    }

    @Override
    public int size() {
	return 0;
    }

    public NonNullList<Ingredient> getIngredients() {
	return NonNullList.create();
    }
}
