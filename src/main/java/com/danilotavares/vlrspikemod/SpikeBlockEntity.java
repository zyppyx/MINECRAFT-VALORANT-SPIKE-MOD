package com.danilotavares.vlrspikemod;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animatable.processing.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Relógio da Spike, controlado pelo servidor. Começa quando o plant termina,
 * junto com o áudio spike_bips.
 */
public final class SpikeBlockEntity extends BlockEntity implements GeoBlockEntity {
    // Fases (em ticks; 20 ticks = 1 segundo). Ajuste aqui para casar com o áudio.
    public static final int MEDIUM_TICKS = 25 * 20;
    public static final int FAST_TICKS = 35 * 20;
    public static final int VERY_FAST_TICKS = 40 * 20;
    /** A explosão começa em 45,57 s no spike_bips.ogg. */
    public static final int DETONATION_TICKS = 911;
    // Explosão: a bola cresce, fica parada e volta para o centro (20 ticks = 1 segundo)
    public static final int CRESCE_TICKS = 30;
    public static final int PARADA_TICKS = 86;
    public static final int VOLTA_TICKS = 16;
    public static final int EXPLOSION_TICKS = CRESCE_TICKS + PARADA_TICKS + VOLTA_TICKS;

    /** Tamanho máximo da bola, em blocos. Vale para o visual e para o dano. */
    public static final float RAIO_EXPLOSAO = 30f;
    /** 999 corações (1 coração = 2 pontos de vida). */
    private static final float DANO = 999 * 2;

    private static final RawAnimation PLANTADA = RawAnimation.begin().thenPlayAndHold("animation.spike.plantada");
    private static final RawAnimation SLOW = RawAnimation.begin().thenPlayAndHold("animation.spike.planted.slow");
    private static final RawAnimation MEDIUM = RawAnimation.begin().thenPlayAndHold("animation.spike.planted.medium");
    private static final RawAnimation FAST = RawAnimation.begin().thenPlayAndHold("animation.spike.planted.fast");
    private static final RawAnimation VERY_FAST = RawAnimation.begin().thenPlayAndHold("animation.spike.planted.very_fast");

    // "half" é a primeira metade do movimento e "full" é a segunda
    private static final RawAnimation DEFUSE_PRIMEIRA_METADE = RawAnimation.begin().thenPlayAndHold("animation.spike.defusing.half");
    private static final RawAnimation DEFUSE_DA_METADE =
            RawAnimation.begin().thenPlayAndHold("animation.spike.defusing.full");
    /** Pose parada de quem soltou depois da metade. */
    private static final RawAnimation METADE =
            RawAnimation.begin().thenLoop("animation.spike.defusing.pose");
    private static final RawAnimation DEFUSADA = RawAnimation.begin().thenPlayAndHold("animation.spike.defused");

    /** Defuse completo: 7 s. A metade (3,5 s) fica salva. */
    public static final int DEFUSE_TICKS = 7 * 20;
    private static final int METADE_TICKS = DEFUSE_TICKS / 2;
    /** Quanto tempo a spike defusada continua no chão. */
    private static final int SUMIR_TICKS = 10 * 20;

    private long defuseStart = -1L;
    private long defusedAt = -1L;
    private boolean fromHalf;
    private boolean halfDone;
    private UUID defuser;
    private long lastUse;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private long plantedAt = -1L;

