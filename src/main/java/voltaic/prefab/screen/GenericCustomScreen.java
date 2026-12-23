package voltaic.prefab.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class GenericCustomScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn) {
	super(screenContainer, inv, titleIn);
    }

    // MC 26.1: imageWidth/imageHeight are final ctor parameters of
    // AbstractContainerScreen.
    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn, int imageWidth,
	    int imageHeight) {
	super(screenContainer, inv, titleIn, imageWidth, imageHeight);
    }

    // MC 26.1: render/renderBackground/renderTooltip split into the final
    // extractRenderStateWithTooltipAndSubtitles wrapper; renderBg replaced by
    // drawing inside extractContents before the vanilla label/slot pass.

    // MC 26.4: extractContents lost its mouse parameters (see GenericScreen).
    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
	// 1.21.8: RenderSystem.setShaderColor removed; global tint reset is a no-op
	// (see RenderingUtils).
	graphics.blit(GuiPipeline.TEXTURED, getScreenBackground(), leftPos, topPos, 0, 0, imageWidth, imageHeight,
		imageWidth, imageHeight);

	super.extractContents(graphics);
    }

    public abstract Identifier getScreenBackground();
}
