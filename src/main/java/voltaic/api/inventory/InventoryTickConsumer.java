package voltaic.api.inventory;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

@FunctionalInterface
public interface InventoryTickConsumer {

    /**
     * Mirrors
     * {@code Item#inventoryTick(ItemStack, ServerLevel, Entity, EquipmentSlot)}.
     */
    void apply(ItemStack stack, ServerLevel world, Entity entity, @Nullable EquipmentSlot slot);

}
