package voltaic.datagen.utils.client.model;

import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;
import voltaic.client.model.block.bakerytypes.CableModelLoader;
import voltaic.common.block.connect.EnumConnectType;

/**
 * Builds the blockstate variant JSON of a cable / pipe block.
 *
 * <p>
 * MC 1.21.5 moved custom models out of the model file and into the blockstate
 * file, so this no longer decorates a {@link ModelFile}: it returns the object
 * that replaces {@code {"model": "<loc>"}} as a variant value. Compare
 * Electrodynamics' shipped {@code wireceramicinsulatedironwhite.json}, whose
 * 1.21.4 form carried a {@code "loader"}, three inline sub-model objects and a
 * {@code render_type} - all three are gone, the geometry now being referenced
 * by id instead.
 */
public final class CableBlockStateModel {

    private CableBlockStateModel() {
    }

    /**
     * @param none      the model used when nothing connects
     * @param wire      the model used for the wire itself
     * @param inventory the model used in the inventory / item form
     */
    public static JsonObject apply(ModelFile none, ModelFile wire, ModelFile inventory) {

	JsonObject json = new JsonObject();
	json.addProperty("type", CableModelLoader.ID.toString());
	json.addProperty(EnumConnectType.NONE.toString(), none.getLocation().toString());
	json.addProperty(EnumConnectType.WIRE.toString(), wire.getLocation().toString());
	json.addProperty(EnumConnectType.INVENTORY.toString(), inventory.getLocation().toString());
	return json;
    }

    /**
     * The same object, for a call site that already has the three ids rather than
     * model files.
     */
    public static JsonObject of(ResourceLocation none, ResourceLocation wire, ResourceLocation inventory) {
	JsonObject json = new JsonObject();
	json.addProperty("type", CableModelLoader.ID.toString());
	json.addProperty(EnumConnectType.NONE.toString(), none.toString());
	json.addProperty(EnumConnectType.WIRE.toString(), wire.toString());
	json.addProperty(EnumConnectType.INVENTORY.toString(), inventory.toString());
	return json;
    }

}