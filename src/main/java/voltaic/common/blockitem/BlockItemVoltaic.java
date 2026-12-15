package voltaic.common.blockitem;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import voltaic.api.creativetab.CreativeTabSupplier;
import voltaic.api.radiation.RadiationSystem;
import voltaic.api.radiation.SimpleRadiationSource;
import voltaic.api.radiation.util.IRadiationRecipient;
import voltaic.api.radiation.util.RadioactiveObject;
import voltaic.common.reloadlistener.RadioactiveItemRegister;
import voltaic.common.settings.VoltaicConfig;
import voltaic.prefab.utilities.RadiationUtils;
import voltaic.registers.VoltaicCapabilities;

public class BlockItemVoltaic extends BlockItem implements CreativeTabSupplier {

    @Nullable
    private final Holder<CreativeModeTab> creativeTab;

    public BlockItemVoltaic(Block block, Properties properties, @Nullable Holder<CreativeModeTab> creativeTab) {
	// MC 1.21.4: Item.Properties require the registry key for default description
	// id and model location.
	// Block items conventionally share their registration path with their block,
	// and blocks are always
	// registered before items, so the block's key doubles as this item's key. The
	// block description prefix
	// matches NeoForge's registerSimpleBlockItem and keeps lang keys resolving
	// against block.* entries.
	super(block, properties.setId(ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block)))
		.useBlockDescriptionPrefix());
	this.creativeTab = creativeTab;
    }

    @Override
    public void addCreativeModeItems(CreativeModeTab tab, List<ItemStack> items) {
	items.add(new ItemStack(this));
    }

    @Override
    public boolean isAllowedInCreativeTab(CreativeModeTab tab) {
	Holder<CreativeModeTab> creativeTab = this.creativeTab;
	if (creativeTab == null)
	    return false;

	return creativeTab.value() == tab;
    }

    @Override
    public boolean hasCreativeTab() {
	return creativeTab != null;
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
