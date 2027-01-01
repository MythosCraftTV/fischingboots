package net.flyingfishboots;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.flyingfishboots.movement.BootsMovement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;

public final class FlyingFishBootsMod implements ModInitializer {
    public static final String MOD_ID = "flyingfishboots";

    @Override
    public void onInitialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BootsMovement.tick(player);
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player
                        && source.is(DamageTypeTags.IS_FALL)
                        && BootsMovement.isFallProtected(player)));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                BootsMovement.forget(handler.getPlayer()));
    }
}
