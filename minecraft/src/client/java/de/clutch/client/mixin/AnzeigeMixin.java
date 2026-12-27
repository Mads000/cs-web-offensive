package de.clutch.client.mixin;

import de.clutch.client.ClutchClient;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In der Stadt ersetzt die eigene Anzeige Herzen, Hunger und Leiste. */
@Mixin(Gui.class)
public class AnzeigeMixin {
	@Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
	private void clutch$leiste(CallbackInfo c) { if (ClutchClient.stadt() && !net.minecraft.client.Minecraft.getInstance().player.isCreative()) c.cancel(); }
	@Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
	private void clutch$kreuz(CallbackInfo c) { if (ClutchClient.bedeckt && ClutchClient.stadt() || ClutchClient.angelegt()) c.cancel(); }
	@Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
	private void clutch$name(CallbackInfo c) { if (ClutchClient.stadt()) c.cancel(); }
	/** Chat etwas höher, damit er die Lebensanzeige frei lässt. */
	@Inject(method = "renderChat", at = @At("HEAD"))
	private void clutch$chatHoch(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.DeltaTracker t, CallbackInfo c) { g.pose().pushPose(); if (ClutchClient.stadt()) g.pose().translate(0, -14, 0); }
	@Inject(method = "renderChat", at = @At("RETURN"))
	private void clutch$chatZurueck(net.minecraft.client.gui.GuiGraphics g, net.minecraft.client.DeltaTracker t, CallbackInfo c) { g.pose().popPose(); }
}
