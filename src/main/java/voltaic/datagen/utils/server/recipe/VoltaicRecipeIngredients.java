package voltaic.datagen.utils.server.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * MC 1.21.4 removed {@code Ingredient.of(ItemStack)} and
 * {@code Ingredient.of(TagKey)} from the public Ingredient API. Only
 * of(ItemLike), of(ItemLike...), of(Stream) and of(HolderSet) survive, so both
 * conversions have to live somewhere.
 *
 * Centralising them here keeps the replacement strategy in exactly one place,
 * which matters because the tag path below is the one part of this port that
 * still needs runtime verification (see the note on {@link #ofTag}).
 */
public final class VoltaicRecipeIngredients {

    private VoltaicRecipeIngredients() {
    }

    /**
     * Replacement for the removed {@code Ingredient.of(ItemStack)}.
     *
     * The count is deliberately not carried over: every call site wraps the result
     * in a CountableIngredient (or passes the count separately), so only the item
     * matters here. This produces the same {"item": "..."} JSON the 1.21.1
     * generator emitted.
     */
    public static Ingredient ofStack(ItemStack stack) {
	return Ingredient.of(stack.getItem());
    }

    /**
     * Replacement for the removed {@code Ingredient.of(TagKey)}.
     *
     * A tag ingredient can only be expressed as a tag-backed HolderSet, and
     * HolderSet.Named has a package-private constructor, so the HolderSet has to
     * come from a registry lookup that actually knows the tag.
     *
     * VERIFICATION PENDING: the datagen lookup provider is built by
     * net.minecraft.data.registries.VanillaRegistries.createLookup(), which is
     * RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY) plus the
     * vanilla bootstrap entries - i.e. it carries registry elements but no tag
     * data. If that turns out to be true at runtime this will throw "Missing tag
     * ..." during runClientData, and the tags will have to be loaded from the input
     * packs instead. Tracked as task 9.
     */
    public static Ingredient ofTag(TagKey<Item> tag, HolderLookup.Provider registries) {
	return Ingredient.of(registries.lookupOrThrow(Registries.ITEM).getOrThrow(tag));
    }

}