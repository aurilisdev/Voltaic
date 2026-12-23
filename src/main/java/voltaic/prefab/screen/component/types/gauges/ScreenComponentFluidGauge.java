package voltaic.prefab.screen.component.types.gauges;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.api.screen.component.FluidTankSupplier;
import voltaic.client.misc.FluidClientInfo;
import voltaic.common.packet.types.server.PacketGaugeClickServer;
import voltaic.prefab.inventory.container.types.GenericContainerBlockEntity;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.utils.IComponentFluidHandler;
import voltaic.prefab.utilities.VoltaicTextUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.registers.VoltaicDataComponentTypes;

public class ScreenComponentFluidGauge extends AbstractScreenComponentGauge {
    public FluidTankSupplier fluidInfoHandler;

    public ScreenComponentFluidGauge(FluidTankSupplier fluidInfoHandler, int x, int y) {
	super(x, y);
	this.fluidInfoHandler = fluidInfoHandler;
    }

    @Override
    protected int getScaledLevel() {
	PropertyFluidTank tank = fluidInfoHandler.getTank();
	if (tank != null) {
	    if (tank.getFluidAmount() > 0 && tank.getCapacity() > 0)
		return tank.getFluidAmount() * (GaugeTextures.BACKGROUND_DEFAULT.textureHeight() - 2)
			/ tank.getCapacity();
	}

	return 0;
    }

    @Override
    protected Color applyColor() {
	PropertyFluidTank tank = fluidInfoHandler.getTank();
	if (tank != null) {
	    FluidStack fluidStack = tank.getFluid();
	    if (!fluidStack.isEmpty()) {
		// MC 26.1: tints come from the baked FluidModel's FluidTintSource now.
		return new Color(FluidClientInfo.getTintColor(fluidStack));
	    }
	}
	return Color.WHITE;
    }

    @Override
    protected Identifier getTexture() {
	PropertyFluidTank tank = fluidInfoHandler.getTank();
	if (tank != null) {
	    FluidStack fluidStack = tank.getFluid();
	    // MC 26.1: the texture id comes from the fluid type's own fields now.
	    return FluidClientInfo.getStillTexture(fluidStack.getFluid());
	}
	return texture.getLocation();
    }

    @Override
    protected List<? extends FormattedCharSequence> getTooltips() {
	List<FormattedCharSequence> tooltips = new ArrayList<>();
	PropertyFluidTank tank = fluidInfoHandler.getTank();
	if (tank != null) {
	    FluidStack fluidStack = tank.getFluid();
	    if (fluidStack.getAmount() > 0) {
		// NeoForge renamed FluidStack#getTranslationKey to #getDescriptionId in 21.5.
		tooltips.add(Component.translatable(fluidStack.getDescriptionId()).getVisualOrderText());
		tooltips.add(VoltaicTextUtils
			.ratio(ChatFormatter.formatFluidMilibuckets(tank.getFluidAmount()),
				ChatFormatter.formatFluidMilibuckets(tank.getCapacity()))
			.withStyle(ChatFormatting.GRAY).getVisualOrderText());
	    } else {
		tooltips.add(VoltaicTextUtils
			.ratio(Component.literal("0"), ChatFormatter.formatFluidMilibuckets(tank.getCapacity()))
			.withStyle(ChatFormatting.GRAY).getVisualOrderText());
	    }
	}
	return tooltips;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
	if (isActiveAndVisible() && isValidClick(event.button()) && isInClickRegion(event.x(), event.y())) {

	    onMouseClick(event.x(), event.y());

	    return true;
	}
	return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
	// 1.21.8: mirror mouseClicked's guards. Returning true for any left release (as
	// the
	// old code did) makes Screen dispatch swallow the event, so
	// AbstractContainerScreen
	// never resets its release/skip state and inventory slot clicks misbehave.
	if (isActiveAndVisible() && isValidClick(event.button()) && isInClickRegion(event.x(), event.y())) {
	    onMouseRelease(event.x(), event.y());
	    return true;
	}
	return false;
    }

    @Override
    public void onMouseClick(double mouseX, double mouseY) {
	PropertyFluidTank tank = fluidInfoHandler.getTank() instanceof PropertyFluidTank x ? x : null;
	if (tank == null)
	    return;

	GenericScreen<?> screen = (GenericScreen<?>) requireScreen();
	if (!(screen.getMenu() instanceof GenericContainerBlockEntity<?> menu))
	    return;
	GenericTile owner = (GenericTile) menu.getSafeHost().orElse(null);
	if (owner == null)
	    return;

	Minecraft minecraft = Minecraft.getInstance();
	Player player = minecraft.player;
	if (player == null)
	    return;

	ItemStack stack = menu.getCarried();
	if (stack.isEmpty() || stack.getOrDefault(VoltaicDataComponentTypes.HASCLICKEDONFLUIDGAUGE, false))
	    return;

	ResourceHandler<FluidResource> fluidCapability = ItemAccess.forStack(stack)
		.getCapability(Capabilities.Fluid.ITEM);
	if (fluidCapability == null)
	    return;

	// Pour the gauge tank's fluid into the carried container
	FluidStack drainedSourceFluid = tank.getFluid().copy();
	if (!drainedSourceFluid.isEmpty()) {
	    FluidResource resource = FluidResource.of(drainedSourceFluid);
	    int taken;
	    try (Transaction transaction = Transaction.openRoot()) {
		taken = fluidCapability.insert(resource, drainedSourceFluid.getAmount(), transaction);
		transaction.commit();
	    }

	    if (taken > 0) {
		try (Transaction transaction = Transaction.openRoot()) {
		    tank.extract(0, resource, taken, transaction);
		    transaction.commit();
		}
		minecraft.getSoundManager().play(
			SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BUCKET_FILL)));

		menu.setCarried(stack);

		PacketGaugeClickServer.<IComponentFluidHandler, PropertyFluidTank>sendClickToServer(owner,
			IComponentType.FluidHandler, false, tank, IComponentFluidHandler::getInputTanks,
			IComponentFluidHandler::getOutputTanks);

		stack.set(VoltaicDataComponentTypes.HASCLICKEDONFLUIDGAUGE, true);
		return;
	    }
	}

	// Otherwise take fluid from the carried container into the gauge tank
	for (int i = 0; i < fluidCapability.size(); i++) {
	    FluidResource containerFluid = fluidCapability.getResource(i);
	    if (containerFluid.isEmpty())
		continue;

	    try (Transaction transaction = Transaction.openRoot()) {
		int taken = tank.insert(0, containerFluid, fluidCapability.getAmountAsInt(i), transaction);
		if (taken <= 0)
		    continue;
		fluidCapability.extract(i, containerFluid, taken, transaction);
		transaction.commit();
	    }

	    minecraft.getSoundManager().play(
		    SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BUCKET_EMPTY)));

	    menu.setCarried(stack);

	    PacketGaugeClickServer.<IComponentFluidHandler, PropertyFluidTank>sendClickToServer(owner,
		    IComponentType.FluidHandler, false, tank, IComponentFluidHandler::getInputTanks,
		    IComponentFluidHandler::getOutputTanks);

	    stack.set(VoltaicDataComponentTypes.HASCLICKEDONFLUIDGAUGE, true);
	    return;
	}
    }
}
