package voltaic.client.misc;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.common.fluid.SimpleWaterBasedFluidType;

/**
 * MC 26.1 moved custom fluid looks out of {@code IClientFluidTypeExtensions} (which lost
 * its still/flowing texture and tint methods) into the model pipeline: a baked
 * {@code FluidModel} registered per fluid, optionally with a {@code FluidTintSource}. GUI
 * code that used to ask the fluid type extensions for a texture location or tint goes
 * through here instead, so gauges, the guidebook and the debug boxes keep showing the
 * fluid's actual look.
 */
public final class FluidClientInfo {

    private FluidClientInfo() {
    }

    /**
     * @return the texture id of the fluid's still sprite, or {@code null} when the fluid
     *         has no registered model or its type does not carry one; callers should fall
     *         back to their default art in that case
     */
    public static @Nullable Identifier getStillTexture(Fluid fluid) {
	if (fluid.getFluidType() instanceof SimpleWaterBasedFluidType waterBased)
	    return waterBased.texture;

	// The baked FluidModel does not retain its source texture ids, so anything that is
	// not a Voltaic-type fluid keeps the conventional vanilla block path.
	return Identifier.fromNamespaceAndPath("minecraft", "block/"
		+ net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid).getPath() + "_still");
    }

    /** @return the ARGB tint of the given fluid, or -1 (white) when none is registered */
    public static int getTintColor(FluidStack stack) {
	FluidTintSource source = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
		.get(stack.getFluid().defaultFluidState()).fluidTintSource();
	return source == null ? -1 : source.colorAsStack(stack);
    }

    /** @return the ARGB tint of the given fluid, or -1 (white) when none is registered */
    public static int getTintColor(Fluid fluid) {
	FluidTintSource source = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
		.get(fluid.defaultFluidState()).fluidTintSource();
	return source == null ? -1 : source.color(fluid.defaultFluidState());
    }

}