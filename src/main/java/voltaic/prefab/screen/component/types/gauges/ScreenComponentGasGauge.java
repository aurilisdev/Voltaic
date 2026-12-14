package voltaic.prefab.screen.component.types.gauges;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import voltaic.Voltaic;
import voltaic.api.electricity.formatting.ChatFormatter;
import voltaic.api.electricity.formatting.DisplayUnits;
import voltaic.api.gas.GasAction;
import voltaic.api.gas.GasStack;
import voltaic.api.gas.IGasHandlerItem;
import voltaic.api.gas.PropertyGasTank;
import voltaic.api.gas.utils.IGasTank;
import voltaic.api.screen.ITexture;
import voltaic.client.VoltaicClientRegister;
import voltaic.common.packet.types.server.PacketGaugeClickServer;
import voltaic.prefab.inventory.container.types.GenericContainerBlockEntity;
import voltaic.prefab.screen.GenericScreen;
import voltaic.prefab.screen.component.ScreenComponentGeneric;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.utils.IComponentGasHandler;
import voltaic.prefab.utilities.VoltaicTextUtils;
import voltaic.registers.VoltaicCapabilities;
import voltaic.registers.VoltaicDataComponentTypes;
import voltaic.registers.VoltaicSounds;
import net.minecraft.client.input.MouseButtonEvent;

public class ScreenComponentGasGauge extends ScreenComponentGeneric {

    public static final Identifier TEXTURE = Voltaic.rl("textures/screen/component/gas.png");

    /** Height in pixels of the mercury slot this gauge fills. */
    public static final int MERCURY_HEIGHT = 47;

    public final Supplier<IGasTank> gasTank;

    public ScreenComponentGasGauge(Supplier<IGasTank> gasStack, int x, int y) {
	super(GasGaugeTextures.BACKGROUND_DEFAULT, x, y);
	gasTank = gasStack;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	super.renderBackground(graphics, xAxis, yAxis, guiWidth, guiHeight);

	IGasTank tank = gasTank.get();

	if (tank != null) {

	    renderMercuryTexture(graphics, guiWidth + xLocation + 1, guiHeight + yLocation + 1,
		    (float) tank.getGasAmount() / (float) tank.getCapacity());

	}

	GasGaugeTextures texture = GasGaugeTextures.LEVEL_DEFAULT;

	graphics.blit(RenderPipelines.GUI_TEXTURED, texture.getLocation(), guiWidth + xLocation,
		guiHeight + yLocation + 1, texture.textureU(), texture.textureV(), texture.textureWidth(),
		texture.textureHeight(), texture.imageWidth(), texture.imageHeight());

    }

    @Override
    public void renderForeground(GuiGraphics graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	if (isPointInRegion(xLocation, yLocation, xAxis, yAxis, super.texture.textureWidth(),
		super.texture.textureHeight())) {

	    IGasTank tank = gasTank.get();

	    List<FormattedCharSequence> tooltips = new ArrayList<>();

	    if (tank == null)
		return;

	    GasStack gas = tank.getGas();

	    if (gas.isEmpty()) {

		tooltips.add(VoltaicTextUtils
			.ratio(Component.literal("0"), ChatFormatter.formatFluidMilibuckets(tank.getCapacity()))
			.withStyle(ChatFormatting.GRAY).getVisualOrderText());

	    } else {

		tooltips.add(gas.getGas().getDescription().getVisualOrderText());
		tooltips.add(VoltaicTextUtils
			.ratio(ChatFormatter.formatFluidMilibuckets(tank.getGasAmount()),
				ChatFormatter.formatFluidMilibuckets(tank.getCapacity()))
			.withStyle(ChatFormatting.GRAY).getVisualOrderText());
		tooltips.add(ChatFormatter.getChatDisplayShort(gas.getTemperature(), DisplayUnits.TEMPERATURE_KELVIN)
			.withStyle(ChatFormatting.GRAY).getVisualOrderText());
		tooltips.add(ChatFormatter.getChatDisplayShort(gas.getPressure(), DisplayUnits.PRESSURE_ATM)
			.withStyle(ChatFormatting.GRAY).getVisualOrderText());

	    }

	    // Tooltip positions are screen-space; xAxis/yAxis are GUI-relative (the hit
	    // test
	    // above intentionally stays GUI-relative against xLocation/yLocation).
	    graphics.setTooltipForNextFrame(requireScreen().getFontRenderer(), tooltips, xAxis + guiWidth,
		    yAxis + guiHeight);

	}
    }

