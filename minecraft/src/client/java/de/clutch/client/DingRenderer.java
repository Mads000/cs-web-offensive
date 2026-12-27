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
		p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(-e.getYRot())); boolean blinkt = e.art() == Ding.KOFFER && e.tickCount % 16 < 8;
		if (e.art() == Ding.BEWEIS) { teil(p, b, licht, Blocks.STRIPPED_OAK_WOOD, 0, 0, 0, 0.62f, 0.3f, 0.44f); teil(p, b, licht, Blocks.WHITE_CONCRETE, 0.05f, 0.3f, 0, 0.36f, 0.04f, 0.28f); teil(p, b, licht, Blocks.YELLOW_CONCRETE, 0, 0.1f, 0.22f, 0.63f, 0.1f, 0.02f); }
		else { teil(p, b, licht, Blocks.BLACK_CONCRETE, 0, 0, 0, 0.72f, 0.48f, 0.24f); teil(p, b, licht, Blocks.GRAY_CONCRETE, 0, 0.48f, 0, 0.24f, 0.07f, 0.06f); for (int i = -1; i < 2; i += 2) teil(p, b, licht, Blocks.GOLD_BLOCK, i * 0.2f, 0.3f, 0, 0.07f, 0.07f, 0.26f); teil(p, b, blinkt ? 0xF000F0 : licht, e.art() == Ding.LEER ? Blocks.LIME_CONCRETE : blinkt ? Blocks.REDSTONE_BLOCK : Blocks.RED_CONCRETE, 0, 0.14f, 0, 0.09f, 0.09f, 0.27f); }
		p.popPose(); super.render(e, yaw, t, p, b, licht);
	}
	private void teil(PoseStack p, MultiBufferSource b, int licht, Block was, float x, float y, float z, float sx, float sy, float sz) { p.pushPose(); p.translate(x - sx / 2, y, z - sz / 2); p.scale(sx, sy, sz); bloecke.renderSingleBlock(was.defaultBlockState(), p, b, licht, OverlayTexture.NO_OVERLAY); p.popPose(); }
}
