package voltaic.prefab.screen.component.types;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import voltaic.Voltaic;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.api.screen.ITexture;
import voltaic.api.screen.component.TextPropertySupplier;
import voltaic.prefab.screen.component.utils.AbstractScreenComponentInfo;

public class ScreenComponentCountdown extends AbstractScreenComponentInfo {

    private final DoubleSupplier progressInfoHandler;
    private final @Nullable TextPropertySupplier tooltip;

    public static final ResourceLocation TEXTURE = Voltaic.rl("textures/screen/component/countdown.png");

    public ScreenComponentCountdown(@Nullable TextPropertySupplier tooltip, DoubleSupplier progressInfoHandler, int x,
	    int y) {
	super(CountdownTextures.BACKGROUND_DEFAULT, AbstractScreenComponentInfo.EMPTY, x, y);
	this.progressInfoHandler = progressInfoHandler;
	this.tooltip = tooltip;
    }

    public ScreenComponentCountdown(DoubleSupplier progressInfoHandler, int x, int y) {
	this(null, progressInfoHandler, x, y);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	super.renderBackground(graphics, xAxis, yAxis, guiWidth, guiHeight);
	CountdownTextures countdownBarDefault = CountdownTextures.COUNTDOWN_BAR_DEFAULT;
	int lengthBar = (int) (progressInfoHandler.getAsDouble() * countdownBarDefault.textureWidth());
	graphics.blit(RenderPipelines.GUI_TEXTURED, CountdownTextures.BACKGROUND_DEFAULT.getLocation(),
		guiWidth + xLocation + 1, guiHeight + yLocation + 1, countdownBarDefault.textureU(),
		countdownBarDefault.textureV(), lengthBar, countdownBarDefault.textureHeight(),
		countdownBarDefault.imageWidth(), countdownBarDefault.imageHeight());

    }

    @Override
    protected List<? extends FormattedCharSequence> getInfo(List<? extends FormattedCharSequence> list) {
	if (tooltip != null)
	    return tooltip.getInfo();
	return getTooltips();
    }

    private List<? extends FormattedCharSequence> getTooltips() {
	List<FormattedCharSequence> tips = new ArrayList<>();
	tips.add(ChatFormatter.getChatDisplayShort(100 * progressInfoHandler.getAsDouble(), DisplayUnits.PERCENTAGE)
		.withStyle(ChatFormatting.GRAY).getVisualOrderText());
	return tips;
    }

    public enum CountdownTextures implements ITexture {
	BACKGROUND_DEFAULT(60, 12, 0, 0, 256, 256, TEXTURE),
	COUNTDOWN_BAR_DEFAULT(58, 10, 0, 12, 256, 256, TEXTURE);

	private final int textureWidth;
	private final int textureHeight;
	private final int textureU;
	private final int textureV;
	private final int imageWidth;
	private final int imageHeight;
	private final ResourceLocation loc;

	CountdownTextures(int textureWidth, int textureHeight, int textureU, int textureV, int imageWidth,
		int imageHeight, ResourceLocation loc) {
	    this.textureWidth = textureWidth;
	    this.textureHeight = textureHeight;
	    this.textureU = textureU;
	    this.textureV = textureV;
	    this.imageWidth = imageWidth;
	    this.imageHeight = imageHeight;
	    this.loc = loc;
	}

	@Override
	public ResourceLocation getLocation() {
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
