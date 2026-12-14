package voltaic.compatibility.jei.utils.ingredients;

import java.util.ArrayList;
import java.util.List;

import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.rendering.IIngredientRenderContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.api.gas.GasStack;
import voltaic.client.VoltaicClientRegister;
import voltaic.compatibility.jei.utils.gui.types.gasgauge.IGasGaugeTexture;
import voltaic.prefab.screen.component.types.gauges.ScreenComponentGasGauge;

public class IngredientRendererGasStack implements IIngredientRenderer<GasStack> {

    public static final IIngredientRenderer<GasStack> LIST_RENDERER = new IIngredientRenderer<>() {

	// JEI 27.55 still requires this abstract override but routes every newer call
	// path through render(..., int, int, IIngredientRenderContext); delegating there
	// keeps one implementation, so the suppression only covers the compatibility shim.
	@Override
	@SuppressWarnings("removal")
	public void render(GuiGraphics graphics, GasStack ingredient) {
	    render(graphics, ingredient, 0, 0, IIngredientRenderContext.INGREDIENT);
	}

	@Override
	public void render(GuiGraphics graphics, GasStack ingredient, int posX, int posY,
		IIngredientRenderContext context) {
	    // 1.21.8: RenderSystem.setShaderColor removed; the gas colour is passed
	    // per-blit
	    // as the final ARGB argument instead of through the global shader state.
	    var pose = graphics.pose();
	    pose.pushMatrix();
	    try {
	        pose.translate(posX, posY);
	        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
			    VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_GAS), 0, 0, 16, 16,
			    ingredient.getGas().getColor().color());
	    } finally {
	        pose.popMatrix();
	    }
	}

	@Override
	@Deprecated
	@SuppressWarnings("removal") // JEI 27.55 compatibility shim; the current API is the overload below
	public List<Component> getTooltip(GasStack ingredient, TooltipFlag tooltipFlag) {
	    return List.of(ingredient.getGas().getDescription());
	}

	@Override
	public List<Component> getTooltip(GasStack ingredient, Item.TooltipContext tooltipContext,
		Player player, TooltipFlag tooltipFlag) {
	    return List.of(ingredient.getGas().getDescription());
	}

    };
    private final int tankAmount;
    private final int mercuryOffset;
    private final int tooltipHeight;
    private final IGasGaugeTexture bars;

    public IngredientRendererGasStack(int tankAmount, int mercuryOffset, int tooltipHeight, IGasGaugeTexture bars) {
	this.tankAmount = tankAmount;
	this.mercuryOffset = mercuryOffset;
	this.tooltipHeight = tooltipHeight;
	this.bars = bars;
    }

    // JEI 27.55 still requires this abstract override but routes every newer call
    // path through render(..., int, int, IIngredientRenderContext); delegating there
    // keeps one implementation, so the suppression only covers the compatibility shim.
    @Override
    @SuppressWarnings("removal")
    public void render(GuiGraphics graphics, GasStack ingredient) {
	render(graphics, ingredient, 0, 0, IIngredientRenderContext.INGREDIENT);
    }

    @Override
    public void render(GuiGraphics graphics, GasStack ingredient, int posX, int posY,
	    IIngredientRenderContext context) {
	var pose = graphics.pose();
	pose.pushMatrix();
	try {
	    pose.translate(posX, posY);
	    drawGauge(graphics, ingredient);
	} finally {
	    pose.popMatrix();
	}
    }

    private void drawGauge(GuiGraphics graphics, GasStack ingredient) {
	if (ingredient.isEmpty())
	    return;

	float amt = ingredient.getAmount();

	if (amt < tankAmount / 50) {
	    double amtPowTen = Math.pow(10, Math.round(Math.log10(amt) - Math.log10(5.5) + 0.5));
	    if (amtPowTen == 0) {
		amtPowTen = 1;
	    }
	    double gaugePowTen = Math.log10(Math.pow(10, Math.round(Math.log10(tankAmount) - Math.log10(5.5) + 0.5)));
	    double logAmtPowTen = Math.log10(amtPowTen);

	    double delta = gaugePowTen - logAmtPowTen;

	    amt *= Math.pow(10, delta);
	}

	float ratio = amt / tankAmount;

	ScreenComponentGasGauge.renderMercuryTexture(graphics, 0, mercuryOffset, ratio);

	graphics.blit(RenderPipelines.GUI_TEXTURED, bars.getLocation(), bars.getXOffset(),
		mercuryOffset + bars.getYOffset(), bars.textureU(), bars.textureV(), bars.textureWidth(),
		bars.textureHeight(), bars.imageWidth(), bars.imageHeight());

    }

    @Override
    @Deprecated
    @SuppressWarnings("removal") // JEI 27.55 compatibility shim; shared with the current overload below
    public List<Component> getTooltip(GasStack ingredient, TooltipFlag tooltipFlag) {
	return createTooltip(ingredient);
    }

    @Override
    public List<Component> getTooltip(GasStack ingredient, Item.TooltipContext tooltipContext,
	    Player player, TooltipFlag tooltipFlag) {
	return createTooltip(ingredient);
    }

    private static List<Component> createTooltip(GasStack ingredient) {
	List<Component> tooltips = new ArrayList<>();
	tooltips.add(ingredient.getGas().getDescription());
	if (ingredient.isEmpty())
	    return tooltips;
	tooltips.add(ChatFormatter.formatFluidMilibuckets(ingredient.getAmount()).withStyle(ChatFormatting.GRAY));
	tooltips.add(ChatFormatter.getChatDisplayShort(ingredient.getTemperature(), DisplayUnits.TEMPERATURE_KELVIN)
		.withStyle(ChatFormatting.GRAY));
	tooltips.add(ChatFormatter.getChatDisplayShort(ingredient.getPressure(), DisplayUnits.PRESSURE_ATM)
		.withStyle(ChatFormatting.GRAY));
	return tooltips;
    }

    @Override
    public int getWidth() {
	return bars.textureWidth() - 2;
    }

    @Override
    public int getHeight() {
	return Math.max(1, tooltipHeight - 1);
    }

}
