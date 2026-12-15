package voltaic.api.radiation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import voltaic.prefab.utilities.math.Color;
import voltaic.registers.VoltaicDamageTypes;

public class EffectRadiation extends MobEffect {

    public static final Color COLOR = new Color(78, 174, 49, 255);

    public EffectRadiation(MobEffectCategory typeIn, int liquidColorIn) {
	super(typeIn, liquidColorIn);
    }

    public EffectRadiation() {
	this(MobEffectCategory.HARMFUL, COLOR.color());
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
	if (entity.level().getRandom().nextFloat() < 0.033) {
	    entity.hurt(entity.damageSources().source(VoltaicDamageTypes.RADIATION),
		    (float) (Math.pow(amplifier, 1.3) + 1));
	    if (entity instanceof Player pl) {
		pl.causeFoodExhaustion(0.05F * (amplifier + 1));
	    }
	}
	return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
	return true;
    }

}
