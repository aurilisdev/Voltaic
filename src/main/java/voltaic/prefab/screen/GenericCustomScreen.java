package voltaic.prefab.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class GenericCustomScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn) {
	super(screenContainer, inv, titleIn);
    }

    // MC 26.1: imageWidth/imageHeight are final ctor parameters of AbstractContainerScreen.
    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn, int imageWidth,
	    int imageHeight) {
	super(screenContainer, inv, titleIn, imageWidth, imageHeight);
    }

    // MC 26.1: render/renderBackground/renderTooltip split into the final
    // extractRenderStateWithTooltipAndSubtitles wrapper; renderBg replaced by
    // drawing inside extractContents before the vanilla label/slot pass.

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
	// 1.21.8: RenderSystem.setShaderColor removed; global tint reset is a no-op
	// (see RenderingUtils).
	graphics.blit(RenderPipelines.GUI_TEXTURED, getScreenBackground(), leftPos, topPos, 0, 0, imageWidth,
		imageHeight, imageWidth, imageHeight);

	super.extractContents(graphics, mouseX, mouseY, a);
    }

    public abstract Identifier getScreenBackground();
}
