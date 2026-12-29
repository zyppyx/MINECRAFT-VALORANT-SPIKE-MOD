package com.danilotavares.vlrspikemod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Raios de luz que saem da frente do defusador durante o defuse. */
public final class DefuserRaios {
    // Ajuste aqui de onde os raios saem, em blocos, a partir dos olhos
    private static final double FRENTE = 0.295;
    private static final double LADO = -0.15; // negativo = esquerda, positivo = direita
    private static final double BAIXO = 0.1;

    private static final int QUANTIDADE = 14;
    private static final double COMPRIMENTO = 1.8; // em blocos
    private static final double LARGURA = 0.16;    // na ponta
    private static final int ALFA = 70;            // 0 = invisível, 255 = sólido

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(DefuserRaios::desenhar);
    }

    private static void desenhar(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || context.consumers() == null
                || !mc.options.keyUse.isDown() || !mc.options.getCameraType().isFirstPerson()
                || !player.getMainHandItem().is(ModDefuser.DEFUSER)
                || !(mc.hitResult instanceof BlockHitResult hit)
                || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof SpikeBlockEntity spike)
                || spike.isDefused()) {
            return;
        }

        float parcial = context.tickCounter().getGameTimeDeltaPartialTick(true);
        double tempo = mc.level.getGameTime() + parcial;

        Vec3 frente = player.getViewVector(parcial);
        Vec3 direita = frente.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 cima = direita.cross(frente);
        Vec3 origem = player.getEyePosition(parcial)
                .add(frente.scale(FRENTE)).add(direita.scale(LADO)).subtract(cima.scale(BAIXO));
        Vec3 camera = context.camera().getPosition();
        PoseStack pose = context.matrixStack();
        VertexConsumer luz = context.consumers().getBuffer(RenderType.dragonRays());

        // Leque de raios saindo para a frente do defusador
        for (int i = 0; i < QUANTIDADE; i++) {
            double angulo = Math.PI * 2 * i / QUANTIDADE + tempo * 0.04;
            double abertura = 0.25 + 0.35 * ((i * 7) % 5) / 4.0; // uns mais abertos que outros
            Vec3 direcao = frente
                    .add(direita.scale(Math.cos(angulo) * abertura))
                    .add(cima.scale(Math.sin(angulo) * abertura))
                    .normalize();
            double pulso = 0.85 + 0.15 * Math.sin(tempo * 0.3 + i * 2.1);
            Vec3 ponta = origem.add(direcao.scale(COMPRIMENTO * pulso));
            Vec3 lado = direcao.cross(frente).normalize();

            vertice(luz, pose, origem.subtract(camera), ALFA);
            vertice(luz, pose, ponta.add(lado.scale(LARGURA)).subtract(camera), 0);
            vertice(luz, pose, ponta.subtract(lado.scale(LARGURA)).subtract(camera), 0);
        }
        // Brilho na frente do defusador
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            double b = Math.PI * 2 * (i + 1) / 12;
            vertice(luz, pose, origem.subtract(camera), 140);
            vertice(luz, pose, origem.add(direita.scale(Math.cos(a) * 0.08))
                    .add(cima.scale(Math.sin(a) * 0.06)).subtract(camera), 0);
            vertice(luz, pose, origem.add(direita.scale(Math.cos(b) * 0.06))
                    .add(cima.scale(Math.sin(b) * 0.06)).subtract(camera), 0);
        }
    }

    private static void vertice(VertexConsumer luz, PoseStack pose, Vec3 p, int alfa) {
        luz.addVertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z)
                .setColor(255, 255, 255, alfa);
    }
}