package de.clutch.client.mixin;

import de.clutch.client.Hand;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Spieler von außen halten Waffen im Anschlag. */
@Mixin(PlayerModel.class)
public class HaltungMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/HumanoidModel;setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", shift = At.Shift.AFTER))
	private void clutch$haltung(LivingEntity e, float gang, float weite, float alter, float kopfY, float kopfX, CallbackInfo c) { if (e instanceof Player p) Hand.haltung((HumanoidModel<?>) (Object) this, p, alter); }
}
