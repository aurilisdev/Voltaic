package voltaic.common.item.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import voltaic.api.IWrenchItem;
import voltaic.common.item.ItemVoltaic;
import voltaic.prefab.tile.IWrenchable;

public class ItemWrench extends ItemVoltaic implements IWrenchItem {

    /**
     * 1.21.4 derives the item's description id and default model lazily through
     * {@code Properties.effectiveDescriptionId()} and
     * {@code Properties.effectiveModel()}, and both require {@code Properties.id}
     * to be set before the item is constructed. NeoForge only injects it in
     * {@code DeferredRegister.Items#registerItem}, so the key is taken from the
     * registration location instead.
     */
    public ItemWrench(Properties properties, Holder<CreativeModeTab> creativeTab, ResourceLocation id) {
	super(properties.setId(ResourceKey.create(Registries.ITEM, id)), creativeTab);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {

	Player player = context.getPlayer();

	if (player == null)
	    return InteractionResult.FAIL;

	BlockPos pos = context.getClickedPos();
	BlockState state = context.getLevel().getBlockState(pos);
	Block block = state.getBlock();

	ItemStack stack = player.getItemInHand(context.getHand());

	if (block instanceof IWrenchable wrenchable) {

	    if (player.isShiftKeyDown()) {

		if (shouldPickup(stack, pos, player)) {

		    wrenchable.onPickup(stack, pos, player);

		    return InteractionResult.CONSUME;

		}

	    } else if (shouldRotate(stack, pos, player)) {

		wrenchable.onRotate(stack, pos, player);

		return InteractionResult.CONSUME;

	    }

	}

	return InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
	return InteractionResult.FAIL;
    }

    @Override
    public boolean shouldRotate(ItemStack stack, BlockPos pos, Player player) {
	return true;
    }

    @Override
    public boolean shouldPickup(ItemStack stack, BlockPos pos, Player player) {
	return true;
    }
}
