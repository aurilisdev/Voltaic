package voltaic.client.event;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class AbstractPostGuiOverlayHandler {

    public abstract void renderToScreen(GuiGraphicsExtractor graphics, DeltaTracker tracker, Minecraft minecraft);

}
