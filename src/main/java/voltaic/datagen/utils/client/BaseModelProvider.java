package voltaic.datagen.utils.client;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import voltaic.datagen.utils.client.model.ModelFile;
import voltaic.datagen.utils.client.model.ModelWriter;

/**
 * Shared base for the block-state and item-model datagen providers.
 *
 * <p>
 * MC 1.21.4 deleted NeoForge's {@code BlockStateProvider} and
 * {@code ItemModelProvider}, so both now derive from this instead. It owns one
 * {@link ModelWriter} per mod and presents it as a vanilla
 * {@link DataProvider}.
 *
 * <p>
 * The 1.21.1 {@code ExistingFileHelper} constructor parameter is gone with the
 * helper: models are now tracked by the writer itself, and texture existence is
 * no longer asserted at datagen time.
 */
public abstract class BaseModelProvider implements DataProvider {

    public final String modID;

    protected final ModelWriter models;

    public BaseModelProvider(PackOutput output, String modID) {
	this.modID = modID;
	this.models = new ModelWriter(output, modID);
    }

    /**
     * Register every model and blockstate for this provider. Invoked once at the
     * start of {@link #run}, before anything is written to disk.
     */
    protected abstract void registerModels();

    /**
     * The datagen name, kept distinct per provider as it was in 1.21.1 so log
     * output stays recognisable.
     */
    @Override
    public abstract String getName();

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
	registerModels();
	return models.save(cache);
    }

    public ResourceLocation modLoc(String path) {
	return models.modLoc(path);
    }

    public ResourceLocation mcLoc(String path) {
	return models.mcLoc(path);
    }

    public ResourceLocation key(Block block) {
	return BuiltInRegistries.BLOCK.getKey(block);
    }

    public String name(Block block) {
	return key(block).getPath();
    }

    public String name(Item item) {
	return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    public ResourceLocation blockLoc(String texture) {
	return modLoc("block/" + texture);
    }

    public ResourceLocation itemLoc(String texture) {
	return modLoc("item/" + texture);
    }

    /**
     * {@code models/item/<blockname>} parented to {@code model}. This is what
     * 1.21.1 spelled {@code blockItem} on the block provider and
     * {@code simpleBlockItem} on the item provider - the same operation from two
     * directions, so it lives here once.
     */
    public ModelFile itemForBlock(Block block, ModelFile model) {
	ModelFile item = models.itemBuilder(key(block).getPath()).parent(model);
	models.clientItem(key(block).getPath(), item);
	return item;
    }
}