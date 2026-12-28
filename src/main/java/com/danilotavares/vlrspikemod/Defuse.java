package com.danilotavares.vlrspikemod;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

/** Segurar o botão direito na spike plantada faz o defuse. */
public final class Defuse {
    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()
                    || !(level.getBlockEntity(hit.getBlockPos()) instanceof SpikeBlockEntity spike)) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer serverPlayer && hand == InteractionHand.MAIN_HAND) {
                spike.defusar(serverPlayer);
            }
            return InteractionResult.SUCCESS;
        });
    }
}