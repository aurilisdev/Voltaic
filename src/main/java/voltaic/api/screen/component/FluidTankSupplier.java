package voltaic.api.screen.component;

import org.jspecify.annotations.Nullable;

import voltaic.api.fluid.PropertyFluidTank;

@FunctionalInterface
public interface FluidTankSupplier {
    @Nullable
    PropertyFluidTank getTank();
}