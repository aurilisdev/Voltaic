package voltaic.api.fluid;

import java.util.function.Predicate;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import voltaic.Voltaic;
import voltaic.prefab.properties.types.PropertyTypes;
import voltaic.prefab.properties.variant.SingleProperty;
import voltaic.prefab.tile.GenericTile;

/**
 * Modification of the FluidTank class incorporating the property system. The
 * protected constructor should remain protected
 * 
 * @author skip999
 *
 */
public class PropertyFluidTank extends FluidTank {

    protected SingleProperty<FluidStack> fluidStackProperty;
    protected SingleProperty<Integer> capacityProperty;
    protected GenericTile holder;

    public PropertyFluidTank(int capacity, GenericTile holder, String key) {
	super(capacity);
	this.holder = holder;
	fluidStackProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(),
		PropertyTypes.FLUID_STACK, "propertyfluidtankstack" + key, FluidStack.EMPTY));
	capacityProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(), PropertyTypes.INTEGER,
		"propertyfluidtankcapacity" + key, capacity));
    }

    public PropertyFluidTank(int capacity, Predicate<FluidStack> validator, GenericTile holder, String key) {
	super(capacity, validator);
	this.holder = holder;
	fluidStackProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(),
		PropertyTypes.FLUID_STACK, "propertyfluidtankstack" + key, FluidStack.EMPTY));
	capacityProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(), PropertyTypes.INTEGER,
		"propertyfluidtankcapacity" + key, capacity));
    }

    protected PropertyFluidTank(PropertyFluidTank other) {
	super(other.capacity, other.validator);
	holder = other.holder;
	fluidStackProperty = other.fluidStackProperty;
	capacityProperty = other.capacityProperty;
    }

    public PropertyFluidTank[] asArray() {
	return new PropertyFluidTank[] { this };
    }

    @Override
    public String toString() {
	return "Fluid: " + getFluid().getFluidType().getDescriptionId() + "\nAmount: " + getFluidAmount()
		+ "\nCapacity: " + getCapacity();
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

    public FluidTank readFromNBT(HolderLookup.Provider lookupProvider, CompoundTag nbt) {
	CompoundTag tag = nbt.getCompoundOrEmpty(fluidStackProperty.getName() + "tank");
	// TODO(1.21.8-behaviour-change): FluidStack.parseOptional removed in 1.21.8;
	// decode through
	// FluidStack.CODEC instead (see writeToNBT for the stored-layout note).
	FluidStack.CODEC.decode(NbtOps.INSTANCE, tag.getCompoundOrEmpty("fluid"))
		.resultOrPartial(msg -> Voltaic.LOGGER.error(msg)).ifPresent(decoded -> setFluid(decoded.getFirst()));
	setCapacity(tag.getIntOr("capacity", 0));
	return this;
    }

    @Override
    public PropertyFluidTank setCapacity(int capacity) {
	capacityProperty.setValue(capacity);
	onContentsChanged();
	return this;
    }

    @Override
    public int getCapacity() {
	return capacityProperty.getValue();
    }

    @Override
    public FluidStack getFluid() {
	return fluidStackProperty.getValue();
    }

    @Override
    public int getFluidAmount() {
	return getFluid().getAmount();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
	if (resource.isEmpty() || !isFluidValid(resource))
	    return 0;
	if (action.simulate()) {
	    if (getFluid().isEmpty())
		return Math.min(getCapacity(), resource.getAmount());
	    if (!FluidStack.isSameFluidSameComponents(getFluid(), resource))
		return 0;
	    return Math.min(getCapacity() - getFluidAmount(), resource.getAmount());
	}
	if (isEmpty()) {
	    setFluid(new FluidStack(resource.getFluid(), Math.min(getCapacity(), resource.getAmount())));
	    onContentsChanged();
	    return getFluidAmount();
	}
	if (!FluidStack.isSameFluidSameComponents(getFluid(), resource))
	    return 0;
	int filled = getCapacity() - getFluidAmount();

	if (resource.getAmount() < filled) {
	    FluidStack stack = new FluidStack(getFluid().getFluid(), resource.getAmount() + getFluidAmount());
	    setFluid(stack);
	    filled = resource.getAmount();
	} else {
	    setFluid(new FluidStack(getFluid().getFluid(), getCapacity()));
	}
	if (filled > 0) {
	    onContentsChanged();
	}
	return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
	if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(getFluid(), resource))
	    return FluidStack.EMPTY;
	return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
	int drained = maxDrain;
	if (getFluidAmount() < drained) {
	    drained = getFluidAmount();
	}
	FluidStack stack = new FluidStack(getFluid().getFluid(), drained);
	if (action.execute() && drained > 0) {
	    setFluid(new FluidStack(getFluid().getFluid(), getFluidAmount() - drained));
	    onContentsChanged();
	}
	return stack;
    }

    @Override
    public void setFluid(FluidStack stack) {
	onContentsChanged();
	fluidStackProperty.setValue(stack);
    }

    @Override
    public boolean isEmpty() {
	return getFluid().isEmpty();
    }

    @Override
    public int getSpace() {
	return Math.max(0, getCapacity() - getFluidAmount());
    }

    @Override
    protected void onContentsChanged() {
	holder.onFluidTankChange(this);
    }

}
