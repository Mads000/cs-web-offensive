package de.clutch.client.mixin;

import de.clutch.client.Titel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Statt des Minecraft-Menüs erscheint das Clutch-Menü, bis man das andere ausdrücklich wählt. */
@Mixin(TitleScreen.class)
public class TitelMixin {
	@Inject(method = "init", at = @At("HEAD"), cancellable = true)
	private void clutch$titel(CallbackInfo c) { if (!Titel.minecraft) { Minecraft.getInstance().setScreen(new Titel()); c.cancel(); } }
}
