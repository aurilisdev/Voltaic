package voltaic.prefab.tile.types;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.api.gas.GasAction;
import voltaic.api.gas.GasStack;
import voltaic.api.gas.GasTank;
import voltaic.api.gas.IGasHandlerItem;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.utils.IComponentFluidHandler;
import voltaic.prefab.tile.components.utils.IComponentGasHandler;
import voltaic.registers.VoltaicCapabilities;
import voltaic.registers.VoltaicSounds;

public class GenericMaterialTile extends GenericTile {

    public GenericMaterialTile(BlockEntityType<?> tileEntityTypeIn, BlockPos worldPos, BlockState blockState) {
	super(tileEntityTypeIn, worldPos, blockState);
    }

    @Override
    public InteractionResult useWithItem(Level level, ItemStack used, Player player, InteractionHand hand,
	    BlockHitResult hit) {
	// forPlayerInteraction is required here, not forStack: draining a vanilla
	// bucket swaps its
	// underlying Item (WATER_BUCKET -> BUCKET), which a forStack/StackItemAccess
	// cannot do (its insert
	// rejects a different Item and it mutates only a copy). forPlayerInteraction
	// returns a hand-bound
	// access that writes the swap back to the player's hand, and in creative mode
	// uses infinite-materials
	// semantics so the container keeps its contents - matching the intended
	// behaviour below.
	ResourceHandler<FluidResource> fluidCapability = used.isEmpty() ? null
		: ItemAccess.forPlayerInteraction(player, hand).getCapability(Capabilities.Fluid.ITEM);

	if (fluidCapability != null && hasComponent(IComponentType.FluidHandler)) {
	    IComponentFluidHandler fluidHandler = this.<IComponentFluidHandler>getComponent(IComponentType.FluidHandler)
		    .get();

	    for (PropertyFluidTank tank : fluidHandler.getInputTanks()) {
		int space = tank.getSpace();
		if (space <= 0)
		    continue;

		// Simulated extraction: the transaction closes without a commit, so the used
		// stack stays untouched on both sides.
		FluidResource containerFluid = FluidResource.EMPTY;
		int simulated = 0;
		try (Transaction transaction = Transaction.openRoot()) {
		    for (int i = 0; i < fluidCapability.size(); i++) {
			FluidResource resource = fluidCapability.getResource(i);
			if (!resource.isEmpty()) {
			    containerFluid = resource;
			    simulated = fluidCapability.extract(i, resource, space, transaction);
			    break;
			}
		    }
		}

		if (simulated <= 0 || containerFluid.isEmpty()) {
		    continue;
		}

		if (!level.isClientSide()) {
		    try (Transaction transaction = Transaction.openRoot()) {
			tank.insert(0, containerFluid, simulated, transaction);
			transaction.commit();
		    }

		    // In creative the fluid still enters the tank but the item keeps its contents
		    if (!player.isCreative()) {
			try (Transaction transaction = Transaction.openRoot()) {
			    fluidCapability.extract(containerFluid, simulated, transaction);
			    transaction.commit();
			}
		    }

		    level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1, 1);
		    // The committed forPlayerInteraction access already swapped the container in
		    // hand
		    // (e.g. water bucket -> empty bucket), so no manual setItemInHand is required
		    // here.
		}

		return InteractionResult.CONSUME;
	    }

	    for (PropertyFluidTank tank : fluidHandler.getOutputTanks()) {
		FluidStack tankFluid = tank.getFluid();
		if (tankFluid.isEmpty()) {
		    continue;
		}
		FluidResource resource = FluidResource.of(tankFluid);

		// Simulated fill: the transaction closes without a commit, so both client and
		// server agree on
		// whether/how much the container accepts before any side effects are gated to
		// the server below.
		int taken;
		try (Transaction transaction = Transaction.openRoot()) {
		    taken = fluidCapability.insert(resource, tankFluid.getAmount(), transaction);
		}

		if (taken <= 0) {
		    continue;
		}

		if (!level.isClientSide()) {
		    // Actually fill the container and drain exactly that much from the tank in one
		    // transaction,
		    // so a refusal by the container rolls back the tank drain too. The
		    // forPlayerInteraction
		    // access writes the container swap (empty bucket -> filled bucket) back to the
		    // hand, so no
		    // manual setItemInHand is required.
		    try (Transaction transaction = Transaction.openRoot()) {
			fluidCapability.insert(resource, taken, transaction);
			tank.extract(0, resource, taken, transaction);
			transaction.commit();
		    }
		    level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1, 1);
		}

		return InteractionResult.CONSUME;
	    }
	}

	IGasHandlerItem handlerGasItem = used.getCapability(VoltaicCapabilities.CAPABILITY_GASHANDLER_ITEM);

	if (handlerGasItem != null && hasComponent(IComponentType.GasHandler)) {
	    IComponentGasHandler gasHandler = this.<IComponentGasHandler>getComponent(IComponentType.GasHandler).get();

	    for (GasTank tank : gasHandler.getInputTanks()) {
		int space = tank.getSpace();
		GasStack containedGas = handlerGasItem.drain(space, GasAction.SIMULATE);

		if (containedGas.isEmpty()) {
		    continue;
		}

		if (!level.isClientSide()) {
		    tank.fill(containedGas, GasAction.EXECUTE);

		    if (!player.isCreative()) {
			handlerGasItem.drain(space, GasAction.EXECUTE);
		    }

		    level.playSound(null, player.blockPosition(), VoltaicSounds.SOUND_PRESSURERELEASE.get(),
			    SoundSource.PLAYERS, 1, 1);

		    player.setItemInHand(hand, handlerGasItem.getContainer());
		}

		return InteractionResult.CONSUME;
	    }

	    for (GasTank tank : gasHandler.getOutputTanks()) {
		GasStack tankGas = tank.getGas();
		int taken = handlerGasItem.fill(tankGas, GasAction.EXECUTE);

		if (taken <= 0) {
		    continue;
		}

		if (!level.isClientSide()) {
		    tank.drain(taken, GasAction.EXECUTE);

		    level.playSound(null, player.blockPosition(), VoltaicSounds.SOUND_PRESSURERELEASE.get(),
			    SoundSource.PLAYERS, 1, 1);

		    player.setItemInHand(hand, handlerGasItem.getContainer());
		}

		return InteractionResult.CONSUME;
	    }
	}

	return super.useWithItem(level, used, player, hand, hit);
    }
}
