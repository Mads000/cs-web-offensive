package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.clutch.Ding;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Beweiskiste oder Koffer, aus kleinen Blöcken zusammengesetzt. */
class DingRenderer extends EntityRenderer<Ding> {
	private final BlockRenderDispatcher bloecke;
	DingRenderer(EntityRendererProvider.Context k) { super(k); bloecke = k.getBlockRenderDispatcher(); }
	@Override public ResourceLocation getTextureLocation(Ding e) { return TextureAtlas.LOCATION_BLOCKS; }
	@Override public void render(Ding e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		if (e.art() == Ding.ZIEL || e.art() == Ding.HALTEN) { ziel(e, t, p, b); return; }
		p.pushPose(); if (e.art() == Ding.KLAPPE) { p.translate(0, 0.35 + net.minecraft.util.Mth.sin((e.tickCount + t) * 0.09f) * 0.09, 0); p.mulPose(Axis.YP.rotationDegrees((e.tickCount + t) * 2.4f)); klappe(p, b); p.popPose(); return; }
		p.mulPose(Axis.YP.rotationDegrees(-e.getYRot())); boolean blinkt = e.art() == Ding.KOFFER && e.tickCount % 16 < 8;
		if (e.art() == Ding.BEUTE) { teil(p, b, licht, Blocks.GREEN_WOOL, 0, 0, 0, 0.62f, 0.34f, 0.4f); teil(p, b, licht, Blocks.BROWN_WOOL, 0, 0.34f, 0, 0.2f, 0.1f, 0.2f); teil(p, b, 0xF000F0, Blocks.GOLD_BLOCK, 0, 0.1f, 0.2f, 0.16f, 0.16f, 0.03f); }
		else if (e.art() == Ding.BEWEIS) { teil(p, b, licht, Blocks.STRIPPED_OAK_WOOD, 0, 0, 0, 0.62f, 0.3f, 0.44f); teil(p, b, licht, Blocks.WHITE_CONCRETE, 0.05f, 0.3f, 0, 0.36f, 0.04f, 0.28f); teil(p, b, licht, Blocks.YELLOW_CONCRETE, 0, 0.1f, 0.22f, 0.63f, 0.1f, 0.02f); }
		else { teil(p, b, licht, Blocks.BLACK_CONCRETE, 0, 0, 0, 0.72f, 0.48f, 0.24f); teil(p, b, licht, Blocks.GRAY_CONCRETE, 0, 0.48f, 0, 0.24f, 0.07f, 0.06f); for (int i = -1; i < 2; i += 2) teil(p, b, licht, Blocks.GOLD_BLOCK, i * 0.2f, 0.3f, 0, 0.07f, 0.07f, 0.26f); teil(p, b, blinkt ? 0xF000F0 : licht, e.art() == Ding.LEER ? Blocks.LIME_CONCRETE : blinkt ? Blocks.REDSTONE_BLOCK : Blocks.RED_CONCRETE, 0, 0.14f, 0, 0.09f, 0.09f, 0.27f); }
		p.popPose(); super.render(e, yaw, t, p, b, licht);
	}
	private void klappe(PoseStack p, MultiBufferSource b) {
		int l = 0xF000F0; teil(p, b, l, Blocks.GOLD_BLOCK, 0, 0, 0, 0.72f, 0.5f, 0.08f); teil(p, b, l, Blocks.BLACK_CONCRETE, 0, 0.09f, 0, 0.6f, 0.04f, 0.09f); teil(p, b, l, Blocks.BLACK_CONCRETE, 0, 0.24f, 0, 0.6f, 0.04f, 0.09f);
		p.pushPose(); p.translate(-0.36, 0.53, 0); p.mulPose(Axis.ZP.rotationDegrees(16)); for (int i = 0; i < 6; i++) teil(p, b, l, i % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.BLACK_CONCRETE, 0.06f + i * 0.12f, 0, 0, 0.12f, 0.12f, 0.08f); p.popPose();
	}
	private static boolean blau;
	/** Leuchtender Ring am Boden mit Lichtsäule. */
	private static void ziel(Ding e, float t, PoseStack p, MultiBufferSource b) {
		var c = b.getBuffer(net.minecraft.client.renderer.RenderType.lightning()); var q = p.last(); blau = e.art() == Ding.HALTEN; float a = e.tickCount + t, r = blau ? 4.2f : 1.5f; int n = 20;
		for (int i = 0; i < n; i++) {
			float w = i * net.minecraft.util.Mth.TWO_PI / n, v = (i + 1) * net.minecraft.util.Mth.TWO_PI / n, x = net.minecraft.util.Mth.cos(w) * r, z = net.minecraft.util.Mth.sin(w) * r, u = net.minecraft.util.Mth.cos(v) * r, k = net.minecraft.util.Mth.sin(v) * r;
			band(c, q, x, z, u, k, 0.02f, 0.35f, 0.75f, 0.1f); for (int j = 0; j < 2; j++) { float h = (a * 0.035f + j * 0.5f) % 1 * 3; band(c, q, x, z, u, k, h, h + 0.12f, 0.6f * (1 - h / 3), 0.6f * (1 - h / 3)); } band(c, q, x * 0.2f, z * 0.2f, u * 0.2f, k * 0.2f, 0, 26, 0.28f, 0);
		}
	}
	private static void band(com.mojang.blaze3d.vertex.VertexConsumer c, PoseStack.Pose q, float x, float z, float u, float k, float y0, float y1, float a0, float a1) { for (int i = 0; i < 2; i++) { c.addVertex(q, i == 0 ? x : u, y0, i == 0 ? z : k).setColor(blau ? 0.35f : 0.4f, blau ? 0.7f : 0.95f, blau ? 1f : 0.55f, a0); c.addVertex(q, i == 0 ? u : x, y0, i == 0 ? k : z).setColor(blau ? 0.35f : 0.4f, blau ? 0.7f : 0.95f, blau ? 1f : 0.55f, a0); c.addVertex(q, i == 0 ? u : x, y1, i == 0 ? k : z).setColor(blau ? 0.35f : 0.4f, blau ? 0.7f : 0.95f, blau ? 1f : 0.55f, a1); c.addVertex(q, i == 0 ? x : u, y1, i == 0 ? z : k).setColor(blau ? 0.35f : 0.4f, blau ? 0.7f : 0.95f, blau ? 1f : 0.55f, a1); } }
	private void teil(PoseStack p, MultiBufferSource b, int licht, Block was, float x, float y, float z, float sx, float sy, float sz) { p.pushPose(); p.translate(x - sx / 2, y, z - sz / 2); p.scale(sx, sy, sz); bloecke.renderSingleBlock(was.defaultBlockState(), p, b, licht, OverlayTexture.NO_OVERLAY); p.popPose(); }
}
