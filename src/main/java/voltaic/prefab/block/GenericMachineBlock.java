package voltaic.prefab.block;

import java.util.HashMap;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType.BlockEntitySupplier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import voltaic.common.block.states.VoltaicBlockStates;
import voltaic.common.block.voxelshapes.VoxelShapeProvider;

public class GenericMachineBlock extends GenericEntityBlockWaterloggable {

    private final BlockEntitySupplier<BlockEntity> blockEntitySupplier;
    private final VoxelShapeProvider shapeProvider;

    public static HashMap<BlockPos, LivingEntity> IPLAYERSTORABLE_MAP = new HashMap<>();

    /**
     * 1.21.4 resolves the loot table and the description id lazily through
     * {@code Properties.effectiveDrops()} and
     * {@code Properties.effectiveDescriptionId()}, and both require
     * {@code Properties.id} to be set before the block is constructed. The
     * properties are built here rather than supplied by the subclass, so the
     * registration location has to be passed in.
     */
    public GenericMachineBlock(BlockEntitySupplier<BlockEntity> blockEntitySupplier, VoxelShapeProvider provider,
	    ResourceLocation id) {
	super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5F).sound(SoundType.METAL).noOcclusion()
		.requiresCorrectToolForDrops().setId(ResourceKey.create(Registries.BLOCK, id)));
	registerDefaultState(stateDefinition.any().setValue(VoltaicBlockStates.FACING, Direction.NORTH));
	this.blockEntitySupplier = blockEntitySupplier;
	shapeProvider = provider;
    }

    public GenericMachineBlock(BlockEntitySupplier<BlockEntity> blockEntitySupplier, boolean temp,
	    ResourceLocation id) {
	this(blockEntitySupplier, VoxelShapeProvider.DEFAULT, id);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
	Direction dir = null;
	if (state.hasProperty(VoltaicBlockStates.FACING)) {

	    dir = state.getValue(VoltaicBlockStates.FACING);

	}
	return shapeProvider.getShape(dir);
    }

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer,
	    ItemStack pStack) {
	if (isIPlayerStorable()) {
	    IPLAYERSTORABLE_MAP.put(pPos, pPlacer);
	}
	super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
    }

    @Override
    public final BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
	return blockEntitySupplier.create(pos, state);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter worldIn, BlockPos pos) {
	return 1;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
	BlockState superState = super.getStateForPlacement(context);
	if (superState == null)
	    return null;

	return superState.setValue(VoltaicBlockStates.FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
	super.createBlockStateDefinition(builder);
	builder.add(VoltaicBlockStates.FACING);
    }

    public boolean isIPlayerStorable() {
	return false;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos,
	    @Nullable Direction direction) {
	return true;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
	throw new UnsupportedOperationException("Need to implement CODEC");
    }
}
