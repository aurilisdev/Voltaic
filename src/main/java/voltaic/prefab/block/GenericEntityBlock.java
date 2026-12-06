package voltaic.prefab.block;

import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import voltaic.common.block.states.VoltaicBlockStates;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.IWrenchable;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentElectrodynamic;
import voltaic.prefab.tile.components.type.ComponentInventory;
import voltaic.prefab.tile.components.type.ComponentTickable;
import voltaic.registers.VoltaicDataComponentTypes;

public abstract class GenericEntityBlock extends BaseEntityBlock implements IWrenchable {

    protected GenericEntityBlock(Properties properties) {
	super(properties);
    }

    @Override
    public abstract @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state);

    @Override
    public RenderShape getRenderShape(BlockState state) {
	return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState state,
	    BlockEntityType<T> type) {
	return (l, pos, s, tile) -> {
	    if (tile instanceof GenericTile generic) {
		generic.<ComponentTickable>getComponent(IComponentType.Tickable)
			.ifPresent(tickable -> tickable.performTick(l));
	    }
	};
    }

    @Override
    public void onRotate(ItemStack stack, BlockPos pos, Player player) {
	if (player.level().getBlockState(pos).hasProperty(VoltaicBlockStates.FACING)) {
	    BlockState state = rotate(player.level().getBlockState(pos), Rotation.CLOCKWISE_90);
	    player.level().setBlockAndUpdate(pos, state);
	}
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
	if (state.hasProperty(VoltaicBlockStates.FACING))
	    return state.setValue(VoltaicBlockStates.FACING, rot.rotate(state.getValue(VoltaicBlockStates.FACING)));
	return super.rotate(state, rot);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirrorIn) {
	if (state.hasProperty(VoltaicBlockStates.FACING))
	    return state.rotate(mirrorIn.getRotation(state.getValue(VoltaicBlockStates.FACING)));
	return super.mirror(state, mirrorIn);
    }

    @Override
    public void onPickup(ItemStack stack, BlockPos pos, Player player) {
	Level world = player.level();
	world.destroyBlock(pos, true, player);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, Builder builder) {
	BlockEntity tile = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
	outer: if (tile instanceof GenericTile machine) {
	    ItemStack stack = new ItemStack(this);
	    ComponentInventory inv = machine.<ComponentInventory>getComponent(IComponentType.Inventory).orElse(null);
	    if (inv == null) {
		break outer;
	    }

	    Level level = machine.getLevel();
	    if (level == null) {
		break outer;
	    }

	    Containers.dropContents(level, machine.getBlockPos(), inv.getItems());

	    ComponentElectrodynamic electro = machine
		    .<ComponentElectrodynamic>getComponent(IComponentType.Electrodynamic).orElse(null);
	    if (electro == null)
		break outer;

	    double joules = electro.getJoulesStored();
	    if (joules > 0) {
		stack.set(VoltaicDataComponentTypes.JOULES, joules);
	    }

	    return Arrays.asList(stack);

	}
	return super.getDrops(state, builder);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
	if (level.getBlockEntity(pos) instanceof GenericTile generic) {
	    if (newState.isAir() || !newState.is(state.getBlock())) {
		generic.onBlockDestroyed(level);
	    } else {
		generic.onBlockStateUpdate(level, state, newState);
	    }
	}
	super.onRemove(state, level, pos, newState, isMoving);
    }

    /**
     * Fired when a neighboring tile changes
     */
    @Override
    public void onNeighborChange(BlockState state, LevelReader reader, BlockPos pos, BlockPos neighbor) {
	super.onNeighborChange(state, reader, pos, neighbor);

	if (reader.getBlockEntity(pos) instanceof GenericTile generic) {
	    generic.onNeighbourChanged(reader, neighbor, false);
	}
    }

    @Override
    public void onPlace(BlockState newState, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
	super.onPlace(newState, level, pos, oldState, isMoving);
	if (level.getBlockEntity(pos) instanceof GenericTile generic) {
	    generic.onPlace(level, oldState, isMoving);
	}
    }

    /**
     * Fired when a neighboring blockstate changes.
     *
     * <p>
     * 1.21.4 changed this hook to receive an
     * {@link net.minecraft.world.level.redstone.Orientation} instead of the
     * neighbour {@code BlockPos}, so the neighbour position is no longer available
     * here. {@link #onNeighborChange(BlockState, LevelReader, BlockPos, BlockPos)}
     * above already forwards the neighbour position to
     * {@code GenericTile#onNeighbourChanged}, so this override was removed.
     * </p>
     */

    @Override
    public boolean hasAnalogOutputSignal(BlockState pState) {
	return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
	if (level.getBlockEntity(pos) instanceof GenericTile generic)
	    return generic.getComparatorSignal(level);
	return super.getAnalogOutputSignal(state, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
	    BlockHitResult hitResult) {
	if (level.getBlockEntity(pos) instanceof GenericTile generic)
	    return generic.useWithoutItem(level, player, hitResult);
	return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
	if (!level.isClientSide && player.isCreative()) {
	    if (level.getBlockEntity(pos) instanceof GenericTile machine) {
		ComponentInventory inv = machine.<ComponentInventory>getComponent(IComponentType.Inventory)
			.orElse(null);
		if (inv != null) {
		    Containers.dropContents(level, pos, inv.getItems());
		}
	    }
	}

	return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
	    InteractionHand hand, BlockHitResult hitResult) {
	if (level.getBlockEntity(pos) instanceof GenericTile generic)
	    return generic.useWithItem(level, stack, player, hand, hitResult);
	return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
	if (level.getBlockEntity(pos) instanceof GenericTile generic)
	    return generic.getDirectSignal(direction);
	return super.getDirectSignal(state, level, pos, direction);
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
	if (level.getBlockEntity(pos) instanceof GenericTile generic)
	    return generic.getSignal(direction);
	return super.getSignal(state, level, pos, direction);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
	super.entityInside(state, level, pos, entity);
	if (level.getBlockEntity(pos) instanceof GenericTile tile) {
	    tile.onEntityInside(state, level, pos, entity);
	}
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
	    ItemStack stack) {
	super.setPlacedBy(level, pos, state, placer, stack);
	if (level.getBlockEntity(pos) instanceof GenericTile tile && placer != null) {
	    tile.setPlacedBy(placer, stack);
	}

    }
}
