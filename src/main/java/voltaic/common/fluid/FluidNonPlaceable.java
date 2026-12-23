package voltaic.common.fluid;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fluid that only ever exists inside tanks and items: never placed as a
 * block, always a full "source" when queried. MC 26.4 removed
 * {@code FluidType}; behaviour now comes from {@link Fluid.Properties} - built
 * by {@link SimpleWaterBasedFluidType#properties(Holder)} - and the look is
 * registered in the model pipeline by
 * {@code VoltaicClientRegister#registerFluidModels}, which discovers it through
 * {@link #getFluidAppearance()}. The former {@code IClientFluidTypeExtensions}
 * texture/tint overrides are gone with it.
 */
public class FluidNonPlaceable extends Fluid {

    private final SimpleWaterBasedFluidType appearance;

    public FluidNonPlaceable(Holder<Item> bucket, SimpleWaterBasedFluidType type) {
	super(type.properties(bucket));
	this.appearance = type;
    }

    /**
     * @return the look/defaults holder this fluid was built with (still texture id
     *         and tint)
     */
    public SimpleWaterBasedFluidType getFluidAppearance() {
	return appearance;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState fluidState, BlockGetter blockReader, BlockPos pos, FluidState other,
	    Direction direction) {
	return false;
    }

    @Override
    protected Vec3 getFlow(BlockGetter blockReader, BlockPos pos, FluidState fluidState) {
	return Vec3.ZERO;
    }

    @Override
    public int getTickDelay(LevelReader levelReader) {
	return 0;
    }

    @Override
    protected float getExplosionResistance() {
	return 0;
    }

    @Override
    public float getHeight(FluidState fluidState, BlockGetter blockGetter, BlockPos pos) {
	return 0;
    }

    @Override
    public float getOwnHeight(FluidState state) {
	return 0;
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
	return Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean isSource(FluidState state) {
	return true;
    }

    @Override
    public boolean isFalling(FluidState state) {
	return false;
    }

    @Override
    public int getAmount(FluidState state) {
	return 8;
    }

    @Override
    public VoxelShape getShape(FluidState state, BlockGetter getter, BlockPos pos) {
	return Shapes.block();
    }

    /**
     * Old water-based-type rule kept: entity pathfinding must never consider this
     * fluid. The old override delegated to the (never configured, therefore always
     * null) FluidType path type on the loggable branch; with these fluids never
     * existing in the world at all, null is the behaviour-preserving answer for
     * both branches.
     */
    @Override
    public @Nullable PathType getBlockPathType(FluidState state, BlockGetter level, BlockPos pos, @Nullable Mob mob,
	    boolean canFluidLog) {
	return null;
    }

}