package voltaic.prefab.screen;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class GenericCustomScreenUpgradeable<T extends AbstractContainerMenu> extends GenericCustomScreen<T> {
    // MC 26.1: imageWidth/imageHeight are final constructor parameters of
    // AbstractContainerScreen instead of assignable fields.
    protected GenericCustomScreenUpgradeable(T screenContainer, Inventory inv, Component titleIn) {
	super(screenContainer, inv, titleIn, 212, DEFAULT_CONTAINER_IMAGE_HEIGHT);
    }

    // AbstractContainerScreen's default 3-arg constructor uses 176x166; the old
    // code
    // overwrote only the width after construction, so the height stays at the
    // default.
    private static final int DEFAULT_CONTAINER_IMAGE_HEIGHT = 166;
}
