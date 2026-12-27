package de.clutch.client.mixin;

import de.clutch.client.ClutchClient;
import de.clutch.client.Licht;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Dreht die Sonnenbahn in der Stadt, passend zu den Schatten. */
@Mixin(LevelRenderer.class)
public class HimmelMixin {
	@ModifyConstant(method = "renderSky", constant = @Constant(floatValue = -90))
	private float clutch$sonne(float g) { return ClutchClient.stadt() ? g - Licht.DREHUNG : g; }
}