    /**
     * Draws the mercury column of a gas gauge: a {@value #MERCURY_HEIGHT} pixel
     * tall slot that fills from the bottom up according to {@code progress}.
     * <p>
     * 1.21.4 did this by hand - a {@code POSITION_TEX} quad fed through
     * {@code Tesselator} and {@code BufferUploader.drawWithShader} after
     * {@code RenderSystem.setShader(CoreShaders.POSITION_TEX)}. MC 1.21.5 removed
     * {@code CoreShaders}, {@code BufferUploader} and
     * {@code RenderSystem#setShader(CompiledShaderProgram)}, because geometry is
     * now submitted through render passes owned by the pipeline.
     * <p>
     * {@link GuiGraphics#blit} gained an overload that takes a destination
     * rectangle separately from the source rectangle, which is exactly the "stretch
     * a UV window" quad this used to build, so the rendering is unchanged. The
     * texture itself is bound implicitly: {@code RenderPipelines.GUI_TEXTURED}
     * captures the resource location in its {@code TextureStateShard} and the
     * render pass binds the sampler from it, which is why the old explicit
     * {@code RenderingUtils.bindTexture} call is gone as well.
     */
    public static void renderMercuryTexture(GuiGraphics graphics, int x, int y, float progress) {

	int height = (int) (progress * MERCURY_HEIGHT);

	if (height <= 0)
	    return;

	TextureAtlasSprite mercury = VoltaicClientRegister.getSprite(VoltaicClientRegister.TEXTURE_MERCURY);

	// GuiGraphics#blit normalises its source coordinates by the texture size handed
	// to it, and only ever uses that
	// quotient. Scaling both the fractional atlas UVs and the declared texture size
	// by the same factor therefore
	// reproduces the old getU0()/getV1() math exactly, without needing to know the
	// runtime atlas resolution.
	final int texelScale = 4096;

	float minU = mercury.getU0();
	float maxU = mercury.getU1();

	float maxV = mercury.getV1();
	float deltaV = maxV - mercury.getV0();

	// only the top `progress` fraction of the texture is shown, anchored to its
	// bottom edge
	float minV2 = maxV - deltaV * progress;

	graphics.blit(RenderPipelines.GUI_TEXTURED, mercury.atlasLocation(), x, y + MERCURY_HEIGHT - height,
		minU * texelScale, minV2 * texelScale, 12, height, (int) ((maxU - minU) * texelScale),
		(int) (deltaV * texelScale), texelScale, texelScale);

    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
	if (isActiveAndVisible() && isValidClick(event.button()) && isInClickRegion(event.x(), event.y())) {

	    onMouseClick(event.x(), event.y());

	    return true;
	}
	return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
	// 1.21.8: mirror mouseClicked's guards so a release outside this component is
	// not
	// swallowed (an unguarded return true blocks AbstractContainerScreen's slot
	// handling
	// for releases meant for inventory slots).
	if (isActiveAndVisible() && isValidClick(event.button()) && isInClickRegion(event.x(), event.y())) {
	    onMouseRelease(event.x(), event.y());
	    return true;
	}
	return false;
    }

    @Override
    public void onMouseClick(double mouseX, double mouseY) {
	PropertyGasTank tank = (PropertyGasTank) gasTank.get();
	if (tank == null)
	    return;

	GenericScreen<?> screen = (GenericScreen<?>) requireScreen();
	GenericContainerBlockEntity<?> menu = (GenericContainerBlockEntity<?>) screen.getMenu();
	GenericTile owner = (GenericTile) menu.getSafeHost().orElse(null);
	if (owner == null)
	    return;

	ItemStack stack = menu.getCarried();
	if (stack.isEmpty() || stack.getOrDefault(VoltaicDataComponentTypes.HASCLICKEDONFLUIDGAUGE, false))
	    return;

	IGasHandlerItem handler = stack.getCapability(VoltaicCapabilities.CAPABILITY_GASHANDLER_ITEM);
	if (handler == null)
	    return;

	GasStack gas = tank.getGas().copy();
	int taken = handler.fill(gas, GasAction.EXECUTE);

	if (taken > 0) {
	    tank.drain(taken, GasAction.EXECUTE);
	    playSound();

	    stack = handler.getContainer();
	    menu.setCarried(stack);
	    PacketGaugeClickServer.<IComponentGasHandler, PropertyGasTank>sendClickToServer(owner,
		    IComponentType.GasHandler, true, tank, IComponentGasHandler::getInputTanks,
		    IComponentGasHandler::getOutputTanks);
	    stack.set(VoltaicDataComponentTypes.HASCLICKEDONFLUIDGAUGE, true);
	    return;
	}

	for (int i = 0; i < handler.getTanks(); i++) {
	    gas = handler.getGasInTank(i);
	    taken = tank.fill(gas, GasAction.EXECUTE);

	    if (taken <= 0) {
		continue;
	    }

	    handler.drain(taken, GasAction.EXECUTE);
	    playSound();

	    stack = handler.getContainer();
	    menu.setCarried(stack);
	    PacketGaugeClickServer.<IComponentGasHandler, PropertyGasTank>sendClickToServer(owner,
		    IComponentType.GasHandler, true, tank, IComponentGasHandler::getInputTanks,
		    IComponentGasHandler::getOutputTanks);
	    stack.set(VoltaicDataComponentTypes.HASCLICKEDONFLUIDGAUGE, true);
	    return;
	}
    }

    private static void playSound() {
	Minecraft.getInstance().getSoundManager()
		.play(SimpleSoundInstance.forUI(VoltaicSounds.SOUND_PRESSURERELEASE.get(), 1.0F));
    }

    public enum GasGaugeTextures implements ITexture {
	BACKGROUND_DEFAULT(14, 49, 0, 0, 256, 256, TEXTURE),
	LEVEL_DEFAULT(14, 49, 14, 0, 256, 256, TEXTURE);

	private final int textureWidth;
	private final int textureHeight;
	private final int textureU;
	private final int textureV;
	private final int imageWidth;
	private final int imageHeight;
	private final Identifier loc;

	GasGaugeTextures(int textureWidth, int textureHeight, int textureU, int textureV, int imageWidth,
		int imageHeight, Identifier loc) {
	    this.textureWidth = textureWidth;
	    this.textureHeight = textureHeight;
	    this.textureU = textureU;
	    this.textureV = textureV;
	    this.imageWidth = imageWidth;
	    this.imageHeight = imageHeight;
	    this.loc = loc;
	}

	@Override
	public Identifier getLocation() {
	    return loc;
	}

	@Override
	public int imageHeight() {
	    return imageHeight;
	}

	@Override
	public int imageWidth() {
	    return imageWidth;
	}

	@Override
	public int textureHeight() {
	    return textureHeight;
	}

	@Override
	public int textureU() {
	    return textureU;
	}

	@Override
	public int textureV() {
	    return textureV;
	}

	@Override
	public int textureWidth() {
	    return textureWidth;
	}

    }

}
