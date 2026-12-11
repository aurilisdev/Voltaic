package voltaic.prefab.screen.component.types.wrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import voltaic.prefab.inventory.container.slot.item.SlotGeneric;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.button.ScreenComponentButton;
import voltaic.prefab.screen.component.types.ScreenComponentInventoryIO;
import voltaic.prefab.screen.component.types.ScreenComponentSimpleLabel;
import voltaic.prefab.screen.component.types.ScreenComponentSlot;
import voltaic.prefab.screen.component.types.guitab.ScreenComponentGuiTab;
import voltaic.prefab.utilities.VoltaicTextUtils;
import voltaic.prefab.utilities.math.Color;

public class WrapperInventoryIO {

    private final ScreenComponentInventoryIO[] ioArr = new ScreenComponentInventoryIO[6];
    private final ScreenComponentSimpleLabel label;
    private final GenericScreen<?> screen;
    private final BiFunction<SlotGeneric, Integer, Color> defaultColorSupplier;
    public ScreenComponentButton<?> button;

    private Consumer<Boolean> additionalToHide = show -> {};

    public WrapperInventoryIO(GenericScreen<?> screen, int tabX, int tabY, int slotStartX, int slotStartY, int labelX,
	    int labelY) {
	this(screen, tabX, tabY, slotStartX, slotStartY, labelX, labelY, (slot, index) -> Color.WHITE);
    }

    public WrapperInventoryIO(GenericScreen<?> genericScreen, int tabX, int tabY, int slotStartX, int slotStartY,
	    int labelX, int labelY, BiFunction<SlotGeneric, Integer, Color> defaultColorSupplier) {
	screen = genericScreen;
	this.defaultColorSupplier = defaultColorSupplier;
	screen.addComponent(button = (ScreenComponentButton<?>) new ScreenComponentButton<>(
		ScreenComponentGuiTab.GuiInfoTabTextures.REGULAR, tabX, tabY).setOnPress(button -> {
		    button.isPressed = !button.isPressed;
		    ScreenComponentSimpleLabel playerInvLabel = screen.playerInvLabel;
		    if (button.isPressed) {
			additionalToHide.accept(false);
			if (playerInvLabel != null)
			    playerInvLabel.setVisible(false);
			setColoredSlots();
			updateVisibility(true);
		    } else {
			additionalToHide.accept(true);
			if (playerInvLabel != null)
			    playerInvLabel.setVisible(true);
			resetSlots();
			updateVisibility(false);
		    }
		}).onTooltip((graphics, but, xAxis, yAxis) -> {
		    ScreenComponentButton<?> button = (ScreenComponentButton<?>) but;
		    List<Component> tooltips = new ArrayList<>();
		    tooltips.add(VoltaicTextUtils.tooltip("inventoryio").withStyle(ChatFormatting.DARK_GRAY));
		    if (!button.isPressed) {
			tooltips.add(VoltaicTextUtils.tooltip("inventoryio.presstoshow")
				.withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		    } else {
			tooltips.add(VoltaicTextUtils.tooltip("inventoryio.presstohide")
				.withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
		    }
		    graphics.setComponentTooltipForNextFrame(screen.getFontRenderer(), tooltips, xAxis, yAxis);

		}).setIcon(ScreenComponentSlot.IconType.INVENTORY_IO));

	screen.addComponent(label = new ScreenComponentSimpleLabel(labelX, labelY, 10, Color.TEXT_GRAY,
		VoltaicTextUtils.tooltip("inventoryio.slotmap")));
	label.setVisible(false);

	screen.addComponent(ioArr[0] = new ScreenComponentInventoryIO(slotStartX, slotStartY + 1, Direction.UP));
	screen.addComponent(ioArr[1] = new ScreenComponentInventoryIO(slotStartX, slotStartY + 26, Direction.NORTH));
	screen.addComponent(
		ioArr[2] = new ScreenComponentInventoryIO(slotStartX, slotStartY + 26 * 2 - 1, Direction.DOWN));
	screen.addComponent(
		ioArr[3] = new ScreenComponentInventoryIO(slotStartX - 25, slotStartY + 26, Direction.EAST));
	screen.addComponent(
		ioArr[4] = new ScreenComponentInventoryIO(slotStartX + 25, slotStartY + 26, Direction.WEST));
	screen.addComponent(
		ioArr[5] = new ScreenComponentInventoryIO(slotStartX + 25, slotStartY + 26 * 2 - 1, Direction.SOUTH));

	for (ScreenComponentInventoryIO io : ioArr) {
	    io.setVisible(false);
	}
    }

    public WrapperInventoryIO hideAdditional(Consumer<Boolean> additionalToHide) {
	this.additionalToHide = additionalToHide;
	return this;
    }

    public void updateVisibility(boolean show) {
	for (ScreenComponentInventoryIO io : ioArr) {
	    io.setVisible(show);
	}
	label.setVisible(show);
    }

    public void setColoredSlots() {
	for (int i = screen.getMenu().getAdditionalSlotCount(); i < screen.getMenu().slots.size(); i++) {
	    ((SlotGeneric) screen.getMenu().slots.get(i)).setActive(false);
	}

	for (int i = 0; i < screen.getMenu().getAdditionalSlotCount(); i++) {
	    SlotGeneric generic = (SlotGeneric) screen.getMenu().slots.get(i);
	    Color color = generic.ioColor;
	    if (color == null) {
		continue;
	    }

	    screen.slots.get(i).setColor(color);

	}
    }

    public void resetSlots() {
	for (int i = screen.getMenu().getAdditionalSlotCount(); i < screen.getMenu().slots.size(); i++) {
	    ((SlotGeneric) screen.getMenu().slots.get(i)).setActive(true);
	}

	for (int i = 0; i < screen.getMenu().getAdditionalSlotCount(); i++) {
	    SlotGeneric generic = (SlotGeneric) screen.getMenu().slots.get(i);
	    if (generic.ioColor == null) {
		continue;
	    }
	    screen.slots.get(i).setColor(defaultColorSupplier.apply(generic, i));
	}
    }

}
