package voltaic.api.inventory;

import java.util.function.IntUnaryOperator;

import org.jspecify.annotations.Nullable;

import com.google.common.collect.ObjectArrays;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import voltaic.prefab.tile.components.type.ComponentInventory;

/**
 * Sided item access over a {@link ComponentInventory}, exposed through the
 * NeoForge resource transfer API ({ResourceHandler} with {ItemResource}).
 * Mutations are journalled so aborted transactions restore the touched face
 * slots exactly.
 */
public class IndexedSidedInvWrapper extends SnapshotJournal<ItemStack[]> implements ResourceHandler<ItemResource> {
    // public methods Forge, that's all I ask for...
    private final IntUnaryOperator slotLimit;
    private final InsertLimit newStackInsertLimit;
    protected final Direction side;
    public ComponentInventory inv;

    private interface InsertLimit {
	int limitInsert(int wrapperSlot, int invSlot, ItemStack stack);
    }

    public IndexedSidedInvWrapper(ComponentInventory inv, Direction side) {
	this.inv = inv;
	this.side = side;
	slotLimit = wrapperSlot -> inv.getMaxStackSize();
	newStackInsertLimit = (wrapperSlot, invSlot, stack) -> Math.min(stack.getMaxStackSize(),
		getSlotLimit(wrapperSlot));
    }

    public static ResourceHandler<ItemResource>[] create(ComponentInventory inv, Direction... sides) {
	ResourceHandler<ItemResource>[] ret = ObjectArrays.newArray(ResourceHandler.asClass(), sides.length);
	for (int x = 0; x < sides.length; x++) {
	    final Direction side = sides[x];
	    ret[x] = new IndexedSidedInvWrapper(inv, side);
	}
	return ret;
    }

    public static int getSlot(WorldlyContainer inv, int slot, Direction side) {
	int[] slots = inv.getSlotsForFace(side);
	if (slot < slots.length)
	    return slots[slot];
	return -1;
    }

    @Override
    public boolean equals(@Nullable Object o) {
	if (this == o)
	    return true;
	if (o == null || getClass() != o.getClass())
	    return false;
	IndexedSidedInvWrapper that = (IndexedSidedInvWrapper) o;
	return inv.equals(that.inv) && side == that.side;
    }

    @Override
    public int hashCode() {
	int result = inv.hashCode();
	result = 31 * result + side.hashCode();
	return result;
    }

    @Override
    public int size() {
	return inv.getSlotsForFace(side).length;
    }

    @Override
    public ItemResource getResource(int index) {
	int i = getSlot(inv, index, side);
	if (i == -1)
	    return ItemResource.EMPTY;
	ItemStack stack = inv.getItem(i);
	return stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
    }

    @Override
    public long getAmountAsLong(int index) {
	int i = getSlot(inv, index, side);
	return i == -1 ? 0 : inv.getItem(i).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, @SuppressWarnings("null")     ItemResource resource) {
	return slotLimit.applyAsInt(index);
    }

    @Override
    public boolean isValid(int index, @SuppressWarnings("null")     ItemResource resource) {
	int slot1 = getSlot(inv, index, side);
	return slot1 != -1 && !resource.isEmpty() && inv.canPlaceItem(slot1, resource.toStack());
    }

    @Override
    public int insert(int index, @SuppressWarnings("null")     ItemResource resource, int amount, TransactionContext transaction) {
	if (resource.isEmpty() || amount <= 0)
	    return 0;
	if (getSlot(inv, index, side) == -1)
	    return 0;

	updateSnapshots(transaction);
	ItemStack remainder = insertItemStack(index, resource.toStack(amount), false);
	return amount - remainder.getCount();
    }

