package voltaic.datagen.utils.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import voltaic.Voltaic;
import voltaic.client.VoltaicClientRegister;
import voltaic.datagen.utils.client.model.ModelFile;
import voltaic.datagen.utils.client.model.ModelWriter;

/**
 * Item-model generation for a Voltaic-family mod.
 *
 * <p>
 * MC 1.21.4 deleted NeoForge's {@code ItemModelProvider} and its builder DSL, so
 * this now derives from {@link BaseModelProvider} and writes JSON through
 * {@link voltaic.datagen.utils.client.model.ModelWriter}. Call sites keep working
 * apart from the renamed return type ({@code ItemModelBuilder} -> {@link ModelFile})
 * and the dropped {@code ExistingFileHelper} parameter.
 */
public abstract class BaseItemModelsProvider extends BaseModelProvider {

    public BaseItemModelsProvider(PackOutput output, String modID) {
	super(output, modID);
    }

    public void layeredItem(DeferredHolder<Item, ? extends Item> item, Parent parent, ResourceLocation... textures) {
	String itemName = name(item);
	models.clientItem(itemName, layeredBuilder(itemName, parent, textures));
    }

    public void layeredItem(Item item, Parent parent, ResourceLocation... textures) {
	String itemName = name(item);
	models.clientItem(itemName, layeredBuilder(itemName, parent, textures));
    }

    public void layeredItem(String name, Parent parent, ResourceLocation... textures) {
	layeredBuilder(name, parent, textures);
    }

    public void toggleableItem(DeferredHolder<Item, ? extends Item> item, String toggle, Parent parentOff,
	    Parent parentOn, ResourceLocation[] offText, ResourceLocation[] onText) {
	toggleableItem(name(item), toggle, parentOff, parentOn, offText, onText);
    }

    public void toggleableItem(String name, String toggle, Parent parentOff, Parent parentOn,
	    ResourceLocation[] offText, ResourceLocation[] onText) {
	ModelFile off = layeredBuilder(name, parentOff, offText);
	ModelFile on = layeredBuilder(name + toggle, parentOn, onText);
	off.override(VoltaicClientRegister.ON, 1.0F, on);
	models.clientItem(name, off);
    }

    public ModelFile layeredBuilder(String name, Parent parent, ResourceLocation... textures) {
	if (textures.length == 0)
	    throw new UnsupportedOperationException("You need to provide at least one texture");
	ModelFile builder = models.itemWithExistingParent(name, parent.loc());
	int counter = 0;
	for (ResourceLocation location : textures) {
	    builder.texture("layer" + counter, location);
	    counter++;
	}
	return builder;
    }

    /**
     * As {@link #layeredBuilder(String, Parent, ResourceLocation...)}, but also
     * registers the 1.21.4 ClientItem definition for {@code item}, so the item
     * actually gets a baked model. Use this overload whenever the caller has the
     * item at hand - the string overload cannot know the registry name.
     */
    public ModelFile layeredBuilder(Item item, Parent parent, ResourceLocation... textures) {
	String itemName = name(item);
	ModelFile model = layeredBuilder(itemName, parent, textures);
	models.clientItem(itemName, model);
	return model;
    }

    /**
     * A bucket-style item rendered through NeoForge's
     * {@code neoforge:fluid_container} item model.
     *
     * <p>
     * In 1.21.1 this returned a {@code DynamicFluidContainerModelBuilder}, which
     * 1.21.4 deleted together with the rest of the builder DSL. NeoForge also
     * removed the fluid container from the legacy {@code "loader"} model system -
     * it is now a codec-based item model, so the file carries
     * {@code "type": "neoforge:fluid_container"} and needs no parent. At least one
     * of the {@code particle}, {@code base}, {@code fluid} or {@code cover}
     * textures is required; add them through {@link ModelFile#texture(String,
     * net.minecraft.resources.ResourceLocation)}. The required {@code fluid} is set
     * with {@link #fluidContainer}.
     *
     * <p>
     * NOTE: no Voltaic call site uses this. Electrodynamics does, and its port must
     * follow up by calling {@link #fluidContainer} on the result.
     */
    public ModelFile getBucketModel(DeferredHolder<Item, ? extends Item> item) {
	return getBucketModel(name(item));
    }

    public ModelFile getBucketModel(String name) {
	ModelFile model = models.itemBuilder(name).property("type", Voltaic.forgerl("fluid_container").toString());
	// The fluid container is a codec-based *item* model: it must be embedded in
	// the ClientItem definition, not referenced through minecraft:model - which
	// would bake it as a plain block model and render nothing.
	models.clientFluidItem(name, model);
	return model;
    }

    /**
     * Set the {@code fluid} property that a {@code neoforge:fluid_container} model
     * requires. Replaces 1.21.1's {@code DynamicFluidContainerModelBuilder.fluid}.
     */
    public ModelFile fluidContainer(ModelFile model, Fluid fluid) {
	return model.property("fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
    }

    public ModelFile simpleBlockItem(Block block, ModelFile model) {
	return itemForBlock(block, model);
    }

    public String name(DeferredHolder<Item, ? extends Item> item) {
	return name(item.get());
    }

    public ModelFile existingBlock(DeferredHolder<Block, ? extends Block> block) {
	return existingBlock(block.get());
    }

    public ModelFile existingBlock(Block block) {
	return existingBlock(BuiltInRegistries.BLOCK.getKey(block));
    }

    public ModelFile existingBlock(ResourceLocation loc) {
	return models.getExistingFile(ModelWriter.ITEM_FOLDER, loc);
    }

    /**
     * The vanilla parents item models commonly derive from.
     *
     * <p>
     * 1.21.1 derived these from the enum constant name
     * ({@code ResourceLocation.parse(toString().toLowerCase())}), which yielded
     * {@code minecraft:generated} and {@code minecraft:handheld} - neither of which
     * exists. The real vanilla models are {@code item/generated} and
     * {@code item/handheld}, and those are what the assets shipped with 1.21.1
     * actually contain (compare Electrodynamics' {@code electricbaton.json}, whose
     * parent is {@code minecraft:item/handheld}). The locations are therefore now
     * explicit rather than inferred.
     */
    public enum Parent {

	GENERATED("minecraft", "item/generated"),
	HANDHELD("minecraft", "item/handheld"),
	FORGE_DEFAULT("neoforge", "item/default");

	private final ResourceLocation loc;

	Parent(String id, String loc) {
	    this.loc = ResourceLocation.fromNamespaceAndPath(id, loc);
	}

	public ResourceLocation loc() {
	    return loc;
	}
    }

}