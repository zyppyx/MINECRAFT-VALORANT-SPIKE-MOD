package com.danilotavares.vlrspikemod.client;

import net.fabricmc.api.ClientModInitializer;
import com.danilotavares.vlrspikemod.SpikeBlockEntity;
import com.danilotavares.vlrspikemod.Vlrspike_mod;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import com.danilotavares.vlrspikemod.ModBlocks;
import com.danilotavares.vlrspikemod.SpikeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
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
					});
			// Usa o spike_glowmask.png para o ciano brilhar no escuro
			renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
			return renderer;
		});
	}
}
