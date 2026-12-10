package voltaic.common.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import voltaic.api.multiblock.subnodebased.TileMultiSubnode;
import voltaic.api.multiblock.subnodebased.child.IMultiblockChildBlock;
import voltaic.prefab.block.GenericEntityBlock;
import voltaic.prefab.tile.GenericTile;

public class BlockMultiSubnode extends GenericEntityBlock implements IMultiblockChildBlock {

    /**
     * 1.21.4 resolves the loot table and the description id lazily through
     * {@code Properties.effectiveDrops()} and
     * {@code Properties.effectiveDescriptionId()}, and both require
     * {@code Properties.id} to be set before the block is constructed. NeoForge
     * only injects it in {@code DeferredRegister.Blocks#registerBlock}, which this
     * block does not use, so the key is taken from the registration location
     * instead.
     */
    public BlockMultiSubnode(ResourceLocation id) {
	super(Properties.ofFullCopy(Blocks.GLASS).strength(3.5F).sound(SoundType.METAL)
		.isRedstoneConductor((a, b, c) -> false).noOcclusion().setId(ResourceKey.create(Registries.BLOCK, id)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
	return worldIn.getBlockEntity(pos) instanceof TileMultiSubnode subnode ? subnode.getShape() : Shapes.block();
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter reader, BlockPos pos, CollisionContext context) {
	return Shapes.empty();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
	return true;
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public float getShadeBrightness(BlockState state, BlockGetter worldIn, BlockPos pos) {
	return 1.0f;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state) {
	return true;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
	    boolean includeComponents) {
	if (level.getBlockEntity(pos) instanceof TileMultiSubnode subnode)
	    return new ItemStack(level.getBlockState(subnode.parentPos.getValue()).getBlock());
	return super.getCloneItemStack(level, pos, state, includeComponents);
    }

    @Override
    public boolean isSignalSource(BlockState state) {
	return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
	return new TileMultiSubnode(pos, state);
    }

    /**
     * 1.21.5 deleted {@code Block#onRemove}. Its notify-the-subnode-tile behaviour
     * is now delivered by
     * {@link voltaic.prefab.tile.GenericTile#preRemoveSideEffects}, which vanilla
     * calls on the block entity right before discarding it; the remaining placement
     * notification comes from {@link GenericEntityBlock#onPlace}.
     */

    @Override
    public void onPlace(BlockState newState, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
	super.onPlace(newState, level, pos, oldState, isMoving);
	if (level.getBlockEntity(pos) instanceof GenericTile generic) {
	    generic.onPlace(level, oldState, isMoving);
	}
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
	throw new UnsupportedOperationException("Need to implement CODEC");
    }

}
