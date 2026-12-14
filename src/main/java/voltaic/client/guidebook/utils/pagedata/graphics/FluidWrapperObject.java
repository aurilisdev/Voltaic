package voltaic.client.guidebook.utils.pagedata.graphics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.data.AtlasIds;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import voltaic.client.guidebook.utils.components.Page;
import voltaic.prefab.utilities.math.Color;

public class FluidWrapperObject extends AbstractGraphicWrapper<FluidWrapperObject> {

    public final Fluid fluid;

    public FluidWrapperObject(int xOffset, int yOffset, int width, int height, int trueHeight, Fluid fluid,
	    GraphicTextDescriptor... descriptors) {
	super(xOffset, yOffset, xOffset, yOffset, width, height, trueHeight, descriptors);
	this.fluid = fluid;
    }

    @Override
    public void render(GuiGraphics graphics, int wrapperX, int wrapperY, int xShift, int guiWidth, int guiHeight,
	    Page page) {

	Identifier texture = IClientFluidTypeExtensions.of(fluid).getStillTexture();

	// MC 1.21.9 removed Minecraft#getTextureAtlas; the atlas manager replaces it.
	TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager()
		.getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(texture);

	// 1.21.8: RenderSystem.setShaderColor removed; the fluid tint is passed
	// per-blit as
	// the final ARGB argument instead of through the global shader state.
	int tint = new Color(IClientFluidTypeExtensions.of(fluid).getTintColor()).color();

	graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, guiWidth + wrapperX + xShift, guiHeight + wrapperY,
		width, height, tint);

    }

}
