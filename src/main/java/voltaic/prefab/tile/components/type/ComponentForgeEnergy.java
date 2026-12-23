package voltaic.prefab.tile.components.type;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import voltaic.Voltaic;
import voltaic.api.electricity.ICapabilityElectrodynamic;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.CapabilityInputType;
import voltaic.prefab.tile.components.IComponent;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.utilities.object.TransferPack;

public class ComponentForgeEnergy implements IComponent {

    private final GenericTile holder;

    private final ComponentElectrodynamic electro;

    public ComponentForgeEnergy(GenericTile holder) {
	this.holder = holder;
	if (!holder.hasComponent(IComponentType.Electrodynamic))
	    throw new RuntimeException(
		    "You must define a ComponentElectrodynamic before defining a ComponentForgeEnergy!");
	electro = holder.<ComponentElectrodynamic>getComponent(IComponentType.Electrodynamic).get();
    }

    @Override
    public IComponentType getType() {
	return IComponentType.ForgeEnergy;
    }

    @Override
    public GenericTile getHolder() {
	return holder;
    }

    @Nullable
    public EnergyHandler getCap(@Nullable Direction side, CapabilityInputType type) {
	if (!Voltaic.isForgeEnergyEnabled() || side == null)
	    return null;

	ICapabilityElectrodynamic electrodynamic = electro.getCapability(side, type);
	return electrodynamic == null ? null : new ElectrodynamicWrapper(electrodynamic);

    }

    /**
     * Exposes Voltaic's electrodynamics storage through the NeoForge energy
     * capability. Insert and extract apply immediately (matching the legacy adapter
     * behaviour), journalled through {@link SnapshotJournal} so aborted
     * transactions roll the stored joules back exactly via the internal setter.
     */
    private static final class ElectrodynamicWrapper extends SnapshotJournal<Double> implements EnergyHandler {

	private final ICapabilityElectrodynamic electro;

	private ElectrodynamicWrapper(ICapabilityElectrodynamic electro) {
	    this.electro = electro;
	}

	@Override
	public long getAmountAsLong() {
	    return (long) electro.getJoulesStored();
	}

	@Override
	public long getCapacityAsLong() {
	    return (long) electro.getMaxJoulesStored();
	}

	@Override
	public int insert(int amount, TransactionContext transaction) {
	    // The legacy contract puts the canReceive responsibility on the caller; enforce
	    // it here
	    // so that resource-capability consumers, which may not check it, behave like
	    // legacy callers.
	    if (amount <= 0 || !electro.isEnergyReceiver())
		return 0;
	    updateSnapshots(transaction);
	    return (int) Math.ceil(
		    electro.receivePower(TransferPack.joulesVoltage(amount, electro.getVoltage()), false).getJoules());
	}

	@Override
	public int extract(int amount, TransactionContext transaction) {
	    if (amount <= 0 || !electro.isEnergyProducer())
		return 0;
	    updateSnapshots(transaction);
	    return (int) electro.extractPower(TransferPack.joulesVoltage(amount, electro.getVoltage()), false)
		    .getJoules();
	}

	@Override
	protected Double createSnapshot() {
	    return electro.getJoulesStored();
	}

	@Override
	protected void revertToSnapshot(@SuppressWarnings("null") Double snapshot) {
	    electro.setJoulesStored(snapshot);
	}
    }

}
