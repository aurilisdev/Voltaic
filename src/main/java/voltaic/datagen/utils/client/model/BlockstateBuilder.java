package voltaic.datagen.utils.client.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Builds one blockstate document: {@code {"variants": {...}}}.
 *
 * <p>
 * Replaces 1.21.1's {@code VariantBlockStateBuilder} and
 * {@code ConfiguredModel}. Variant keys are {@code facing=north,lit=false} -
 * property names sorted, values rendered through
 * {@link Property#getName(Object)} - exactly as before. The final key order on
 * disk is alphabetical regardless, because {@code DataProvider.saveStable}
 * sorts.
 *
 * <p>
 * A variant carries only {@code x} and {@code y} rotation, matching 1.21.1's
 * {@code ConfiguredModel}, which had no z rotation. Multiple models under one
 * key are emitted as a JSON array with explicit weights, again as in 1.21.1.
 *
 * <p>
 * Not ported: 1.21.1's assertion that a blockstate covers every possible block
 * state, and multipart support. Neither is used by Voltaic.
 */
public class BlockstateBuilder {

    private static final int DEFAULT_WEIGHT = 1;

    private final Map<String, List<ConfiguredModel>> variants = new LinkedHashMap<>();

    /**
     * Begin a new variant. With no {@link #with} calls the key is the empty string,
     * which is what a property-less block produces.
     */
    public Variant variant() {
	return new Variant();
    }

    JsonObject toJson(UnaryOperator<JsonObject> models) {
	JsonObject variantJson = new JsonObject();
	for (Map.Entry<String, List<ConfiguredModel>> entry : variants.entrySet())
	    variantJson.add(entry.getKey(),
		    entry.getValue().size() == 1 ? models.apply(entry.getValue().getFirst().toJson(false))
			    : toJsonArray(entry.getValue(), models));

	JsonObject root = new JsonObject();
	root.add("variants", variantJson);
	return root;
    }

    private static JsonElement toJsonArray(List<ConfiguredModel> models, UnaryOperator<JsonObject> transform) {
	JsonArray array = new JsonArray();
	for (ConfiguredModel model : models)
	    array.add(transform.apply(model.toJson(true)));
	return array;
    }

    public class Variant {

	private final TreeMap<String, String> conditions = new TreeMap<>();
	@Nullable
	private ModelFile model;
	@Nullable
	private JsonObject custom;
	private int rotationX;
	private int rotationY;
	private boolean uvlock;
	private int weight = DEFAULT_WEIGHT;

	/**
	 * Constrain this variant by a blockstate property.
	 */
	public <T extends Comparable<T>> Variant with(Property<T> property, T value) {
	    conditions.put(property.getName(), property.getName(value));
	    return this;
	}

	public Variant model(ModelFile model) {
	    this.model = model;
	    return this;
	}

	/**
	 * Use an inline blockstate model instead of a model reference. The object must
	 * carry a {@code "type"} key naming a {@code CustomUnbakedBlockStateModel}
	 * registered in {@code VoltaicClientRegister#registerBlockStateModels}; every
	 * other entry is a field of that model's map codec.
	 */
	public Variant custom(JsonObject blockStateModel) {
	    this.custom = blockStateModel;
	    return this;
	}

	public Variant rotationX(int rotationX) {
	    this.rotationX = rotationX;
	    return this;
	}

	public Variant rotationY(int rotationY) {
	    this.rotationY = rotationY;
	    return this;
	}

	public Variant uvlock(boolean uvlock) {
	    this.uvlock = uvlock;
	    return this;
	}

	public Variant weight(int weight) {
	    this.weight = weight;
	    return this;
	}

	public BlockstateBuilder end() {
	    if (model == null && custom == null)
		throw new IllegalStateException("Variant \"" + key() + "\" has no model assigned");

	    variants.computeIfAbsent(key(), $ -> new ArrayList<>())
		    .add(new ConfiguredModel(custom != null ? null : model == null ? null : model.getLocation(), custom,
			    rotationX, rotationY, uvlock, weight));
	    return BlockstateBuilder.this;
	}

	private String key() {
	    StringBuilder key = new StringBuilder();
	    for (Map.Entry<String, String> entry : conditions.entrySet()) {
		if (key.length() > 0)
		    key.append(',');
		key.append(entry.getKey()).append('=').append(entry.getValue());
	    }
	    return key.toString();
	}
    }

    /**
     * @param custom an already-serialised blockstate model, used instead of a
     *               {@code "model"} reference when non-null. MC 1.21.5 moved custom
     *               models into the blockstate file: a variant's object now carries
     *               a {@code "type"} key naming a registered
     *               {@code CustomUnbakedBlockStateModel} instead of pointing at a
     *               model file.
     */
    private record ConfiguredModel(@Nullable ResourceLocation model, @Nullable JsonObject custom, int rotationX,
	    int rotationY, boolean uvlock, int weight) {

	/**
	 * @param includeWeight whether to write the weight, i.e. whether this model is
	 *                      one of several sharing a variant key
	 */
	JsonObject toJson(boolean includeWeight) {
	    JsonObject json = new JsonObject();
	    if (custom != null)
		json.add("type", custom.get("type"));
	    else if (model != null)
		json.addProperty("model", model.toString());
	    if (custom != null)
		custom.entrySet().stream().filter(e -> !"type".equals(e.getKey()))
			.forEach(e -> json.add(e.getKey(), e.getValue()));
	    if (rotationX != 0)
		json.addProperty("x", rotationX);
	    if (rotationY != 0)
		json.addProperty("y", rotationY);
	    if (uvlock)
		json.addProperty("uvlock", uvlock);
	    if (includeWeight && weight != DEFAULT_WEIGHT)
		json.addProperty("weight", weight);
	    return json;
	}
    }
}