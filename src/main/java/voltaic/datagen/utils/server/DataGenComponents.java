package voltaic.datagen.utils.server;

import java.util.concurrent.CompletableFuture;

import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * MC 26.1 port, extended for 26.3.
 *
 * Holder.Reference#components() stays null until the default data components
 * are bound, and the ItemStack(Item) / ItemStack(Item, int) constructors read
 * them immediately. A pure datagen run never loads server resources, so any
 * new ItemStack(...) there throws "Components not bound yet". In 26.3 nothing
 * in the vanilla or NeoForge datagen pipeline binds them: no provider in
 * net/minecraft/data or net/neoforged data construction touches
 * DATA_COMPONENT_INITIALIZERS (vanilla generators never build ItemStacks at
 * all), and the only binding points are runtime ones - RegistryDataCollector
 * #updateComponents (client) and ReloadableServerResources (server).
 *
 * Two entry points:
 * - bindDefaultComponents() binds synchronously against a vanilla world
 *   lookup. BaseRecipeProvider calls it before running generators, so any
 *   recipe generator may build ItemStacks of vanilla or modded items. It also
 *   serves the runtime path: Volt's FMLLoadCompleteEvent handler binds once
 *   after registration completes, because 26.3 servers decode recipes before
 *   ReloadableServerResources applies the real datapack-resolved components.
 * - bindDefaultComponents(future) wraps a datagen lookup future for other
 *   provider pipelines composing against their own lookups.
 *
 * This mirrors the vanilla binding points using only public API:
 * BuiltInRegistries.DATA_COMPONENT_INITIALIZERS is populated at item
 * registration time (Item constructor), so by datagen every registered item
 * already contributed its initializer.
 */
public final class DataGenComponents {

	private DataGenComponents() {
	}

	public static void bindDefaultComponents() {
		// VanillaRegistries#createWorldLookup resolves every datapack entry the delayed
		// item initializers reference by key (damage types, trim materials, chicken
		// variants, jukebox songs, block transformers...); the built-in registries alone
		// are not enough, because BuiltInRegistries.REGISTRY excludes those dynamic
		// registries. EmptyTagLookupWrapper gives tag lookups the same empty-set
		// semantics the gatherer's datagen BuildState uses (RegistrySetBuilder wraps its
		// context registries with it), so tag-based initializers such as the fire-resistant
		// ones do not throw "Missing tag" in a datagen process that never loads tags.
		bind(net.minecraft.core.registries.EmptyTagLookupWrapper
			.wrap(net.minecraft.data.registries.VanillaRegistries.createWorldLookup()));
	}

	public static CompletableFuture<HolderLookup.Provider> bindDefaultComponents(
		CompletableFuture<HolderLookup.Provider> lookupProvider) {
		return lookupProvider.thenApply(DataGenComponents::bind);
	}

	private static HolderLookup.Provider bind(HolderLookup.Provider provider) {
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
	}

}