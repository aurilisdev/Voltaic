package voltaic.common.recipe;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Base for Voltaic's machine-recipe serializers.
 * <p>
 * MC 26.1 turned {@link RecipeSerializer} into a record carrying a
 * {@link MapCodec} and a (deprecated, network-only) {@link StreamCodec}; there is
 * no serializer interface to implement any more. Concrete serializers still build
 * their codec pair in the constructor and hand it to the registry through
 * {@link #toSerializer()}.
 */
public abstract class VoltaicRecipeSerializer<T extends VoltaicRecipe> {

    public abstract MapCodec<T> codec();

    public abstract StreamCodec<RegistryFriendlyByteBuf, T> streamCodec();

    /**
     * @return the registry-entry record for the codec pair this serializer built
     */
    public RecipeSerializer<T> toSerializer() {
	return new RecipeSerializer<>(codec(), streamCodec());
    }

    public static final String COUNT = "count";
    public static final String ITEM_INPUTS = "iteminputs";
    public static final String FLUID_INPUTS = "fluidinputs";
    public static final String GAS_INPUTS = "gasinputs";
    public static final String ITEM_BIPRODUCTS = "itembi";
    public static final String FLUID_BIPRODUCTS = "fluidbi";
    public static final String GAS_BIPRODUCTS = "gasbi";
    public static final String OUTPUT = "output";
    public static final String EXPERIENCE = "experience";
    public static final String TICKS = "ticks";
    public static final String USAGE_PER_TICK = "usagepertick";
    public static final String GROUP = "group";

}
