package voltaic.prefab.utilities;

import javax.annotation.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public class ItemUtils {

    public static boolean testItems(Item comparator, Item... itemsToCompare) {
	ItemStack stack = new ItemStack(comparator);
	for (Item item : itemsToCompare) {
	    if (stack.getItem() == item)
		return true;
	}
	return false;
    }

    /**
     * Returns an Ingredient from the input tag
     * 
     * @param location The mod location e.g "forge", "minecraft"
     * @param tag      The tag in question e.g. "ingots/gold", "planks"
     * @return An Ingredient based on the tag
     */
    @Nullable
    public static Ingredient getIngredientFromTag(String location, String tag) {
	return BuiltInRegistries.ITEM.get(ItemTags.create(ResourceLocation.fromNamespaceAndPath(location, tag)))
		.map(set -> Ingredient.of(set)).orElse(null);
    }

    public static Item fromBlock(Block block) {
	return new ItemStack(block).getItem();
    }

    public static boolean isIngredientMember(Ingredient ing, Item item) {
	return ing.items().anyMatch(holder -> testItems(item, holder.value()));
    }

}
