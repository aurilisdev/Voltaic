package voltaic.datagen.server.tags.types;

import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EnchantmentTagsProvider;
import net.minecraft.world.item.enchantment.Enchantments;
import voltaic.Voltaic;
import voltaic.common.tags.VoltaicTags;

public class VoltaicEnchantmentTagsProvider extends EnchantmentTagsProvider {

    public VoltaicEnchantmentTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
	super(output, registries, Voltaic.ID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
	tag(VoltaicTags.Enchantments.EFFICIENCY).add(Enchantments.EFFICIENCY);
	tag(VoltaicTags.Enchantments.UNBREAKING).add(Enchantments.UNBREAKING);
	tag(VoltaicTags.Enchantments.SILK_TOUCH).add(Enchantments.SILK_TOUCH);
    }
}
