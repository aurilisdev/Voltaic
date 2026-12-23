package voltaic.prefab.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import voltaic.Voltaic;
import voltaic.api.screen.IScreenWrapper;
import voltaic.api.screen.component.ISlotTexture;
import voltaic.prefab.inventory.container.GenericContainer;
import voltaic.prefab.screen.component.editbox.ScreenComponentEditBox;
import voltaic.prefab.screen.component.types.ScreenComponentSimpleLabel;
import voltaic.prefab.screen.component.types.ScreenComponentSlot;
import voltaic.prefab.screen.component.types.ScreenComponentSlot.IconType;
import voltaic.prefab.screen.component.types.ScreenComponentSlot.SlotType;
import voltaic.prefab.screen.component.utils.AbstractScreenComponent;
import voltaic.prefab.screen.component.utils.SlotTextureProvider;
import voltaic.prefab.utilities.math.Color;

public class GenericScreen<T extends GenericContainer> extends AbstractContainerScreen<T> implements IScreenWrapper {

    protected Identifier defaultResource = Voltaic.rl("textures/screen/component/base.png");
    private final List<AbstractScreenComponent> components = new ArrayList<>();
    public List<ScreenComponentSlot> slots = new ArrayList<>();
    private final List<ScreenComponentEditBox> editBoxes = new ArrayList<>();
    protected int playerInvOffset = 0;

    // Ability to manipulate labels

    public @Nullable ScreenComponentSimpleLabel guiTitle;
    public @Nullable ScreenComponentSimpleLabel playerInvLabel;

    public GenericScreen(T container, Inventory inv, Component title) {
	super(container, inv, title);
	initializeComponents();
    }

    // MC 26.1: imageWidth/imageHeight are final constructor parameters of
    // AbstractContainerScreen, so screens that grew the panel after construction
    // must pass the resulting size instead of assigning the fields.
    protected GenericScreen(T container, Inventory inv, Component title, int imageWidth, int imageHeight) {
	super(container, inv, title, imageWidth, imageHeight);
	initializeComponents();
    }

    protected void initializeComponents() {
	for (Slot slot : menu.slots) {
	    ScreenComponentSlot component = createScreenSlot(slot);
	    addComponent(component);
	    slots.add(component);
	}
	addComponent(guiTitle = new ScreenComponentSimpleLabel(titleLabelX, titleLabelY, 10, Color.TEXT_GRAY, title));
	addComponent(playerInvLabel = new ScreenComponentSimpleLabel(inventoryLabelX, inventoryLabelY, 10,
		Color.TEXT_GRAY, playerInventoryTitle));
    }

    protected ScreenComponentSlot createScreenSlot(Slot slot) {
	if (slot instanceof SlotTextureProvider provider) {
	    ISlotTexture texture = provider.getSlotType();
	    return new ScreenComponentSlot(slot, texture, provider.getIconType(), slot.x + texture.xOffset(),
		    slot.y + texture.yOffset());
	}
	return new ScreenComponentSlot(slot, SlotType.NORMAL, IconType.NONE, slot.x + SlotType.NORMAL.xOffset(),
		slot.y + SlotType.NORMAL.yOffset());
    }

    @Override
    protected void containerTick() {
	super.containerTick();
	for (ScreenComponentEditBox box : editBoxes) {
	    box.tick();
	}
    }

    @Override
    protected void init() {
	super.init();
	ScreenComponentSimpleLabel pGuiTitle = guiTitle;
	if (pGuiTitle != null) {
	    pGuiTitle.xLocation = titleLabelX;
	    pGuiTitle.yLocation = titleLabelY;
	}
	ScreenComponentSimpleLabel pPlayerInvLabel = playerInvLabel;
	if (pPlayerInvLabel != null) {
	    pPlayerInvLabel.xLocation = inventoryLabelX;
	    pPlayerInvLabel.yLocation = inventoryLabelY;
	}
	for (AbstractScreenComponent component : components) {
	    if (component instanceof ScreenComponentSlot) {
		// Slot decorations still render and show tooltips; the menu slot owns the
		// click. MC 26.4 removed addRenderableOnly; the renderables list is public,
		// so decorating without becoming a focus/mouse child is a direct add.
		renderables.add(component);
	    } else {
		addRenderableWidget(component);
	    }
	}
    }

