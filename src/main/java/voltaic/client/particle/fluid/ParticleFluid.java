package voltaic.client.particle.fluid;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public class ParticleFluid extends SingleQuadParticle {
    // TODO(1.21.11-behaviour-change) The 1.21.8 TextureSheetParticle allowed
    // constructing
    // without a sprite, but rendering then dereferenced a null sprite. No caller
    // exists in
    // any of the eight campaign repos, so the constructor now requires the sprite
    // explicitly; behaviour when actually rendered changes from crash to normal
    // draw.
    public ParticleFluid(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
	    TextureAtlasSprite sprite) {
	super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprite);
    }

    @Override
    public Layer getLayer() {
	// 1.21.8 ParticleRenderType.PARTICLE_SHEET_OPAQUE
	return Layer.OPAQUE;
    }
}
