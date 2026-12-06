package voltaic.datagen;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import voltaic.Voltaic;
import voltaic.datagen.client.VoltaicBlockStateProvider;
import voltaic.datagen.client.VoltaicItemModelsProvider;
import voltaic.datagen.client.VoltaicLangKeyProvider;
import voltaic.datagen.client.VoltaicSoundProvider;
import voltaic.datagen.server.VoltaicAdvancementProvider;
import voltaic.datagen.server.VoltaicRadiationShieldingProvider;
import voltaic.datagen.server.recipe.VoltaicRecipeProvider;
import voltaic.datagen.server.tags.VoltaicTagsProvider;
import voltaic.datagen.utils.client.BaseLangKeyProvider.Locale;
import voltaic.registers.VoltaicDamageTypes;

/**
 * Single entry point for all data generation.
 *
 * MC 1.21.4 split datagen into two entry points, so GatherDataEvent was split into
 * GatherDataEvent.Client and GatherDataEvent.Server, and the Gradle "data" run type was
 * replaced by clientData / serverData. Split generation is supported but discouraged
 * (two runs, two output folders), so Voltaic generates BOTH client assets and server
 * data from one clientData run via GatherDataEvent.Client.
 *
 * Consequences of the split already applied here:
 *   - event.includeClient() / event.includeServer() were removed; the run type alone
 *     decides what runs, so the two if-blocks collapsed into one.
 *   - event.getExistingFileHelper() was removed together with
 *     net.neoforged.neoforge.common.data.ExistingFileHelper; no helper is threaded in.
 *   - addProvider no longer takes a leading boolean "enabled" flag.
 *   - the listener is registered on the client dist only, since it hangs off
 *     GatherDataEvent.Client.
 *
 * MC 1.21.4 note: item rendering needs TWO files per item - the ClientItem definition at
 * assets/<ns>/items/<name>.json and the model at assets/<ns>/models/item/<name>.json.
 * ModelWriter emits both; an item missing its items/ file logs "No model loaded for default
 * item ID" and renders as nothing. See DATAGEN_PORT_PLAN.md for the full evidence chain.
 */
@EventBusSubscriber(modid = Voltaic.ID, value = Dist.CLIENT)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {

        DataGenerator generator = event.getGenerator();

        PackOutput output = generator.getPackOutput();

        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        // --- server data (now generated from the same clientData run) ---

        DatapackBuiltinEntriesProvider datapacks = new DatapackBuiltinEntriesProvider(output, lookupProvider,
                new RegistrySetBuilder()
                        //
                        .add(Registries.DAMAGE_TYPE, VoltaicDamageTypes::registerTypes)
                        //
                , Set.of(Voltaic.ID));

        event.addProvider(datapacks);
        VoltaicTagsProvider.addTagProviders(event, output, datapacks.getRegistryProvider());
        event.addProvider(new VoltaicRecipeProvider(output, lookupProvider));
        event.addProvider(new VoltaicAdvancementProvider(output, datapacks.getRegistryProvider()));
        event.addProvider(new VoltaicRadiationShieldingProvider(output));

        // --- client assets ---

        event.addProvider(new VoltaicBlockStateProvider(output));
        event.addProvider(new VoltaicItemModelsProvider(output));
        event.addProvider(new VoltaicLangKeyProvider(output, Locale.EN_US));
        event.addProvider(new VoltaicSoundProvider(output));
    }

}