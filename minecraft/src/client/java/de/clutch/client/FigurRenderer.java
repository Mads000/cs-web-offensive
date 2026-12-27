package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.clutch.Clutch;
import de.clutch.Figur;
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
	private final ResourceLocation[] haeute = new ResourceLocation[16];

	FigurRenderer(EntityRendererProvider.Context k, String art) { super(k, new Koerper<>(k), 0.5f); for (int i = 0; i < 16; i++) haeute[i] = Clutch.id("textures/entity/" + art + "/" + i + ".png"); }
	@Override public ResourceLocation getTextureLocation(T e) { return e instanceof Puppe && e.haut() == 0 ? ClutchClient.haut(0, Minecraft.getInstance().player) : haeute[e.haut() & 15]; }
	@Override public void render(T e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		model.crouching = e.ergeben() || e.gefesselt(); model.rightArmPose = e.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.CROSSBOW_HOLD;
		super.render(e, yaw, t, p, b, licht);
	}

	private static class Koerper<T extends Figur> extends PlayerModel<T> {
		Koerper(EntityRendererProvider.Context k) { super(k.bakeLayer(ModelLayers.PLAYER), false); }
		@Override public void setupAnim(T e, float gang, float weite, float alter, float kopfY, float kopfX) {
			super.setupAnim(e, gang, weite, alter, kopfY, kopfX);
			if (e.ergeben()) { rightArm.xRot = leftArm.xRot = -2.9f; rightArm.zRot = 0.35f; leftArm.zRot = -0.35f; rightArm.yRot = leftArm.yRot = 0; }
			else if (e instanceof de.clutch.Taeter t && t.geblendet()) { rightArm.xRot = leftArm.xRot = -2.1f; rightArm.yRot = -0.5f; leftArm.yRot = 0.5f; rightArm.zRot = leftArm.zRot = 0; head.xRot = body.xRot + 0.35f; hat.copyFrom(head); }
			else if (e.gefesselt()) { rightArm.xRot = leftArm.xRot = 0.75f; rightArm.zRot = -0.35f; leftArm.zRot = 0.35f; rightArm.yRot = leftArm.yRot = 0; }
			rightSleeve.copyFrom(rightArm); leftSleeve.copyFrom(leftArm);
		}
	}
}
