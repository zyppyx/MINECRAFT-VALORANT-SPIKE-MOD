package com.danilotavares.vlrspikemod;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.layer.CustomBoneTextureGeoLayer;

/** Renderer do defusador na mão, com os braços usando a skin do jogador. */
public final class DefuserClient {
	public static void init() {
		((DefuserItem) ModDefuser.DEFUSER).renderProvider.setValue(new GeoRenderProvider() {
			private GeoItemRenderer<DefuserItem> renderer;

			@Override
			public GeoItemRenderer<?> getGeoItemRenderer() {
				if (this.renderer == null) {
					this.renderer = new GeoItemRenderer<>(
							new DefaultedItemGeoModel<DefuserItem>(Vlrspike_mod.id("defuser")));
					this.renderer.addRenderLayer(skinDoBraco(this.renderer, "right_arm"));
					this.renderer.addRenderLayer(skinDoBraco(this.renderer, "left_arm"));
				}
				return this.renderer;
			}
		});
	}

	private static CustomBoneTextureGeoLayer<DefuserItem, ItemStack, GeoRenderState> skinDoBraco(
			GeoItemRenderer<DefuserItem> renderer, String osso) {
		return new CustomBoneTextureGeoLayer<DefuserItem, ItemStack, GeoRenderState>(
				renderer, osso, Vlrspike_mod.id("textures/item/defuser.png")) {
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
