package voltaic.api.fluid;

import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import voltaic.registers.VoltaicDataComponentTypes;

/**
 * Single-slot fluid container over a data component, exposed through the
 * NeoForge resource transfer API. Aborted transactions restore the exact prior
 * contents, including the Consumable shrink and SwapEmpty container swap side
 * effects.
 * 
 * @author skip999
 */
public class RestrictedFluidHandlerItemStack extends SnapshotJournal<RestrictedFluidHandlerItemStack.State>
	implements ResourceHandler<FluidResource> {

    public static final String FLUID_NBT_KEY = "Fluid";

    /**
     * Prior container state: a copy of the contents plus the active container
     * reference.
     */
    protected record State(ItemStack contents, ItemStack activeContainer) {
    }

    private Predicate<FluidStack> isFluidValid = stack -> true;

    protected ItemStack container;
    protected int capacity;

    public RestrictedFluidHandlerItemStack(ItemStack container, int capacity) {
	this.container = container;
	this.capacity = capacity;
    }

    public RestrictedFluidHandlerItemStack setValidator(Predicate<FluidStack> isFluidValid) {
	this.isFluidValid = isFluidValid;
	return this;
    }

    @Override
    public int size() {
	return 1;
    }

    @Override
    public FluidResource getResource(int index) {
	Objects.checkIndex(index, 1);
	FluidStack fluid = getFluid();
	return fluid.isEmpty() ? FluidResource.EMPTY : FluidResource.of(fluid);
    }

    @Override
    public long getAmountAsLong(int index) {
	Objects.checkIndex(index, 1);
	return getFluid().getAmount();
    }

    @Override
    public long getCapacityAsLong(int index, @SuppressWarnings("null")     FluidResource resource) {
	Objects.checkIndex(index, 1);
	return capacity;
    }

    @Override
    public boolean isValid(int index, @SuppressWarnings("null")     FluidResource resource) {
	return index == 0 && container.getCount() == 1 && !resource.isEmpty() && isFluidValid.test(resource.toStack(1));
    }

    @Override
    public int insert(int index, @SuppressWarnings("null")     FluidResource resource, int amount, TransactionContext transaction) {
	Objects.checkIndex(index, 1);
	if (container.getCount() != 1 || resource.isEmpty() || amount <= 0 || !isFluidValid.test(resource.toStack(1)))
	    return 0;

	FluidStack contained = getFluid();
	if (contained.isEmpty()) {
	    int fillAmount = Math.min(capacity, amount);
	    if (fillAmount <= 0)
		return 0;

	    updateSnapshots(transaction);
	    setFluid(resource.toStack(fillAmount));
	    return fillAmount;
	}
	if (resource.matches(contained)) {
	    int fillAmount = Math.min(capacity - contained.getAmount(), amount);
	    if (fillAmount <= 0)
		return 0;

	    updateSnapshots(transaction);
	    contained.grow(fillAmount);
	    setFluid(contained);
	    return fillAmount;
	}

	return 0;
    }

    @Override
    public int extract(int index, @SuppressWarnings("null")     FluidResource resource, int amount, TransactionContext transaction) {
	Objects.checkIndex(index, 1);
	if (container.getCount() != 1 || resource.isEmpty() || amount <= 0)
	    return 0;

	FluidStack contained = getFluid();
	if (contained.isEmpty() || !resource.matches(contained))
	    return 0;

	int drainAmount = Math.min(contained.getAmount(), amount);

	updateSnapshots(transaction);
	contained.shrink(drainAmount);
	if (contained.isEmpty()) {
	    setContainerToEmpty();
	} else {
	    setFluid(contained);
	}

	return drainAmount;
    }

    @Override
    protected State createSnapshot() {
	return new State(container.copy(), container);
    }

    @Override
    protected void revertToSnapshot(@SuppressWarnings("null")     State snapshot) {
	container = snapshot.activeContainer();
	container.setCount(snapshot.contents().getCount());
	FluidStack snapFluid = snapshot.contents().getOrDefault(VoltaicDataComponentTypes.FLUID_STACK,
		FluidStackComponent.EMPTY).fluid;
	if (snapFluid.isEmpty()) {
	    container.remove(VoltaicDataComponentTypes.FLUID_STACK);
	} else {
	    container.set(VoltaicDataComponentTypes.FLUID_STACK, new FluidStackComponent(snapFluid.copy()));
	}
    }

    public ItemStack getContainer() {
	return container;
    }

    public FluidStack getFluid() {
	return container.getOrDefault(VoltaicDataComponentTypes.FLUID_STACK, FluidStackComponent.EMPTY).fluid;
    }

    public void setFluid(FluidStack fluid) {
	container.set(VoltaicDataComponentTypes.FLUID_STACK, new FluidStackComponent(fluid));
    }

    public void setContainerToEmpty() {
	container.remove(VoltaicDataComponentTypes.FLUID_STACK);
    }

    public static class Consumable extends RestrictedFluidHandlerItemStack {

	public Consumable(ItemStack container, int capacity) {
	    super(container, capacity);
	}

	@Override
	public void setContainerToEmpty() {
	    super.setContainerToEmpty();
	    container.shrink(1);
	}
    }

    /**
     * Swaps the container item for a different one when it's emptied.
     */
    public static class SwapEmpty extends RestrictedFluidHandlerItemStack {

	public final ItemStack emptyContainer;

	public SwapEmpty(ItemStack container, ItemStack emptyContainer, int capacity) {
	    super(container, capacity);
	    this.emptyContainer = emptyContainer;
	}

	@Override
	public void setContainerToEmpty() {
	    super.setContainerToEmpty();
	    container = emptyContainer;
	}
    }

}