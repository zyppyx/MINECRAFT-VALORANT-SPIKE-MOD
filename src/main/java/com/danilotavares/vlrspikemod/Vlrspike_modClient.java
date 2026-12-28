package com.danilotavares.vlrspikemod.client;
import com.danilotavares.vlrspikemod.SpikeEfeitosLayer;
import com.danilotavares.vlrspikemod.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.renderer.layer.CustomBoneTextureGeoLayer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class Vlrspike_modClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Spike na mão: modelo com braços + animação de plantar
		SpikeItem.jogadorPlantando = () -> {
			LocalPlayer player = Minecraft.getInstance().player;
			return player != null && player.isUsingItem() && player.getUseItem().getItem() instanceof SpikeItem;
		};
		((SpikeItem) ModBlocks.SPIKE_ITEM).renderProvider.setValue(new GeoRenderProvider() {
			private GeoItemRenderer<SpikeItem> renderer;

			@Override
			public GeoItemRenderer<?> getGeoItemRenderer() {
				if (this.renderer == null) {
					this.renderer = new GeoItemRenderer<>(
							new DefaultedItemGeoModel<SpikeItem>(Vlrspike_mod.id("spike")));
					// Desenha só os braços com a skin do jogador
					this.renderer.addRenderLayer(skinDoBraco(this.renderer, "right_arm"));
					this.renderer.addRenderLayer(skinDoBraco(this.renderer, "left_arm"));
				}
				return this.renderer;
			}
		});

		BlockEntityRendererRegistry.register(com.danilotavares.vlrspikemod.ModBlockEntities.SPIKE, context -> {
			GeoBlockRenderer<SpikeBlockEntity> renderer = new GeoBlockRenderer<SpikeBlockEntity>(
					new DefaultedBlockGeoModel<SpikeBlockEntity>(Vlrspike_mod.id("spike")) {
						// O padrão é "cutout", que desenha o halo como bloco sólido e tapa o tubo
						@Override
						public RenderType getRenderType(GeoRenderState renderState, ResourceLocation texture) {
							return RenderType.entityTranslucent(texture);
						}
					}) {
				// Continua desenhando os raios mesmo com o bloco fora da tela
				public boolean shouldRenderOffScreen(SpikeBlockEntity spike) {
					return true;
				}
			};
			// Usa o spike_glowmask.png para o ciano brilhar no escuro
			renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
			// Aura na fase rápida e raios na muito rápida
			renderer.addRenderLayer(new SpikeEfeitosLayer(renderer));
			return renderer;
		});
	}

	private static CustomBoneTextureGeoLayer<SpikeItem, ItemStack, GeoRenderState> skinDoBraco(
			GeoItemRenderer<SpikeItem> renderer, String osso) {
		return new CustomBoneTextureGeoLayer<SpikeItem, ItemStack, GeoRenderState>(
				renderer, osso, Vlrspike_mod.id("textures/item/spike.png")) {
			@Override
			protected ResourceLocation getTextureResource(GeoRenderState renderState) {
				return Minecraft.getInstance().player.getSkin().texture();
			}

			// O GeckoLib multiplica o UV por (textura do item / skin). O UV dos
			// braços já está no formato da skin, então a proporção tem que ser 1.
			@Override
			protected void createVerticesOfQuad(GeoRenderState renderState, GeoQuad quad, Matrix4f poseState,
												Vector3f normal, VertexConsumer buffer, float widthRatio, float heightRatio,
												int packedOverlay, int packedLight, int renderColor) {
				super.createVerticesOfQuad(renderState, quad, poseState, normal, buffer, 1f, 1f,
						packedOverlay, packedLight, renderColor);
			}
		};
	}
}