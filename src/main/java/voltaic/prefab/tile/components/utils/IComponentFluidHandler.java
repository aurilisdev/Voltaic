package voltaic.prefab.tile.components.utils;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.prefab.tile.components.CapabilityInputType;
import voltaic.prefab.tile.components.IComponent;

public interface IComponentFluidHandler extends IComponent {

    public static final int TANK_MULTIPLER = 1000;

    PropertyFluidTank[] getInputTanks();

    PropertyFluidTank[] getOutputTanks();

    @Nullable
    public ResourceHandler<FluidResource> getCapability(@Nullable Direction side, CapabilityInputType type);

}
