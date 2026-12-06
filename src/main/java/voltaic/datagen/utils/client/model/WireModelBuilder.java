package voltaic.datagen.utils.client.model;

import java.util.Objects;

import voltaic.client.model.block.bakerytypes.CableModelLoader;
import voltaic.common.block.connect.EnumConnectType;

/**
 * Configures a model for {@link CableModelLoader}.
 *
 * <p>
 * In 1.21.1 this was a {@code CustomLoaderBuilder} subclass reached through
 * {@code models().withExistingParent(...).customLoader(WireModelBuilder::begin)}.
 * NeoForge deleted that DSL in 1.21.4, so the loader id and the three sub-models
 * are now written straight onto a {@link ModelFile}.
 *
 * <p>
 * The emitted JSON is unchanged and load-bearing: the runtime
 * {@code CableModelLoader} reads {@code none}, {@code wire} and {@code inventory},
 * each an object with a {@code parent}. Compare Electrodynamics' shipped
 * {@code wireceramicinsulatedironwhite.json}.
 */
public final class WireModelBuilder {

    private WireModelBuilder() {
    }

    /**
     * @param none      the model used when nothing connects
     * @param wire      the model used for the wire itself
     * @param inventory the model used in the inventory / item form
     */
    public static ModelFile apply(ModelFile model, ModelFile none, ModelFile wire, ModelFile inventory) {
	Objects.requireNonNull(none, "none model must not be null");
	Objects.requireNonNull(wire, "wire model must not be null");
	Objects.requireNonNull(inventory, "inventory model must not be null");

	return model.loader(CableModelLoader.ID, false)
		.model(EnumConnectType.NONE.toString(), none)
		.model(EnumConnectType.WIRE.toString(), wire)
		.model(EnumConnectType.INVENTORY.toString(), inventory);
    }
}