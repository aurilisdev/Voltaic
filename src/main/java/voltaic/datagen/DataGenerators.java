package voltaic.datagen;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import voltaic.Voltaic;
import voltaic.datagen.client.VoltaicBlockStateProvider;
import voltaic.datagen.client.VoltaicItemModelsProvider;
import voltaic.datagen.client.VoltaicLangKeyProvider;
import voltaic.datagen.client.VoltaicSoundProvider;
import voltaic.datagen.server.VoltaicAdvancementProvider;
import voltaic.datagen.server.VoltaicLootTables;
import voltaic.datagen.server.VoltaicRadiationShieldingProvider;
import voltaic.datagen.server.recipe.VoltaicRecipeProvider;
import voltaic.datagen.server.tags.VoltaicTagsProvider;
import voltaic.datagen.utils.client.BaseLangKeyProvider.Locale;
import voltaic.registers.VoltaicDamageTypes;

/**
 * Single entry point for all data generation.
 *
 * MC 1.21.4 split datagen into GatherDataEvent.Client and
 * GatherDataEvent.Server; Voltaic still generates BOTH client assets and server
 * data from one clientData run via the Client event.
 *
 * MC 26.3 changes applied here: - event.getLookupProvider() is gone. Lookups
 * now come in two layers: event.getWorldLookupProvider() (world registries) and
 * event.getReloadableLookupProvider() (reloadable registries, chained on top of
 * the world layer); anything that must see both uses the reloadable future. MC
 * 26.4: the reloadable future is now event.registries(), and addProvider takes
 * Factory lambdas that receive the mod-bound PackOutput. - Registry entries
 * that used to go through a local DatapackBuiltinEntriesProvider +
 * RegistrySetBuilder are now contributed to the shared datagen pipeline via
 * GatherDataRegistryEntriesEvent on the mod bus: damage types, the guidebook
 * reward loot table and all recipes. Only the mods passed with '--mod' at
 * runtime get their entries generated. - Recipes are no longer DataProviders
 * (RecipeProvider.Runner is gone); they hang off the gatherer's recipe(...)
 * hook, which constructs VoltaicRecipeProvider with the two bootstrap contexts.
 *
 * MC 1.21.4 note: item rendering needs TWO files per item - the ClientItem
 * definition at assets/<ns>/items/<name>.json and the model at
 * assets/<ns>/models/item/<name>.json. ModelWriter emits both; an item missing
 * its items/ file logs "No model loaded for default item ID" and renders as
 * nothing. See DATAGEN_PORT_PLAN.md for the full evidence chain.
 */
@EventBusSubscriber(modid = Voltaic.ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherDataRegistryEntries(GatherDataRegistryEntriesEvent event) {

	event.add(Registries.DAMAGE_TYPE, VoltaicDamageTypes::registerTypes)
		//
		.lootTable(new LootTableProvider.SubProviderEntry(VoltaicLootTables.ELECTRO_GUIDEBOOK_FACTORY,
			LootContextParamSets.ADVANCEMENT_REWARD))
		//
		.recipe(VoltaicRecipeProvider::new);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {

	// MC 26.4: providers are registered through Factory lambdas; each factory
	// receives the mod-bound PackOutput, so no output is held here any more.
	// The reloadable lookup chain resolves the world registries too, so this one
	// future covers both the tag providers and the advancement provider (whose
	// reward needs a Holder<LootTable> from the generated loot tables).
	CompletableFuture<HolderLookup.Provider> lookupProvider = event.registries();

	// --- server data (generated from the same clientData run) ---

	VoltaicTagsProvider.addTagProviders(event, lookupProvider);
	event.addProvider(output -> new VoltaicAdvancementProvider(output, lookupProvider));
	event.addProvider(output -> new VoltaicRadiationShieldingProvider(output));

	// --- client assets ---

	event.addProvider(output -> new VoltaicBlockStateProvider(output));
	event.addProvider(output -> new VoltaicItemModelsProvider(output));
	event.addProvider(output -> new VoltaicLangKeyProvider(output, Locale.EN_US));
	event.addProvider(output -> new VoltaicSoundProvider(output));
    }

}