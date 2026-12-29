package com.danilotavares.vlrspikemod;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

/** Só avisa quem tenta defusar sem o defusador. */
public final class Defuse {
    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player instanceof ServerPlayer serverPlayer && hand == InteractionHand.MAIN_HAND
                    && !player.isSpectator() && !player.getMainHandItem().is(ModDefuser.DEFUSER)
                    && level.getBlockEntity(hit.getBlockPos()) instanceof SpikeBlockEntity spike
                    && !spike.isDefused()) {
                serverPlayer.displayClientMessage(Component.literal("Você precisa do defusador"), true);
            }
            return InteractionResult.PASS;
        });
    }
}
