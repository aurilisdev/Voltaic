package voltaic.client.guidebook.utils.pagedata;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import voltaic.client.guidebook.ScreenGuidebook;

public interface OnTooltip {

    public void onTooltip(GuiGraphicsExtractor graphics, int xAxis, int yAxis, ScreenGuidebook screen);

}
