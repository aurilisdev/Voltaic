package voltaic.api.item;

import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Multi-slot item storage backed by an item stack's {@code CONTAINER} data
 * component, exposed through the NeoForge resource transfer API. The legacy
 * {@code ComponentItemHandler} base was flat slot limit 99 with merge inserts;
 * those semantics are preserved here.
 */
public class CapabilityItemStackHandler extends SnapshotJournal<NonNullList<ItemStack>>
	implements ResourceHandler<ItemResource> {

    private final ItemStack owner;
    private final int size;
    private final NonNullList<ItemStack> stacks;

    private BiPredicate<Integer, ItemStack> validator = (slot, stack) -> true;

    private ContainerLevelAccess access = ContainerLevelAccess.NULL;

    private Consumer<OnChangeWrapper> onChange = onChange -> {};

    public CapabilityItemStackHandler(int size, ItemStack owner) {
	if (size > 256)
	    throw new IllegalArgumentException("The max size of ItemContainerContents is 256 slots.");
	this.size = size;
	this.owner = owner;
	this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
	ItemContainerContents contents = owner.get(DataComponents.CONTAINER);
	if (contents != null)
	    contents.copyInto(this.stacks);
    }

    public CapabilityItemStackHandler setOnChange(Consumer<OnChangeWrapper> onChange) {
	this.onChange = onChange;
	return this;
    }

    public CapabilityItemStackHandler setValidator(BiPredicate<Integer, ItemStack> predicate) {
	validator = predicate;
	return this;
    }

    @Override
    public int size() {
	return size;
    }

    @Override
    public ItemResource getResource(int index) {
	Objects.checkIndex(index, size);
	ItemStack stack = stacks.get(index);
	return stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
    }

    @Override
    public long getAmountAsLong(int index) {
	Objects.checkIndex(index, size);
	return stacks.get(index).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, @SuppressWarnings("null")     ItemResource resource) {
	Objects.checkIndex(index, size);
	return resource.isEmpty() ? Item.ABSOLUTE_MAX_STACK_SIZE
		: Math.min(resource.getMaxStackSize(), Item.ABSOLUTE_MAX_STACK_SIZE);
    }

    @Override
    public boolean isValid(int index, @SuppressWarnings("null")     ItemResource resource) {
	Objects.checkIndex(index, size);
	return !resource.isEmpty() && validator.test(index, resource.toStack(1));
    }

    @Override
    public int insert(int index, @SuppressWarnings("null")     ItemResource resource, int amount, TransactionContext transaction) {
	if (resource.isEmpty() || amount <= 0)
	    return 0;
	Objects.checkIndex(index, size);
	ItemStack incoming = resource.toStack(amount);
	if (!validator.test(index, incoming))
	    return 0;

	int limit = Math.min(incoming.getMaxStackSize(), Item.ABSOLUTE_MAX_STACK_SIZE);
	ItemStack existing = stacks.get(index);
	if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, incoming))
	    return 0;
	int space = limit - (existing.isEmpty() ? 0 : existing.getCount());
	if (space <= 0)
	    return 0;

	updateSnapshots(transaction);
	int accepted = Math.min(space, amount);
	if (existing.isEmpty()) {
	    stacks.set(index, incoming.split(accepted));
	} else {
	    existing.grow(accepted);
	}
	writeBack();
	notifyChange(index);
	return accepted;
    }

    @Override
    public int extract(int index, @SuppressWarnings("null")     ItemResource resource, int amount, TransactionContext transaction) {
	if (resource.isEmpty() || amount <= 0)
	    return 0;
	Objects.checkIndex(index, size);
	ItemStack existing = stacks.get(index);
	// The legacy extraction ignored the requested resource type; check it here to
	// honour the ResourceHandler contract.
	if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, resource.toStack(1)))
	    return 0;

	updateSnapshots(transaction);
	int taken = Math.min(existing.getCount(), amount);
	existing.shrink(taken);
	if (existing.isEmpty())
	    stacks.set(index, ItemStack.EMPTY);
	writeBack();
	notifyChange(index);
	return taken;
    }

    /**
     * Live access to a slot's stack, mirroring the legacy {@code IItemHandler}
     * getter.
     */
    public ItemStack getStackInSlot(int index) {
	Objects.checkIndex(index, size);
	return stacks.get(index);
    }

    /**
     * Direct overwrite of a slot, used by the container slot layer. Mirrors the
     * legacy {@code IItemHandlerModifiable.setStackInSlot} semantics.
     */
    public void setStackInSlot(int index, ItemStack stack) {
	Objects.checkIndex(index, size);
	stacks.set(index, stack.isEmpty() ? ItemStack.EMPTY : stack);
	writeBack();
	notifyChange(index);
    }

    /**
     * Direct overwrite with resource/amount semantics ({@code IndexModifier}
     * shape).
     */
    public void set(int index, ItemResource resource, int amount) {
	if (resource.isEmpty() || amount <= 0) {
	    setStackInSlot(index, ItemStack.EMPTY);
	    return;
	}
	ItemStack stack = resource.toStack(amount);
	stack.setCount(amount);
	setStackInSlot(index, stack);
    }

    @Override
    protected NonNullList<ItemStack> createSnapshot() {
	NonNullList<ItemStack> snapshot = NonNullList.withSize(size, ItemStack.EMPTY);
	for (int i = 0; i < size; i++) {
	    snapshot.set(i, stacks.get(i).copy());
	}
	return snapshot;
    }

    @Override
    protected void revertToSnapshot(@SuppressWarnings("null")     NonNullList<ItemStack> snapshot) {
	for (int i = 0; i < size; i++) {
	    stacks.set(i, snapshot.get(i).copy());
	}
	writeBack();
    }

    private void writeBack() {
	owner.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(stacks));
    }

    private void notifyChange(int slot) {
	onChange.accept(new OnChangeWrapper(owner, this, slot, access));
    }

    public List<ItemStack> getItems() {
	return stacks.stream().map(ItemStack::copy).toList();
    }

    public void setLevelAccess(Level level, BlockPos pos) {
	access = ContainerLevelAccess.create(level, pos);
    }

    public static record OnChangeWrapper(ItemStack owner, CapabilityItemStackHandler capability, int slot,
	    ContainerLevelAccess levelAccess) {

    }

}