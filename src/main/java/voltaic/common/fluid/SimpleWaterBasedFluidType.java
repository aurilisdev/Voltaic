package voltaic.common.fluid;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import voltaic.prefab.utilities.math.Color;

/**
 * MC 26.4 removed {@code FluidType}: fluids now carry their behaviour through
 * {@link Fluid.Properties} directly and their look (still texture and tint) is
 * registered per fluid in the model pipeline by
 * {@code VoltaicClientRegister#registerFluidModels}. This class therefore
 * extends nothing - it is the shared "water-based" recipe for both: the default
 * property set every downstream fluid was built with, plus the texture id and
 * colour their baked {@code FluidModel} uses. The name predates the removal and
 * is kept deliberately so downstream register classes keep compiling unchanged.
 * <p>
 * The old {@code FluidType.Properties} flag {@code canConvertToSource(true)}
 * has no replacement and was dropped: none of these fluids is ever placed as a
 * flowing block, so there is no source-conversion path to guard.
 */
public class SimpleWaterBasedFluidType {

    public static final Color DEFAULT_COLOR_TINT = new Color(63, 118, 228, 255);

    public final Identifier texture;
    public final Color color;

    private final String descriptionId;

    public SimpleWaterBasedFluidType(String modId, String id, String texture, Color color) {
	this.descriptionId = "fluid." + modId + "." + id;
	this.texture = Identifier.fromNamespaceAndPath(modId, "block/fluid/" + texture);
	this.color = color;
    }

    public SimpleWaterBasedFluidType(String modId, String fluidName, String texture) {
	this(modId, fluidName, texture, DEFAULT_COLOR_TINT);
    }

    /**
     * @return the shared water-based property set (description id, extinguish,
     *         boating, bucket sounds, hydration and zero fall distance), pre-bound
     *         to the given bucket item, for {@code super(...)} in a {@link Fluid}
     *         subclass constructor.
     */
    public Fluid.Properties properties(Holder<Item> bucket) {
	// MC 26.4: SoundActions.BUCKET_FILL was removed - the bucket pickup sound now
	// uses
	// the vanilla Properties#soundEvent wiring (see Fluids.WATER); empty and
	// vaporize
	// keep their Neo sound actions.
	return Fluid.Properties.of().descriptionId(descriptionId).fallDistanceMultiplier(0F).canExtinguish(true)
		.supportsBoating(true).soundEvent(SoundEvents.BUCKET_FILL)
		.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
		.sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH).canHydrate(true)
		.bucketItem(bucket.key());
    }

}