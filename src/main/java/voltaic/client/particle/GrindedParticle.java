package voltaic.client.particle;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class GrindedParticle extends SingleQuadParticle {

    private final BlockState sourceState;
    private @Nullable BlockPos sourcePos;
    private final float uCoord;
    private final float vCoord;

    public GrindedParticle(ClientLevel world, double x, double y, double z, double motionX, double motionY,
	    double motionZ, BlockState state) {
	// MC 26.1: BlockModelShaper#getParticleIcon replaced by the block state model
	// set's
	// particle material; this mirrors vanilla's TerrainParticle.
	super(world, x, y, z, motionX, motionY, motionZ,
		Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite());
	sourceState = state;
	gravity = 1.0F;
	rCol = 0.6F;
	gCol = 0.6F;
	bCol = 0.6F;
	quadSize /= 3.0F;
	uCoord = random.nextFloat() * 3.0F;
	vCoord = random.nextFloat() * 3.0F;
    }

    @Override
    public Layer getLayer() {
	// MC 26.1: Layer is a per-sprite record now; pick the terrain layer matching
	// the
	// current block sprite instead of the removed TERRAIN constant. The sprite
	// updates
	// as the particle drifts, so resolve it dynamically.
	return Layer.bySprite(sprite);
    }

    public GrindedParticle setBlockPos(BlockPos pos) {
	updateSprite(pos);
	sourcePos = pos;
	if (sourceState.is(Blocks.GRASS_BLOCK))
	    return this;
	multiplyColor(pos);
	return this;
    }

    public GrindedParticle init() {
	sourcePos = new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
	if (sourceState.is(Blocks.GRASS_BLOCK))
	    return this;
	multiplyColor(sourcePos);
	return this;
    }

    @Override
    public void tick() {
	if (sourcePos != null)
	    updateSprite(sourcePos.above());
	super.tick();
    }

    protected void multiplyColor(@Nullable BlockPos pos) {
	// MC 26.1: BlockColors#getStateColor replaced by per-layer tint sources.
	BlockTintSource tintSource = Minecraft.getInstance().getBlockColors().getTintSource(sourceState, 0);
	if (tintSource == null)
	    return;
	int i = tintSource.color(sourceState);
	rCol *= (i >> 16 & 255) / 255.0F;
	gCol *= (i >> 8 & 255) / 255.0F;
	bCol *= (i & 255) / 255.0F;
    }

    @Override
    protected float getU0() {
	return sprite.getU((uCoord + 1.0F) / 4.0F);
    }

    @Override
    protected float getU1() {
	return sprite.getU(uCoord / 4.0F);
    }

    @Override
    protected float getV0() {
	return sprite.getV(vCoord / 4.0F);
    }

    @Override
    protected float getV1() {
	return sprite.getV((vCoord + 1.0F) / 4.0F);
    }

    // MC 26.1: particles expose packed light coordinates via getLightCoords instead
    // of
    // an ARGB getLightColor; the base class already samples world light at the
    // position.
    @Override
    protected int getLightCoords(float partialTick) {
	int i = super.getLightCoords(partialTick);
	int j = LightCoordsUtil.getLightCoords(level,
		new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)));
	return i == 0 ? j : i;
    }

    private void updateSprite(BlockPos pos) {
	// MC 26.1: the sprite comes from the block state model set's particle material.
	setSprite(Minecraft.getInstance().getModelManager().getBlockStateModelSet()
		.getParticleMaterial(sourceState, level, pos).sprite());
    }
}
