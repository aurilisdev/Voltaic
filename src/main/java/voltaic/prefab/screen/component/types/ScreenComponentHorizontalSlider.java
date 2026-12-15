package voltaic.prefab.screen.component.types;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import voltaic.Voltaic;
import voltaic.api.screen.ITexture;
import voltaic.prefab.screen.component.ScreenComponentGeneric;

public class ScreenComponentHorizontalSlider extends ScreenComponentGeneric {
    private int sliderXOffset = 0;
    private boolean active = false;

    private boolean isHeld = false;

    private @Nullable Consumer<Integer> sliderDragConsumer;
    private @Nullable Consumer<Integer> sliderClickConsumer;

    public ScreenComponentHorizontalSlider(int x, int y, int width) {
	super(x, y, Math.max(width, 30), 14);
    }

    public ScreenComponentHorizontalSlider setDragConsumer(Consumer<Integer> responder) {
	sliderDragConsumer = responder;
	return this;
    }

    public ScreenComponentHorizontalSlider setClickConsumer(Consumer<Integer> responder) {
	sliderClickConsumer = responder;
	return this;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
	if (isValidClick(event.button())) {
	    onMouseDrag(event.x(), event.y(), dragX, dragY);
	    return true;
	}
	return false;
    }

    @Override
    public void onMouseDrag(double mouseX, double mouseY, double dragX, double dragY) {
	isHeld = true;
	if (sliderDragConsumer != null) {
	    sliderDragConsumer.accept((int) (mouseX - requireScreen().getGuiWidth()));
	}
	super.onMouseDrag(mouseX, mouseY, dragX, dragY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
	if (!isHeld && isPointInSlider(xLocation, yLocation, event.x() - requireScreen().getGuiWidth(),
		event.y() - requireScreen().getGuiHeight(), width, height) && sliderClickConsumer != null) {
	    sliderClickConsumer.accept((int) (event.x() - requireScreen().getGuiWidth()));
	}
	return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
	isHeld = false;
	return super.mouseReleased(event);
    }

    @Override
    protected boolean isPointInRegion(int x, int y, double xAxis, double yAxis, int width, int height) {
	return xAxis >= x + sliderXOffset + 2 && xAxis <= x + 2 + sliderXOffset + 15 && yAxis >= y
		&& yAxis <= y + height - 1;
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	// 1.21.4: blit takes (x, y, u, v, width, height, regionWidth, regionHeight,
	// textureWidth, textureHeight) - u/v before the sizes.
	ITexture bg = ScreenComponentHorizontalSlider.HorizontalSliderTextures.SLIDER_BACKGROUND;
	graphics.blit(RenderPipelines.GUI_TEXTURED, bg.getLocation(), guiWidth + xLocation - 1, guiHeight + yLocation,
		bg.textureU(), bg.textureV(), 1, height, 1, bg.textureHeight(), bg.imageWidth(), bg.imageHeight());

	int permutations = (int) ((width - 2) / 28.0D);
	int remainder = width - permutations * 28 - 2;
	for (int i = 0; i < permutations; i++) {
	    graphics.blit(RenderPipelines.GUI_TEXTURED, bg.getLocation(), guiWidth + xLocation + i * 28,
		    guiHeight + yLocation, bg.textureU() + 1, bg.textureV(), 28, height, 28, bg.textureHeight(),
		    bg.imageWidth(), bg.imageHeight());
	}
	graphics.blit(RenderPipelines.GUI_TEXTURED, bg.getLocation(), guiWidth + xLocation + 28 * permutations,
		guiHeight + yLocation, bg.textureU() + 1, bg.textureV(), remainder, height, remainder,
		bg.textureHeight(), bg.imageWidth(), bg.imageHeight());
	graphics.blit(RenderPipelines.GUI_TEXTURED, bg.getLocation(), guiWidth + xLocation + width - 2,
		guiHeight + yLocation, bg.textureU() + 29, bg.textureV(), 1, height, 1, bg.textureHeight(),
		bg.imageWidth(), bg.imageHeight());

	ITexture slider;
	if (active) {
	    slider = ScreenComponentHorizontalSlider.HorizontalSliderTextures.SLIDER_ACTIVE;
	} else {
	    slider = ScreenComponentHorizontalSlider.HorizontalSliderTextures.SLIDER_INACTIVE;
	}
	graphics.blit(RenderPipelines.GUI_TEXTURED, slider.getLocation(), guiWidth + xLocation + sliderXOffset,
		guiHeight + yLocation + 1, slider.textureU(), slider.textureV(), slider.textureWidth(),
		slider.textureHeight(), slider.textureWidth(), slider.textureHeight(), slider.imageWidth(),
		slider.imageHeight());
    }

    public void updateActive(boolean active) {
	this.active = active;
    }

    public void setSliderXOffset(int offset) {
	sliderXOffset = Math.min(offset, width - 2 - 15);
    }

    protected boolean isPointInSlider(int x, int y, double xAxis, double yAxis, int width, int height) {
	return xAxis >= x && xAxis <= x + width - 1 && yAxis >= y && yAxis <= y + height - 1;
    }

    public boolean isSliderActive() {
	return active;
    }

    public boolean isSliderHeld() {
	return isHeld;
    }

    public static enum HorizontalSliderTextures implements ITexture {
	SLIDER_BACKGROUND(30, 14, 0, 0, 30, 14,
		Voltaic.rl("textures/screen/component/horizontalslider/horizontal_slider_bg.png")),
	SLIDER_ACTIVE(15, 12, 0, 0, 15, 12,
		Voltaic.rl("textures/screen/component/horizontalslider/horizontal_slider_active.png")),
	SLIDER_INACTIVE(15, 12, 0, 0, 15, 12,
		Voltaic.rl("textures/screen/component/horizontalslider/horizontal_slider_inactive.png"));

	private final int textureWidth;
	private final int textureHeight;
	private final int textureU;
	private final int textureV;
	private final int imageWidth;
	private final int imageHeight;
	private final Identifier loc;

	private HorizontalSliderTextures(int textureWidth, int textureHeight, int textureU, int textureV,
		int imageWidth, int imageHeight, Identifier loc) {
	    this.textureWidth = textureWidth;
	    this.textureHeight = textureHeight;
	    this.textureU = textureU;
	    this.textureV = textureV;
	    this.imageWidth = imageWidth;
	    this.imageHeight = imageHeight;
	    this.loc = loc;
	}

	@Override
	public Identifier getLocation() {
	    return loc;
	}

	@Override
	public int imageHeight() {
	    return imageHeight;
	}

	@Override
	public int imageWidth() {
	    return imageWidth;
	}

	@Override
	public int textureHeight() {
	    return textureHeight;
	}

	@Override
	public int textureU() {
	    return textureU;
	}

	@Override
	public int textureV() {
	    return textureV;
	}

	@Override
	public int textureWidth() {
	    return textureWidth;
	}

    }
}
