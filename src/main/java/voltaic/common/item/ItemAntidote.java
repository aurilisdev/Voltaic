package voltaic.common.item;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;

public class ItemAntidote extends ItemVoltaic {

    public ItemAntidote(Properties properties, Holder<CreativeModeTab> creativeTab) {
	super(properties, creativeTab);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level worldIn, LivingEntity entityLiving) {
	if (!worldIn.isClientSide()) {
	    entityLiving.removeAllEffects();
	}
	if (entityLiving instanceof ServerPlayer serverplayerentity) {
	    CriteriaTriggers.CONSUME_ITEM.trigger(serverplayerentity, stack);
	    serverplayerentity.awardStat(Stats.ITEM_USED.get(this));
	}
	if (entityLiving instanceof Player pl && !pl.getAbilities().instabuild) {
	    stack.shrink(1);
	}
	return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
	return 32;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
	return ItemUseAnimation.DRINK;
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
	return ItemUtils.startUsingInstantly(worldIn, playerIn, handIn);
    }

}
