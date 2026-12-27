package de.clutch;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Kollege im Einsatz: folgt oder hält die Stellung und schießt erst, wenn der Alarm läuft. */
public class Kollege extends Figur {
	public static final int FOLGT = 0, HAELT = 1;
	private int pause, zielt; int nr;
	public Kollege(EntityType<? extends Kollege> t, Level w) { super(t, w); }
	@Override public String hinweis() { return lage() == FOLGT ? "clutch.taste.haltet" : "clutch.taste.folgt"; }
	@Override protected InteractionResult mobInteract(Player p, InteractionHand h) {
		if (h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level().isClientSide) { entityData.set(LAGE, lage() == FOLGT ? HAELT : FOLGT); getNavigation().stop(); Mission.sagen((ServerPlayer) p, lage() == FOLGT ? "clutch.team.folgt" : "clutch.team.haelt", net.minecraft.ChatFormatting.AQUA); }
		return InteractionResult.sidedSuccess(level().isClientSide);
	}
	private Taeter ziel() {
		Taeter n = null; for (Taeter t : Mission.an.taeter) if (t.frei() && t.flieht == null && (Mission.an.alarm >= 0 || t.lage() == Taeter.ALARM) && distanceToSqr(t) < 28 * 28 && (n == null || distanceToSqr(t) < distanceToSqr(n)) && hasLineOfSight(t)) n = t; return n;
	}
	@Override protected void customServerAiStep() {
		super.customServerAiStep(); if (!Mission.gehoert(this)) { discard(); return; }
		ServerPlayer p = Mission.spieler(); if (p == null) return; if (pause > 0) pause--;
		Taeter t = tickCount % 3 == 0 || zielt > 0 ? ziel() : null;
		if (t != null) {
			getLookControl().setLookAt(t, 50, 50); if (lage() == HAELT || distanceToSqr(p) < 100) getNavigation().stop();
			if (++zielt > 10 && pause == 0) {
				ServerLevel w = (ServerLevel) level(); Vec3 von = getEyePosition().add(0, -0.1, 0), zu = t.position().add(0, t.getBbHeight() * 0.65, 0).subtract(von).normalize(); Waffe wa = (Waffe) getMainHandItem().getItem();
				Schuetze.Treffer r = Schuetze.strahl(w, this, von, Schuetze.streuen(zu, 0.055, random), e -> e instanceof Taeter a && a.frei()); Schuetze.spur(w, von.add(zu.scale(0.9)), r.ort(), r); if (r.wer() != null) r.wer().hurt(w.damageSources().source(Clutch.SCHUSS, this), 3);
				w.playSound(null, getX(), getEyeY(), getZ(), wa.w.ton(), SoundSource.PLAYERS, 2f, 0.95f + random.nextFloat() * 0.1f); swing(InteractionHand.MAIN_HAND); pause = random.nextInt(4) == 0 ? 26 : 7;
			}
			return;
		}
		if (tickCount % 3 == 0) zielt = 0; if (lage() == HAELT) return;
		if (p.getVehicle() instanceof Fahrzeug f) { if (!isPassenger() && distanceToSqr(p) < 30 * 30 && f.getPassengers().size() < f.typ().sitze()) startRiding(f); return; } if (isPassenger()) { stopRiding(); nachkommen(p); return; }
		double d = distanceToSqr(p); if (d > 30 * 30 && p.onGround()) { nachkommen(p); return; }
		if (tickCount % 10 == 0) { if (d > 14 + getId() % 3 * 8) getNavigation().moveTo(p, d > 81 ? 1.25 : 1); else getNavigation().stop(); }
	}
	private void nachkommen(ServerPlayer p) { Vec3 o = Regie.hinten(p, nr % 2 == 0 ? 1.1 : -1.1); teleportTo(o.x, o.y, o.z); }
	@Override public boolean hurt(DamageSource q, float m) { return false; }
	@Override public boolean isPushable() { return true; }
}
