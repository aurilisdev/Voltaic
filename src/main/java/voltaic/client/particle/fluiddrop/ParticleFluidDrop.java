package voltaic.client.particle.fluiddrop;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class ParticleFluidDrop extends SingleQuadParticle {

    private final SpriteSet sprites;

    public ParticleFluidDrop(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
	    double zSpeed, ParticleOptionFluidDrop options, SpriteSet set) {
	// The 8-arg super needs a starting sprite; the body below re-picks it from
	// age, and first() consumes no randomness.
	super(level, x, y, z, xSpeed, ySpeed, zSpeed, set.first());
	sprites = set;
	friction = 0.96F;
	speedUpWhenYMotionIsBlocked = true;
	xd = 0;
	yd = ySpeed;
	zd = 0;
	// this.quadSize = this.quadSize * 0.75F * options.scale;
	setSpriteFromAge(sprites);
	setColor(options.r, options.g, options.b);
	int i = (int) (8.0 / (random.nextDouble() * 0.8 + 0.2));
	lifetime = (int) Math.max(i * options.scale, 1.0F);
    }

    @Override
    public Layer getLayer() {
	// 1.21.8 ParticleRenderType.PARTICLE_SHEET_OPAQUE
	return Layer.OPAQUE;
    }

    @Override
    public float getQuadSize(float scaleFactor) {
	return quadSize * Mth.clamp((age + scaleFactor) / lifetime * 32.0F, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
	super.tick();
	setSpriteFromAge(sprites);
    }

    public static class Factory implements ParticleProvider<ParticleOptionFluidDrop>,
	    ParticleResources.SpriteParticleRegistration<ParticleOptionFluidDrop> {

	private final SpriteSet sprites;

	public Factory(SpriteSet sprites) {
	    this.sprites = sprites;
	}

	@Override
	public Particle createParticle(ParticleOptionFluidDrop type, ClientLevel level, double x, double y, double z,
		double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
	    return new ParticleFluidDrop(level, x, y, z, xSpeed, ySpeed, zSpeed, type, sprites);
	}

	@Override
	public ParticleProvider<ParticleOptionFluidDrop> create(SpriteSet sprites) {
	    return new ParticleFluidDrop.Factory(sprites);
	}

    }
}
