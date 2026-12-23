package voltaic.prefab.utilities;

import java.util.Objects;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EmptyEnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.LimitingEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import voltaic.api.gas.GasAction;
import voltaic.api.gas.GasStack;
import voltaic.api.gas.IGasHandler;

public class CapabilityUtils {

    public static final IGasHandler EMPTY_GAS = new IGasHandler() {

	@Override
	public int getTanks() {
	    return 1;
	}

	@Override
	public GasStack getGasInTank(int tank) {
	    return GasStack.EMPTY;
	}

	@Override
	public int getTankCapacity(int tank) {
	    return 0;
	}

	@Override
	public int getTankMaxTemperature(int tank) {
	    return 0;
	}

	@Override
	public int getTankMaxPressure(int tank) {
	    return 0;
	}

	@Override
	public boolean isGasValid(int tank, GasStack gas) {
	    return false;
	}

	@Override
	public int fill(GasStack gas, GasAction action) {
	    return 0;
	}

	@Override
	public GasStack drain(GasStack gas, GasAction action) {
	    return GasStack.EMPTY;
	}

	@Override
	public GasStack drain(int maxFill, GasAction action) {
	    return GasStack.EMPTY;
	}

	@Override
	public int heat(int tank, int deltaTemperature, GasAction action) {
	    return -1;
	}

	@Override
	public int bringPressureTo(int tank, int atm, GasAction action) {
	    return -1;
	}

    };

    /** Single-slot fluid null object: nothing contained, nothing accepted. */
    public static final ResourceHandler<FluidResource> EMPTY_FLUID = new ResourceHandler<>() {

	@Override
	public int size() {
	    return 1;
	}

	@Override
	public FluidResource getResource(int index) {
	    Objects.checkIndex(index, 1);
	    return FluidResource.EMPTY;
	}

	@Override
	public long getAmountAsLong(int index) {
	    Objects.checkIndex(index, 1);
	    return 0;
	}

	@Override
	public long getCapacityAsLong(int index, @SuppressWarnings("null") FluidResource resource) {
	    Objects.checkIndex(index, 1);
	    return 0;
	}

	@Override
	public boolean isValid(int index, @SuppressWarnings("null") FluidResource resource) {
	    return false;
	}

	@Override
	public int insert(int index, @SuppressWarnings("null") FluidResource resource, int amount, TransactionContext transaction) {
	    Objects.checkIndex(index, 1);
	    return 0;
	}

	@Override
	public int extract(int index, @SuppressWarnings("null") FluidResource resource, int amount, TransactionContext transaction) {
	    Objects.checkIndex(index, 1);
	    return 0;
	}

    };

    public static final EnergyHandler EMPTY_FE = EmptyEnergyHandler.INSTANCE;

    /** Exposes a handler as insert-only. */
    public static class FEInputDispatcher extends LimitingEnergyHandler {

	public FEInputDispatcher(EnergyHandler parent) {
	    super(parent, Integer.MAX_VALUE, 0);
	}

    }

    /** Exposes a handler as extract-only. */
    public static class FEOutputDispatcher extends LimitingEnergyHandler {

	public FEOutputDispatcher(EnergyHandler parent) {
	    super(parent, 0, Integer.MAX_VALUE);
	}

    }

}