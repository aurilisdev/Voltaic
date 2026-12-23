package voltaic.datagen.server.tags;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import voltaic.datagen.server.tags.types.VoltaicDamageTagsProvider;
import voltaic.datagen.server.tags.types.VoltaicEnchantmentTagsProvider;

public class VoltaicTagsProvider {

    // MC 26.4: addProvider takes a Factory; the factory receives the mod-bound pack
    // output.
    public static void addTagProviders(GatherDataEvent.Client event,
	    CompletableFuture<HolderLookup.Provider> lookupProvider) {
	event.addProvider(tagOutput -> new VoltaicDamageTagsProvider(tagOutput, lookupProvider));
	event.addProvider(tagOutput -> new VoltaicEnchantmentTagsProvider(tagOutput, lookupProvider));
    }

}
