package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Drohne;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Kameradrohne mit vier Rotoren, Kamera am Bauch und rotem Aufnahmelicht. */
class DrohneRenderer extends EntityRenderer<Drohne> {
	private static final ResourceLocation LACK = Clutch.id("textures/entity/lack.png");
	DrohneRenderer(EntityRendererProvider.Context k) { super(k); shadowRadius = 0.3f; }
	@Override public ResourceLocation getTextureLocation(Drohne e) { return LACK; }
	@Override public void render(Drohne e, float yaw, float t, PoseStack p, MultiBufferSource b, int l) {
		VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(LACK)); float a = e.tickCount + t; p.pushPose(); p.translate(0, 0.15, 0); p.mulPose(Axis.YP.rotationDegrees(-yaw)); p.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(a * 0.13) * 4));
		FahrzeugRenderer.k(p, c, l, 0x24282E, -.16f, -.05f, -.22f, .16f, .07f, .22f); FahrzeugRenderer.k(p, c, l, 0xD9623A, -.17f, .02f, -.1f, .17f, .05f, .1f); boolean an = (int) a / 8 % 2 == 0; FahrzeugRenderer.k(p, c, an ? 0xF000F0 : l, an ? 0xFF2020 : 0x601010, -.03f, .07f, .12f, .03f, .11f, .18f);
		for (int i = -1; i < 2; i += 2) for (int j = -1; j < 2; j += 2) { p.pushPose(); p.translate(i * .32, .04, j * .32); p.mulPose(Axis.YP.rotationDegrees(i * j * 45)); FahrzeugRenderer.k(p, c, l, 0x3A4048, -.025f, -.03f, -.24f, .025f, .02f, .24f); p.popPose(); p.pushPose(); p.translate(i * .36, .1, j * .36); FahrzeugRenderer.k(p, c, l, 0x1C1F24, -.04f, -.08f, -.04f, .04f, .01f, .04f); p.mulPose(Axis.YP.rotationDegrees(a * 83 * i)); FahrzeugRenderer.k(p, c, l, 0xB0B8C0, -.24f, .01f, -.02f, .24f, .02f, .02f); p.popPose(); }
		p.translate(0, -.1, .1); p.mulPose(Axis.XP.rotationDegrees(e.getXRot())); FahrzeugRenderer.k(p, c, l, 0x14171B, -.07f, -.07f, -.08f, .07f, .06f, .1f); FahrzeugRenderer.k(p, c, l, 0x4A90D0, -.04f, -.04f, .1f, .04f, .03f, .12f); p.popPose();
	}
}
