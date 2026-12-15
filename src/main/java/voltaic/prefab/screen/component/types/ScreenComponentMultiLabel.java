package voltaic.prefab.screen.component.types;

import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import voltaic.prefab.screen.component.utils.AbstractScreenComponent;

public class ScreenComponentMultiLabel extends AbstractScreenComponent {

    private final Consumer<GuiGraphicsExtractor> fontConsumer;

    public ScreenComponentMultiLabel(int x, int y, Consumer<GuiGraphicsExtractor> fontConsumer) {
	super(x, y, 0, 0);
	this.fontConsumer = fontConsumer;
    }

    @Override
    public void renderForeground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	if (!isVisible())
	    return;
	fontConsumer.accept(graphics);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
	return false;
    }

}
