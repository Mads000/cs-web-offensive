package de.clutch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Butterfly: von hinten leise und sofort, von vorn nur ein Stich. */
public class Messer extends Item {
	public static final int PAUSE = 14;
	public Messer(Properties p) { super(p); }
	@Override public boolean canAttackBlock(BlockState z, Level welt, BlockPos pos, Player p) { return false; }
	@Override public boolean allowComponentsUpdateAnimation(Player p, InteractionHand hand, ItemStack alt, ItemStack neu) { return false; }

	/** Steht p unbemerkt hinter dem Täter? */
	public static boolean dahinter(Player p, Taeter t) {
		if (t.lage() >= Taeter.ERGEBEN || !t.isAlive() || p.distanceToSqr(t) > 7.5) return false; if (t.geblendet()) return true;
		Vec3 zu = p.position().subtract(t.position()).multiply(1, 0, 1).normalize(); return Vec3.directionFromRotation(0, t.getYHeadRot()).dot(zu) < -0.15;
	}
	static void stechen(ServerPlayer p) {
		if (p.isSpectator() || !p.isAlive() || !Mission.im(p) || Mission.liegt(p) || p.getCooldowns().isOnCooldown(Clutch.MESSER)) return;
		p.getCooldowns().addCooldown(Clutch.MESSER, PAUSE); p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), Clutch.TON_MESSER, SoundSource.PLAYERS, 0.5f, 1); Schuetze.abbrechen(p);
		Taeter ziel = null; double nah = 7.5; Vec3 blick = p.getViewVector(1);
		for (Taeter t : p.level().getEntitiesOfClass(Taeter.class, p.getBoundingBox().inflate(3), LivingEntity::isAlive)) { double d = t.distanceToSqr(p); if (d < nah && t.position().add(0, 1.1, 0).subtract(p.getEyePosition()).normalize().dot(blick) > 0.55 && p.hasLineOfSight(t)) { nah = d; ziel = t; } }
		if (ziel == null) return; boolean leise = dahinter(p, ziel); if (leise) ziel.leise = true;
		ziel.hurt(p.damageSources().source(Clutch.SCHUSS, p), leise ? 500 : 8); if (leise) Mission.leise(p);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Netz.Zeichen(leise ? Netz.AUS : Netz.TREFFER));
	}
}
