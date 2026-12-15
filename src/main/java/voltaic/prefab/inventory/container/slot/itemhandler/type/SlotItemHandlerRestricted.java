package voltaic.prefab.inventory.container.slot.itemhandler.type;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.ItemCapability;
import voltaic.api.item.CapabilityItemStackHandler;
import voltaic.api.screen.ITexture;
import voltaic.api.screen.component.ISlotTexture;
import voltaic.prefab.inventory.container.slot.itemhandler.SlotItemHandlerGeneric;

public class SlotItemHandlerRestricted extends SlotItemHandlerGeneric {

    @Nullable
    private List<Class<?>> classes;
    @Nullable
    private List<ItemCapability<?, Void>> validCapabilities;

    private Predicate<ItemStack> mayPlace = stack -> false;

    public SlotItemHandlerRestricted(ISlotTexture slotTexture, ITexture iconTexture,
	    CapabilityItemStackHandler itemHandler, int index, int xPosition, int yPosition) {
	super(slotTexture, iconTexture, itemHandler, index, xPosition, yPosition);
    }

    public SlotItemHandlerRestricted setRestriction(Predicate<ItemStack> mayPlace) {
	this.mayPlace = mayPlace;
	return this;
    }

    public SlotItemHandlerRestricted setRestriction(Item... items) {
	List<Item> whitelist = Arrays.asList(items);
	mayPlace = stack -> whitelist.contains(stack.getItem());
	return this;
    }

    public SlotItemHandlerRestricted setRestriction(Class<?>... items) {
	classes = Arrays.asList(items);
	mayPlace = stack -> {
	    if (classes != null) {
		for (Class<?> cl : classes) {
		    if (cl.isInstance(stack.getItem()))
			return true;
		}
	    }
	    return false;
	};
	return this;
    }

    public SlotItemHandlerRestricted setRestriction(ItemCapability<?, Void> capabilities) {
	validCapabilities = Arrays.asList(capabilities);
	mayPlace = stack -> {
	    if (validCapabilities != null) {
		for (ItemCapability<?, Void> cap : validCapabilities) {
		    if (stack.getCapability(cap) != null)
			return true;
		}
	    }
	    return false;
	};
	return this;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
	return super.mayPlace(stack) && mayPlace.test(stack);
    }

}
