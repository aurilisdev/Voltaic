package voltaic.prefab.screen.component.types;

import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import voltaic.prefab.screen.component.utils.AbstractScreenComponent;

public class ScreenComponentCustomRender extends AbstractScreenComponent {

    private final Consumer<GuiGraphicsExtractor> graphicsConsumer;

    public ScreenComponentCustomRender(int x, int y, Consumer<GuiGraphicsExtractor> graphicsConsumer) {
	super(x, y, 0, 0);
	this.graphicsConsumer = graphicsConsumer;
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	if (!isVisible())
	    return;
	graphicsConsumer.accept(graphics);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
	return false;
    }
}
