package voltaic.prefab.screen.component.types.gauges;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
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

public class ScreenComponentGasGauge extends ScreenComponentGeneric {

    public static final Identifier TEXTURE = Voltaic.rl("textures/screen/component/gas.png");

    /** Height in pixels of the mercury slot this gauge fills. */
    public static final int MERCURY_HEIGHT = 47;
    private static final int MERCURY_WIDTH = 12;

    public final Supplier<IGasTank> gasTank;

    public ScreenComponentGasGauge(Supplier<IGasTank> gasStack, int x, int y) {
	super(GasGaugeTextures.BACKGROUND_DEFAULT, x, y);
	gasTank = gasStack;
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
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
    public void renderForeground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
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
     * Crop the animated GUI sprite from the bottom so partial fills stay within the frame.
     */
    public static void renderMercuryTexture(GuiGraphicsExtractor graphics, int x, int y, float progress) {

	int height = Math.min(MERCURY_HEIGHT, (int) (progress * MERCURY_HEIGHT));

	if (height <= 0)
	    return;

	int offset = MERCURY_HEIGHT - height;
	graphics.blitSprite(RenderPipelines.GUI_TEXTURED, VoltaicClientRegister.TEXTURE_MERCURY, MERCURY_WIDTH,
		MERCURY_HEIGHT, 0, offset, x, y + offset, MERCURY_WIDTH, height);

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
