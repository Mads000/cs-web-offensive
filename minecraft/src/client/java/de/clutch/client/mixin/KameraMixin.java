package de.clutch.client.mixin;

import de.clutch.Fahrzeug;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Beim Fahren steht die Kamera weiter hinten. */
@Mixin(Camera.class)
abstract class KameraMixin {
	@ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F")) private float clutch$abstand(float weit) { var p = Minecraft.getInstance().player; return p != null && p.getVehicle() instanceof Fahrzeug f ? f.motorrad() ? 5.5f : 7.5f : weit; }
}
