package voltaic.common.item.subtype;

import java.util.List;

import org.apache.logging.log4j.util.TriConsumer;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.ISubtype;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.tile.components.type.ComponentInventory;
import voltaic.prefab.utilities.ItemUtils;
import voltaic.prefab.utilities.NBTUtils;
import voltaic.prefab.utilities.VoltaicTextUtils;
import voltaic.registers.VoltaicDataComponentTypes;

public enum SubtypeItemUpgrade implements ISubtype {

    basiccapacity(2, VoltaicTextUtils.tooltip("upgrade.basiccapacity"), "electrodynamics"),
    basicspeed(3, VoltaicTextUtils.tooltip("upgrade.basicspeed"), "electrodynamics", "assemblyline", "blastcraft"),
    advancedcapacity(4, VoltaicTextUtils.tooltip("upgrade.advancedcapacity"), "electrodynamics"),
    advancedspeed(3, VoltaicTextUtils.tooltip("upgrade.advancedspeed"), "electrodynamics", "assemblyline",
	    "blastcraft"),

    iteminput((holder, upgrade, processorNumber) -> {
	ComponentInventory inventory = holder.requireComponent(IComponentType.Inventory);
	if (!inventory.hasInputRoom())
	    return;

	int timer = upgrade.getOrDefault(VoltaicDataComponentTypes.TIMER, 0);
	if (timer < 4) {
	    upgrade.set(VoltaicDataComponentTypes.TIMER, timer + 1);
	    return;
	}

	upgrade.set(VoltaicDataComponentTypes.TIMER, 0);
	List<Direction> directions = NBTUtils.readDirectionList(upgrade);

	if (directions.isEmpty())
	    return;

	if (upgrade.getOrDefault(VoltaicDataComponentTypes.SMART, false)) {
	    int directionIndex = 0;

	    for (int slot : inventory.getInputSlotsForProcessor(processorNumber)) {
		Direction direction = getDirection(directions, directionIndex++);
		inputSmartMode(getBlockEntity(holder, direction), inventory, slot, processorNumber, direction);
	    }
	} else {
	    for (Direction direction : directions) {
		inputDefaultMode(getBlockEntity(holder, direction), inventory, direction, processorNumber);
	    }
	}
    }, 1, VoltaicTextUtils.tooltip("upgrade.iteminput"), "electrodynamics", "assemblyline", "blastcraft"),

    itemoutput((holder, upgrade, processorNumber) -> {
	ComponentInventory inventory = holder.requireComponent(IComponentType.Inventory);
	if (!inventory.hasInputRoom())
	    return;

	int timer = upgrade.getOrDefault(VoltaicDataComponentTypes.TIMER, 0);
	if (timer < 4) {
	    upgrade.set(VoltaicDataComponentTypes.TIMER, timer + 1);
	    return;
	}

	upgrade.set(VoltaicDataComponentTypes.TIMER, 0);
	List<Direction> directions = NBTUtils.readDirectionList(upgrade);

	if (directions.isEmpty())
	    return;

	if (upgrade.getOrDefault(VoltaicDataComponentTypes.SMART, false)) {
	    int directionIndex = 0;

	    for (int i = 0; i < inventory.outputs(); i++) {
		Direction direction = getDirection(directions, directionIndex++);
		outputSmartMode(getBlockEntity(holder, direction), inventory, i + inventory.getOutputStartIndex(),
			direction);
	    }

	    for (int i = 0; i < inventory.biproducts(); i++) {
		Direction direction = getDirection(directions, directionIndex++);
		outputSmartMode(getBlockEntity(holder, direction), inventory,
			i + inventory.getItemBiproductStartIndex(), direction);
	    }
	} else {
	    for (Direction direction : directions) {
		outputDefaultMode(getBlockEntity(holder, direction), inventory, direction, processorNumber);
	    }
	}
    }, 1, VoltaicTextUtils.tooltip("upgrade.itemoutput"), "electrodynamics", "assemblyline", "blastcraft"),

    improvedsolarcell(1, VoltaicTextUtils.tooltip("upgrade.improvedsolarcell"), "electrodynamics"),
    stator(1, VoltaicTextUtils.tooltip("upgrade.stator"), "electrodynamics"),
    range(12, VoltaicTextUtils.tooltip("upgrade.range"), "electrodynamics", "assemblyline", "ballistix"),
    experience(1, VoltaicTextUtils.tooltip("upgrade.experience"), "electrodynamics", "assemblyline", "blastcraft"),
    itemvoid(1, VoltaicTextUtils.tooltip("upgrade.itemvoid"), "electrodynamics"),
    silktouch(1, VoltaicTextUtils.tooltip("upgrade.silktouch"), "electrodynamics"),
    fortune(3, VoltaicTextUtils.tooltip("upgrade.fortune"), "electrodynamics"),
    unbreaking(3, VoltaicTextUtils.tooltip("upgrade.unbreaking"), "electrodynamics");

    private static Direction getDirection(List<Direction> directions, int index) {
	return index < directions.size() ? directions.get(index) : Direction.DOWN;
    }

    public final TriConsumer<GenericTile, ItemStack, Integer> applyUpgrade;
    public final int maxSize;
    // does it have an appliable effect?
    public final boolean isEmpty;

    public final MutableComponent name;
    public final String[] modIds;

    SubtypeItemUpgrade(TriConsumer<GenericTile, ItemStack, Integer> applyUpgrade, int maxSize, MutableComponent name,
	    String... modIds) {
	this.applyUpgrade = applyUpgrade;
	this.maxSize = maxSize;
	isEmpty = false;
	this.name = name;
	this.modIds = modIds;
    }

