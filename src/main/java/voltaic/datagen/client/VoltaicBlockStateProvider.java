package voltaic.datagen.client;

import net.minecraft.data.PackOutput;
import voltaic.Voltaic;
import voltaic.datagen.utils.client.BaseBlockstateProvider;
import voltaic.registers.VoltaicBlocks;

/**
 * MC 1.21.4: the 1.21.1 {@code ExistingFileHelper} constructor parameter is
 * gone with the helper, and the registration hook was renamed from
 * {@code registerStatesAndModels()} to {@code registerModels()} by
 * {@link voltaic.datagen.utils.client.BaseModelProvider}.
 */
public class VoltaicBlockStateProvider extends BaseBlockstateProvider {

    public VoltaicBlockStateProvider(PackOutput output) {
	super(output, Voltaic.ID);
    }

    @Override
    protected void registerModels() {
	airBlock(VoltaicBlocks.BLOCK_MULTISUBNODE, "block/multisubnode", false);
	slaveNode(VoltaicBlocks.BLOCK_MULTIBLOCK_SLAVE.get(), "block/multisubnode");
    }

    @Override
    public String getName() {
	return "Block States: " + modID;
    }
}
