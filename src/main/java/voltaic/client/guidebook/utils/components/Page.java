package voltaic.client.guidebook.utils.components;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import voltaic.client.guidebook.utils.pagedata.OnClick;
import voltaic.client.guidebook.utils.pagedata.OnKeyPress;
import voltaic.client.guidebook.utils.pagedata.OnTooltip;
import voltaic.client.guidebook.utils.pagedata.graphics.AbstractGraphicWrapper;
import voltaic.prefab.utilities.VoltaicTextUtils;
import voltaic.prefab.utilities.math.Color;

public class Page {

    private final int pageNumber;
    public List<TextWrapper> text = new ArrayList<>();
    public List<GraphicWrapper> graphics = new ArrayList<>();

    public List<TextWrapper> tooltipText = new ArrayList<>();
    public List<GraphicWrapper> tooltipGraphics = new ArrayList<>();

    public List<TextWrapper> clickText = new ArrayList<>();
    public List<GraphicWrapper> clickGraphics = new ArrayList<>();

    public List<TextWrapper> keyPressText = new ArrayList<>();
    public List<GraphicWrapper> keyPressGraphics = new ArrayList<>();
    public @Nullable final Chapter associatedChapter;

    public Page(@Nullable Chapter associatedChapter, int pageNumber) {
	this.associatedChapter = associatedChapter;
	this.pageNumber = pageNumber;
    }

    public int getPage() {
	return pageNumber;
    }

    public void renderAdditionalText(GuiGraphicsExtractor graphics, int refX, int refY, int xPageShift, Font font, int textWidth,
	    int textStartX) {
	Chapter associatedChapter = this.associatedChapter;
	if (associatedChapter == null)
	    return;

	Module currMod = associatedChapter.module;
	Component moduleTitle = currMod.getTitle().withStyle(ChatFormatting.BOLD);
	int xShift = (textWidth - font.width(moduleTitle)) / 2;
	graphics.text(font, moduleTitle, refX + textStartX + xShift + xPageShift, refY + 16,
		Color.TEXT_GRAY.color(), false);

	Component chapTitle = associatedChapter.getTitle().withStyle(ChatFormatting.UNDERLINE);
	xShift = (textWidth - font.width(chapTitle)) / 2;
	graphics.text(font, chapTitle, refX + textStartX + xShift + xPageShift, refY + 26,
		Color.TEXT_GRAY.color(), false);

	Component pageNumber = Component.literal(getPage() + 1 + "");
	xShift = (textWidth - font.width(pageNumber)) / 2;
	graphics.text(font, pageNumber, refX + textStartX + xShift + xPageShift, refY + 200,
		Color.TEXT_GRAY.color(), false);

    }

    public record TextWrapper(int x, int y, FormattedText characters, Color color, boolean centered,
	    @Nullable OnTooltip onTooltip, @Nullable OnClick onClick, @Nullable OnKeyPress onKeyPress) {

    }

    public record GraphicWrapper(int x, int y, AbstractGraphicWrapper<?> graphic, @Nullable OnTooltip onTooltip,
	    @Nullable OnClick onClick, @Nullable OnKeyPress onKeyPress) {

    }

    public static class ChapterPage extends Page {

	public Module associatedModule;

	public ChapterPage(@Nullable Chapter associatedChapter, int pageNumber, Module module) {
	    super(associatedChapter, pageNumber);
	    associatedModule = module;
	}

	@Override
	public void renderAdditionalText(GuiGraphicsExtractor graphics, int refX, int refY, int xPageShift, Font font,
		int textWidth, int textStartX) {

	    Module currMod = associatedModule;
	    Component moduleTitle = currMod.getTitle().withStyle(ChatFormatting.BOLD);
	    int xShift = (textWidth - font.width(moduleTitle)) / 2;
	    graphics.text(font, moduleTitle, refX + xShift + textStartX + xPageShift, refY + 16,
		    Color.TEXT_GRAY.color(), false);

	    Component chapTitle = VoltaicTextUtils.guidebook("chapters").withStyle(ChatFormatting.UNDERLINE);
	    xShift = (textWidth - font.width(chapTitle)) / 2;
	    graphics.text(font, chapTitle, refX + textStartX + xShift + xPageShift, refY + 31,
		    Color.TEXT_GRAY.color(), false);
	}

    }

    public static class ModulePage extends Page {

	public ModulePage(@Nullable Chapter associatedChapter, int pageNumber) {
	    super(associatedChapter, pageNumber);
	}

	@Override
	public void renderAdditionalText(GuiGraphicsExtractor graphics, int refX, int refY, int xPageShift, Font font,
		int textWidth, int textStartX) {
	    Component modTitle = VoltaicTextUtils.guidebook("availablemodules").withStyle(ChatFormatting.BOLD);
	    int xShift = (textWidth - font.width(modTitle)) / 2;
	    graphics.text(font, modTitle, refX + textStartX + xShift + xPageShift, refY + 16,
		    Color.TEXT_GRAY.color(), false);
	}

    }

    public static class CoverPage extends Page {

	public CoverPage(@Nullable Chapter associatedChapter, int pageNumber) {
	    super(associatedChapter, pageNumber);
	}

	@Override
	public void renderAdditionalText(GuiGraphicsExtractor graphics, int refX, int refY, int xPageShift, Font font,
		int textWidth, int textStartX) {
	    // Not used as of now
	}

    }

}
