package voltaic.common.packet.types.server;

import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.api.gas.GasAction;
import voltaic.api.gas.GasStack;
import voltaic.api.gas.IGasHandlerItem;
import voltaic.api.gas.PropertyGasTank;
import voltaic.common.packet.NetworkHandler;
import voltaic.prefab.inventory.container.types.GenericContainerBlockEntity;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponent;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.utils.IComponentFluidHandler;
import voltaic.prefab.tile.components.utils.IComponentGasHandler;
import voltaic.prefab.tile.types.GenericGasTile;
import voltaic.registers.VoltaicCapabilities;

/**
 * Sent when a player clicks a fluid/gas gauge while carrying an item, so the
 * server performs the tank transfer authoritatively.
 */
public record PacketGaugeClickServer(BlockPos pos, boolean gas, boolean input, int index)
	implements CustomPacketPayload {

    public static final int CONDENSED_INDEX = -1;
    private static final double MAX_DISTANCE_SQR = 64.0;

    public static final Identifier PACKET_GAUGECLICKSERVER_PACKETID = NetworkHandler.id("packetgaugeclickserver");
    public static final Type<PacketGaugeClickServer> TYPE = new Type<>(PACKET_GAUGECLICKSERVER_PACKETID);
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketGaugeClickServer> CODEC = StreamCodec.composite(
	    BlockPos.STREAM_CODEC, PacketGaugeClickServer::pos, ByteBufCodecs.BOOL, PacketGaugeClickServer::gas,
	    ByteBufCodecs.BOOL, PacketGaugeClickServer::input, ByteBufCodecs.VAR_INT, PacketGaugeClickServer::index,
	    PacketGaugeClickServer::new);

    public static <C extends IComponent, T> void sendClickToServer(GenericTile owner, IComponentType type, boolean gas,
	    T tank, Function<C, T[]> inputTanks, Function<C, T[]> outputTanks) {
	owner.<C>getComponent(type).ifPresent(component -> {
	    T[] inputs = inputTanks.apply(component);
	    for (int i = 0; i < inputs.length; i++) {
		if (inputs[i] == tank) {
		    ClientPacketDistributor.sendToServer(new PacketGaugeClickServer(owner.getBlockPos(), gas, true, i));
		    return;
		}
	    }
	    T[] outputs = outputTanks.apply(component);
	    for (int i = 0; i < outputs.length; i++) {
		if (outputs[i] == tank) {
		    ClientPacketDistributor
			    .sendToServer(new PacketGaugeClickServer(owner.getBlockPos(), gas, false, i));
		    return;
		}
	    }
	});
    }

    public static void handle(PacketGaugeClickServer message, IPayloadContext context) {
	if (!(context.player() instanceof ServerPlayer player) || !player.hasContainerOpen()
		|| message.index < CONDENSED_INDEX)
	    return;
	if (!(player.level().getBlockEntity(message.pos) instanceof GenericTile tile)
		|| player.distanceToSqr(Vec3.atCenterOf(message.pos)) > MAX_DISTANCE_SQR
		|| !(player.containerMenu instanceof GenericContainerBlockEntity<?> menu)
		|| !menu.getSafeHost().map(host -> host == tile).orElse(false))
	    return;

	ItemStack carried = player.containerMenu.getCarried();
	if (carried.isEmpty())
	    return;

	ItemStack result;
	if (message.index == CONDENSED_INDEX) {
	    result = handleCondensed(tile, carried);
	} else if (message.gas) {
	    result = handleGas(tile, carried, message);
	} else {
	    result = handleFluid(tile, carried, message);
	}
	// always reply so the client's assumption is corrected even if nothing was
	// transferred
	tile.updateCarriedItemInContainer(result == null ? carried : result, player.getUUID());
    }

    private static @Nullable ItemStack handleCondensed(GenericTile tile, ItemStack carried) {
	if (!(tile instanceof GenericGasTile gasTile))
	    return null;
	ResourceHandler<FluidResource> fluidCapability = carried.isEmpty() ? null
	    : ItemAccess.forStack(carried).getCapability(Capabilities.Fluid.ITEM);
	if (fluidCapability == null)
	    return null;
	FluidStack condensed = gasTile.condensedFluidFromGas.getValue();
	if (condensed.isEmpty())
	    return null;

	FluidResource resource = FluidResource.of(condensed);
	int taken;
	try (Transaction transaction = Transaction.openRoot()) {
	    taken = fluidCapability.insert(resource, condensed.getAmount(), transaction);
	    transaction.commit();
	}
	if (taken <= 0)
	    return null;
	FluidStack remaining = condensed.copy();
	remaining.shrink(taken);
	gasTile.condensedFluidFromGas.setValue(remaining);
	// the committed item access mutated carried in place
	return carried;
    }

    private static @Nullable ItemStack handleFluid(GenericTile tile, ItemStack carried,
	    PacketGaugeClickServer message) {
	IComponentFluidHandler component = tile.<IComponentFluidHandler>getComponent(IComponentType.FluidHandler)
		.orElse(null);
	if (component == null)
	    return null;
	PropertyFluidTank[] tanks = message.input ? component.getInputTanks() : component.getOutputTanks();
	if (message.index >= tanks.length)
	    return null;
	PropertyFluidTank tank = tanks[message.index];

	ResourceHandler<FluidResource> fluidCapability = carried.isEmpty() ? null
	    : ItemAccess.forStack(carried).getCapability(Capabilities.Fluid.ITEM);
	if (fluidCapability == null)
	    return null;

	// Pour the tile tank's fluid into the carried container
	FluidStack tankFluid = tank.getFluid();
	if (!tankFluid.isEmpty()) {
	    FluidResource resource = FluidResource.of(tankFluid);
	    int taken;
	    try (Transaction transaction = Transaction.openRoot()) {
	    taken = fluidCapability.insert(resource, tankFluid.getAmount(), transaction);
	    transaction.commit();
	    }

	    if (taken > 0) {
	    try (Transaction transaction = Transaction.openRoot()) {
	        tank.extract(0, resource, taken, transaction);
	        transaction.commit();
	    }
	    // the committed item access mutated carried in place
	    return carried;
	    }
	}

	// Otherwise take fluid from the carried container into the tile tank
	for (int i = 0; i < fluidCapability.size(); i++) {
	    FluidResource fluid = fluidCapability.getResource(i);
	    if (fluid.isEmpty())
		continue;

	    try (Transaction transaction = Transaction.openRoot()) {
	    int taken = tank.insert(0, fluid, fluidCapability.getAmountAsInt(i), transaction);
	    if (taken <= 0)
	        continue;
	    fluidCapability.extract(i, fluid, taken, transaction);
	    transaction.commit();
	    // the committed item access mutated carried in place
	    return carried;
	    }
	}
	return null;
    }

    private static @Nullable ItemStack handleGas(GenericTile tile, ItemStack carried, PacketGaugeClickServer message) {
	IComponentGasHandler component = tile.<IComponentGasHandler>getComponent(IComponentType.GasHandler)
		.orElse(null);
	if (component == null)
	    return null;
	PropertyGasTank[] tanks = message.input ? component.getInputTanks() : component.getOutputTanks();
	if (message.index >= tanks.length)
	    return null;
	PropertyGasTank tank = tanks[message.index];

	IGasHandlerItem handler = carried.getCapability(VoltaicCapabilities.CAPABILITY_GASHANDLER_ITEM);
	if (handler == null)
	    return null;

	int taken = handler.fill(tank.getGas().copy(), GasAction.EXECUTE);
	if (taken > 0) {
	    tank.drain(taken, GasAction.EXECUTE);
	    return handler.getContainer();
	}

	for (int i = 0; i < handler.getTanks(); i++) {
	    GasStack gas = handler.getGasInTank(i);
	    taken = tank.fill(gas, GasAction.EXECUTE);
	    if (taken <= 0)
		continue;
	    handler.drain(taken, GasAction.EXECUTE);
	    return handler.getContainer();
	}
	return null;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
	return TYPE;
    }
}
