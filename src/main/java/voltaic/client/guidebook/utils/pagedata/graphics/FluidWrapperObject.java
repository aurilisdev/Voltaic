package voltaic.client.guidebook.utils.pagedata.graphics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.material.Fluid;
import voltaic.client.guidebook.utils.components.Page;
import voltaic.client.misc.FluidClientInfo;
import voltaic.prefab.utilities.math.Color;

public class FluidWrapperObject extends AbstractGraphicWrapper<FluidWrapperObject> {

    public final Fluid fluid;

    public FluidWrapperObject(int xOffset, int yOffset, int width, int height, int trueHeight, Fluid fluid,
	    GraphicTextDescriptor... descriptors) {
	super(xOffset, yOffset, xOffset, yOffset, width, height, trueHeight, descriptors);
	this.fluid = fluid;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int wrapperX, int wrapperY, int xShift, int guiWidth, int guiHeight,
	    Page page) {

	// MC 26.1: fluid looks moved from IClientFluidTypeExtensions into the baked
	// FluidModel; the model's still material is already a resolved sprite, so no
	// atlas lookup by texture id is needed anymore.
	TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
		.get(fluid.defaultFluidState()).stillMaterial().sprite();

	// 1.21.8: RenderSystem.setShaderColor removed; the fluid tint is passed
	// per-blit as the final ARGB argument instead of through the global shader state.
	int tint = new Color(FluidClientInfo.getTintColor(fluid)).color();

	graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, guiWidth + wrapperX + xShift, guiHeight + wrapperY,
		width, height, tint);

    }

}
