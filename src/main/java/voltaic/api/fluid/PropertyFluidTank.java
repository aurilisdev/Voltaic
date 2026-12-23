package voltaic.api.fluid;

import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import voltaic.Voltaic;
import voltaic.prefab.properties.types.PropertyTypes;
import voltaic.prefab.properties.variant.SingleProperty;
import voltaic.prefab.tile.GenericTile;

/**
 * Property-system backed fluid storage implementing the NeoForge resource
 * transfer API ({@link ResourceHandler} with {@link FluidResource}). The
 * protected constructor should remain protected.
 * 
 * Storage remains in the holder's synced properties. Transactional mutations
 * are journalled: aborted transactions roll the tank back and change
 * notifications coalesce to a single call per committed root transaction, where
 * the legacy direct setters still notify immediately.
 * 
 * @author skip999
 */
public class PropertyFluidTank implements ResourceHandler<FluidResource> {

    protected SingleProperty<FluidStack> fluidStackProperty;
    protected SingleProperty<Integer> capacityProperty;
    protected GenericTile holder;
    protected Predicate<FluidStack> validator = stack -> true;

    private final SnapshotJournal<FluidStack> journal = new SnapshotJournal<>() {

	@Override
	protected FluidStack createSnapshot() {
	    return getFluid().copy();
	}

	@Override
	protected void revertToSnapshot(@SuppressWarnings("null") FluidStack snapshot) {
	    fluidStackProperty.setValue(snapshot);
	}

	@Override
	protected void onRootCommit(@SuppressWarnings("null") FluidStack originalState) {
	    onContentsChanged();
	}

    };

