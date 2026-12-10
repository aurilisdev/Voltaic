package voltaic.datagen.utils.client.model;

import com.google.gson.JsonObject;

import voltaic.client.model.block.bakerytypes.SlaveNodeModelLoader;

/**
 * Builds the blockstate variant JSON of a multiblock slave node.
 *
 * <p>
 * The 1.21.4 form was a model file carrying
 * {@code "loader": "voltaic:volltaicslavenodeloader"}, an inline
 * {@code "model"} object pointing at the multisubnode model and a
 * {@code render_type}. MC 1.21.5 has none of that: which multiblock geometry to
 * draw is decided per block position from the slave node tile, so there is
 * nothing left for the variant to name beyond the model type itself.
 */
public final class SlaveNodeBlockStateModel {

    private SlaveNodeBlockStateModel() {
    }

    public static JsonObject apply() {
	JsonObject json = new JsonObject();
	json.addProperty("type", SlaveNodeModelLoader.ID.toString());
	return json;
    }

}