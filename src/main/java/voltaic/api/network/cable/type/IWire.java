package voltaic.api.network.cable.type;

import javax.annotation.Nonnegative;

import org.jspecify.annotations.Nullable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockBehaviour;
import voltaic.prefab.utilities.math.Color;

/**
 * Defines a wire
 *
 *
 * @author skip999
 */
public interface IWire {

    double getResistance();

    long getAmpacity();

    IWireClass getWireClass();

    IInsulationMaterial getInsulation();

    IWireMaterial getWireMaterial();

    IWireColor getWireColor();

    IWireColor getDefaultColor();

    @Nullable
    TagKey<Item> getItemTag();

    boolean isDefaultColor();

    public static interface IInsulationMaterial {

	boolean insulated();

	boolean fireproof();

	/**
	 * The maximum voltage this insulation can shield from
	 *
	 * @return
	 */
	int shockVoltage();

	double wireRadius();

	BlockBehaviour.Properties getProperties();

	// 26.4: replaces the removed SoundType - feeds Properties#sound and sound-set
	// lookups
	ResourceKey<BlockSoundSet> getSoundsKey();

    }

    public static interface IWireClass {

	boolean conductsRedstone();

    }

    public static interface IWireMaterial {

	/**
	 * return zero if this material has no resistance
	 *
	 * @return the resistance of this material
	 */
	@Nonnegative
	double resistance();

	@Nonnegative
	long ampacity();

	/**
	 * Returns the resistivity (inverse of conductance) of this material in units of
	 * ohm * meter It is assumed this value is the value at 20 degrees C
	 *
	 * @return the material's resistivity
	 */
	@Nonnegative
	double materialResistivity();

    }

    public static interface IWireColor {

	Color getColor();

	@Nullable
	TagKey<Item> getDyeTag();

    }

}
