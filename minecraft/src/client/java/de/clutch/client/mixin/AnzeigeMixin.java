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
	@Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
	private void clutch$name(CallbackInfo c) { if (ClutchClient.stadt()) c.cancel(); }
}
