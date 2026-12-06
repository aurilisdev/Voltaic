package voltaic.datagen.server.tags;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import voltaic.datagen.server.tags.types.VoltaicDamageTagsProvider;
import voltaic.datagen.server.tags.types.VoltaicEnchantmentTagsProvider;

public class VoltaicTagsProvider {

    // 1.21.4: must go through the event's addProvider(T). DataGenerator.addProvider still
    // requires the leading boolean and is not what GatherDataEvent exposes.
    public static void addTagProviders(GatherDataEvent.Client event, PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider) {
        event.addProvider(new VoltaicDamageTagsProvider(output, lookupProvider));
        event.addProvider(new VoltaicEnchantmentTagsProvider(output, lookupProvider));
    }

}
