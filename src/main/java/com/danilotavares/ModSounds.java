package com.danilotavares.vlrspikemod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class ModSounds {
    /** Toca quando o jogador começa a plantar. */
    public static final SoundEvent PLANT = registrar("spike_plant");
    /** Toca quando a spike vira bloco: bips e explosão. */
    public static final SoundEvent BIPS = registrar("spike_bips");

    /** Defuse do começo (7 s). */
    public static final SoundEvent DEFUSE = registrar("spike_defuse");
    /** Defuse retomado da metade (3,5 s). */
    public static final SoundEvent DEFUSE_METADE = registrar("spike_defuse_half");

    public static final SoundEvent SPIKE_DEFUSED = registrar("spike_defused");

    private static SoundEvent registrar(String nome) {
        ResourceLocation id = Vlrspike_mod.id(nome);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    public static void parar(ServerLevel level, SoundEvent som) {
        var pacote = new ClientboundStopSoundPacket(som.location(), SoundSource.BLOCKS);
        level.players().forEach(p -> p.connection.send(pacote));
    }
}