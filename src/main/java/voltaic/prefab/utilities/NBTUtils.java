package voltaic.prefab.utilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import voltaic.registers.VoltaicDataComponentTypes;

public class NBTUtils {

    public static final String TIMER = "timer";
    public static final String MODE = "mode";
    public static final String XP = "xp";
    public static final String USED = "used";
    public static final String ON = "on";
    public static final String SMART = "smart";
    public static final String SIZE = "size";
    public static final String DIRECTION = "dir";
    public static final String LOCATION = "loc";
    public static final String PLATES = "plates";
    public static final String SUCESS = "sucess";
    public static final String PLAYING_SOUND = "false";
    public static final String DIMENSION = "dimension";
    public static final String TEMPERATURE = "temperature";

    public static final String FORTUNE_ENCHANT = "fortuneenchant";
    public static final String SILK_TOUCH_ENCHANT = "silktouchenchant";
    public static final String SPEED_ENCHANT = "speedenchant";

    public static List<Direction> readDirectionList(ItemStack item) {
	return item.getOrDefault(VoltaicDataComponentTypes.DIRECTIONS, new ArrayList<Direction>());
    }

    public static void writeDirectionList(List<Direction> dirs, ItemStack item) {
	item.set(VoltaicDataComponentTypes.DIRECTIONS, dirs);
    }

    public static void clearDirectionList(ItemStack item) {
	item.remove(VoltaicDataComponentTypes.DIRECTIONS);
    }

    public static CompoundTag writeDimensionToTag(ResourceKey<Level> level) {
	CompoundTag tag = new CompoundTag();
	tag.putString(DIMENSION, level.location().toString());
	return tag;
    }

    public static ResourceKey<Level> readDimensionFromTag(CompoundTag tag) {
	return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getStringOr(DIMENSION, "")));
    }

    /*
     * MC 1.21.5 deleted NbtUtils.writeBlockPos/readBlockPos/createUUID/loadUUID and
     * the CompoundTag UUID accessors. The replacements they point at -
     * BlockPos.CODEC and the vanilla UUID handling - encode an int list rather than
     * an int array, so using them would silently fail to read every block entity
     * and saved-data file written before the upgrade. These keep the historical
     * encodings: a three element IntArrayTag of x, y and z for a position, and the
     * four element IntArrayTag that UUIDUtil produces for a UUID. Prefer them over
     * the codec forms whenever an existing on-disk format has to survive.
     */

    public static Tag writeBlockPos(BlockPos pos) {
	return new IntArrayTag(new int[] { pos.getX(), pos.getY(), pos.getZ() });
    }

    public static Optional<BlockPos> readBlockPos(CompoundTag tag, String key) {
	int[] data = tag.getIntArray(key).orElse(null);
	return data != null && data.length == 3 ? Optional.of(new BlockPos(data[0], data[1], data[2]))
		: Optional.empty();
    }

    public static void putUUID(CompoundTag tag, String key, UUID uuid) {
	tag.put(key, new IntArrayTag(UUIDUtil.uuidToIntArray(uuid)));
    }

    public static boolean hasUUID(CompoundTag tag, String key) {
	return tag.get(key) instanceof IntArrayTag data && data.getAsIntArray().length == 4;
    }

    public static @Nullable UUID getUUID(CompoundTag tag, String key) {
	// Pattern match once: the value cannot be correlated with a separate hasUUID()
	// lookup.
	if (tag.get(key) instanceof IntArrayTag data && data.getAsIntArray().length == 4) {
	    return UUIDUtil.uuidFromIntArray(data.getAsIntArray());
	}
	return null;
    }

}
