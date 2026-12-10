package voltaic.common.item;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class ItemDescriptable extends ItemVoltaic {

    private final Component[] tooltips;

    public ItemDescriptable(Properties properties, Holder<CreativeModeTab> creativeTab, Component... tooltips) {
	super(properties, creativeTab);
	this.tooltips = tooltips;
    }

    /**
     * MC 1.21.5 replaced the {@code List<Component>} tooltip sink with a
     * {@code Consumer<Component>} callback plus a {@link TooltipDisplay}; the
     * emitted lines and their order are unchanged.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
	    java.util.function.Consumer<Component> tooltips, TooltipFlag flag) {
	super.appendHoverText(stack, context, display, tooltips, flag);
	for (Component line : this.tooltips)
	    tooltips.accept(line);
    }

}
