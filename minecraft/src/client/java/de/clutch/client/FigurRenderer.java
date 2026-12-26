package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.clutch.Clutch;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.PathfinderMob;

import java.util.function.ToIntFunction;

/** Figur in Spielergröße; hoch = Lage mit erhobenen Händen, fest = Lage mit gefesselten Händen. */
class FigurRenderer<T extends PathfinderMob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
	private final ResourceLocation haut; private final ToIntFunction<T> lage; private final int hoch, fest;

	FigurRenderer(EntityRendererProvider.Context k, String haut, ToIntFunction<T> lage, int hoch, int fest) {
		super(k, new Koerper<>(k, lage, hoch, fest), 0.5f);
		this.haut = Clutch.id("textures/entity/" + haut + ".png"); this.lage = lage; this.hoch = hoch; this.fest = fest;
	}
	@Override public ResourceLocation getTextureLocation(T e) { return haut; }
	@Override public void render(T e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		int l = lage.applyAsInt(e); boolean unten = l == hoch || l == fest;
		model.crouching = unten;
		model.rightArmPose = e.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.CROSSBOW_HOLD;
		super.render(e, yaw, t, p, b, licht);
	}

	private static class Koerper<T extends PathfinderMob> extends HumanoidModel<T> {
		private final ToIntFunction<T> lage; private final int hoch, fest;
		Koerper(EntityRendererProvider.Context k, ToIntFunction<T> lage, int hoch, int fest) { super(k.bakeLayer(ModelLayers.PLAYER)); this.lage = lage; this.hoch = hoch; this.fest = fest; }
		@Override public void setupAnim(T e, float gang, float weite, float alter, float kopfY, float kopfX) {
			super.setupAnim(e, gang, weite, alter, kopfY, kopfX);
			int l = lage.applyAsInt(e);
			if (l == hoch) { rightArm.xRot = leftArm.xRot = -2.9f; rightArm.zRot = 0.35f; leftArm.zRot = -0.35f; rightArm.yRot = leftArm.yRot = 0; }
			else if (l == fest) { rightArm.xRot = leftArm.xRot = 0.75f; rightArm.zRot = -0.35f; leftArm.zRot = 0.35f; rightArm.yRot = leftArm.yRot = 0; }
		}
	}
}
