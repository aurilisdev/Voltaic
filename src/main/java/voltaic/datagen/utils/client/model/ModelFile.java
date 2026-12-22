package voltaic.datagen.utils.client.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * A single model file: the location it is written to and, for models a
 * {@link ModelWriter} owns, the JSON it emits.
 *
 * <p>
 * MC 1.21.4 deleted NeoForge's model-builder DSL outright - {@code ModelFile},
 * {@code BlockModelBuilder}, {@code ItemModelBuilder} and
 * {@code ConfiguredModel} are all gone, together with
 * {@code ExistingFileHelper}. This type replaces them.
 *
 * <p>
 * Emission deliberately goes through
 * {@link net.minecraft.data.DataProvider#saveStable}, the same writer every
 * other datagen provider uses. Indentation (2 spaces) and key order are
 * therefore unchanged from 1.21.1: {@code DataProvider.KEY_COMPARATOR} orders
 * keys as neoforge:conditions, type, parent, then alphabetical - which is
 * exactly the order the 1.21.1 generator produced.
 *
 * <p>
 * Deliberately <b>not</b> ported, because no caller in Voltaic or
 * Electrodynamics uses them: inline {@code elements}, root {@code transform},
 * {@code gui_light}, and the texture-existence assertions
 * {@code ExistingFileHelper} used to perform. Each is straightforward to add
 * back if a future caller needs it.
 */
public class ModelFile {

    private static final float[] NO_ROTATION = { 0.0F, 0.0F, 0.0F };
    private static final float[] NO_TRANSLATION = { 0.0F, 0.0F, 0.0F };
    private static final float[] NO_SCALE = { 1.0F, 1.0F, 1.0F };

    private final Identifier location;

    /**
     * False for a plain reference to a model owned by somebody else. Mutating such
     * a reference would silently do nothing, so it is rejected instead. A location
     * first seen as a reference can later be generated for real, hence not final.
     */
    private boolean owned;

    @Nullable
    private Identifier parent;
    private final Map<String, String> textures = new LinkedHashMap<>();
    @Nullable
    private String renderType;
    private boolean ambientOcclusion = true;
    private boolean loaderOptional;
    private final Map<ItemDisplayContext, Transform> transforms = new LinkedHashMap<>();
    private final List<ModelOverride> overrides = new ArrayList<>();
    private final Map<String, Identifier> subModels = new LinkedHashMap<>();
    @Nullable
    private Identifier loader;
    private final Map<String, Boolean> visibility = new LinkedHashMap<>();
    private final Map<String, Object> properties = new LinkedHashMap<>();

    /**
     * True when this model is not a standalone {@code models/item/} file but the
     * inline {@code "model"} object of its ClientItem definition - e.g. a
     * {@code neoforge:fluid_container}, which only exists as an item-model codec
     * and cannot be referenced through {@code minecraft:model}.
     */
    private boolean clientItemModel;

    private ModelFile(Identifier location, boolean owned) {
	this.location = location;
	this.owned = owned;
    }

    /**
     * @param owned whether a {@link ModelWriter} should write this model to disk
     */
    static ModelFile of(Identifier location, boolean owned) {
	return new ModelFile(location, owned);
    }

    public Identifier getLocation() {
	return location;
    }

    @Nullable
    Identifier getParent() {
	return parent;
    }

    public boolean isOwned() {
	return owned;
    }

    /**
     * Claim this location for real after it was first seen as a plain reference.
     * Used by {@link ModelWriter#register}.
     */
    void setOwned() {
	this.owned = true;
    }

    /**
     * Mark this model as the inline item model of its ClientItem definition, so
     * {@link ModelWriter} writes it into {@code items/<name>.json} instead of
     * {@code models/item/<name>.json}. Used by {@link ModelWriter#clientFluidItem}.
     */
    void setClientItemModel() {
	this.clientItemModel = true;
    }

    boolean isClientItemModel() {
	return clientItemModel;
    }

    private ModelFile require() {
	if (!owned)
	    throw new UnsupportedOperationException(
		    "Model " + location + " is a reference to a file owned elsewhere and cannot be modified");
	return this;
    }

    // ---------------------------------------------------------------- fluent API

    /**
     * Set the parent model. The 1.21.1 version asserted the parent existed via
     * {@code ExistingFileHelper}; that check is gone with the helper, so a bad
     * parent now surfaces as a missing model in game rather than a datagen failure.
     */
    public ModelFile parent(@Nullable ModelFile parent) {
	require();
	this.parent = parent == null ? null : parent.getLocation();
	return this;
    }

    public ModelFile parent(Identifier parent) {
	require();
	this.parent = parent;
	return this;
    }

    /**
     * Set a texture. A value starting with {@code #} is treated as a reference to
     * another texture key and written through verbatim, as in 1.21.1.
     */
    public ModelFile texture(String key, String texture) {
	require();
	if (texture.startsWith("#")) {
	    textures.put(key, texture);
	    return this;
	}
	Identifier asLoc = texture.contains(":") ? Identifier.parse(texture)
		: Identifier.fromNamespaceAndPath(location.getNamespace(), texture);
	return texture(key, asLoc);
    }

    public ModelFile texture(String key, Identifier texture) {
	require();
	textures.put(key, texture.toString());
	return this;
    }

    /**
     * Set the render type. A bare name resolves against the minecraft namespace,
     * matching {@code ModelBuilder.renderType(String)} in 1.21.1.
     */
    public ModelFile renderType(String renderType) {
	return renderType(Identifier.parse(renderType));
    }

    public ModelFile renderType(Identifier renderType) {
	require();
	this.renderType = renderType.toString();
	return this;
    }

    /**
     * Ambient occlusion is only written when disabled, as in 1.21.1.
     */
    public ModelFile ao(boolean ao) {
	require();
	this.ambientOcclusion = ao;
	return this;
    }

    /**
     * Add a sub-model object, e.g. the {@code none}/{@code wire}/{@code inventory}
     * entries of a cable model. Emitted as {@code {"<key>": {"parent": "<loc>"}}}.
     * <p>
     * Unused since MC 1.21.5 for cables: those three references moved into the
     * blockstate variant as plain ids - see {@link CableBlockStateModel}.
     */
    public ModelFile model(String key, ModelFile sub) {
	require();
	subModels.put(key, sub.getLocation());
	return this;
    }

    /**
     * Use a custom {@code UnbakedModelLoader} for this model. Writes
     * {@code "loader": "<id>"}, or {@code {"id":..,"optional":true}} when optional.
     */
    public ModelFile loader(Identifier loaderId, boolean optional) {
	require();
	this.loader = loaderId;
	this.loaderOptional = optional;
	return this;
    }

    public ModelFile visibility(String partName, boolean show) {
	require();
	visibility.put(partName, show);
	return this;
    }

    /**
     * Add a raw string property. Needed by loaders that take plain values rather
     * than sub-objects - e.g. the obj loader's {@code model} path.
     */
    public ModelFile property(String key, String value) {
	require();
	properties.put(key, value);
	return this;
    }

    public ModelFile property(String key, boolean value) {
	require();
	properties.put(key, value);
	return this;
    }

    /**
     * Add a property holding arbitrary JSON, emitted as-is. Needed for shapes the
     * wrapper does not model directly - e.g. vanilla-style {@code elements} with
     * per-face {@code tintindex}, which MC 26.3 requires to tint a block face.
     */
    public ModelFile property(String key, JsonElement value) {
	require();
	properties.put(key, value);
	return this;
    }

    public Transforms transforms() {
	require();
	return new Transforms();
    }

    /**
     * Add an item override, e.g. {@code {"predicate": {"minecraft:on": 1.0},
     * "model": "..."}} as produced by 1.21.1's {@code override()} builder.
     */
    public ModelFile override(Identifier condition, float value, ModelFile model) {
	require();
	overrides.add(new ModelOverride(condition, value, model.getLocation()));
	return this;
    }

    /**
     * Build the JSON for this model. Key order on disk is decided by
     * {@code DataProvider.KEY_COMPARATOR} at save time, not here, so insertion
     * order below is irrelevant to the output.
     */
    JsonObject toJson() {
	JsonObject root = new JsonObject();

	if (parent != null)
	    root.addProperty("parent", parent.toString());

	if (!ambientOcclusion)
	    root.addProperty("ambientocclusion", ambientOcclusion);

	if (renderType != null)
	    root.addProperty("render_type", renderType);

	JsonObject display = new JsonObject();
	for (Map.Entry<ItemDisplayContext, Transform> entry : transforms.entrySet()) {
	    JsonObject transform = entry.getValue().toJson();
	    if (transform != null)
		display.add(entry.getKey().getSerializedName(), transform);
	}
	if (display.size() > 0)
	    root.add("display", display);

	if (!textures.isEmpty()) {
	    JsonObject textureJson = new JsonObject();
	    for (Map.Entry<String, String> entry : textures.entrySet())
		textureJson.addProperty(entry.getKey(), entry.getValue());
	    root.add("textures", textureJson);
	}

	if (!overrides.isEmpty()) {
	    JsonArray overrideArray = new JsonArray();
	    for (ModelOverride override : overrides)
		overrideArray.add(override.toJson());
	    root.add("overrides", overrideArray);
	}

	for (Map.Entry<String, Identifier> entry : subModels.entrySet()) {
	    JsonObject sub = new JsonObject();
	    sub.addProperty("parent", entry.getValue().toString());
	    root.add(entry.getKey(), sub);
	}

	for (Map.Entry<String, Object> entry : properties.entrySet()) {
	    if (entry.getValue() instanceof Boolean bool)
		root.addProperty(entry.getKey(), bool);
	    else if (entry.getValue() instanceof JsonElement json)
		root.add(entry.getKey(), json);
	    else
		root.addProperty(entry.getKey(), (String) entry.getValue());
	}

	Identifier lloader = loader;
	if (lloader != null) {
	    if (loaderOptional) {
		JsonObject loaderJson = new JsonObject();
		loaderJson.addProperty("id", lloader.toString());
		loaderJson.addProperty("optional", true);
		root.add("loader", loaderJson);
	    } else {
		root.addProperty("loader", lloader.toString());
	    }
	}

	if (!visibility.isEmpty()) {
	    JsonObject visibilityJson = new JsonObject();
	    for (Map.Entry<String, Boolean> entry : visibility.entrySet())
		visibilityJson.addProperty(entry.getKey(), entry.getValue());
	    root.add("visibility", visibilityJson);
	}

	return root;
    }

    /**
     * Mirrors 1.21.1's {@code ModelBuilder.TransformsBuilder}: a display context
     * whose every value sits at its default is omitted entirely.
     */
    public class Transforms {

	public Transform transform(ItemDisplayContext context) {
	    return transforms.computeIfAbsent(context, $ -> new Transform(this));
	}

	public ModelFile end() {
	    return ModelFile.this;
	}
    }

    public class Transform {

	/**
	 * The builder that owns this transform. Held as a field rather than reached
	 * through {@code Transforms.this}, because {@code Transform} is a sibling inner
	 * class of {@code Transforms}, not nested inside it - a qualified {@code this}
	 * cannot cross that boundary.
	 */
	private final Transforms owner;

	private float[] rotation = NO_ROTATION;
	private float[] translation = NO_TRANSLATION;
	private float[] scale = NO_SCALE;
	private float[] rightRotation = NO_ROTATION;

	public Transform rotation(float x, float y, float z) {
	    rotation = new float[] { x, y, z };
	    return this;
	}

	public Transform translation(float x, float y, float z) {
	    translation = new float[] { x, y, z };
	    return this;
	}

	public Transform scale(float scale) {
	    return scale(scale, scale, scale);
	}

	public Transform scale(float x, float y, float z) {
	    this.scale = new float[] { x, y, z };
	    return this;
	}

	public Transform rightRotation(float x, float y, float z) {
	    rightRotation = new float[] { x, y, z };
	    return this;
	}

	Transform(Transforms owner) {
	    this.owner = owner;
	}

	public Transforms end() {
	    return owner;
	}

	/**
	 * @return {@code null} when every value is at its default, i.e. nothing to
	 *         write
	 */
	@Nullable
	JsonObject toJson() {
	    JsonObject json = new JsonObject();
	    boolean hasRightRotation = !sameVector(rightRotation, NO_ROTATION);

	    if (!sameVector(translation, NO_TRANSLATION))
		json.add("translation", vector(translation));
	    if (!sameVector(rotation, NO_ROTATION))
		json.add(hasRightRotation ? "left_rotation" : "rotation", vector(rotation));
	    if (!sameVector(scale, NO_SCALE))
		json.add("scale", vector(scale));
	    if (hasRightRotation)
		json.add("right_rotation", vector(rightRotation));

	    return json.size() == 0 ? null : json;
	}
    }

    private record ModelOverride(Identifier condition, float value, Identifier model) {

	JsonObject toJson() {
	    JsonObject predicate = new JsonObject();
	    predicate.addProperty(condition.toString(), value);

	    JsonObject json = new JsonObject();
	    json.add("predicate", predicate);
	    json.addProperty("model", model.toString());
	    return json;
	}
    }

    private static boolean sameVector(float[] a, float[] b) {
	return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }

    /**
     * Whole floats are written as integers, matching
     * {@code ModelBuilder.serializeFloat} in 1.21.1.
     */
    private static JsonArray vector(float[] vector) {
	JsonArray array = new JsonArray();
	for (float value : vector) {
	    if ((int) value == value)
		array.add(Integer.valueOf((int) value));
	    else
		array.add(Float.valueOf(value));
	}
	return array;
    }
}