    @Override
    public int extract(int index, @SuppressWarnings("null")     ItemResource resource, int amount, TransactionContext transaction) {
	if (resource.isEmpty() || amount <= 0)
	    return 0;
	int slot1 = getSlot(inv, index, side);
	if (slot1 == -1)
	    return 0;
	ItemStack existing = inv.getItem(slot1);
	// The underlying extraction ignores the requested resource type, so check it
	// here to
	// honour the ResourceHandler contract.
	if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, resource.toStack()))
	    return 0;

	updateSnapshots(transaction);
	return extractItemStack(index, amount, false).getCount();
    }

    @Override
    protected ItemStack[] createSnapshot() {
	int[] faceSlots = inv.getSlotsForFace(side);
	ItemStack[] snapshot = new ItemStack[faceSlots.length];
	for (int i = 0; i < faceSlots.length; i++) {
	    ItemStack stack = inv.getItem(faceSlots[i]);
	    snapshot[i] = stack.isEmpty() ? null : stack.copy();
	}
	return snapshot;
    }

    @Override
    protected void revertToSnapshot(@SuppressWarnings("null")     ItemStack[] snapshot) {
	int[] faceSlots = inv.getSlotsForFace(side);
	for (int i = 0; i < snapshot.length && i < faceSlots.length; i++) {
	    ItemStack stack = snapshot[i];
	    inv.setItem(faceSlots[i], stack == null ? ItemStack.EMPTY : stack.copy());
	}
    }

    /**
     * Legacy insert semantics on the face-mapped slot; returns the remainder.
     */
    private ItemStack insertItemStack(int index, ItemStack stack, boolean simulate) {
	if (stack.isEmpty())
	    return ItemStack.EMPTY;
	int slot1 = getSlot(inv, index, side);
	if (slot1 == -1)
	    return stack;
	ItemStack stackInSlot = inv.getItem(slot1);
	int m;
	if (!stackInSlot.isEmpty()) {
	    if (stackInSlot.getCount() >= Math.min(stackInSlot.getMaxStackSize(), getSlotLimit(index))
		    || !ItemStack.isSameItemSameComponents(stack, stackInSlot)
		    || !inv.canPlaceItemThroughFace(slot1, stack, side) || !inv.canPlaceItem(slot1, stack))
		return stack;
	    m = Math.min(stack.getMaxStackSize(), getSlotLimit(index)) - stackInSlot.getCount();
	    if (stack.getCount() <= m) {
		if (!simulate) {
		    ItemStack copy = stack.copy();
		    copy.grow(stackInSlot.getCount());
		    setInventorySlotContents(slot1, copy);
		}
		return ItemStack.EMPTY;
	    }
	    // copy the stack to not modify the original one
	    stack = stack.copy();
	    if (!simulate) {
		ItemStack copy = stack.split(m);
		copy.grow(stackInSlot.getCount());
		setInventorySlotContents(slot1, copy);
		return stack;
	    }
	    stack.shrink(m);
	    return stack;
	}
	if (!inv.canPlaceItemThroughFace(slot1, stack, side) || !inv.canPlaceItem(slot1, stack))
	    return stack;
	m = newStackInsertLimit.limitInsert(index, slot1, stack);
	if (m < stack.getCount()) {
	    // copy the stack to not modify the original one
	    stack = stack.copy();
	    if (!simulate) {
		setInventorySlotContents(slot1, stack.split(m));
		return stack;
	    }
	    stack.shrink(m);
	    return stack;
	}
	if (!simulate) {
	    setInventorySlotContents(slot1, stack);
	}
	return ItemStack.EMPTY;
    }

    /**
     * Legacy extract semantics on the face-mapped slot.
     */
    private ItemStack extractItemStack(int index, int amount, boolean simulate) {
	if (amount == 0)
	    return ItemStack.EMPTY;
	int slot1 = getSlot(inv, index, side);
	if (slot1 == -1)
	    return ItemStack.EMPTY;
	ItemStack stackInSlot = inv.getItem(slot1);
	if (stackInSlot.isEmpty() || !inv.canTakeItemThroughFace(slot1, stackInSlot, side))
	    return ItemStack.EMPTY;
	if (simulate) {
	    if (stackInSlot.getCount() < amount)
		return stackInSlot.copy();
	    ItemStack copy = stackInSlot.copy();
	    copy.setCount(amount);
	    return copy;
	}
	int m = Math.min(stackInSlot.getCount(), amount);
	ItemStack ret = inv.removeItem(slot1, m);
	inv.setChanged();
	return ret;
    }

    public void setStackInSlot(int slot, ItemStack stack) {
	int slot1 = getSlot(inv, slot, side);
	if (slot1 != -1) {
	    setInventorySlotContents(slot1, stack);
	}
    }

    private void setInventorySlotContents(int slot, ItemStack stack) {
	inv.setItem(slot, stack);
    }

    public ItemStack getStackInSlot(int slot) {
	int i = getSlot(inv, slot, side);
	return i == -1 ? ItemStack.EMPTY : inv.getItem(i);
    }

    public int getSlotLimit(int slot) {
	return slotLimit.applyAsInt(slot);
    }

    public boolean isItemValid(int slot, ItemStack stack) {
	int slot1 = getSlot(inv, slot, side);
	return slot1 == -1 ? false : inv.canPlaceItem(slot1, stack);
    }
}