package de.clutch.client.mixin;

import de.clutch.client.ClutchClient;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rechte Maustaste mit Waffe: Bild rückt näher heran. */
@Mixin(AbstractClientPlayer.class)
public class ZielenMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void clutch$zielen(CallbackInfoReturnable<Float> r) { if (ClutchClient.zielt()) r.setReturnValue(r.getReturnValue() * 0.62f); }
}
