package voltaic.registers;

import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import voltaic.Voltaic;
import voltaic.api.gas.Gas;
import voltaic.prefab.utilities.VoltaicTextUtils;
import voltaic.prefab.utilities.math.Color;

public class VoltaicGases {

    public static final ConcurrentHashMap<Holder<Fluid>, Gas> MAPPED_GASSES = new ConcurrentHashMap<>();

    public static final Identifier GAS_REGISTRY_LOC = Voltaic.rl("gases");
    public static final ResourceKey<Registry<Gas>> GAS_REGISTRY_KEY = ResourceKey.createRegistryKey(GAS_REGISTRY_LOC);
    public static final DeferredRegister<Gas> GASES = DeferredRegister.create(GAS_REGISTRY_KEY, Voltaic.ID);
    /**
     * MC 26.4 removed {@code DeferredRegister#makeRegistry}: the registry is
     * created on the mod bus' {@code NewRegistryEvent} instead (see
     * {@code UnifiedVoltaicRegister#register}), which fires after every mod
     * constructor but before any {@code RegisterEvent}. The field is thus always
     * assigned before first use; do not read it during class initialization.
     */
    @SuppressWarnings("null") // Registered in voltaic.registers.UnifiedVoltaicRegister#register
    public static Registry<Gas> GAS_REGISTRY;

    public static final DeferredHolder<Gas, Gas> EMPTY = GASES.register("empty",
	    () -> new Gas(Holder.direct(Items.AIR), VoltaicTextUtils.gas("empty"), Color.WHITE));

}
