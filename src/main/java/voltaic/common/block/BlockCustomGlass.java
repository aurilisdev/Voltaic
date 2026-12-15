package voltaic.common.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockCustomGlass extends Block {

    public BlockCustomGlass(float hardness, float resistance, Identifier id) {
	super(Properties.ofFullCopy(Blocks.GLASS).requiresCorrectToolForDrops().strength(hardness, resistance)
		.isRedstoneConductor((x, y, z) -> false).noOcclusion().setId(ResourceKey.create(Registries.BLOCK, id)));
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter reader, BlockPos pos, CollisionContext context) {
	return Shapes.empty();
    }

    @Override
    public boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
	return adjacentBlockState.is(this) || super.skipRendering(state, adjacentBlockState, side);
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter worldIn, BlockPos pos) {
	return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state) {
	return true;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
	throw new UnsupportedOperationException("Need to implement CODEC");
    }

}
