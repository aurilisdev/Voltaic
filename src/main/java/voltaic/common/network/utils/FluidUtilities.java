package voltaic.common.network.utils;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentInventory;
import voltaic.prefab.utilities.BlockEntityUtils;

public class FluidUtilities {

    public static boolean isFluidReceiver(@Nullable BlockEntity acceptor, Direction dir) {
	if (acceptor == null)
	    return false;

	Level level = acceptor.getLevel();
	if (level == null)
	    return false;

	return level.getCapability(Capabilities.Fluid.BLOCK, acceptor.getBlockPos(), acceptor.getBlockState(), acceptor,
		dir) != null;
    }

    public static int receiveFluid(BlockEntity acceptor, Direction direction, FluidStack perReceiver, boolean debug) {
	Level level = acceptor.getLevel();
	if (level == null)
	    return 0;

	ResourceHandler<FluidResource> fluidCapability = level.getCapability(Capabilities.Fluid.BLOCK,
		acceptor.getBlockPos(), acceptor.getBlockState(), acceptor, direction);
	if (fluidCapability == null)
	    return 0;

	FluidResource resource = FluidResource.of(perReceiver);
	if (resource.isEmpty())
	    return 0;

	for (int i = 0; i < fluidCapability.size(); i++) {
	    if (fluidCapability.isValid(i, resource)) {
		// Network.emit has no transaction parameter. Nest under the pipe caller when
		// present, or open a root for standalone producers such as the electric pump.
		try (Transaction transaction = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
		    int filled = fluidCapability.insert(resource, perReceiver.getAmount(), transaction);
		    // Simulations discard just this insertion, even inside a larger transfer.
		    if (!debug)
			transaction.commit();
		    return filled;
		}
	    }
	}
	return 0;
    }

    public static boolean canInputFluid(@Nullable BlockEntity acceptor, Direction direction) {
	return isFluidReceiver(acceptor, direction);
    }

    public static void outputToPipe(GenericTile tile, PropertyFluidTank[] tanks, Direction... outputDirections) {
	Direction facing = tile.getFacing();
	Level level = tile.getLevel();
	if (level == null)
	    return;

	for (Direction relative : outputDirections) {
	    Direction direction = BlockEntityUtils.getRelativeSide(facing, relative);

	    BlockEntity faceTile = level.getBlockEntity(tile.getBlockPos().relative(direction));
	    if (faceTile == null) {
		continue;
	    }

	    ResourceHandler<FluidResource> fluidCapability = level.getCapability(Capabilities.Fluid.BLOCK,
		    faceTile.getBlockPos(), faceTile.getBlockState(), faceTile, direction.getOpposite());
	    if (fluidCapability == null) {
		continue;
	    }

	    for (PropertyFluidTank fluidTank : tanks) {
		FluidStack tankFluid = fluidTank.getFluid();
		if (tankFluid.isEmpty())
		    continue;
		FluidResource resource = FluidResource.of(tankFluid);

		try (Transaction transaction = Transaction.openRoot()) {
		    int amountAccepted = fluidCapability.insert(resource, tankFluid.getAmount(), transaction);
		    if (amountAccepted > 0
			    && fluidTank.extract(0, resource, amountAccepted, transaction) == amountAccepted)
			transaction.commit();
		}
	    }
	}
    }