    SubtypeItemUpgrade(int maxStackSize, MutableComponent name, String... modIds) {
	applyUpgrade = (holder, upgrade, index) -> {};
	maxSize = maxStackSize;
	isEmpty = true;
	this.name = name;
	this.modIds = modIds;
    }

    @Override
    public String tag() {
	return "upgrade" + name();
    }

    @Override
    public String forgeTag() {
	return "upgrade/" + name();
    }

    @Override
    public boolean isItem() {
	return true;
    }

    private static void inputSmartMode(@Nullable BlockEntity entity, ComponentInventory inv, int slot, int procNumber,
	    Direction dir) {
	if (entity == null)
	    return;
	Level level = entity.getLevel();
	if (level == null)
	    return;
	ResourceHandler<ItemResource> itemCapability = level.getCapability(Capabilities.Item.BLOCK,
		entity.getBlockPos(), entity.getBlockState(), entity, dir.getOpposite());

	if (itemCapability == null)
	    return;

	removeItemFromHandler(itemCapability, inv, slot);

    }

    private static void inputDefaultMode(@Nullable BlockEntity entity, ComponentInventory inv, Direction dir,
	    int procNumber) {
	if (entity == null)
	    return;

	Level level = entity.getLevel();
	if (level == null)
	    return;

	ResourceHandler<ItemResource> itemCapability = level.getCapability(Capabilities.Item.BLOCK,
		entity.getBlockPos(), entity.getBlockState(), entity, dir.getOpposite());
	if (itemCapability == null)
	    return;

	for (int slot : inv.getInputSlotsForProcessor(procNumber)) {
	    removeItemFromHandler(itemCapability, inv, slot);
	}
    }

    public static void removeItemFromHandler(ResourceHandler<ItemResource> handler, ComponentInventory inv, int slot) {
	for (int i = 0; i < handler.size(); i++) {
	    if (handler.getAmountAsLong(i) <= 0)
		continue;
	    ItemResource resource = handler.getResource(i);
	    ItemStack stack = resource.toStack((int) handler.getAmountAsLong(i));
	    ItemStack slotItem = inv.getItem(slot);
	    boolean canPlace = inv.canPlaceItem(slot, stack);
	    if (!canPlace) {
		continue;
	    }
	    if (slotItem.isEmpty()) {
		int taken = stack.getCount() < inv.getMaxStackSize() ? stack.getCount() : inv.getMaxStackSize();
		ItemStack removed;
		try (Transaction transaction = Transaction.openRoot()) {
		    int extracted = handler.extract(i, resource, taken, transaction);
		    removed = extracted > 0 ? resource.toStack(extracted) : ItemStack.EMPTY;
		    transaction.commit();
		}
		inv.setItem(slot, removed.copy());
		inv.setChanged(slot);
	    } else if (ItemUtils.testItems(stack.getItem(), slotItem.getItem())) {
		int cap = slotItem.getMaxStackSize() < inv.getMaxStackSize() ? slotItem.getMaxStackSize()
			: inv.getMaxStackSize();
		int canTake = cap - slotItem.getCount();
		int extracted;
		try (Transaction transaction = Transaction.openRoot()) {
		    extracted = handler.extract(i, resource, canTake, transaction);
		    transaction.commit();
		}
		inv.getItem(slot).grow(extracted);
		inv.setChanged(slot);
	    }
	}
    }

    private static void outputSmartMode(@Nullable BlockEntity entity, ComponentInventory inv, int index,
	    Direction dir) {
	if (entity == null)
	    return;
	Level level = entity.getLevel();
	if (level == null)
	    return;
	ResourceHandler<ItemResource> itemCapability = level.getCapability(Capabilities.Item.BLOCK,
		entity.getBlockPos(), entity.getBlockState(), entity, dir.getOpposite());

	if (itemCapability == null)
	    return;
	addItemToHandler(itemCapability, inv, index);
    }

    private static void outputDefaultMode(@Nullable BlockEntity entity, ComponentInventory inv, Direction dir,
	    int procNumber) {
	if (entity == null)
	    return;
	Level level = entity.getLevel();
	if (level == null)
	    return;
	ResourceHandler<ItemResource> itemCapability = level.getCapability(Capabilities.Item.BLOCK,
		entity.getBlockPos(), entity.getBlockState(), entity, dir.getOpposite());

	if (itemCapability == null)
	    return;
	for (int i = 0; i < inv.outputs(); i++) {
	    addItemToHandler(itemCapability, inv, i + inv.getOutputStartIndex());
	}
	for (int i = 0; i < inv.biproducts(); i++) {
	    addItemToHandler(itemCapability, inv, i + inv.getItemBiproductStartIndex());
	}
    }

    private static void addItemToHandler(ResourceHandler<ItemResource> handler, ComponentInventory inv, int index) {
	ItemStack stack = inv.getItem(index);
	if (stack.isEmpty())
	    return;
	for (int i = 0; i < handler.size(); i++) {
	    ItemResource resource = ItemResource.of(stack);
	    if (!handler.isValid(i, resource))
		continue;
	    int inserted;
	    try (Transaction transaction = Transaction.openRoot()) {
		inserted = handler.insert(i, resource, stack.getCount(), transaction);
		transaction.commit();
	    }
	    stack.shrink(inserted);
	    inv.setItem(index, stack);
	    inv.setChanged(index);
	    if (stack.isEmpty()) {
		break;
	    }
	}

    }

    @Nullable
    private static BlockEntity getBlockEntity(GenericTile holder, Direction dir) {
	BlockPos pos = holder.getBlockPos().relative(dir);
	Level level = holder.getLevel();
	if (level == null)
	    return null;

	BlockState state = level.getBlockState(pos);
	if (!state.hasBlockEntity())
	    return null;

	return level.getBlockEntity(holder.getBlockPos().relative(dir));

    }
}
