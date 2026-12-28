package com.danilotavares.vlrspikemod.client.mixin;

import com.danilotavares.vlrspikemod.ModBlocks;
import com.danilotavares.vlrspikemod.SpikeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders a two-handed first-person plant sequence. The player's own skin is
 * used for both arms; no vanilla use-animation is involved.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class SpikeFirstPersonArmsMixin {
    @Shadow
    private void renderPlayerArm(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                 float equippedProgress, float swingProgress, HumanoidArm arm) {
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void vlrspike$startPlantingPose(AbstractClientPlayer player, float partialTick,
                                             float pitch, InteractionHand hand, float swingProgress,
                                             ItemStack stack, float equippedProgress,
                                             PoseStack poseStack, MultiBufferSource buffer,
                                             int packedLight, CallbackInfo callbackInfo) {
        if (!vlrspike$isPlanting(player, hand, stack)) {
            return;
        }

        float elapsed = SpikeItem.PLANT_DURATION_TICKS - player.getUseItemRemainingTicks() + partialTick;
        float progress = Math.clamp(elapsed / SpikeItem.PLANT_DURATION_TICKS, 0.0F, 1.0F);
        HumanoidArm offhandArm = player.getMainArm().getOpposite();
        float side = offhandArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        // Key poses match the plant motion: bring both hands forward, hold the
        // Spike while it is set down, then pull the free hand back.
        float reach = progress < 0.58F
                ? progress / 0.58F
                : Math.max(0.0F, 1.0F - (progress - 0.76F) / 0.24F);
        float settle = progress < 0.58F ? 0.0F : Math.min((progress - 0.58F) / 0.18F, 1.0F);

        poseStack.pushPose();
        // Kept high enough to remain visible on the normal first-person FOV.
        poseStack.translate(side * (0.18F + 0.12F * reach), -0.03F - 0.12F * reach + 0.10F * settle,
                -0.32F - 0.20F * reach);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-side * (22.0F + 24.0F * reach)));
        poseStack.mulPose(Axis.XP.rotationDegrees(-22.0F - 48.0F * reach + 20.0F * settle));
        renderPlayerArm(poseStack, buffer, packedLight, equippedProgress, swingProgress, offhandArm);
        poseStack.popPose();

        // This transform is deliberately left on the stack until TAIL, so the
        // normal item renderer draws the Spike in the custom main-hand pose.
        HumanoidArm mainArm = player.getMainArm();
        float mainSide = mainArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        poseStack.pushPose();
        poseStack.translate(-mainSide * 0.22F * reach, 0.32F - 0.10F * reach,
                -0.04F - 0.20F * reach);
        poseStack.mulPose(Axis.ZP.rotationDegrees(mainSide * (12.0F + 18.0F * reach)));
        poseStack.mulPose(Axis.XP.rotationDegrees(-18.0F - 42.0F * reach + 16.0F * settle));
    }

    @Inject(method = "renderArmWithItem", at = @At("TAIL"))
    private void vlrspike$endPlantingPose(AbstractClientPlayer player, float partialTick,
                                           float pitch, InteractionHand hand, float swingProgress,
                                           ItemStack stack, float equippedProgress,
                                           PoseStack poseStack, MultiBufferSource buffer,
                                           int packedLight, CallbackInfo callbackInfo) {
        if (vlrspike$isPlanting(player, hand, stack)) {
            poseStack.popPose();
        }
    }

    private static boolean vlrspike$isPlanting(AbstractClientPlayer player, InteractionHand hand,
                                                ItemStack stack) {
        return hand == InteractionHand.MAIN_HAND
                && stack.is(ModBlocks.SPIKE_ITEM)
                && player.isUsingItem();
    }
}
