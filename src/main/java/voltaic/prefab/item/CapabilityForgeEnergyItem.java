package voltaic.prefab.item;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import voltaic.api.item.IItemElectric;
import voltaic.prefab.utilities.object.TransferPack;

public class CapabilityForgeEnergyItem extends SnapshotJournal<Double> implements EnergyHandler {

    private final ItemStack stack;
    private final IItemElectric electric;

    private final boolean canRecieve;
    private final boolean canExtract;

    public CapabilityForgeEnergyItem(ItemStack stack, boolean canRecieve, boolean canExtract) {
	this.stack = stack;
	electric = (IItemElectric) stack.getItem();
	this.canRecieve = canRecieve;
	this.canExtract = canExtract;
    }

    @Override
    public long getAmountAsLong() {
	return (int) electric.getJoulesStored(stack);
    }

    @Override
    public long getCapacityAsLong() {
	return (int) electric.getMaximumCapacity(stack);
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
	if (!canRecieve || amount <= 0)
	    return 0;

	updateSnapshots(transaction);
	return (int) electric.receivePower(stack,
		TransferPack.joulesVoltage(amount, electric.getElectricProperties().receive.getVoltage()), false)
		.getJoules();
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
	if (!canExtract || amount <= 0)
	    return 0;

	updateSnapshots(transaction);
	return (int) electric.extractPower(stack, amount, false).getJoules();
    }

    @Override
    protected Double createSnapshot() {
	return electric.getJoulesStored(stack);
    }

    @Override
    protected void revertToSnapshot(@SuppressWarnings("null")     Double snapshot) {
	IItemElectric.setEnergyStored(stack, snapshot);
    }
}