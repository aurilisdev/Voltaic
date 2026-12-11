package voltaic.datagen.utils.client.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * The datagen sink for block models, item models and blockstates.
 *
 * <p>
 * Replaces the two NeoForge 1.21.1 providers {@code BlockStateProvider} and
 * {@code ItemModelProvider}, both of which 1.21.4 deleted. One instance serves
 * a whole mod: models are collected here and written once, rather than each
 * provider writing its own copy of the tree.
 *
 * <p>
 * Paths follow vanilla's convention exactly - {@code assets/<ns>/models/...}
 * and {@code assets/<ns>/blockstates/...} - via
 * {@link PackOutput.PathProvider}, and files are written through
 * {@link DataProvider#saveStable} so indentation and key order match every
 * other datagen output.
 *
 * <p>
 * The 1.21.1 {@code ExistingFileHelper} is gone, so two behaviours it used to
 * provide are deliberately dropped rather than faked: generated-model tracking
 * (a model is now simply whatever this writer registered) and texture existence
 * assertions (a missing texture surfaces in game, not at datagen time).
 */
public class ModelWriter {

    /** Vanilla's block-model sub-folder, i.e. {@code models/block/...}. */
    public static final String BLOCK_FOLDER = "block";
    /** Vanilla's item-model sub-folder, i.e. {@code models/item/...}. */
    public static final String ITEM_FOLDER = "item";
    /**
     * Vanilla's ClientItem folder, i.e. {@code assets/<ns>/items/...}.
     *
     * <p>
     * MC 1.21.4 split item rendering in two: this folder holds the
     * {@code ClientItem} definition that {@code ClientItemInfoLoader} reads, and
     * {@code models/item/} holds the model that definition points at. An item with
     * no file here has no baked model at all.
     */
    public static final String CLIENT_ITEM_FOLDER = "items";

    private final String modId;
    private final PackOutput.PathProvider modelPath;
    private final PackOutput.PathProvider blockstatePath;
    private final PackOutput.PathProvider clientItemPath;

    private final Map<ResourceLocation, ModelFile> models = new LinkedHashMap<>();
    private final Map<ResourceLocation, BlockstateBuilder> blockstates = new LinkedHashMap<>();
    private final Map<ResourceLocation, ModelFile> clientItems = new LinkedHashMap<>();
    private final Map<ResourceLocation, JsonArray> clientItemTints = new LinkedHashMap<>();
    private final Map<ResourceLocation, ResourceLocation> translucentParts = new LinkedHashMap<>();

    public ModelWriter(PackOutput output, String modId) {
	this.modId = modId;
	this.modelPath = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models");
	this.blockstatePath = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "blockstates");
	this.clientItemPath = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, CLIENT_ITEM_FOLDER);
    }

    public String modId() {
	return modId;
    }

    /**
     * Mark authored solid models that have a companion {@code _translucent} model.
     */
    public void layeredBlockModels(String... names) {
	for (String name : names) {
	    translucentParts.put(modLoc("block/" + name), modLoc("block/" + name + "_translucent"));
	}
    }

    public ResourceLocation modLoc(String path) {
	return ResourceLocation.fromNamespaceAndPath(modId, path);
    }

    /**
     * Resolves against the minecraft namespace, matching 1.21.1's
     * {@code ModelProvider.mcLoc}.
     */
    public ResourceLocation mcLoc(String path) {
	return ResourceLocation.parse(path);
    }

    // ------------------------------------------------------------------ building

    /**
     * @param path a model path, with or without a namespace. A path that already
     *             contains a {@code /} is used verbatim, otherwise {@code folder}
     *             is prefixed - exactly 1.21.1's {@code getBuilder} rules.
     */
    public ModelFile getBuilder(String folder, String path) {
	ResourceLocation location = path.contains(":") ? ResourceLocation.parse(path)
		: ResourceLocation.fromNamespaceAndPath(modId, path);
	if (!location.getPath().contains("/"))
	    location = ResourceLocation.fromNamespaceAndPath(location.getNamespace(),
		    folder + "/" + location.getPath());
	return register(location, true);
    }

    public ModelFile getBuilder(String path) {
	return getBuilder(BLOCK_FOLDER, path);
    }

    /**
     * A reference to a model this writer does not own. Only its location is
     * meaningful; it is never written to disk.
     *
     * <p>
     * The path is used verbatim, so it must already carry its sub-folder.
     */
    public ModelFile getExistingFile(ResourceLocation location) {
	return register(location, false);
    }

    /**
     * As {@link #getExistingFile(ResourceLocation)}, but prefixes {@code folder}
     * when the path carries none.
     *
     * <p>
     * This reproduces 1.21.1's {@code getExistingFile}, which ran its argument
     * through {@code extendWithFolder}. That single step is what turns a bare
     * {@code minecraft:cube} into the real {@code minecraft:block/cube}, and a bare
     * {@code voltaic:multisubnode} into {@code voltaic:block/multisubnode} - i.e.
     * it is what makes a block registry key resolve to the model file it actually
     * lives at. Omitting it silently produces dangling model references.
     */
    public ModelFile getExistingFile(String folder, ResourceLocation location) {
	if (location.getPath().contains("/"))
	    return getExistingFile(location);
	return getExistingFile(
		ResourceLocation.fromNamespaceAndPath(location.getNamespace(), folder + "/" + location.getPath()));
    }

    public ModelFile getExistingFile(String path) {
	return getExistingFile(mcLoc(path));
    }

    private ModelFile register(ResourceLocation location, boolean owned) {
	ModelFile existing = models.get(location);
	if (existing != null) {
	    // A location first seen as a plain reference may later be generated for real.
	    if (owned)
		existing.setOwned();
	    return existing;
	}
	ModelFile file = ModelFile.of(location, owned);
	models.put(location, file);
	return file;
    }

    /**
     * Get (or create) the blockstate builder for a block. The builder stays live
     * until {@link #save}, so call sites may keep configuring it across calls - the
     * same contract 1.21.1's {@code getVariantBuilder} had.
     */
    public BlockstateBuilder blockstate(Block block) {
	return blockstates.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(block), $ -> new BlockstateBuilder());
    }

    /**
     * Register the {@code ClientItem} definition for an item.
     *
     * <p>
     * MC 1.21.4 requires every item to have a file at
     * {@code assets/<ns>/items/<name>.json} containing
     * {@code {"model": {"type": "minecraft:model", "model": "<model loc>"}}}.
     * {@code ClientItemInfoLoader} lists that folder through
     * {@code FileToIdConverter.json("items")}, and {@code ModelManager} only bakes
     * models reachable from those definitions - so an item without one logs
     * {@code No model loaded for default item ID} and renders as nothing.
     *
     * <p>
     * The 1.21.1 generator did not need this: back then the item model file at
     * {@code models/item/<name>.json} was the whole story.
     *
     * @param itemName the item's registry path, i.e. the ClientItem id
     * @param model    the item model this points at, usually under
     *                 {@code models/item/}
     */
    public void clientItem(String itemName, ModelFile model) {
	clientItems.put(ResourceLocation.fromNamespaceAndPath(modId, itemName), model);
    }

    /**
     * Register a ClientItem definition whose model is embedded inline rather than
     * referenced. Required for codec-based item models that only exist inside an
     * item definition - {@code neoforge:fluid_container} among them - because
     * {@code minecraft:model} bakes its target as a plain block model, which a
     * fluid container is not, and the standalone file would then fail to parse. The
     * model's JSON is written verbatim as the definition's {@code "model"} object,
     * and no {@code models/item/} file is produced for it.
     */
    public void clientFluidItem(String itemName, ModelFile model) {
	model.setClientItemModel();
	clientItems.put(ResourceLocation.fromNamespaceAndPath(modId, itemName), model);
    }

    /**
     * Attach a {@code "tints"} array to the ClientItem definition of an item. MC
     * 1.21.4 replaced per-layer colour handlers with data-driven
     * {@link net.minecraft.client.color.item.ItemTintSource}s listed here: entry
     * <i>n</i> tints the model layer whose baked tint index is <i>n</i>, matching
     * the old {@code (stack, tintIndex)} handler contract. Call after (or before -
     * order is irrelevant) {@link #clientItem} for the same item; the array is
     * merged into the definition at save time.
     */
    public void clientItemTints(String itemName, JsonArray tints) {
	clientItemTints.put(ResourceLocation.fromNamespaceAndPath(modId, itemName), tints);
    }

    // ---------------------------------------------------------------- templates

    /**
     * A model whose parent already exists - 1.21.1's {@code withExistingParent}.
     */
    public ModelFile withExistingParent(String name, ResourceLocation parent) {
	return withExistingParent(BLOCK_FOLDER, name, parent);
    }

    /** Resolves {@code parent} against the minecraft namespace, as 1.21.1 did. */
    public ModelFile withExistingParent(String name, String parent) {
	return withExistingParent(name, mcLoc(parent));
    }

    public ModelFile withExistingParent(String folder, String name, ResourceLocation parent) {
	return getBuilder(folder, name).parent(getExistingFile(folder, parent));
    }

    /**
     * Item-model equivalent of
     * {@link #withExistingParent(String, ResourceLocation)}.
     */
    public ModelFile itemWithExistingParent(String name, ResourceLocation parent) {
	return withExistingParent(ITEM_FOLDER, name, parent);
    }

    /**
     * Item-model equivalent of {@link #getBuilder(String)}, i.e.
     * {@code models/item/...}.
     */
    public ModelFile itemBuilder(String path) {
	return getBuilder(ITEM_FOLDER, path);
    }

    private ModelFile singleTexture(String name, String parent, String textureKey, ResourceLocation texture) {
	return withExistingParent(name, mcLoc(parent)).texture(textureKey, texture);
    }

    private ModelFile sideBottomTop(String name, String parent, ResourceLocation side, ResourceLocation bottom,
	    ResourceLocation top) {
	return withExistingParent(name, mcLoc(parent)).texture("side", side).texture("bottom", bottom).texture("top",
		top);
    }

    public ModelFile cubeAll(String name, ResourceLocation texture) {
	return singleTexture(name, BLOCK_FOLDER + "/cube_all", "all", texture);
    }

    public ModelFile cubeBottomTop(String name, ResourceLocation side, ResourceLocation bottom, ResourceLocation top) {
	return sideBottomTop(name, BLOCK_FOLDER + "/cube_bottom_top", side, bottom, top);
    }

    public ModelFile cubeColumn(String name, ResourceLocation side, ResourceLocation end) {
	return withExistingParent(name, mcLoc(BLOCK_FOLDER + "/cube_column")).texture("side", side).texture("end", end);
    }

    public ModelFile slab(String name, ResourceLocation side, ResourceLocation bottom, ResourceLocation top) {
	return sideBottomTop(name, BLOCK_FOLDER + "/slab", side, bottom, top);
    }

    public ModelFile cross(String name, ResourceLocation cross) {
	return singleTexture(name, BLOCK_FOLDER + "/cross", "cross", cross);
    }

    public ModelFile pressurePlate(String name, ResourceLocation texture) {
	return singleTexture(name, BLOCK_FOLDER + "/pressure_plate_up", "texture", texture);
    }

    public ModelFile pressurePlateDown(String name, ResourceLocation texture) {
	return singleTexture(name, BLOCK_FOLDER + "/pressure_plate_down", "texture", texture);
    }

    // ------------------------------------------------------------------- saving

    /**
     * Write every owned model, blockstate and ClientItem definition. References
     * ({@code isOwned() == false}) are skipped: they point at files owned by
     * somebody else.
     */
    public CompletableFuture<?> save(CachedOutput cache) {
	List<CompletableFuture<?>> futures = new ArrayList<>();

	for (Map.Entry<ResourceLocation, ModelFile> entry : models.entrySet()) {
	    if (!entry.getValue().isOwned() || entry.getValue().isClientItemModel())
		continue;
	    futures.add(DataProvider.saveStable(cache, entry.getValue().toJson(), modelPath.json(entry.getKey())));
	}

	for (Map.Entry<ResourceLocation, BlockstateBuilder> entry : blockstates.entrySet()) {
	    futures.add(DataProvider.saveStable(cache, entry.getValue().toJson(this::layeredVariant),
		    blockstatePath.json(entry.getKey())));
	}

	for (Map.Entry<ResourceLocation, ModelFile> entry : clientItems.entrySet()) {
	    ModelFile model = entry.getValue();
	    JsonArray tints = clientItemTints.get(entry.getKey());
	    JsonObject json = model.isClientItemModel() ? inlineClientItemJson(model.toJson())
		    : layeredClientItem(model, tints, cache, futures);
	    if (tints != null && model.isClientItemModel())
		json.getAsJsonObject("model").add("tints", tints);
	    futures.add(DataProvider.saveStable(cache, json, clientItemPath.json(entry.getKey())));
	}

	return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    /**
     * The 1.21.4 ClientItem JSON. The key order matches vanilla's own
     * {@code assets/minecraft/items/stick.json}: {@code type} before {@code model},
     * which is also what {@code DataProvider.KEY_COMPARATOR} produces.
     *
     * <p>
     * {@code hand_animation_on_swap} is deliberately omitted: vanilla's
     * {@code ClientItem.Properties.DEFAULT} is {@code true}, and
     * {@code ModelBakery} only records properties that differ from the default, so
     * leaving it out keeps the output identical to a fully specified file.
     */
    private JsonObject layeredVariant(JsonObject solid) {
	if (!solid.has("model"))
	    return solid;
	ResourceLocation translucent = translucentParts.get(ResourceLocation.parse(solid.get("model").getAsString()));
	if (translucent == null)
	    return solid;
	JsonObject composite = new JsonObject();
	composite.addProperty("type", "neoforge:composite");
	if (solid.has("weight"))
	    composite.add("weight", solid.remove("weight"));
	JsonObject glass = solid.deepCopy();
	glass.addProperty("model", translucent.toString());
	JsonArray parts = new JsonArray();
	parts.add(solid);
	parts.add(glass);
	composite.add("models", parts);
	return composite;
    }

    private JsonObject layeredClientItem(ModelFile model, JsonArray tints, CachedOutput cache,
	    List<CompletableFuture<?>> futures) {
	JsonObject solid = itemModelJson(model.getLocation(), tints);
	ResourceLocation translucent = translucentParts.get(model.getParent());
	if (translucent == null)
	    return inlineClientItemJson(solid);

	// Composite item layers apply their display transforms independently. Keep
	// custom item transforms on both layers without changing the block models.
	JsonObject display = model.toJson().getAsJsonObject("display");
	if (display != null) {
	    ResourceLocation itemLayer = model.getLocation().withSuffix("_translucent");
	    JsonObject wrapper = new JsonObject();
	    wrapper.addProperty("parent", translucent.toString());
	    wrapper.add("display", display);
	    futures.add(DataProvider.saveStable(cache, wrapper, modelPath.json(itemLayer)));
	    translucent = itemLayer;
	}

	JsonObject composite = new JsonObject();
	composite.addProperty("type", "minecraft:composite");
	JsonArray parts = new JsonArray();
	parts.add(solid);
	parts.add(itemModelJson(translucent, tints));
	composite.add("models", parts);
	return inlineClientItemJson(composite);
    }

    private static JsonObject itemModelJson(ResourceLocation model, JsonArray tints) {
	JsonObject modelJson = new JsonObject();
	modelJson.addProperty("type", "minecraft:model");
	modelJson.addProperty("model", model.toString());
	if (tints != null)
	    modelJson.add("tints", tints);
	return modelJson;
    }

    /**
     * The ClientItem JSON for an inline model - the model's own JSON is embedded
     * directly as {@code "model"}, see {@link #clientFluidItem}.
     */
    private static JsonObject inlineClientItemJson(JsonObject model) {
	JsonObject root = new JsonObject();
	root.add("model", model);
	return root;
    }
}