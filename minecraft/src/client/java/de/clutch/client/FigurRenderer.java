package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.clutch.Clutch;
import de.clutch.Figur;
import de.clutch.Passant;
import de.clutch.Puppe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Figur in Spielergröße mit zweiter Hautschicht; hebt ergeben die Hände, hält sie gefesselt hinter dem Rücken. */
class FigurRenderer<T extends Figur> extends HumanoidMobRenderer<T, PlayerModel<T>> {
	private final ResourceLocation[] haeute = new ResourceLocation[33];

	FigurRenderer(EntityRendererProvider.Context k, String art) { super(k, new Koerper<>(k), 0.5f); for (int i = 0; i < 33; i++) haeute[i] = Clutch.id("textures/entity/" + art + "/" + i + ".png"); }
	@Override public ResourceLocation getTextureLocation(T e) { return e instanceof Puppe && e.haut() == 0 ? ClutchClient.haut(0, Minecraft.getInstance().player) : haeute[Math.floorMod(e.haut(), haeute.length)]; }
	@Override public void render(T e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		if ((e instanceof de.clutch.Filmteam || e instanceof de.clutch.Kollege) && Sendung.faehrt() && entityRenderDispatcher.distanceToSqr(e) < 5) return;         // steht der Regie im Bild
		model.crouching = e.ergeben() || e.gefesselt() && e.lage() != de.clutch.Taeter.KOMMT_MIT; int hh = e.haltung(); if (hh == Figur.SITZT || hh == Figur.TIPPT) p.translate(0, -0.55, 0); else if (hh == Figur.SCHWIMMT) p.translate(0, net.minecraft.util.Mth.sin((e.tickCount + t) * 0.09f + e.getId()) * 0.06, 0); else if (hh == Figur.SHOW) { float s = schlag(e, t); int f = (int) (s / 16) % 4; p.translate(0, f == 3 ? Math.abs(net.minecraft.util.Mth.sin(s * (float) Math.PI)) * 0.35 : Math.abs(net.minecraft.util.Mth.sin(s * (float) Math.PI)) * 0.07, (f == 0 || f == 2 ? net.minecraft.util.Mth.sin(s * (float) Math.PI / 4) * 0.5 : 0)); } else if (hh == Figur.TANZT) p.translate(0, Math.abs(net.minecraft.util.Mth.sin((e.tickCount + t) * 0.32f)) * 0.12, 0); model.rightArmPose = e.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.CROSSBOW_HOLD;
		super.render(e, yaw, t, p, b, licht);
		if (hh == Figur.MUSIK) gitarre(e, t, p, b, licht); if (hh == Figur.KAMERA || hh == Figur.TON || hh == Figur.REGIE) technik(e, t, p, b, licht, hh);
		if (e instanceof Passant k && (k.rolle() == Passant.GEBER || k.rolle() == Passant.PERSON) && ClutchClient.stand.phase() == 0 | k.rolle() == Passant.PERSON) {      // Ausrufezeichen über Leuten, die etwas wollen
			p.pushPose(); p.translate(0, 2.4 + net.minecraft.util.Mth.sin((e.tickCount + t) * 0.12f) * 0.08, 0); p.mulPose(com.mojang.math.Axis.YP.rotationDegrees((e.tickCount + t) * 3)); var d = Minecraft.getInstance().getBlockRenderer(); float[][] teile = { { 0, 0.09f }, { 0.15f, 0.36f } };
			for (float[] q : teile) { p.pushPose(); p.translate(-0.06, q[0], -0.06); p.scale(0.12f, q[1], 0.12f); d.renderSingleBlock(net.minecraft.world.level.block.Blocks.YELLOW_CONCRETE.defaultBlockState(), p, b, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY); p.popPose(); }
			p.popPose();
		}
	}
	@Override protected boolean shouldShowName(T e) { return !Sendung.faehrt() && super.shouldShowName(e); }
	/** Takt der Clubmusik, 120 Schläge je Minute; alle auf der Bühne tanzen danach. */
	static float schlag(Figur e, float t) { return (e.level().getGameTime() % 1280 + t) / 10; }
	@Override protected void setupRotations(T e, PoseStack p, float alter, float yaw, float t, float gr) {
		if (e.haltung() == Figur.SHOW) { float s = schlag(e, t); if ((int) (s / 16) % 4 == 3 && s % 8 > 6) yaw += (s % 8 - 6) * 180; } super.setupRotations(e, p, alter, yaw, t, gr);
		if (e.haltung() == Figur.LIEGT) { p.translate(0, 0.16, 0.85); p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90)); } else if (e.haltung() == Figur.SCHWIMMT) { p.translate(0, 1.1, 0.6); p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-78)); }
	}
	/** Schulterkamera mit Aufnahmelicht, Tonangel oder Megafon. */
	private void technik(T e, float t, PoseStack p, MultiBufferSource b, int l, int art) {
		var c = b.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(Clutch.id("textures/entity/lack.png"))); p.pushPose(); p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-net.minecraft.util.Mth.rotLerp(t, e.yHeadRotO, e.yHeadRot)));
		if (art == Figur.KAMERA) { p.translate(-0.36, 1.62, 0.05); boolean an = e.tickCount / 10 % 2 == 0; FahrzeugRenderer.k(p, c, l, 0x24282E, -.1f, -.12f, -.3f, .1f, .14f, .3f); FahrzeugRenderer.k(p, c, l, 0x3A4048, -.08f, -.09f, .3f, .08f, .09f, .5f); FahrzeugRenderer.k(p, c, l, 0x4A90D0, -.06f, -.07f, .5f, .06f, .07f, .52f); FahrzeugRenderer.k(p, c, l, 0xD9623A, -.105f, -.02f, -.2f, .105f, .06f, .1f); FahrzeugRenderer.k(p, c, l, 0x1A1D21, -.04f, .14f, -.1f, .04f, .2f, .22f); FahrzeugRenderer.k(p, c, 0xF000F0, 0xFFF4D0, -.09f, .2f, .2f, .09f, .3f, .28f); FahrzeugRenderer.k(p, c, an ? 0xF000F0 : l, an ? 0xFF2020 : 0x601010, .05f, .1f, .3f, .09f, .14f, .32f); }
		else if (art == Figur.TON) { p.translate(0, 2.05, 0.1); p.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-12)); FahrzeugRenderer.k(p, c, l, 0x3A4048, -.025f, -.025f, -.8f, .025f, .025f, 1.9f); FahrzeugRenderer.k(p, c, l, 0x6A7078, -.09f, -.24f, 1.7f, .09f, -.06f, 2.2f); }
		else { p.translate(-0.3, 1.5, 0.35); FahrzeugRenderer.k(p, c, l, 0xF1F3F5, -.06f, -.06f, 0, .06f, .06f, .18f); FahrzeugRenderer.k(p, c, l, 0xD9623A, -.12f, -.12f, .18f, .12f, .12f, .32f); }
		p.popPose();
	}
	/** Gitarre aus kleinen Blöcken quer vor dem Bauch. */
	private void gitarre(T e, float t, PoseStack p, MultiBufferSource b, int licht) {
		p.pushPose(); p.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-net.minecraft.util.Mth.rotLerp(t, e.yBodyRotO, e.yBodyRot))); p.translate(0.05, 0.98, 0.26); p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(22)); var d = Minecraft.getInstance().getBlockRenderer();
		float[][] teile = { { -.26f, -.17f, .3f, .34f }, { -.02f, -.13f, .2f, .26f }, { .16f, -.035f, .52f, .07f }, { .66f, -.055f, .14f, .11f }, { -.14f, -.05f, .1f, .1f } }; var art = new net.minecraft.world.level.block.Block[] { net.minecraft.world.level.block.Blocks.STRIPPED_ACACIA_WOOD, net.minecraft.world.level.block.Blocks.STRIPPED_ACACIA_WOOD, net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS, net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS, net.minecraft.world.level.block.Blocks.BLACK_CONCRETE };
		for (int i = 0; i < teile.length; i++) { float[] q = teile[i]; p.pushPose(); p.translate(q[0], q[1], i == 4 ? 0.005 : 0); p.scale(q[2], q[3], 0.1f); d.renderSingleBlock(art[i].defaultBlockState(), p, b, licht, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY); p.popPose(); } p.popPose();
	}

	private static class Koerper<T extends Figur> extends PlayerModel<T> {
		Koerper(EntityRendererProvider.Context k) { super(k.bakeLayer(ModelLayers.PLAYER), false); }
		@Override public void setupAnim(T e, float gang, float weite, float alter, float kopfY, float kopfX) {
			riding |= e.haltung() == Figur.SITZT || e.haltung() == Figur.TIPPT; super.setupAnim(e, gang, weite, alter, kopfY, kopfX);
			if (e.ergeben()) { rightArm.xRot = leftArm.xRot = -2.9f; rightArm.zRot = 0.35f; leftArm.zRot = -0.35f; rightArm.yRot = leftArm.yRot = 0; }
			else if (e instanceof de.clutch.Taeter t && t.geblendet()) { rightArm.xRot = leftArm.xRot = -2.1f; rightArm.yRot = -0.5f; leftArm.yRot = 0.5f; rightArm.zRot = leftArm.zRot = 0; head.xRot = body.xRot + 0.35f; hat.copyFrom(head); }
			else if (e.gefesselt()) { rightArm.xRot = leftArm.xRot = 0.75f; rightArm.zRot = -0.35f; leftArm.zRot = 0.35f; rightArm.yRot = leftArm.yRot = 0; }
			else if (e.haltung() == Figur.SHOW) show(schlag(e, alter - e.tickCount)); else haltung(e.haltung(), alter);
			rightSleeve.copyFrom(rightArm); leftSleeve.copyFrom(leftArm); rightPants.copyFrom(rightLeg); leftPants.copyFrom(leftLeg);
		}
		/** Vier Figuren zu je sechzehn Schlägen: Wellen, Klatschen, Surfen, Springen mit Drehung. */
		private void show(float s) {
			float w = net.minecraft.util.Mth.sin(s * (float) Math.PI), h = net.minecraft.util.Mth.sin(s * (float) Math.PI / 2);
			switch ((int) (s / 16) % 4) {
				case 0 -> { float r = h > 0 ? 1 : -1; rightArm.zRot = 1.45f + w * 0.25f * r; leftArm.zRot = -1.45f + w * 0.25f * r; rightArm.xRot = leftArm.xRot = -0.35f; rightLeg.xRot = h * 0.4f; leftLeg.xRot = -h * 0.4f; }
				case 1 -> { float k = Math.abs(w) * 0.55f; rightArm.xRot = leftArm.xRot = -2.8f; rightArm.zRot = k; leftArm.zRot = -k; rightLeg.zRot = 0.1f + Math.max(0, h) * 0.35f; leftLeg.zRot = -0.1f + Math.min(0, h) * 0.35f; }
				case 2 -> { rightArm.zRot = 1.5f + h * 0.2f; leftArm.zRot = -1.5f + h * 0.2f; rightLeg.zRot = 0.35f; leftLeg.zRot = -0.35f; body.zRot = h * 0.12f; head.yRot = 0.6f; }
				default -> { rightArm.xRot = leftArm.xRot = -1.4f - Math.abs(w) * 1.4f; rightArm.zRot = 0.3f; leftArm.zRot = -0.3f; rightLeg.xRot = -Math.abs(w) * 0.5f; leftLeg.xRot = Math.abs(w) * 0.35f; }
			}
			hat.copyFrom(head); jacket.copyFrom(body);
		}
		private void haltung(int h, float a) {
			float s = net.minecraft.util.Mth.sin(a * 0.3f), c = net.minecraft.util.Mth.sin(a * 0.17f);
			switch (h) {
				case Figur.REDET -> { rightArm.xRot = -0.9f - s * 0.25f; rightArm.yRot = -0.25f; leftArm.xRot = -0.5f + c * 0.35f; leftArm.yRot = 0.2f; }
				case Figur.WINKT -> { rightArm.xRot = -2.9f; rightArm.zRot = 0.15f + net.minecraft.util.Mth.sin(a * 0.55f) * 0.35f; rightArm.yRot = 0; }
				case Figur.TANZT -> { rightArm.xRot = -1.9f + s * 0.8f; leftArm.xRot = -1.9f - s * 0.8f; rightArm.zRot = 0.25f; leftArm.zRot = -0.25f; rightLeg.xRot = s * 0.45f; leftLeg.xRot = -s * 0.45f; head.zRot = s * 0.12f; hat.copyFrom(head); }
				case Figur.HANDY -> { rightArm.xRot = -1.35f; rightArm.yRot = -0.35f; head.xRot = 0.42f; hat.copyFrom(head); }
				case Figur.MUSIK -> { rightArm.xRot = -0.75f + net.minecraft.util.Mth.sin(a * 1.2f) * 0.12f; rightArm.yRot = -0.55f; leftArm.xRot = -1.05f; leftArm.yRot = 0.75f; head.xRot = 0.2f + s * 0.08f; hat.copyFrom(head); }
				case Figur.HOCH -> { rightArm.xRot = leftArm.xRot = -2.9f; rightArm.zRot = 0.3f; leftArm.zRot = -0.3f; }
				case Figur.SCHWIMMT -> { rightArm.xRot = -a * 0.16f; leftArm.xRot = -a * 0.16f + (float) Math.PI; rightLeg.xRot = s * 0.35f; leftLeg.xRot = -s * 0.35f; }
				case Figur.LIEGT -> { rightArm.xRot = -2.9f; rightArm.zRot = -0.5f; leftArm.xRot = -0.1f; leftLeg.xRot = -0.25f; }
				case Figur.KAMERA -> { rightArm.xRot = -1.75f; rightArm.yRot = -0.35f; leftArm.xRot = -1.45f; leftArm.yRot = 0.55f; head.zRot = 0.08f; hat.copyFrom(head); }
				case Figur.TON -> { rightArm.xRot = leftArm.xRot = -2.75f; rightArm.zRot = 0.12f; leftArm.zRot = -0.12f; rightArm.yRot = leftArm.yRot = 0; }
				case Figur.REGIE -> { rightArm.xRot = -1.7f; rightArm.yRot = -0.45f; leftArm.xRot = -0.9f + c * 0.7f; leftArm.yRot = 0.3f; }
				case Figur.WACHE -> { rightArm.xRot = leftArm.xRot = 0.45f; rightArm.zRot = -0.28f; leftArm.zRot = 0.28f; }
				case Figur.TIPPT -> { rightArm.xRot = -1.05f + net.minecraft.util.Mth.sin(a * 0.9f) * 0.07f; leftArm.xRot = -1.05f - net.minecraft.util.Mth.sin(a * 0.9f) * 0.07f; rightArm.yRot = -0.2f; leftArm.yRot = 0.2f; head.xRot = 0.15f; hat.copyFrom(head); }
				default -> { }
			}
		}
	}
}
