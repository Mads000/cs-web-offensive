package de.clutch.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.clutch.client.Hand;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Waffen und Granaten zeichnet Clutch selbst, samt beiden Armen. */
@Mixin(ItemInHandRenderer.class)
public class HandMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
	private void clutch$hand(AbstractClientPlayer p, float t, float neig, InteractionHand hand, float schwung, ItemStack st, float hoch, PoseStack pose, MultiBufferSource b, int licht, CallbackInfo c) { if (Hand.malen(p, t, p.getMainHandItem(), hand == InteractionHand.MAIN_HAND, pose, b, licht)) c.cancel(); }
}
