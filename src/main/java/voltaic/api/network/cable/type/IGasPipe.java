package voltaic.api.network.cable.type;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockBehaviour;

public interface IGasPipe {

    long getMaxTransfer();

    double getRadius();

    BlockBehaviour.Properties getProperties();

    // 26.4: replaces the removed SoundType - feeds Properties#sound and sound-set
    // lookups
    ResourceKey<BlockSoundSet> getSoundsKey();

    IPipeMaterial getPipeMaterial();

    public static interface IPipeMaterial {

	/**
	 * units of ATM
	 * 
	 * @return
	 */
	int getMaxPressuire();

	/**
	 * returns whether this pipe material can be destroyed by corrosive gasses.
	 * 
	 * @return
	 */
	boolean canBeCorroded();

	Component getName();

    }

}
