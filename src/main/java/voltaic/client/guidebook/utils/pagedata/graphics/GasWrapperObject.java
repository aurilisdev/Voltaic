package voltaic.client.guidebook.utils.pagedata.graphics;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import voltaic.api.gas.Gas;
import voltaic.client.VoltaicClientRegister;
import voltaic.client.guidebook.utils.components.Page;

public class GasWrapperObject extends AbstractGraphicWrapper<GasWrapperObject> {

    public final Gas gas;

    public GasWrapperObject(int xOffset, int yOffset, int width, int height, int trueHeight, Gas gas,
	    GraphicTextDescriptor... descriptors) {
	super(xOffset, yOffset, xOffset, yOffset, width, height, trueHeight, descriptors);
	this.gas = gas;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int wrapperX, int wrapperY, int xShift, int guiWidth, int guiHeight,
	    Page page) {
	// 1.21.8: RenderSystem.setShaderColor removed; the gas colour is passed
	// per-blit as
	// the final ARGB argument instead of through the global shader state.
	graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
		VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_GAS), guiWidth + wrapperX + xShift,
		guiHeight + wrapperY, width, height, gas.getColor().color());
    }

}
