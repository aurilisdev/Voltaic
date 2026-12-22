package voltaic.datagen.server;

import java.util.concurrent.CompletableFuture;

import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.triggers.PlayerTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import voltaic.Voltaic;
import voltaic.common.condition.ConfigCondition;
import voltaic.datagen.utils.server.advancement.BaseAdvancementProvider;

public class VoltaicAdvancementProvider extends BaseAdvancementProvider {

    public VoltaicAdvancementProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
	super(output, registries, Voltaic.ID);
    }

    @Override
    public void generate(HolderLookup.Provider registries) {

	advancement("dispenseguidebook")
		//
		.addCriterion("SpawnIn", PlayerTrigger.TriggerInstance.tick())
		//
		// MC 26.3: AdvancementRewards.Builder.loot takes a Holder<LootTable>, not a
		// ResourceKey. The reward table is registered through the gatherer
		// (VoltaicLootTables, voltaic namespace) and resolved here from the
		// reloadable lookup chain.
		.rewards(AdvancementRewards.Builder.loot(registries.lookupOrThrow(Registries.LOOT_TABLE)
			.getOrThrow(ResourceKey.create(Registries.LOOT_TABLE,
				Voltaic.rl("advancement_reward/electroguidebook")))))
		//
		.condition(new ConfigCondition());

    }
}