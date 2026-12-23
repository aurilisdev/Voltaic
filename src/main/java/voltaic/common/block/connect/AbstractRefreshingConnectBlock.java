package voltaic.common.block.connect;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import voltaic.api.network.cable.IRefreshableCable;
import voltaic.prefab.tile.types.GenericConnectTile;

public abstract class AbstractRefreshingConnectBlock<CONDUCTOR extends GenericConnectTile & IRefreshableCable>
	extends AbstractConnectBlock {

    public AbstractRefreshingConnectBlock(Properties properties, double radius) {
	super(properties, radius);
    }

    @Override
    public void onPlace(BlockState state, Level worldIn, BlockPos pos, BlockState oldState, boolean isMoving) {
	super.onPlace(state, worldIn, pos, oldState, isMoving);
	if (worldIn.isClientSide())
	    return;

	BlockEntity tile = worldIn.getBlockEntity(pos);
	if (tile == null)
	    return;
	@Nullable
	CONDUCTOR conductor = getCableIfValid(tile);
	if (conductor == null || conductor.isRemoved())
	    return;

	BlockPos relPos;

	EnumConnectType[] connections = new EnumConnectType[6];

	for (Direction dir : Direction.values()) {
	    relPos = pos.relative(dir);
	    connections[dir.ordinal()] = getConnection(worldIn.getBlockState(relPos), worldIn.getBlockEntity(relPos),
		    conductor, dir);
	}

	conductor.writeConnections(Direction.values(), connections);

    }

    // MC 26.4: the neighbour BlockPos is no longer passed to the hook, so the
    // single
    // direction refresh becomes a full six-direction pass - every direction keeps
    // its
    // old write-then-updateNetwork semantics and connections are read from live
    // world
    // state either way.
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
	    @Nullable Orientation orientation, boolean movedByPiston) {
	super.neighborChanged(state, level, pos, block, orientation, movedByPiston);

	if (level.isClientSide())
	    return;

	BlockEntity tile = level.getBlockEntity(pos);
	if (tile == null)
	    return;
	@Nullable
	CONDUCTOR conductor = getCableIfValid(tile);
	if (conductor == null || conductor.isRemoved())
	    return;

	EnumConnectType[] currentConnections = conductor.readConnections();
	for (Direction facing : Direction.values()) {
	    BlockPos neighbour = pos.relative(facing);
	    EnumConnectType connection = getConnection(level.getBlockState(neighbour), level.getBlockEntity(neighbour),
		    conductor, facing);

	    if (currentConnections[facing.ordinal()] != connection && !conductor.writeConnection(facing, connection))
		return;

	    conductor.updateNetwork(facing);
	}

    }

    public abstract EnumConnectType getConnection(BlockState otherState, @Nullable BlockEntity otherTile,
	    @NonNull CONDUCTOR thisConductor, Direction dir);

    public abstract @Nullable CONDUCTOR getCableIfValid(BlockEntity tile);

}
