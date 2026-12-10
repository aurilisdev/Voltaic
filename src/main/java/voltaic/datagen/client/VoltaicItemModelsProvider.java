package voltaic.datagen.client;

import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemDisplayContext;
import voltaic.Voltaic;
import voltaic.common.item.subtype.SubtypeItemUpgrade;
import voltaic.datagen.utils.client.BaseItemModelsProvider;
import voltaic.registers.VoltaicItems;

/**
 * MC 1.21.4: the 1.21.1 {@code ExistingFileHelper} constructor parameter is
 * gone with the helper, and the registration hook was renamed from
 * {@code registerModels()} on {@code ItemModelProvider} to the shared
 * {@code registerModels()} on
 * {@link voltaic.datagen.utils.client.BaseModelProvider}.
 */
public class VoltaicItemModelsProvider extends BaseItemModelsProvider {

    public VoltaicItemModelsProvider(PackOutput output) {
	super(output, Voltaic.ID);
    }

    @Override
    protected void registerModels() {

	layeredItem(VoltaicItems.GUIDEBOOK, Parent.GENERATED, itemLoc("guidebook"));
	layeredItem(VoltaicItems.ITEM_WRENCH, Parent.GENERATED, itemLoc("wrench"));
	// layeredItem(VoltaicAPIItems.ITEM_ANTIDOTE, Parent.GENERATED,
	// itemLoc("antidote"));
	// layeredItem(VoltaicAPIItems.ITEM_IODINETABLET, Parent.GENERATED,
	// itemLoc("iodinetablet"));

	for (SubtypeItemUpgrade upgrade : SubtypeItemUpgrade.values()) {
	    layeredBuilder(VoltaicItems.ITEMS_UPGRADE.getValue(upgrade), Parent.GENERATED,
		    itemLoc("upgrade/" + upgrade.tag())).transforms().transform(ItemDisplayContext.GUI).scale(0.8F)
		    .end();
	}

    }

    @Override
    public String getName() {
	return "Item Models: " + modID;
    }

}
