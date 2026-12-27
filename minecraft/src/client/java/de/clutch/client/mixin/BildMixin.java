package de.clutch.client.mixin;

import de.clutch.client.Licht;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zweiter Teil der Lichteffekte: nach Welt und Hand, vor Anzeigen und Menüs. */
@Mixin(GameRenderer.class)
public class BildMixin {
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER))
	private void clutch$bild(CallbackInfo c) { Licht.bild(); de.clutch.client.Sendung.bild(); }
}
