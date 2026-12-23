package voltaic.prefab.screen.component.types;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.common.packet.types.server.PacketGaugeClickServer;
import voltaic.prefab.inventory.container.types.GenericContainerBlockEntity;
import voltaic.prefab.properties.variant.SingleProperty;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.ScreenComponentGeneric;
import voltaic.prefab.screen.component.types.ScreenComponentSlot.IconType;
import voltaic.prefab.tile.GenericTile;

public class ScreenComponentCondensedFluid extends ScreenComponentGeneric {

    private final Supplier<@Nullable SingleProperty<FluidStack>> fluidPropertySupplier;

    public ScreenComponentCondensedFluid(Supplier<@Nullable SingleProperty<FluidStack>> fluidStackSupplier, int x,
	    int y) {
	super(IconType.FLUID_DARK, x, y);
	fluidPropertySupplier = fluidStackSupplier;
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	super.renderBackground(graphics, xAxis, yAxis, guiWidth, guiHeight);

	SingleProperty<FluidStack> fluidProperty = fluidPropertySupplier.get();
	if (fluidProperty == null || fluidProperty.getValue().isEmpty())
	    return;

	IconType fluidFull = IconType.FLUID_BLUE;
	graphics.blit(GuiPipeline.TEXTURED, fluidFull.getLocation(), guiWidth + xLocation + 1,
		guiHeight + yLocation + 1, fluidFull.textureU(), fluidFull.textureV(), fluidFull.textureWidth(),
		fluidFull.textureHeight(), fluidFull.imageWidth(), fluidFull.imageHeight());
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
	// 1.21.8: mirror mouseClicked's guards so a release outside this component is
	// not
	// swallowed (an unguarded return true blocks AbstractContainerScreen's slot
	// handling
	// for releases meant for inventory slots).
	if (isActiveAndVisible() && isValidClick(event.button()) && isInClickRegion(event.x(), event.y())) {
	    onMouseRelease(event.x(), event.y());
	    return true;
	}
	return false;
    }

    @Override
    public void onMouseClick(double mouseX, double mouseY) {
	SingleProperty<FluidStack> property = fluidPropertySupplier.get();
	if (property == null || property.getValue().isEmpty())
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
	ResourceHandler<FluidResource> fluidAccess = stack.isEmpty() ? null
		: ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM);
	if (fluidAccess == null)
	    return;

	FluidStack fluid = property.getValue();
	int taken;
	try (Transaction transaction = Transaction.openRoot()) {
	    taken = fluidAccess.insert(0, FluidResource.of(fluid), fluid.getAmount(), transaction);
	    transaction.commit();
	}
	if (taken <= 0)
	    return;

	fluid.shrink(taken);
	minecraft.getSoundManager()
		.play(SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BUCKET_FILL)));

	menu.setCarried(stack);

	ClientPacketDistributor.sendToServer(
		new PacketGaugeClickServer(owner.getBlockPos(), false, false, PacketGaugeClickServer.CONDENSED_INDEX));
    }

}
