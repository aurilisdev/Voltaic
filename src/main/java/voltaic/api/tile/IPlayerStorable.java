package voltaic.api.tile;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.entity.LivingEntity;

public interface IPlayerStorable {

    void setPlayer(LivingEntity player);

    @Nullable
    UUID getPlayerID();

}
