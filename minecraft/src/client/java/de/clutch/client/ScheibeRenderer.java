package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Scheibe;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Zielscheibe in Menschenform, klappt getroffen nach hinten weg. */
class ScheibeRenderer extends EntityRenderer<Scheibe> {
	private static final ResourceLocation BILD = Clutch.id("textures/entity/scheibe.png"); private final java.util.Map<Integer, Float> kipp = new java.util.WeakHashMap<>();
	ScheibeRenderer(EntityRendererProvider.Context k) { super(k); shadowRadius = 0.3f; }
	@Override public ResourceLocation getTextureLocation(Scheibe e) { return BILD; }
	@Override public void render(Scheibe e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		float auf = Math.min(1, (e.tickCount + t) / 7); if (e.lage() != 0) { Float s = kipp.computeIfAbsent(e.getId(), k -> e.tickCount + t); auf = Math.max(0, 1 - (e.tickCount + t - s) / 5); }
		p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(-e.getYRot())); p.mulPose(Axis.XP.rotationDegrees(-88 * (1 - auf))); var c = b.getBuffer(RenderType.entityCutoutNoCull(BILD)); var q = p.last();
		ecke(c, q, -0.5f, 0, 0, 1, licht); ecke(c, q, 0.5f, 0, 1, 1, licht); ecke(c, q, 0.5f, 2, 1, 0, licht); ecke(c, q, -0.5f, 2, 0, 0, licht); p.popPose();
	}
	private static void ecke(com.mojang.blaze3d.vertex.VertexConsumer c, PoseStack.Pose q, float x, float y, float u, float v, int l) { c.addVertex(q, x, y, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(q, 0, 0, 1); }
}
