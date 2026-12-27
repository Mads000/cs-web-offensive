package de.clutch.client.mixin;

import de.clutch.Fahrzeug;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Beim Fahren steht die Kamera weiter hinten, bei Klappe und Schnitt führt sie die Regie. */
@Mixin(Camera.class)
abstract class KameraMixin {
	@ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F")) private float clutch$abstand(float weit) { var p = Minecraft.getInstance().player; return p != null && p.getVehicle() instanceof de.clutch.Hubschrauber ? 12f : p != null && p.getVehicle() instanceof Fahrzeug f ? f.motorrad() ? 5.5f : 7.5f : weit; }
	@org.spongepowered.asm.mixin.Shadow private boolean detached;
	@org.spongepowered.asm.mixin.Shadow protected abstract void setPosition(double x, double y, double z);
	@org.spongepowered.asm.mixin.Shadow protected abstract void setRotation(float y, float x);
	/** Während der Kamerafahrt führt die Regie die Kamera. */
	@org.spongepowered.asm.mixin.injection.Inject(method = "setup", at = @At("TAIL"))
	private void clutch$regie(net.minecraft.world.level.BlockGetter w, net.minecraft.world.entity.Entity e, boolean weg, boolean spiegel, float t, org.spongepowered.asm.mixin.injection.callback.CallbackInfo c) { if (!de.clutch.client.Sendung.faehrt()) { float b = de.clutch.client.Sendung.beben(); if (b > 0.02f) { double z = net.minecraft.Util.getMillis() / 1000.0; Camera k = (Camera) (Object) this; setRotation(k.getYRot() + (float) (Math.sin(z * 61) * b * 0.8), k.getXRot() + (float) (Math.sin(z * 73 + 1) * b)); } return; } double[] k = de.clutch.client.Sendung.kamera(e, t); detached = true; setRotation((float) k[3], (float) k[4]); setPosition(k[0], k[1], k[2]); }
}
