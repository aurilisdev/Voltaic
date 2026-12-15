package voltaic.client.misc;

import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import voltaic.common.fluid.SimpleWaterBasedFluidType;

/**
 * The old home of the per-fluid-type still/flowing texture and tint overrides.
 * <p>
 * MC 26.1 stripped {@link IClientFluidTypeExtensions} down to camera-overlay and fog
 * concerns: fluid looks now come from the model pipeline, where a baked
 * {@code FluidModel} (and an optional {@code FluidTintSource}) is registered per fluid -
 * see {@code VoltaicClientRegister#registerFluidModels}, which restores the look of every
 * {@link SimpleWaterBasedFluidType} generically, and {@link FluidClientInfo} for the GUI
 * side. The class and its constructor remain so existing registration call sites keep
 * compiling; they simply no longer carry any visual data.
 */
public class SWBFClientExtensions implements IClientFluidTypeExtensions {

    @SuppressWarnings("unused")
    private final SimpleWaterBasedFluidType fluidType;

    public SWBFClientExtensions(SimpleWaterBasedFluidType fluidType) {
	this.fluidType = fluidType;
    }

}