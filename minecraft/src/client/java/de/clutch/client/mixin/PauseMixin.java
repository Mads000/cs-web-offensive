package de.clutch.client.mixin;

import de.clutch.client.ClutchClient;
import de.clutch.client.Pause;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** In der Stadt öffnet Escape das Clutch-Pausenmenü. */
@Mixin(Minecraft.class)
public class PauseMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen clutch$pause(Screen s) { return s instanceof net.minecraft.client.gui.screens.PauseScreen p && p.showsPauseMenu() && ClutchClient.stadt() ? new Pause() : s; }
}
