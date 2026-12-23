package voltaic.prefab.block;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import voltaic.common.block.states.VoltaicBlockStates;

public abstract class GenericEntityBlockWaterloggable extends GenericEntityBlock implements SimpleWaterloggedBlock {

    protected GenericEntityBlockWaterloggable(Properties properties) {
	super(properties);
	registerDefaultState(stateDefinition.any().setValue(VoltaicBlockStates.WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
	super.createBlockStateDefinition(builder);
	builder.add(VoltaicBlockStates.WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
	BlockState superState = super.getStateForPlacement(context);
	if (superState == null)
	    return null;

	FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
	// MC 26.4: Fluid lost is(TagKey); the state itself answers tag membership via
	// TypedInstance.
	return superState.setValue(VoltaicBlockStates.WATERLOGGED,
		fluidstate.is(FluidTags.WATER) && fluidstate.isSource());
    }

    @Override
    protected BlockState updateShape(BlockState stateIn, LevelReader level, ScheduledTickAccess tickAccess,
	    BlockPos currentPos, Direction facing, BlockPos facingPos, BlockState facingState, RandomSource random) {
	if (stateIn.getValue(VoltaicBlockStates.WATERLOGGED)) {
	    tickAccess.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
	}
	return super.updateShape(stateIn, level, tickAccess, currentPos, facing, facingPos, facingState, random);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
	return state.getValue(VoltaicBlockStates.WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
    }

}
