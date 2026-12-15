package voltaic.datagen.utils.server;

import java.util.concurrent.CompletableFuture;

import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * MC 26.1 port.
 *
 * Holder.Reference#components() stays null until the default data components
 * are bound, and the ItemStack(Item) / ItemStack(Item, int) constructors read
 * them immediately. A pure datagen run never loads server resources, so any
 * new ItemStack(...) there throws "Components not bound yet".
 *
 * Wrap the datagen lookup future with bindDefaultComponents() and every
 * provider composing against it (RecipeProvider.Runner, loot tables, datapack
 * builtin entries) runs after the binding. This mirrors the vanilla binding
 * points - RegistryDataCollector#updateComponents and
 * ReloadableServerResources#updateComponentsAndStaticRegistryTags - using only
 * public API: BuiltInRegistries.DATA_COMPONENT_INITIALIZERS is populated at
 * item registration time (Item constructor), so by datagen every registered
 * item already contributed its initializer.
 */
public final class DataGenComponents {

	private DataGenComponents() {
	}

	public static CompletableFuture<HolderLookup.Provider> bindDefaultComponents(
		CompletableFuture<HolderLookup.Provider> lookupProvider) {
		return lookupProvider.thenApply(provider -> {
			// NeoForge validates component values while IS_RUNNING_IN_IDE is true and rejects
			// the anonymous HolderSet.emptyNamed instances its own wrapRegistryLookup returns
			// for tag lookups in datagen contexts (vanilla banner-pattern items use such a tag
			// as a delayed component value). In production the validation never runs, so flip
			// the flag off just for this binding step to reproduce production behaviour; every
			// other datagen phase keeps the dev flag.
			boolean wasIde = SharedConstants.IS_RUNNING_IN_IDE;
			SharedConstants.IS_RUNNING_IN_IDE = false;
			try {
				BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(provider)
					.forEach(DataComponentInitializers.PendingComponents::apply);
			}
			finally {
				SharedConstants.IS_RUNNING_IN_IDE = wasIde;
			}
			return provider;
		});
	}

}