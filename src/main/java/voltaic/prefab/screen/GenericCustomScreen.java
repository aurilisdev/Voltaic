package voltaic.prefab.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class GenericCustomScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn) {
	super(screenContainer, inv, titleIn);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
	renderBackground(graphics, mouseX, mouseY, partialTicks);
	super.render(graphics, mouseX, mouseY, partialTicks);
	renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
	// 1.21.8: RenderSystem.setShaderColor removed; global tint reset is a no-op
	// (see RenderingUtils).
	graphics.blit(RenderPipelines.GUI_TEXTURED, getScreenBackground(), leftPos, topPos, 0, 0, imageWidth,
		imageHeight, imageWidth, imageHeight);
    }

    public abstract ResourceLocation getScreenBackground();
}
