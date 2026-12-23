package voltaic.prefab.screen.component.button;

import java.util.function.Supplier;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import voltaic.Voltaic;
import voltaic.api.screen.ITexture;
import voltaic.prefab.screen.component.ScreenComponentGeneric;

/**
 * A modification of the vanilla button to integrate it with the Electrodynamics
 * system of doing GUI components as the Button class has several annoying
 * issues
 * 
 * @author skip999
 *
 * @param <T>
 */
public class ScreenComponentButton<T extends ScreenComponentButton<?>> extends ScreenComponentGeneric {

    public static final WidgetSprites VANILLA_BUTTON_SPRITES = new WidgetSprites(Voltaic.vanillarl("widget/button"),
	    Voltaic.vanillarl("widget/button_disabled"), Voltaic.vanillarl("widget/button_highlighted"));

    public boolean isPressed = false;

    public final boolean isVanillaRender;
    @Nullable
    public OnPress onPress = null;

    @Nullable
    public Supplier<Component> label = null;

    // 26.4: forUI now requires a Holder<SoundEvent>, so the field and setter carry
    // holders too
    public Holder<SoundEvent> pressSound = SoundEvents.UI_BUTTON_CLICK;

    public ScreenComponentButton(ITexture texture, int x, int y) {
	super(texture, x, y);
	isVanillaRender = false;
    }

    public ScreenComponentButton(int x, int y, int width, int height) {
	super(x, y, width, height);
	isVanillaRender = true;
	this.width = width;
	this.height = height;
    }

    public @NonNull T setLabel(Component label) {
	return setLabel(() -> label);
    }

    public @NonNull T setLabel(Supplier<Component> label) {
	this.label = label;
	return (T) this;
    }

    public @NonNull T setOnPress(OnPress onPress) {
	this.onPress = onPress;
	return (T) this;
    }

    @Override
    public @NonNull T onTooltip(OnTooltip onTooltip) {
	this.onTooltip = onTooltip;
	return (T) this;
    }

    public @NonNull T setPressSound(Holder<SoundEvent> sound) {
	pressSound = sound;
	return (T) this;
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	if (isVanillaRender && isVisible()) {
	    Minecraft minecraft = Minecraft.getInstance();
	    // 1.21.8: RenderSystem.setShaderColor removed; the button colour is passed
	    // per-blit as the final ARGB argument instead of through global shader state.
	    int tint = color.color();
	    graphics.blitSprite(GuiPipeline.TEXTURED, VANILLA_BUTTON_SPRITES.get(isActive(), isHovered() || isPressed),
		    xLocation + guiWidth, yLocation + guiHeight, width, height, tint);
	    ITexture icon = this.icon;
	    if (icon != null) {
		int xOffset = (width - icon.imageWidth()) / 2;
		int yOffset = (height - icon.imageHeight()) / 2;
		graphics.blit(GuiPipeline.TEXTURED, icon.getLocation(), guiWidth + xLocation + xOffset,
			guiHeight + yLocation + yOffset, icon.textureU(), icon.textureV(), icon.textureWidth(),
			icon.textureHeight(), icon.imageWidth(), icon.imageHeight(), tint);
	    }
	    Font font = minecraft.font;
	    if (label != null) {
		graphics.centeredText(font, label.get(), xLocation + guiWidth + width / 2,
			yLocation + guiHeight + (height - 8) / 2, color.color());
	    }
	} else {
	    super.renderBackground(graphics, xAxis, yAxis, guiWidth, guiHeight);
	}
    }

    public int getVanillaYImage(boolean isMouseOver) {
	if (!isVisible())
	    return 0;
	if (isMouseOver)
	    return 2;

	return 1;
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
	// 1.21.8: mirror mouseClicked's guards. Returning true for any left release
	// made
	// Screen dispatch swallow the event, so AbstractContainerScreen never processed
	// the
	// release (skipping its skipNextRelease/quick-craft handling) and inventory
	// slot
	// clicks misbehaved in screens containing a Voltaic button.
	if (isActiveAndVisible() && isValidClick(event.button()) && isInClickRegion(event.x(), event.y())) {
	    onMouseRelease(event.x(), event.y());
	    return true;
	}
	return false;
    }

    @Override
    public void onMouseClick(double mouseX, double mouseY) {
	if (onPress != null) {
	    onPress();
	}
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
	// 26.3: SDL input domain - Enter/NumPadEnter via isConfirmation, Space via
	// InputConstants.
	// TODO(26.3-open-question): previous third activation key GLFW_KEY_KP_SUBTRACT
	// (335) has no named counterpart; dropped pending user decision.
	if (!isActiveAndVisible() || !(event.isConfirmation() || event.input() == InputConstants.KEY_SPACE))
	    return false;
	this.playDownSound(Minecraft.getInstance().getSoundManager());
	this.onPress();
	return true;
    }

    public void onPress() {
	if (onPress != null) {
	    onPress.onPress(this);
	}
	playDownSound(Minecraft.getInstance().getSoundManager());
    }

    public boolean isValidMouseClick(int button) {
	// 26.4: left mouse button is 1 now, not 0 (MouseButtonInfo#isLeftMouse).
	return button == 1;
    }

    public void playDownSound(SoundManager soundManager) {
	soundManager.play(SimpleSoundInstance.forUI(pressSound));
    }

    public static interface OnPress {

	public void onPress(ScreenComponentButton<?> button);

    }

}