    public SpikeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIKE, pos, state);
    }

    public long getElapsedTicks() {
        return this.level == null || this.plantedAt < 0 ? 0 : Math.max(0, this.level.getGameTime() - this.plantedAt);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SpikeBlockEntity>("spike_clock", 0, state -> {
            if (isDefused()) return PlayState.STOP; // o relógio para
            long elapsed = getElapsedTicks();
            if (elapsed < 33) return state.setAndContinue(PLANTADA); // 1.63s: peças descendo
            if (elapsed < MEDIUM_TICKS) return state.setAndContinue(SLOW);
            if (elapsed < FAST_TICKS) return state.setAndContinue(MEDIUM);
            if (elapsed < VERY_FAST_TICKS) return state.setAndContinue(FAST);
            return state.setAndContinue(VERY_FAST);
        }));
        // Segundo controller: mexe nas peças sem parar o giro do tubo
        controllers.add(new AnimationController<SpikeBlockEntity>("defuse", 0, state -> {

            if (isDefused()) {
                return state.setAndContinue(DEFUSADA);
            }

            if (defuseStart >= 0) {
                if(fromHalf || halfDone){
                    return (state.setAndContinue(DEFUSE_DA_METADE));
                }
                return state.setAndContinue(DEFUSE_PRIMEIRA_METADE);
            }
            if (halfDone) return state.setAndContinue(METADE);
            state.controller().forceAnimationReset();
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    public boolean isDefused() {
        return this.defusedAt >= 0;
    }

    /** Chamado a cada clique; segurando o botão, o jogo repete o clique a cada 4 ticks. */
    public void defusar(ServerPlayer player) {
        if (isDefused() || plantedAt < 0 || getElapsedTicks() >= DETONATION_TICKS) return;
        if (defuser != null && !defuser.equals(player.getUUID())) return; // já tem alguém defusando
        lastUse = level.getGameTime();
        if (defuser == null) {
            defuser = player.getUUID();
            defuseStart = lastUse;
            fromHalf = halfDone;
            level.playSound(null, worldPosition, fromHalf ? ModSounds.DEFUSE_METADE : ModSounds.DEFUSE,
                    SoundSource.BLOCKS, 2f, 1f);
            sincronizar();
        }
    }

    private void tickDefuse(ServerLevel server) {
        if (defuseStart < 0) return;
        Player player = defuser == null ? null : server.getPlayerByUUID(defuser);
        long agora = server.getGameTime();
        if (player == null || !player.isAlive() || agora - lastUse > 6
                || !player.getMainHandItem().is(ModDefuser.DEFUSER)
                || player.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 25) {
            defuser = null;
            defuseStart = -1L;
            ModSounds.parar(server, ModSounds.DEFUSE);
            ModSounds.parar(server, ModSounds.DEFUSE_METADE);
            sincronizar();
            return;
        }
        long feito = agora - defuseStart + (fromHalf ? METADE_TICKS : 0);
        if (feito >= METADE_TICKS && !halfDone) {
            halfDone = true;
            sincronizar();
        }
        player.displayClientMessage(Component.literal("Defusando " + feito * 100 / DEFUSE_TICKS + "%"), true);
        if (feito >= DEFUSE_TICKS) {
            defusedAt = agora;
            defuser = null;
            defuseStart = -1L;
            ModSounds.parar(server, ModSounds.BIPS);
            server.playSound(
                    null,
                    worldPosition,
                    ModSounds.SPIKE_DEFUSED,
                    SoundSource.BLOCKS,
                    2.0f,
                    1.0f
            );
            sincronizar();
        }
    }

    private void sincronizar() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SpikeBlockEntity spike) {
        if (!(level instanceof ServerLevel server)) return;
        if (spike.plantedAt < 0) {
            spike.plantedAt = level.getGameTime();
            spike.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
            // Fumacinha no chão quando a spike é colocada
            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D,
                    15, 0.3D, 0.02D, 0.3D, 0.01D);
            return;
        }

        spike.tickDefuse(server);
        BlockState estadoAtual = level.getBlockState(pos);

        if (estadoAtual.hasProperty(SpikeBlock.NIVEL_LUZ)) {

            int novoNivel = 0;

            if (!spike.isDefused()) {

                long elapsedLuz = spike.getElapsedTicks();

                // A iluminação começa assim que a Spike é plantada.
                float progresso = (float) elapsedLuz / DETONATION_TICKS;

                progresso = Math.max(0f, Math.min(1f, progresso));

// Crescimento suavizado da iluminação
                float intensidade = (float) Math.sqrt(progresso);

                novoNivel = Math.round(intensidade * 15f);
            }

            int nivelAtual = estadoAtual.getValue(SpikeBlock.NIVEL_LUZ);

            if (nivelAtual != novoNivel) {

                level.setBlock(
                        pos,
                        estadoAtual.setValue(SpikeBlock.NIVEL_LUZ, novoNivel),
                        3
                );
            }
        }
        if (spike.isDefused()) {
            if (level.getGameTime() - spike.defusedAt >= SUMIR_TICKS) level.removeBlock(pos, false);
            return;
        }

        long elapsed = spike.getElapsedTicks();
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;

        // Faíscas da fase média até a explosão
        if (elapsed >= MEDIUM_TICKS && elapsed < DETONATION_TICKS && elapsed % 4 == 0) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 6, 0.25D, 0.4D, 0.25D, 0.05D);
        }

        // Enquanto a bola cresce e fica parada, mata quem ela alcançar
        long desde = elapsed - DETONATION_TICKS;
        if (desde >= 0 && desde < CRESCE_TICKS + PARADA_TICKS) {
            float p = Math.min(1f, (float) desde / CRESCE_TICKS);
            double raio = RAIO_EXPLOSAO * (1f - (1f - p) * (1f - p) * (1f - p));
            Vec3 centro = new Vec3(x, pos.getY() + 0.6D, z);
            AABB area = new AABB(centro, centro).inflate(raio);
            DamageSource danoSpike = ModDamageTypes.spike(server);

            for (LivingEntity alvo : server.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && e.getBoundingBox().distanceToSqr(centro) <= raio * raio)) {

                alvo.hurtServer(server, danoSpike, DANO);
            }
        }

        if (elapsed >= DETONATION_TICKS + EXPLOSION_TICKS) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        // Só corta o áudio se a spike for removida antes de explodir
        if (this.level instanceof ServerLevel server && getElapsedTicks() < DETONATION_TICKS && !isDefused()) {
            ModSounds.parar(server, ModSounds.BIPS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("PlantedAt", this.plantedAt);
        tag.putLong("DefuseStart", this.defuseStart);
        tag.putLong("DefusedAt", this.defusedAt);
        tag.putBoolean("FromHalf", this.fromHalf);
        tag.putBoolean("HalfDone", this.halfDone);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.plantedAt = tag.getLong("PlantedAt").orElse(-1L);
        this.defuseStart = tag.getLong("DefuseStart").orElse(-1L);
        this.defusedAt = tag.getLong("DefusedAt").orElse(-1L);
        this.fromHalf = tag.getBoolean("FromHalf").orElse(false);
        this.halfDone = tag.getBoolean("HalfDone").orElse(false);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}