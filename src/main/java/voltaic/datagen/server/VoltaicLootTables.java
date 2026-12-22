package voltaic.datagen.server;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import voltaic.Voltaic;
import voltaic.registers.VoltaicItems;

/**
 * Loot tables Voltaic contributes through the 26.3 datapack registry gatherer (see
 * DataGenerators#gatherDataRegistryEntries) instead of hand-written JSON resources.
 */
public final class VoltaicLootTables {

    /**
     * Reward table for the Electrodynamics guidebook advancement. Registered under
     * the voltaic namespace: 26.3 datagen only writes registry entries whose
     * namespace belongs to a generating mod, so the historical minecraft-namespace
     * resource (data/minecraft/loot_tables/... - also the removed plural folder)
     * can no longer be produced or consumed. The generated "type" field comes from
     * the ADVANCEMENT_REWARD param set, matching the old JSON's
     * {"type": "minecraft:advancement_reward"}.
     */
    public static final ResourceKey<LootTable> ELECTRO_GUIDEBOOK = ResourceKey.create(Registries.LOOT_TABLE,
	    Voltaic.rl("advancement_reward/electroguidebook"));

    /**
     * Registers the guidebook reward table: one roll of one voltaic:guidebook item.
     */
    public static final LootTableSubProvider.Factory ELECTRO_GUIDEBOOK_FACTORY = context -> () -> context.accept(
	    ELECTRO_GUIDEBOOK,
	    LootTable.lootTable().withPool(
		    LootPool.lootPool()
			    //
			    .setRolls(ContextIntProviders.exactly(1))
			    //
			    .add(LootItem.lootTableItem(VoltaicItems.GUIDEBOOK.get()))));

    private VoltaicLootTables() {
    }
}