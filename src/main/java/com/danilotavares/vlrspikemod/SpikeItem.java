package com.danilotavares.vlrspikemod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.apache.commons.lang3.mutable.MutableObject;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animatable.processing.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Spike só é colocada quando o tempo de plant termina.
 */
public final class SpikeItem extends BlockItem implements GeoItem {
    private static final RawAnimation PARADA = RawAnimation.begin().thenLoop("animation.spike.parada");
    private static final RawAnimation PLANTAR = RawAnimation.begin().thenPlayAndHold("animation.spike.plantar");

    /** Preenchidos pelo Vlrspike_modClient. */
    public static BooleanSupplier jogadorPlantando = () -> false;
    public final MutableObject<GeoRenderProvider> renderProvider = new MutableObject<>();

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Mesma duração da animation.spike.plantar (4.2s). */
    public static final int PLANT_DURATION_TICKS = 84;

    private static final Map<UUID, UseOnContext> PENDING_PLACEMENTS = new ConcurrentHashMap<>();

    public SpikeItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return super.useOn(context);
        }

        if (!context.getLevel().isClientSide) {
            PENDING_PLACEMENTS.put(player.getUUID(), context);
            // Som 1: começou a plantar
            context.getLevel().playSound(null, player.blockPosition(), ModSounds.PLANT,
                    SoundSource.BLOCKS, 1.5f, 1f);
        }

        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return PLANT_DURATION_TICKS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel server && entity instanceof Player player) {
            UseOnContext context = PENDING_PLACEMENTS.remove(player.getUUID());
            ModSounds.parar(server, ModSounds.PLANT);
            if (context != null && context.getItemInHand() == stack) {
                BlockPos pos = new BlockPlaceContext(context).getClickedPos();
                // Som 2: só toca se a spike virou bloco mesmo
                if (super.useOn(context).consumesAction()) {
                    level.playSound(null, pos, ModSounds.BIPS, SoundSource.BLOCKS, 3f, 1f);
                    // No criativo o jogo não gasta o item: tiramos nós mesmos.
                    // O cooldown evita começar outro plant com o botão ainda apertado.
                    if (player.getAbilities().instabuild) {
                        player.getCooldowns().addCooldown(stack, 20);
                        stack.shrink(1);
                    } else if (!stack.isEmpty()) {
                        player.getCooldowns().addCooldown(stack, 20);
                    }
                }
            }
        }

        return stack;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level instanceof ServerLevel server && entity instanceof Player player) {
            PENDING_PLACEMENTS.remove(player.getUUID());
            ModSounds.parar(server, ModSounds.PLANT);
        }

        return true;
    }

    /** Cancela o som também quando o jogador troca de item no meio do plant. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (entity instanceof Player player && !player.isUsingItem()
                && PENDING_PLACEMENTS.remove(player.getUUID()) != null) {
            ModSounds.parar(level, ModSounds.PLANT);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SpikeItem>("plant", 0,
                state -> state.setAndContinue(jogadorPlantando.getAsBoolean() ? PLANTAR : PARADA)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(this.renderProvider.getValue());
    }
}