package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Wurf;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Fliegende Granate oder dichte Rauchwolke aus vielen Schwaden. */
class WurfRenderer extends EntityRenderer<Wurf> {
	private static final ResourceLocation RAUCH = Clutch.id("textures/entity/rauch.png"); private static final int SCHWADEN = 70;
	WurfRenderer(EntityRendererProvider.Context k) { super(k); }
	@Override public ResourceLocation getTextureLocation(Wurf e) { return RAUCH; }
	@Override public boolean shouldRender(Wurf e, Frustum f, double x, double y, double z) { return e.istWolke() || super.shouldRender(e, f, x, y, z); }
	@Override public void render(Wurf e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		if (!e.istWolke()) { float a = e.tickCount + t, s = (float) Math.min(1, e.getDeltaMovement().length() * 4); p.pushPose(); p.translate(0, 0.1, 0); p.mulPose(Axis.YP.rotationDegrees(a * 9 * s)); p.mulPose(Axis.XP.rotationDegrees(a * 23 * s + 80 * (1 - s))); p.scale(0.05f, 0.05f, 0.05f); p.translate(-8, -7.5f, -8); Hand.modell(Clutch.GRANATEN.get(e.art()), p, b, licht); p.popPose(); return; }
		float d = e.dichte(t), alter = e.wolke + t; if (d <= 0) return; var c = b.getBuffer(RenderType.entityTranslucent(RAUCH)); licht = Math.max(licht & 0xFFFF, 0x50) | licht & 0xFFFF0000;
		for (int i = 0; i < SCHWADEN; i++) {
			float w = i * 2.39996f + alter * 0.006f * (i % 2 == 0 ? 1 : -1), h = (i + 0.5f) / SCHWADEN, r = Wurf.RADIUS * d * Mth.sqrt(1 - h * h * 0.7f) * (0.35f + 0.6f * ((i * 7) % 10) / 9f), g = (1.5f + (i * 13 % 7) * 0.14f) * (0.4f + 0.6f * d);
			p.pushPose(); p.translate(Mth.cos(w) * r, 0.5f + h * 3.6f * d + Mth.sin(alter * 0.03f + i) * 0.12f, Mth.sin(w) * r); p.mulPose(entityRenderDispatcher.cameraOrientation()); p.mulPose(Axis.ZP.rotationDegrees(i * 67 + alter * 0.3f)); var q = p.last(); int a = (int) (d * 215), f = 200 + i * 11 % 40;
			c.addVertex(q, -g, -g, 0).setColor(f, f, f, a).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(0, 1, 0); c.addVertex(q, g, -g, 0).setColor(f, f, f, a).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(0, 1, 0);
			c.addVertex(q, g, g, 0).setColor(f, f, f, a).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(0, 1, 0); c.addVertex(q, -g, g, 0).setColor(f, f, f, a).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(0, 1, 0);
			p.popPose();
		}
	}
}
