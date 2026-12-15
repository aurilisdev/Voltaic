package voltaic.prefab.screen.component.button.type;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import voltaic.client.guidebook.utils.pagedata.text.TextWrapperObject;

//height was 20
public class ButtonSearchedText extends ButtonSpecificPage {

    private Component chapter = Component.empty();
    private FormattedText line = Component.empty();

    public int specifiedPage;

    private boolean shouldShow = false;

    public ButtonSearchedText(int x, int y, int width, int height, int page) {
	super(x, y, width, height, page);
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	super.renderBackground(graphics, xAxis, yAxis, guiWidth, guiHeight);
	drawCenteredStringNoShadow(graphics, requireScreen().getFontRenderer(), chapter.getVisualOrderText(),
		xLocation + width / 2 + guiWidth, yLocation + guiHeight - 10, TextWrapperObject.DEFAULT_COLOR.color());
	drawCenteredStringNoShadow(graphics, requireScreen().getFontRenderer(),
		Language.getInstance().getVisualOrder(line), xLocation + guiWidth + width / 2,
		yLocation + guiHeight + (height - 8) / 2, color.color());

    }

    public void setChapter(Component chapter) {
	this.chapter = chapter;
    }

    public void setLine(FormattedText line) {
	this.line = line;
    }

    public void setPage(int page) {
	specifiedPage = page;
    }

    public void setShouldShow(boolean show) {
	shouldShow = show;
    }

    @Override
    public boolean isVisible() {
	return super.isVisible() && shouldShow;
    }

    public static void drawCenteredStringNoShadow(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, int pX,
	    int pY, int pColor) {
	graphics.text(font, text, pX - font.width(text) / 2, pY, pColor, false);
    }

}
