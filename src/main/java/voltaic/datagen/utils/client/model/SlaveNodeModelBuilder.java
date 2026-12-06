package voltaic.datagen.utils.client.model;

import java.util.Objects;

import voltaic.client.model.block.bakerytypes.SlaveNodeModelLoader;

/**
 * Configures a model for {@link SlaveNodeModelLoader}.
 *
 * <p>
 * In 1.21.1 this was a {@code CustomLoaderBuilder} subclass. NeoForge deleted that
 * DSL in 1.21.4, so the loader id and the {@code model} sub-object are now written
 * straight onto a {@link ModelFile}.
 *
 * <p>
 * The emitted shape is unchanged and load-bearing: the runtime
 * {@code SlaveNodeModelLoader} reads a single {@code model} object holding a
 * {@code parent}.
 */
public final class SlaveNodeModelBuilder {

    private SlaveNodeModelBuilder() {
    }

    /**
     * @param slaveNodeModel the model the slave node delegates its geometry to
     */
    public static ModelFile apply(ModelFile model, ModelFile slaveNodeModel) {
	Objects.requireNonNull(slaveNodeModel, "No model defined for slave node model");

	return model.loader(SlaveNodeModelLoader.ID, false).model("model", slaveNodeModel);
    }
}