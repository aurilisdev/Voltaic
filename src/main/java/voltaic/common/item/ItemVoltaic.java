package voltaic.common.item;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import voltaic.api.creativetab.CreativeTabSupplier;
import voltaic.api.radiation.RadiationSystem;
import voltaic.api.radiation.SimpleRadiationSource;
import voltaic.api.radiation.util.IRadiationRecipient;
import voltaic.api.radiation.util.RadioactiveObject;
import voltaic.common.reloadlistener.RadioactiveItemRegister;
import voltaic.common.settings.VoltaicConfig;
import voltaic.prefab.utilities.RadiationUtils;
import voltaic.registers.VoltaicCapabilities;

public class ItemVoltaic extends Item implements CreativeTabSupplier {

    private final @Nullable Holder<CreativeModeTab> creativeTab;

    public ItemVoltaic(Properties properties, @Nullable Holder<CreativeModeTab> creativeTab) {
	super(properties);
	this.creativeTab = creativeTab;
    }

    @Override
    public void addCreativeModeItems(CreativeModeTab tab, List<ItemStack> items) {
	items.add(new ItemStack(this));
    }

    @Override
    public boolean isAllowedInCreativeTab(CreativeModeTab tab) {
	return creativeTab != null && creativeTab.value() == tab;
    }

    @Override
    public boolean hasCreativeTab() {
	return true;
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
	super.onEntityItemUpdate(stack, entity);

	Level world = entity.level();

	if (world.isClientSide() || VoltaicConfig.INSTANCE.RADIATION_SYSTEM_ENABLED.isFalse())
	    return super.onEntityItemUpdate(stack, entity);

	RadioactiveObject rad = RadioactiveItemRegister.getValue(stack.getItem());
	if (rad.amount() <= 0)
	    return false;
	double amount = stack.getCount() * rad.amount();
	int range = RadiationUtils.getItemRadiationRange(amount);
	RadiationSystem.addRadiationSource(world, new SimpleRadiationSource(amount, rad.strength(), range, true, 0,
		entity.getOnPos().above(), false, false));
	return super.onEntityItemUpdate(stack, entity);
    }

    /**
     * MC 1.21.5 narrowed this NeoForge hook from
     * {@code (ItemStack, Level, Entity, int, boolean)} to
     * {@code (ItemStack, ServerLevel, Entity, EquipmentSlot)}. The slot index and
     * selection flag were never used here, and radiation is gameplay state, so the
     * server-only signature is the correct authority.
     */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel world, Entity entity, @Nullable EquipmentSlot slot) {
	super.inventoryTick(stack, world, entity, slot);

	if (VoltaicConfig.INSTANCE.RADIATION_SYSTEM_ENABLED.isFalse())
	    return;

	RadioactiveObject rad = RadioactiveItemRegister.getValue(stack.getItem());

	if (rad.amount() > 0 && entity instanceof LivingEntity living) {
	    IRadiationRecipient cap = living.getCapability(VoltaicCapabilities.CAPABILITY_RADIATIONRECIPIENT);
	    if (cap == null)
		return;
	    cap.recieveRadiation(living, stack.getCount() * rad.amount(), rad.strength());
	}
    }

}
