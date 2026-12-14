package voltaic.api.screen.component;

import javax.annotation.Nullable;

import voltaic.api.fluid.PropertyFluidTank;

@FunctionalInterface
public interface FluidTankSupplier {
    @Nullable
    PropertyFluidTank getTank();
}