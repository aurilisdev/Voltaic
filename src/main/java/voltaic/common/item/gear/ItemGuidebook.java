package voltaic.common.item.gear;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import voltaic.common.inventory.container.ContainerGuidebook;
import voltaic.common.item.ItemVoltaic;
import voltaic.prefab.utilities.VoltaicTextUtils;

public class ItemGuidebook extends ItemVoltaic {

    private static final String LINK = "https://wiki.aurilis.dev";
    private static final Component CONTAINER_TITLE = Component.translatable("container.guidebook");

    /**
     * 1.21.4 derives the item's description id and default model lazily through
     * {@code Properties.effectiveDescriptionId()} and
     * {@code Properties.effectiveModel()}, and both require {@code Properties.id}
     * to be set before the item is constructed. NeoForge only injects it in
     * {@code DeferredRegister.Items#registerItem}, so the key is taken from the
     * registration location instead.
     */
    public ItemGuidebook(Properties properties, Holder<CreativeModeTab> creativeTab, ResourceLocation id) {
	super(properties.setId(ResourceKey.create(Registries.ITEM, id)), creativeTab);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltips, TooltipFlag flag) {
	tooltips.add(VoltaicTextUtils.tooltip("info.guidebookuse").withStyle(ChatFormatting.LIGHT_PURPLE));
	tooltips.add(VoltaicTextUtils.tooltip("guidebookname").withStyle(ChatFormatting.LIGHT_PURPLE));
	super.appendHoverText(stack, context, tooltips, flag);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand handIn) {
	if (world.isClientSide) {
	    if (player.isShiftKeyDown()) {
		// 1.21.4 removed Player#sendSystemMessage; the client-side replacement
		// displays the clickable wiki link through the local chat instead.
		player.displayClientMessage(VoltaicTextUtils.chatMessage("guidebookclick")
			.withStyle(ChatFormatting.BOLD, ChatFormatting.RED)
			.withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, LINK))),
			false);
		return InteractionResult.PASS;
	    }
	} else if (!player.isShiftKeyDown()) {
	    player.openMenu(getMenuProvider(world, player));
	}
	return super.use(world, player, handIn);
    }

    public MenuProvider getMenuProvider(Level world, Player player) {
	return new SimpleMenuProvider((id, inv, play) -> new ContainerGuidebook(id, player.getInventory()),
		CONTAINER_TITLE);
    }

}
