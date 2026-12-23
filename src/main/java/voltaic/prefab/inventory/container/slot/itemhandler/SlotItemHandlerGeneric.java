package voltaic.prefab.inventory.container.slot.itemhandler;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.world.inventory.StackCopySlot;
import voltaic.api.item.CapabilityItemStackHandler;
import voltaic.api.screen.ITexture;
import voltaic.api.screen.component.ISlotTexture;
import voltaic.prefab.screen.component.types.ScreenComponentSlot.IconType;
import voltaic.prefab.screen.component.types.ScreenComponentSlot.SlotType;
import voltaic.prefab.screen.component.utils.SlotTextureProvider;

public class SlotItemHandlerGeneric extends StackCopySlot implements SlotTextureProvider {

    protected final CapabilityItemStackHandler itemHandler;
    protected final int index;

    private final ISlotTexture slotType;
    private final ITexture iconType;

    private boolean active = true;

    public SlotItemHandlerGeneric(ISlotTexture slotType, ITexture iconType, CapabilityItemStackHandler itemHandler,
	    int index, int xPosition, int yPosition) {
	// MC 26.2: StackCopySlot's constructor now takes the underlying-container slot
	// index.
	// This slot proxies a capability handler rather than a real Container, so keep
	// the
	// previous behaviour: index 0 against the empty backing container.
	// MC 26.4: a Section parameter was added; CONTAINER matches a plain container
	// slot.
	super(0, xPosition, yPosition, Slot.Section.CONTAINER);
	this.slotType = slotType;
	this.iconType = iconType;
	this.itemHandler = itemHandler;
	this.index = index;
    }

    public SlotItemHandlerGeneric(CapabilityItemStackHandler itemHandler, int index, int xPosition, int yPosition) {
	this(SlotType.NORMAL, IconType.NONE, itemHandler, index, xPosition, yPosition);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
	return !stack.isEmpty() && itemHandler.isValid(index, ItemResource.of(stack));
    }

    @Override
    protected ItemStack getStackCopy() {
	return itemHandler.getStackInSlot(index);
    }

    @Override
    protected void setStackCopy(ItemStack stack) {
	itemHandler.setStackInSlot(index, stack);
    }

    @Override
    public void onQuickCraft(ItemStack oldStackIn, ItemStack newStackIn) {
    }

    @Override
    public int getMaxStackSize() {
	// Legacy ComponentItemHandler slot limit was a flat 99.
	return Item.ABSOLUTE_MAX_STACK_SIZE;
    }

    @Override
    public boolean mayPickup(Player playerIn) {
	// Legacy equivalent: a simulated single-item extraction succeeds.
	return !itemHandler.getStackInSlot(index).isEmpty();
    }

    @Override
    public boolean isSameInventory(Slot other) {
	return other instanceof SlotItemHandlerGeneric otherSlot && otherSlot.itemHandler == itemHandler;
    }

    @Override
    public ISlotTexture getSlotType() {
	return slotType;
    }

    @Override
    public ITexture getIconType() {
	return iconType;
    }

    @Override
    public boolean isActive() {
	return active;
    }

    public void setActive(boolean active) {
	this.active = active;
    }

}