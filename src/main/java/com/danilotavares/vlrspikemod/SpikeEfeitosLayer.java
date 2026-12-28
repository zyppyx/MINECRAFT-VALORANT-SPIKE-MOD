package com.danilotavares.vlrspikemod;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Aura (fase rápida) e raios de luz (fase muito rápida) em volta da spike. */
public final class SpikeEfeitosLayer extends GeoRenderLayer<SpikeBlockEntity, Void, GeoRenderState> {
    private static final DataTicket<Float> TEMPO = DataTicket.create("spike_tempo", Float.class);
    /** Altura do centro dos efeitos, em blocos. */
    private static final float ALTURA = 0.6f;

    public SpikeEfeitosLayer(GeoRenderer<SpikeBlockEntity, Void, GeoRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void addRenderData(SpikeBlockEntity spike, Void nada, GeoRenderState renderState) {
        renderState.addGeckolibData(TEMPO, spike.isDefused() ? 0f : (float) spike.getElapsedTicks());
    }

    @Override
    public void render(GeoRenderState renderState, PoseStack poseStack, BakedGeoModel model, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, int packedLight, int packedOverlay, int renderColor) {
        float tempo = renderState.getOrDefaultGeckolibData(TEMPO, 0f)
                + renderState.getOrDefaultGeckolibData(DataTickets.PARTIAL_TICK, 0f);
        if (tempo < SpikeBlockEntity.FAST_TICKS) return;
        if (tempo >= SpikeBlockEntity.DETONATION_TICKS) {
            explosao(poseStack, bufferSource, tempo - SpikeBlockEntity.DETONATION_TICKS);
            return;
        }

        VertexConsumer luz = bufferSource.getBuffer(RenderType.dragonRays());
        poseStack.pushPose();
        poseStack.translate(0f, ALTURA, 0f);

        // Aura: três esferas fracas, paradas
        esfera(luz, poseStack.last().pose(), 0.45f, 45);
        esfera(luz, poseStack.last().pose(), 0.60f, 25);
        esfera(luz, poseStack.last().pose(), 0.78f, 12);

        if (tempo >= SpikeBlockEntity.VERY_FAST_TICKS) {
            raios(luz, poseStack, tempo);
        }
        poseStack.popPose();
    }

    /** Bola preta: cresce, para e volta para o centro até sumir. */
    private void explosao(PoseStack poseStack, MultiBufferSource bufferSource, float t) {
        float tamanho; // de 0 a 1
        if (t < SpikeBlockEntity.CRESCE_TICKS) {
            float p = t / SpikeBlockEntity.CRESCE_TICKS;
            tamanho = 1f - (1f - p) * (1f - p) * (1f - p); // rápido e freando
        } else if (t < SpikeBlockEntity.CRESCE_TICKS + SpikeBlockEntity.PARADA_TICKS) {
            tamanho = 1f;
        } else {
            float p = (t - SpikeBlockEntity.CRESCE_TICKS - SpikeBlockEntity.PARADA_TICKS)
                    / SpikeBlockEntity.VOLTA_TICKS;
            tamanho = Math.max(0f, 1f - p * p);
        }
        if (tamanho <= 0f) return;

        poseStack.pushPose();
        poseStack.translate(0f, ALTURA, 0f);
        bola(bufferSource.getBuffer(RenderType.debugQuads()), poseStack.last().pose(), SpikeBlockEntity.RAIO_EXPLOSAO * tamanho);

        // Raios saindo de dentro da bola
        float escala = SpikeBlockEntity.RAIO_EXPLOSAO * tamanho / 3f;
        poseStack.scale(escala, escala, escala);
        raios(bufferSource.getBuffer(RenderType.dragonRays()), poseStack,
                SpikeBlockEntity.DETONATION_TICKS);
        poseStack.popPose();
    }

    /** Preta em cima, com faixas claras na parte de baixo. */
    private static void bola(VertexConsumer buffer, Matrix4f m, float raio) {
        int aneis = 32;
        int fatias = 48;
        for (int i = 0; i < aneis; i++) {
            for (int j = 0; j < fatias; j++) {
                int[][] cantos = { { i, j }, { i + 1, j }, { i + 1, j + 1 }, { i, j + 1 } };
                for (int[] canto : cantos) {
                    Vector3f v = ponto(raio, canto[0], canto[1], aneis, fatias);
                    float altura = v.y / raio; // -1 embaixo, 1 em cima
                    double volta = 2 * Math.PI * canto[1] / fatias;
                    double onda = Math.sin(altura * 14 + Math.sin(volta * 3) * 1.5);
                    float faixa = (float) Math.pow(Math.max(0, onda), 4);
                    float forca = Math.max(0f, Math.min(1f, (0.55f - altura) * 1.6f));
                    int cinza = (int) (8 + forca * (30 + faixa * 170));
                    buffer.addVertex(m, v.x, v.y, v.z).setColor(cinza, cinza, cinza, 255);
                }
            }
        }
    }

    /** Raios no estilo da morte do Ender Dragon: aparecem aos poucos e giram. */
    private static void raios(VertexConsumer luz, PoseStack poseStack, float tempo) {
        float progresso = (tempo - SpikeBlockEntity.VERY_FAST_TICKS)
                / (SpikeBlockEntity.DETONATION_TICKS - SpikeBlockEntity.VERY_FAST_TICKS);
        int quantidade = 4 + (int) (progresso * 36);
        Random sorteio = new Random(432L); // mesma semente: os raios não "piscam"

        for (int i = 0; i < quantidade; i++) {
            Quaternionf giro = new Quaternionf().rotationXYZ(
                    sorteio.nextFloat() * 6.28f + tempo * 0.01f,
                    sorteio.nextFloat() * 6.28f + tempo * 0.015f,
                    sorteio.nextFloat() * 6.28f);
            float tamanho = (1f + sorteio.nextFloat() * 2.5f) * (0.5f + progresso);
            float largura = tamanho * 0.12f;

            poseStack.pushPose();
            poseStack.mulPose(giro);
            Matrix4f m = poseStack.last().pose();
            Vector3f a = new Vector3f(-largura, tamanho, -largura * 0.6f);
            Vector3f b = new Vector3f(largura, tamanho, -largura * 0.6f);
            Vector3f c = new Vector3f(0, tamanho, largura);
            face(luz, m, a, b);
            face(luz, m, b, c);
            face(luz, m, c, a);
            poseStack.popPose();
        }
    }

    /** Um lado do raio: branco no centro, ciano transparente na ponta. */
    private static void face(VertexConsumer luz, Matrix4f m, Vector3f a, Vector3f b) {
        luz.addVertex(m, 0, 0, 0).setColor(255, 255, 255, 200);
        luz.addVertex(m, a.x, a.y, a.z).setColor(80, 240, 255, 0);
        luz.addVertex(m, b.x, b.y, b.z).setColor(80, 240, 255, 0);
    }

    private static void esfera(VertexConsumer luz, Matrix4f m, float raio, int alfa) {
        int aneis = 8;
        int fatias = 16;
        for (int i = 0; i < aneis; i++) {
            for (int j = 0; j < fatias; j++) {
                Vector3f a = ponto(raio, i, j, aneis, fatias);
                Vector3f b = ponto(raio, i + 1, j, aneis, fatias);
                Vector3f c = ponto(raio, i + 1, j + 1, aneis, fatias);
                Vector3f d = ponto(raio, i, j + 1, aneis, fatias);
                for (Vector3f v : new Vector3f[] { a, b, c, a, c, d }) {
                    luz.addVertex(m, v.x, v.y, v.z).setColor(80, 240, 255, alfa);
                }
            }
        }
    }

    private static Vector3f ponto(float raio, int i, int j, int aneis, int fatias) {
        double vertical = Math.PI * i / aneis;
        double volta = 2 * Math.PI * j / fatias;
        return new Vector3f(
                (float) (raio * Math.sin(vertical) * Math.cos(volta)),
                (float) (raio * Math.cos(vertical)),
                (float) (raio * Math.sin(vertical) * Math.sin(volta)));
    }
}