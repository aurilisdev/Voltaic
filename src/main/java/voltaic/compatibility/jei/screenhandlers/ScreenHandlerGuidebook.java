package voltaic.compatibility.jei.screenhandlers;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import voltaic.api.gas.GasStack;
import voltaic.client.guidebook.ScreenGuidebook;
import voltaic.client.guidebook.utils.components.Page;
import voltaic.client.guidebook.utils.components.Page.GraphicWrapper;
import voltaic.client.guidebook.utils.components.Page.TextWrapper;
import voltaic.client.guidebook.utils.pagedata.graphics.AbstractGraphicWrapper;
import voltaic.client.guidebook.utils.pagedata.graphics.AbstractGraphicWrapper.GraphicTextDescriptor;
import voltaic.compatibility.jei.screenhandlers.clickableingredients.ClickableFluidIngredient;
import voltaic.compatibility.jei.screenhandlers.clickableingredients.ClickableGasIngredient;
import voltaic.compatibility.jei.screenhandlers.clickableingredients.ClickableItemIngredient;

public class ScreenHandlerGuidebook implements IGuiContainerHandler<ScreenGuidebook> {

    @Override
    public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory,
	    @SuppressWarnings("null")     ScreenGuidebook screen, double mouseX, double mouseY) {

	int refX = screen.getXRef();
	int refY = screen.getYRef();

	int guiWidth = (int) screen.getGuiWidth();
	int guiHeight = (int) screen.getGuiHeight();

	int xAxis = (int) (mouseX - guiWidth);
	int yAxis = (int) (mouseY - guiHeight);

	Optional<IClickableIngredient<?>> returned = getJeiLookup(ScreenGuidebook.LEFT_X_SHIFT, (int) mouseX,
		(int) mouseY, refX, refY, xAxis, yAxis, guiWidth, guiHeight, screen.getCurrentPage(), screen);
	if (returned.isPresent())
	    return returned;
	return getJeiLookup(ScreenGuidebook.RIGHT_X_SHIFT - 8, (int) mouseX, (int) mouseY, refX, refY, xAxis, yAxis,
		guiWidth, guiHeight, screen.getNextPage(), screen);
    }

    private static Optional<IClickableIngredient<?>> getJeiLookup(int xPageShift, int mouseX, int mouseY, int refX,
	    int refY, int xAxis, int yAxis, int guiWidth, int guiHeight, Page page, ScreenGuidebook screen) {

	int textWidth = 0;
	int xShift = 0;

	int x = 0;
	int y = 0;

	for (TextWrapper text : page.keyPressText) {

	    textWidth = screen.getFontRenderer().width(text.characters());

	    if (text.centered()) {
		xShift = (ScreenGuidebook.TEXT_WIDTH - textWidth) / 2;

	    }

	    x = refX + xShift + xPageShift + text.x();
	    y = refY + text.y();

	    if (screen.isPointInRegionText(x, y, xAxis, yAxis, textWidth, ScreenGuidebook.LINE_HEIGHT))
		return handleLookup(Objects.requireNonNull(text.onKeyPress()).getJeiLookup(),
			new Rect2i(x, y, textWidth, ScreenGuidebook.LINE_HEIGHT));

	}

	for (GraphicWrapper wrapper : page.keyPressGraphics) {

	    AbstractGraphicWrapper<?> image = wrapper.graphic();

	    x = guiWidth + wrapper.x() + image.lookupXOffset + xPageShift;
	    y = guiHeight + wrapper.y() + image.lookupYOffset - image.descriptorTopOffset;

	    if (screen.isPointInRegionGraphic(mouseX, mouseY, x, y, image.width, image.height))
		return handleLookup(Objects.requireNonNull(wrapper.onKeyPress()).getJeiLookup(),
			new Rect2i(x, y, image.width, image.height));

	    for (GraphicTextDescriptor descriptor : image.descriptors) {

		x = refX + wrapper.x() + descriptor.xOffsetFromImage + xPageShift;
		y = refY + wrapper.y() + descriptor.yOffsetFromImage;

		if (descriptor.onKeyPress != null && screen.isPointInRegionText(x, y, xAxis, yAxis,
			screen.getFontRenderer().width(descriptor.text), ScreenGuidebook.LINE_HEIGHT))
		    return handleLookup(Objects.requireNonNull(descriptor.onKeyPress).getJeiLookup(), new Rect2i(x, y,
			    screen.getFontRenderer().width(descriptor.text), ScreenGuidebook.LINE_HEIGHT));

	    }

	}
	return Optional.empty();
    }

    private static Optional<IClickableIngredient<?>> handleLookup(@Nullable Object lookup, Rect2i area) {
	if (lookup instanceof ItemStack stack)
	    return Optional.of(new ClickableItemIngredient(area, stack));
	if (lookup instanceof FluidStack stack)
	    return Optional.of(new ClickableFluidIngredient(area, stack));
	if (lookup instanceof GasStack stack)
	    return Optional.of(new ClickableGasIngredient(area, stack));
	return Optional.empty();
    }

    @Override
    public List<Rect2i> getGuiExtraAreas(@SuppressWarnings("null")     ScreenGuidebook screen) {

	Rect2i area = new Rect2i(screen.getLeftPos() + ScreenGuidebook.LEFT_X_SHIFT, screen.getTopPos(),
		ScreenGuidebook.OLD_TEXTURE_WIDTH + ScreenGuidebook.RIGHT_TEXTURE_WIDTH,
		ScreenGuidebook.LEFT_TEXTURE_HEIGHT);

	// Rect2i area1 = new Rect2i(((int) (screen.getGuiLeft() +
	// screen.getGuiWidth())), screen.getGuiTop(), ((int)
	// (ScreenGuidebook.LEFT_X_SHIFT + ScreenGuidebook.LEFT_TEXTURE_WIDTH +
	// ScreenGuidebook.RIGHT_TEXTURE_WIDTH - screen.getGuiHeight())),
	// ScreenGuidebook.LEFT_TEXTURE_HEIGHT);
	// Rect2i area2 = new Rect2i(screen.getGuiLeft() + ScreenGuidebook.LEFT_X_SHIFT,
	// screen.getGuiTop(), -ScreenGuidebook.LEFT_X_SHIFT,
	// ScreenGuidebook.LEFT_TEXTURE_HEIGHT);
	return Arrays.asList(area);
    }

}
