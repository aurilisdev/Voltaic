package voltaic.common.item.gear;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import voltaic.api.creativetab.CreativeTabSupplier;

public class ItemVoltaicArmor extends ArmorItem implements CreativeTabSupplier {

    private final Holder<CreativeModeTab> creativeTab;

    // 1.21.4: ArmorItem no longer stores the armor type (slot/defense now come from
    // the
    // ArmorMaterial record and EQUIPPABLE data component), so subclasses keep it
    // for lookups.
    private final ArmorType armorType;

    public ItemVoltaicArmor(ArmorMaterial material, ArmorType type, Properties properties,
	    Holder<CreativeModeTab> creativeTab) {
	super(material, type, properties);
	this.creativeTab = creativeTab;
	this.armorType = type;
    }

    public ArmorType getArmorType() {
	return this.armorType;
    }

    public EquipmentSlot getEquipmentSlot() {
	return this.armorType.getSlot();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
	super.inventoryTick(stack, level, entity, slotId, isSelected);

	if (slotId > 35 && slotId < 40 && entity instanceof Player player) {
	    onWearingTick(stack, level, player, slotId, isSelected);
	}
    }

    public void onWearingTick(ItemStack stack, Level level, Player player, int slotId, boolean isSelected) {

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
