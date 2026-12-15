package voltaic.common.item.gear;

import java.net.URI;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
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
    public ItemGuidebook(Properties properties, Holder<CreativeModeTab> creativeTab, Identifier id) {
	super(properties.setId(ResourceKey.create(Registries.ITEM, id)), creativeTab);
    }

    /**
     * MC 1.21.5 replaced the {@code List<Component>} tooltip sink with a
     * {@code Consumer<Component>} callback plus a {@link TooltipDisplay}. The lines
     * are emitted in the same order as before.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    Consumer<Component> tooltips, TooltipFlag flag) {
	tooltips.accept(VoltaicTextUtils.tooltip("info.guidebookuse").withStyle(ChatFormatting.LIGHT_PURPLE));
	tooltips.accept(VoltaicTextUtils.tooltip("guidebookname").withStyle(ChatFormatting.LIGHT_PURPLE));
	super.appendHoverText(stack, context, display, tooltips, flag);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand handIn) {
	if (world.isClientSide()) {
	    if (player.isShiftKeyDown()) {
		// MC 26.1 removed Player#displayClientMessage again; LocalPlayer#sendSystemMessage
		// is the client-side path for a plain system chat message (overlay = false).
		((LocalPlayer) player).sendSystemMessage(
			VoltaicTextUtils.chatMessage("guidebookclick")
				.withStyle(ChatFormatting.BOLD, ChatFormatting.RED)
				// MC 1.21.5 turned ClickEvent into an interface with record implementations;
				// OPEN_URL became ClickEvent.OpenUrl and now takes a URI rather than a String.
				.withStyle(style -> style.withClickEvent(new ClickEvent.OpenUrl(URI.create(LINK)))));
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
