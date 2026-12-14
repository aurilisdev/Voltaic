package voltaic.client.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import voltaic.common.fluid.SimpleWaterBasedFluidType;

public class SWBFClientExtensions implements IClientFluidTypeExtensions {

    private final SimpleWaterBasedFluidType fluidType;

    public SWBFClientExtensions(SimpleWaterBasedFluidType fluidType) {
	this.fluidType = fluidType;
    }

    @Override
    public Identifier getStillTexture() {
	return fluidType.texture;
    }

    @Override
    public Identifier getFlowingTexture() {
	return fluidType.texture;
    }

    @Override
    public int getTintColor() {
	return fluidType.color.color();
    }

    @Override
    public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
	return getTintColor();
    }

}