    public static void drainItem(GenericTile tile, PropertyFluidTank[] tanks) {
	ComponentInventory inv = tile.<ComponentInventory>getComponent(IComponentType.Inventory).orElse(null);
	if (inv == null)
	    return;

	int bucketIndex = inv.getInputBucketStartIndex();
	int size = inv.getInputBucketContents().size();
	if (tanks.length < size)
	    return;

	// MC 1.21.9+: VanillaContainerWrapper + a strict slot access lets
	// BucketResourceHandler
	// swap an emptied vanilla bucket for Items.BUCKET in place; ItemAccess.forStack
	// cannot
	// change the underlying Item and only ever mutates a copy, which silently broke
	// bucket
	// draining. forHandlerIndexStrict keeps the swap inside this slot (no overflow
	// spill).
	ResourceHandler<ItemResource> invWrapper = VanillaContainerWrapper.of(inv);

	for (int i = 0; i < size; i++) {
	    int index = bucketIndex + i;
	    PropertyFluidTank tank = tanks[i];
	    ItemStack stack = inv.getItem(index);
	    int room = tank.getSpace();

	    if (stack.isEmpty() || room <= 0) {
		continue;
	    }

	    // MC 1.21.9+: bucket contents must move through a slot-bound ItemAccess so
	    // container-
	    // swapping handlers work: BucketResourceHandler turns an emptied vanilla bucket
	    // into
	    // Items.BUCKET via update() + ItemAccess.exchange, and the wrapper writes the
	    // result
	    // back into the inventory. ItemAccess.forStack never changes the underlying
	    // Item and
	    // only ever mutates a copy, which silently broke bucket draining.
	    ResourceHandler<FluidResource> fluidCapability = ItemAccess.forHandlerIndexStrict(invWrapper, index)
		    .getCapability(Capabilities.Fluid.ITEM);
	    if (fluidCapability == null) {
		continue;
	    }

	    FluidResource containerFluid = FluidResource.EMPTY;
	    for (int j = 0; j < fluidCapability.size(); j++) {
		FluidResource resource = fluidCapability.getResource(j);
		if (!resource.isEmpty()) {
		    containerFluid = resource;
		    break;
		}
	    }
	    if (containerFluid.isEmpty() || !tank.isFluidValid(containerFluid.toStack(1))) {
		continue;
	    }

	    try (Transaction transaction = Transaction.openRoot()) {
		int extracted = fluidCapability.extract(containerFluid, room, transaction);
		if (extracted <= 0)
		    continue;
		// The validator pre-check rules out a partial accept; the guard only rolls
		// the whole transaction back so no fluid is duplicated on rejection.
		int accepted = tank.insert(0, containerFluid, extracted, transaction);
		if (accepted != extracted)
		    continue;
		transaction.commit();
	    }
	    // A committed transaction has already written the (possibly swapped) container
	    // straight into the inventory through the wrapper's slot; nothing to write
	    // back.
	}
    }

    public static void fillItem(GenericTile tile, PropertyFluidTank[] tanks) {
	ComponentInventory inv = tile.<ComponentInventory>getComponent(IComponentType.Inventory).orElse(null);
	if (inv == null)
	    return;

	int bucketIndex = inv.getOutputBucketStartIndex();
	int size = inv.getOutputBucketContents().size();
	if (tanks.length < size)
	    return;

	// MC 1.21.9+: VanillaContainerWrapper + a strict slot access lets
	// BucketResourceHandler
	// swap an empty bucket for a filled one in place; ItemAccess.forStack cannot
	// change
	// the underlying Item and only ever mutates a copy, which silently broke
	// filling.
	ResourceHandler<ItemResource> invWrapper = VanillaContainerWrapper.of(inv);

	for (int i = 0; i < size; i++) {
	    int index = bucketIndex + i;

	    ItemStack stack = inv.getItem(index);
	    PropertyFluidTank tank = tanks[i];
	    if (stack.isEmpty() || tank.isEmpty()) {
		continue;
	    }

	    // MC 1.21.9+: slot-bound strict access so a container-swapping handler (vanilla
	    // bucket
	    // becoming filled) writes its result back into the inventory via the wrapper.
	    ResourceHandler<FluidResource> fluidCapability = ItemAccess.forHandlerIndexStrict(invWrapper, index)
		    .getCapability(Capabilities.Fluid.ITEM);
	    if (fluidCapability == null) {
		continue;
	    }

	    FluidResource resource = FluidResource.of(tank.getFluid());

	    try (Transaction transaction = Transaction.openRoot()) {
		int taken = fluidCapability.insert(resource, tank.getFluidAmount(), transaction);
		if (taken <= 0)
		    continue;
		tank.extract(0, resource, taken, transaction);
		transaction.commit();
	    }
	    // A committed transaction has already written the filled container straight
	    // into the inventory through the wrapper's slot; nothing to write back here.
	}
    }

    @Deprecated(since = "don't set a filter if you want to allow for all fluids")
    public static Fluid[] getAllRegistryFluids() {
	return BuiltInRegistries.FLUID.stream().toArray(Fluid[]::new);
    }

}
