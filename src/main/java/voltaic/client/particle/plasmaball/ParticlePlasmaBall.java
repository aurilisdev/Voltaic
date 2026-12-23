package voltaic.client.particle.plasmaball;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.RandomSource;

public class ParticlePlasmaBall extends SingleQuadParticle {

    private final SpriteSet sprites;

    public ParticlePlasmaBall(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
	    double zSpeed, ParticleOptionPlasmaBall options, SpriteSet sprites) {
	// The 8-arg super needs a starting sprite; the body below re-picks it from
	// age, and first() consumes no randomness.
	super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites.first());
	friction = 0.96F;
	speedUpWhenYMotionIsBlocked = true;
	this.sprites = sprites;
	xd *= 0.1F;
	yd *= 0.1F;
	zd *= 0.1F;
	gravity = options.gravity;
	float f = random.nextFloat() * 0.4F + 0.6F;
	rCol = randomizeColor(options.r / 255.0F, f);
	gCol = randomizeColor(options.g / 255.0F, f);
	bCol = randomizeColor(options.b / 255.0F, f);
	alpha = options.a / 255.0F;
	quadSize *= 0.75F * options.scale;
	lifetime = options.maxAge;
	setSpriteFromAge(sprites);
	roll = 0.1F;
    }

    public float randomizeColor(float pCoordMultiplier, float pMultiplier) {
	return (random.nextFloat() * 0.2F + 0.8F) * pCoordMultiplier * pMultiplier;
    }

    @Override
    public void tick() {
	super.tick();
	setSpriteFromAge(sprites);
    }

    @Override
    public Layer getLayer() {
	// 1.21.8 ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT
	return Layer.TRANSLUCENT;
    }

    public static class Factory implements ParticleProvider<ParticleOptionPlasmaBall>,
	    ParticleResources.SpriteParticleRegistration<ParticleOptionPlasmaBall> {

	private final SpriteSet sprites;

	public Factory(SpriteSet sprites) {
	    this.sprites = sprites;
	}

	@Override
	public Particle createParticle(@SuppressWarnings("null") ParticleOptionPlasmaBall type, ClientLevel level, double x, double y, double z,
		double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
	    return new ParticlePlasmaBall(level, x, y, z, xSpeed, ySpeed, zSpeed, type, sprites);
	}

	@Override
	public ParticleProvider<ParticleOptionPlasmaBall> create(SpriteSet sprites) {
	    return new Factory(sprites);
	}

    }

}
