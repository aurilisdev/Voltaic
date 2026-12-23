package voltaic.prefab.screen.component.utils;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationTrigger;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import voltaic.api.screen.IScreenWrapper;

/**
 * 
 * A modified variant of AbstractWidget aligning it more with the system
 * Electrodynamics uses as AbstractWidget has several issues
 * 
 * @author skip999
 *
 *         Original Author : AurilisDev
 *
 */
public abstract class AbstractScreenComponent implements GuiEventListener, Renderable, NarratableEntry {

    public int xLocation;
    public int yLocation;

    public int width;
    public int height;

    private boolean isVisible = true;
    private boolean isActive = true;

    private boolean isHovered = false;
    private boolean isFocused = false;

    public @Nullable IScreenWrapper gui;

    protected IScreenWrapper requireScreen() {
	IScreenWrapper gui = this.gui;
	if (gui == null)
	    throw new IllegalStateException("Screen component has not been attached to a screen");
	return gui;
    }

    public AbstractScreenComponent(int x, int y, int width, int height) {
	xLocation = x;
	yLocation = y;

	this.width = width;
	this.height = height;
    }

    /*
     * By separating the GUI definition from the constructor, it allows us to define
     * screen components that can be attached to a screen at a later point. This is
     * especially useful in GUIs that have components that do not change and thus
     * can be made static to improve efficiency
     * 
     * Granted, the downside is you need to remember to set the owner screen
     */
    public AbstractScreenComponent setScreen(IScreenWrapper gui) {
	this.gui = gui;
	return this;
    }

    // MC 26.4: Renderable#extractRenderState shed its mouse/partialTick parameters;
    // the cursor position now travels on the GuiGraphicsExtractor itself.
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
	if (isVisible()) {
	    int mouseX = graphics.mouseX();
	    int mouseY = graphics.mouseY();
	    setHovered(isMouseOver(mouseX, mouseY));
	    int guiWidth = (int) requireScreen().getGuiWidth();
	    int guiHeight = (int) requireScreen().getGuiHeight();
	    renderBackground(graphics, mouseX - guiWidth, mouseY - guiHeight, guiWidth, guiHeight);
	}

    }

    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {

    }

    public void renderForeground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {

    }

    public void renderBoundedText(GuiGraphicsExtractor graphics, Component text, int x, int y, int color,
	    int maxLength) {
	int length = requireScreen().getFontRenderer().width(text);

	if (length <= maxLength) {
	    graphics.text(requireScreen().getFontRenderer(), text, x, y, color);
	} else {
	    float scale = (float) maxLength / length;
	    float reverse = 1 / scale;
	    float yAdd = 4 - scale * 8 / 2F;

	    graphics.pose().pushMatrix();

	    graphics.pose().scale(scale, scale);

	    graphics.text(requireScreen().getFontRenderer(), text, (int) (x * reverse), (int) (y * reverse + yAdd),
		    color);

	    graphics.pose().popMatrix();
	}
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
	return isPointInRegion(xLocation, yLocation, mouseX - requireScreen().getGuiWidth(),
		mouseY - requireScreen().getGuiHeight(), width, height);
    }

    public Rect2i getClickArea() {
	return new Rect2i(xLocation + (int) requireScreen().getGuiWidth(),
		yLocation + (int) requireScreen().getGuiHeight(), width, height);
    }

    /*
     * @Override public boolean mouseClicked(double mouseX, double mouseY, int
     * button) { if (isActiveAndVisible() && isValidClick(button) &&
     * isInClickRegion(mouseX, mouseY)) {
     * 
     * onMouseClick(mouseX, mouseY);
     * 
     * return true; } return false; }
     * 
     * @Override public boolean mouseReleased(double mouseX, double mouseY, int
     * button) { if (isValidClick(button)) { onMouseRelease(mouseX, mouseY); return
     * true; } else { return false; } }
     * 
     * @Override public boolean mouseDragged(double mouseX, double mouseY, int
     * button, double dragX, double dragY) { if (isValidClick(button)) {
     * onMouseDrag(mouseX, mouseY, dragX, dragY); return true; } else { return
     * false; } }
     * 
     * @Override public boolean mouseScrolled(double mouseX, double mouseY, double
     * delta) { if(isActiveAndVisible()) { onMouseScroll(mouseX, mouseY, delta);
     * return true; } else { return false; } }
     * 
     */
    public boolean isInClickRegion(double mouseX, double mouseY) {
	return isMouseOver(mouseX, mouseY);
    }

    protected boolean isPointInRegion(int x, int y, double xAxis, double yAxis, int width, int height) {
	return xAxis >= x && xAxis <= x + width - 1 && yAxis >= y && yAxis <= y + height - 1;
    }

    public void preOnMouseClick(double mouseX, double mouseY, int button) {

    }

    /*
     * You must return true on mouseClicked() to use
     */
    public void onMouseClick(double mouseX, double mouseY) {

    }

    /*
     * You must return true on mouseReleased() to use
     */
    public void onMouseRelease(double mouseX, double mouseY) {

    }

    /*
     * You must return true on mouseDragged() to use
     */
    public void onMouseDrag(double mouseX, double mouseY, double dragX, double dragY) {

    }

    /*
     * You must return true on mouseScrolled() to use
     */
    public void onMouseScroll(double mouseX, double mouseY, double delta) {

    }

    public boolean isValidClick(int button) {
	// 26.4 renumbered mouse buttons away from the GLFW constants: left is now 1
	// (see MouseButtonInfo#isLeftMouse), middle 2, right 3. The old left == 0
	// comparison made every component ignore real clicks.
	return button == 1;
    }

    public void setVisible(boolean isVisible) {
	this.isVisible = isVisible;
    }

    public boolean isVisible() {
	return isVisible;
    }

    public void setActive(boolean isActive) {
	this.isActive = isActive;
    }

    @Override
    public boolean isActive() {
	return isActive;
    }

    public void setHovered(boolean isHovered) {
	this.isHovered = isHovered;
    }

    public boolean isHovered() {
	return isHovered;
    }

    @Override
    public void setFocused(boolean isFocused) {
	this.isFocused = isFocused;
	onFocusChanged(isFocused);
    }

    @Override
    public boolean isFocused() {
	return isFocused;
    }

    public void onFocusChanged(boolean isFocused) {

    }

    public boolean isHoveredOrFocused() {
	return isHovered() || isFocused();
    }

    public boolean isActiveAndVisible() {
	return isActive() && isVisible();
    }

    // MC 26.4: narration priority is trigger-aware now; delegate to the vanilla
    // helper
    // (a MOUSE trigger without hover resolves to NONE).
    @Override
    public NarrationPriority narrationPriority(NarrationTrigger narrationTrigger) {
	return NarratableEntry.NarrationPriority.of(isFocused(), isHovered(), narrationTrigger);
    }

    @Override
    @Nullable
    public ComponentPath nextFocusPath(FocusNavigationEvent pEvent) {
	if (isActive() && isVisible())
	    return !isFocused() ? ComponentPath.leaf(this) : null;
	return null;
    }

    @Override
    public void updateNarration(NarrationElementOutput pNarrationElementOutput) {

    }

    public static interface OnTooltip {

	public void onTooltip(GuiGraphicsExtractor graphics, AbstractScreenComponent component, int xAxis, int yAxis);

    }

}