package voltaic.common.item.gear;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import voltaic.api.creativetab.CreativeTabSupplier;

/**
 * Base class for Voltaic armor.
 *
 * <p>
 * MC 1.21.5 deleted {@code net.minecraft.world.item.ArmorItem} outright: armor
 * became data rather than a class hierarchy. Vanilla now registers every piece
 * as a plain {@link Item} whose properties describe the equipment through
 * {@code Item.Properties#humanoidArmor(ArmorMaterial, ArmorType)}, which fills
 * in the {@code Equippable} data component (slot, equip sound, asset id,
 * damage-on-hurt flags). This class makes exactly that call in its constructor,
 * so subclasses keep passing the material and type exactly as they did against
 * 1.21.4's {@code ArmorItem}.
 *
 * <p>
 * It extends {@link Item} rather than {@link voltaic.common.item.ItemVoltaic}
 * on purpose: the 1.21.4 version extended {@code ArmorItem} and therefore never
 * inherited {@code ItemVoltaic}'s radioactivity inventory tick, and that
 * behaviour is preserved here.
 */
public class ItemVoltaicArmor extends Item implements CreativeTabSupplier {

    private final Holder<CreativeModeTab> creativeTab;

    // 1.21.5: nothing in the item stores the armor type any more - slot and defense
    // come from the
    // ArmorMaterial record and the Equippable data component - so subclasses keep
    // it for lookups.
    private final ArmorType armorType;

    public ItemVoltaicArmor(ArmorMaterial material, ArmorType type, Properties properties,
	    Holder<CreativeModeTab> creativeTab) {
	// Same effect as the removed ArmorItem(material, type, properties) constructor.
	super(properties.humanoidArmor(material, type));
	this.creativeTab = creativeTab;
	this.armorType = type;
    }

    public ArmorType getArmorType() {
	return this.armorType;
    }

    public EquipmentSlot getEquipmentSlot() {
	return this.armorType.getSlot();
    }

    /**
     * MC 1.21.5 narrowed the inventory tick hook from
     * {@code (ItemStack, Level, Entity, int slotId, boolean
     * isSelected)} to {@code (ItemStack, ServerLevel, Entity, EquipmentSlot)}. The
     * old guard only fired for inventory slots 36-39, which are exactly
     * HEAD/CHEST/LEGS/FEET, so the set of positions that trigger a wearing tick is
     * unchanged.
     */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
	super.inventoryTick(stack, level, entity, slot);

	if (isWornArmorSlot(slot) && entity instanceof Player player) {
	    onWearingTick(stack, level, player, slot);
	}
    }

    public void onWearingTick(ItemStack stack, Level level, Player player, @Nullable EquipmentSlot slot) {

    }

    private static boolean isWornArmorSlot(@Nullable EquipmentSlot slot) {
	if (slot == null)
	    return false;
	return switch (slot) {
	case HEAD, CHEST, LEGS, FEET -> true;
	default -> false;
	};
    }

    @Override
    public void addCreativeModeItems(CreativeModeTab tab, List<ItemStack> items) {
	items.add(new ItemStack(this));
    }

    @Override
    public boolean isAllowedInCreativeTab(CreativeModeTab tab) {
	return creativeTab.value() == tab;
    }

    @Override
    public boolean hasCreativeTab() {
	return true;
    }

}