    // MC 26.1: Screen#render split into the final
    // extractRenderStateWithTooltipAndSubtitles
    // wrapper (background + deferred tooltips) and
    // AbstractContainerScreen#extractRenderState
    // (contents + carried items + slot tooltip), so the old
    // render/renderBackground/
    // renderTooltip re-chaining is handled by the base classes now.

    /**
     * MC 26.1 removed the renderBg hook; the decorative panel blit moves into
     * extractContents, drawn before the vanilla label/slot pass that super
     * provides.
     */
    // MC 26.4: extractContents/extractLabels lost their mouse parameters; the
    // cursor
    // travels on the GuiGraphicsExtractor.
    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
	renderScreenBackground(graphics);
	super.extractContents(graphics);
    }

    /** Ported from the old renderBg hook; override to replace the panel art. */
    protected void renderScreenBackground(GuiGraphicsExtractor graphics) {
	int guiWidth = (int) getGuiWidth();
	int guiHeight = (int) getGuiHeight();

	int y = guiHeight;

	graphics.blit(GuiPipeline.TEXTURED, defaultResource, guiWidth, y, 0, 0, 176, 4, 176, 18);

	y += 4;

	int wholeHeight = (imageHeight - 8) / 10;
	int remainder = (imageHeight - 8) % 10;

	for (int i = 0; i < wholeHeight; i++) {
	    graphics.blit(GuiPipeline.TEXTURED, defaultResource, guiWidth, y, 0, 4, 176, 10, 176, 18);
	    y += 10;
	}

	graphics.blit(GuiPipeline.TEXTURED, defaultResource, guiWidth, y, 0, 4, 176, remainder, 176, 18);
	y += remainder;

	graphics.blit(GuiPipeline.TEXTURED, defaultResource, guiWidth, y, 0, 14, 176, 4, 176, 18);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
	// super.extractLabels(graphics);
	int guiWidth = (int) getGuiWidth();
	int guiHeight = (int) getGuiHeight();
	int xAxis = graphics.mouseX() - guiWidth;
	int yAxis = graphics.mouseY() - guiHeight;
	for (AbstractScreenComponent component : components) {
	    component.renderForeground(graphics, xAxis, yAxis, guiWidth, guiHeight);
	}
    }

    @Override
    public Optional<GuiEventListener> getChildAt(double mouseX, double mouseY) {
	for (GuiEventListener child : children()) {
	    if (child instanceof AbstractScreenComponent component && !component.isActiveAndVisible()) {
		continue;
	    }
	    if (child != null && child.isMouseOver(mouseX, mouseY)) {
		// In 1.21.8 a child hit blocks the slot press even when the child returns
		// false.
		// Overlay panels that replace slots must deactivate those slots while open.
		for (Slot slot : menu.slots) {
		    if (slot.isActive() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
			return Optional.empty();
		    }
		}
		return Optional.of(child);
	    }
	}
	return Optional.empty();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {

	for (AbstractScreenComponent component : components) {
	    component.preOnMouseClick(event.x(), event.y(), event.button());
	}

	return super.mouseClicked(event, doubleClick);
    }

    @Override
    public Font getFontRenderer() {
	return Minecraft.getInstance().font;
    }

    @Override
    public void resize(int pWidth, int pHeight) {
	List<String> strings = new ArrayList<>();
	List<ScreenComponentEditBox> boxes = new ArrayList<>(editBoxes);
	for (ScreenComponentEditBox box : boxes) {
	    strings.add(box.getValue());
	}
	super.resize(pWidth, pHeight);
	for (int i = 0; i < boxes.size(); i++) {
	    boxes.get(i).setValue(strings.get(i));
	}
    }

    @Override
    public double getGuiWidth() {
	return (width - imageWidth) / 2.0;
    }

    @Override
    public double getGuiHeight() {
	return (height - imageHeight) / 2.0;
    }

    public double getXAxis(double mouseX) {
	return mouseX - getGuiWidth();
    }

    public double getYAxis(double mouseY) {
	return mouseY - getGuiHeight();
    }

    public AbstractScreenComponent addComponent(AbstractScreenComponent component) {
	components.add(component);
	component.setScreen(this);
	return component;
    }

    public List<AbstractScreenComponent> getComponents() {
	return components;
    }

    public void addEditBox(ScreenComponentEditBox box) {
	editBoxes.add(box);
	addComponent(box);
    }

}