    public PropertyFluidTank(int capacity, GenericTile holder, String key) {
	this.holder = holder;
	fluidStackProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(),
		PropertyTypes.FLUID_STACK, "propertyfluidtankstack" + key, FluidStack.EMPTY));
	capacityProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(), PropertyTypes.INTEGER,
		"propertyfluidtankcapacity" + key, capacity));
    }

    public PropertyFluidTank(int capacity, Predicate<FluidStack> validator, GenericTile holder, String key) {
	this(capacity, holder, key);
	this.validator = validator;
    }

    protected PropertyFluidTank(PropertyFluidTank other) {
	holder = other.holder;
	fluidStackProperty = other.fluidStackProperty;
	capacityProperty = other.capacityProperty;
	validator = other.validator;
    }

    public PropertyFluidTank[] asArray() {
	return new PropertyFluidTank[] { this };
    }

    @Override
    public String toString() {
	return "Fluid: " + getFluid().getDescriptionId() + "\nAmount: " + getFluidAmount() + "\nCapacity: "
		+ getCapacity();
    }

    public CompoundTag writeToNBT(HolderLookup.Provider lookupProvider, CompoundTag nbt) {
	CompoundTag tag = new CompoundTag();
	// TODO(1.21.8-behaviour-change): FluidStack.save(Provider) was removed in
	// 1.21.8; fluid stacks
	// now serialize through FluidStack.CODEC, so the stored "fluid" compound uses
	// the codec layout
	// ({id, amount, components}) rather than the old save() form. Unused within
	// Volt (persistence
	// runs through the synced fluidStackProperty); kept functional for dependants.
	FluidStack.CODEC.encodeStart(NbtOps.INSTANCE, getFluid()).resultOrPartial(msg -> Voltaic.LOGGER.error(msg))
		.ifPresent(encrypted -> tag.put("fluid", encrypted));
	tag.putInt("capacity", getCapacity());
	nbt.put(fluidStackProperty.getName() + "tank", tag);
	return nbt;
    }

    public PropertyFluidTank readFromNBT(HolderLookup.Provider lookupProvider, CompoundTag nbt) {
	CompoundTag tag = nbt.getCompoundOrEmpty(fluidStackProperty.getName() + "tank");
	// TODO(1.21.8-behaviour-change): FluidStack.parseOptional removed in 1.21.8;
	// decode through
	// FluidStack.CODEC instead (see writeToNBT for the stored-layout note).
	FluidStack.CODEC.decode(NbtOps.INSTANCE, tag.getCompoundOrEmpty("fluid"))
		.resultOrPartial(msg -> Voltaic.LOGGER.error(msg)).ifPresent(decoded -> setFluid(decoded.getFirst()));
	setCapacity(tag.getIntOr("capacity", 0));
	return this;
    }

    public PropertyFluidTank setCapacity(int capacity) {
	capacityProperty.setValue(capacity);
	onContentsChanged();
	return this;
    }

    public int getCapacity() {
	return capacityProperty.getValue();
    }

    public FluidStack getFluid() {
	return fluidStackProperty.getValue();
    }

    public int getFluidAmount() {
	return getFluid().getAmount();
    }

    public PropertyFluidTank setValidator(Predicate<FluidStack> validator) {
	this.validator = validator;
	return this;
    }

    public boolean isFluidValid(FluidStack stack) {
	return validator.test(stack);
    }

    @Override
    public int size() {
	return 1;
    }

    @Override
    public FluidResource getResource(int index) {
	Objects.checkIndex(index, size());
	return FluidResource.of(getFluid());
    }

    @Override
    public long getAmountAsLong(int index) {
	Objects.checkIndex(index, size());
	return getFluidAmount();
    }

    @Override
    public long getCapacityAsLong(int index, @SuppressWarnings("null")     FluidResource resource) {
	Objects.checkIndex(index, size());
	if (!resource.isEmpty() && !isValid(index, resource))
	    return 0;
	return getCapacity();
    }

    @Override
    public boolean isValid(int index, @SuppressWarnings("null")     FluidResource resource) {
	Objects.checkIndex(index, size());
	return !resource.isEmpty() && isFluidValid(resource.toStack(1));
    }

    @Override
    public int insert(int index, @SuppressWarnings("null")     FluidResource resource, int amount, TransactionContext transaction) {
	Objects.checkIndex(index, size());
	TransferPreconditions.checkNonEmptyNonNegative(resource, amount);

	FluidStack current = getFluid();
	if (!current.isEmpty() && !resource.matches(current))
	    return 0;
	int inserted = Math.min(amount, getCapacity() - current.getAmount());
	if (inserted <= 0)
	    return 0;

	journal.updateSnapshots(transaction);
	fluidStackProperty.setValue(resource.toStack(current.getAmount() + inserted));
	return inserted;
    }

    @Override
    public int extract(int index, @SuppressWarnings("null")     FluidResource resource, int amount, TransactionContext transaction) {
	Objects.checkIndex(index, size());
	TransferPreconditions.checkNonEmptyNonNegative(resource, amount);

	FluidStack current = getFluid();
	if (current.isEmpty() || !resource.matches(current))
	    return 0;
	int extracted = Math.min(amount, current.getAmount());
	if (extracted <= 0)
	    return 0;

	journal.updateSnapshots(transaction);
	fluidStackProperty.setValue(resource.toStack(current.getAmount() - extracted));
	return extracted;
    }

    /**
     * Convenience wrapper over {@link #insert} for direct callers outside a
     * transfer context. Unlike the legacy FluidAction API this preserves the
     * inserted stack's data components.
     */
    public int fill(FluidStack resource, boolean simulate) {
	if (resource.isEmpty())
	    return 0;

	FluidResource fluidResource = FluidResource.of(resource);
	if (simulate) {
	    if (!isValid(0, fluidResource))
		return 0;
	    FluidStack current = getFluid();
	    if (!current.isEmpty() && !fluidResource.matches(current))
		return 0;
	    return Math.min(getSpace(), resource.getAmount());
	}

	try (Transaction transaction = Transaction.openRoot()) {
	    int filled = insert(0, fluidResource, resource.getAmount(), transaction);
	    transaction.commit();
	    return filled;
	}
    }

    /**
     * Convenience wrapper over {@link #extract} for a specific fluid, mirroring the
     * legacy typed drain. Returns the extracted fluid; components of the stored
     * stack are preserved.
     */
    public FluidStack drain(FluidStack resource, boolean simulate) {
	if (resource.isEmpty())
	    return FluidStack.EMPTY;

	FluidStack current = getFluid();
	if (!FluidStack.isSameFluidSameComponents(current, resource))
	    return FluidStack.EMPTY;
	int drained = Math.min(current.getAmount(), resource.getAmount());
	if (drained <= 0)
	    return FluidStack.EMPTY;

	if (!simulate) {
	    try (Transaction transaction = Transaction.openRoot()) {
		extract(0, FluidResource.of(current), drained, transaction);
		transaction.commit();
	    }
	}
	return current.copyWithAmount(drained);
    }

    /**
     * Convenience wrapper over {@link #extract} for any stored fluid, mirroring the
     * legacy untyped drain(int).
     */
    public FluidStack drain(int maxDrain, boolean simulate) {
	FluidStack current = getFluid();
	if (current.isEmpty())
	    return FluidStack.EMPTY;
	int drained = Math.min(current.getAmount(), maxDrain);
	if (drained <= 0)
	    return FluidStack.EMPTY;

	if (!simulate) {
	    try (Transaction transaction = Transaction.openRoot()) {
		extract(0, FluidResource.of(current), drained, transaction);
		transaction.commit();
	    }
	}
	return current.copyWithAmount(drained);
    }

    public void setFluid(FluidStack stack) {
	onContentsChanged();
	fluidStackProperty.setValue(stack);
    }

    public boolean isEmpty() {
	return getFluid().isEmpty();
    }

    public int getSpace() {
	return Math.max(0, getCapacity() - getFluidAmount());
    }

    protected void onContentsChanged() {
	holder.onFluidTankChange(this);
    }

}