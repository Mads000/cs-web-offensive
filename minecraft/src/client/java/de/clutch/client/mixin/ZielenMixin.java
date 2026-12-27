package de.clutch.client.mixin;

import de.clutch.Clutch;
import de.clutch.client.ClutchClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rechte Maustaste mit Waffe: Bild rückt näher heran. Dazu der gewählte Skin. */
@Mixin(AbstractClientPlayer.class)
public class ZielenMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void clutch$zielen(CallbackInfoReturnable<Float> r) { if (ClutchClient.zielt()) r.setReturnValue(r.getReturnValue() * ClutchClient.zoom()); }
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void clutch$skin(CallbackInfoReturnable<PlayerSkin> r) {
		if ((Object) this == Minecraft.getInstance().player) ClutchClient.eigener = r.getReturnValue().texture();
		int s = ClutchClient.skin((AbstractClientPlayer) (Object) this);
		if (s > 0) r.setReturnValue(new PlayerSkin(Clutch.id("textures/entity/skin/" + s + ".png"), null, null, null, PlayerSkin.Model.WIDE, true));
	}
}
