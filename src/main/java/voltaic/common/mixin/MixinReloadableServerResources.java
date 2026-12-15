package voltaic.common.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * MC 26.1: server data-component binding now runs only AFTER datapack decoding —
 * {@code ReloadableServerResources#updateComponentsAndStaticRegistryTags} applies the
 * pending binds once the reload is complete. Mod code that constructs an ItemStack or
 * FluidStack while recipes/datapacks decode therefore fails with "Components not bound
 * yet" (Holder#components) or strict-codec validation errors, which silently drops every
 * stack-typed recipe field.
 *
 * Applying the already-built PendingComponents at construction time — i.e. before the
 * reload listeners (recipes, advancements, functions) run — restores the pre-26.1
 * invariant. Vanilla applies the same list again later; Holder.Reference#bindComponents
 * is a plain field assignment, so that second apply is an idempotent no-op.
 */
@Mixin(ReloadableServerResources.class)
public class MixinReloadableServerResources {

    @Inject(method = "<init>", at = @At("TAIL"))
    private static void voltaic$applyPendingComponentsEarly(
        LayeredRegistryAccess<RegistryLayer> fullLayers,
        HolderLookup.Provider loadingContext,
        FeatureFlagSet enabledFeatures,
        Commands.CommandSelection commandSelection,
        List<Registry.PendingTags<?>> postponedTags,
        PermissionSet functionCompilationPermissions,
        List<DataComponentInitializers.PendingComponents<?>> newComponents,
        CallbackInfo ci
    ) {
        newComponents.forEach(DataComponentInitializers.PendingComponents::apply);
    }
}