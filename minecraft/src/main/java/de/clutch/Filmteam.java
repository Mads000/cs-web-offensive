package de.clutch;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Kamerafrau und Tonmann von CLUTCH TV: laufen im Einsatz hinter dem Helden her, stehen nicht im Weg und nehmen keinen Schaden. */
public class Filmteam extends Figur {
	public Filmteam(EntityType<? extends Filmteam> t, Level w) { super(t, w); }
	void rolle(int r) { entityData.set(LAGE, r); haut(32 - r); haltung(r == 0 ? KAMERA : TON); }
	@Override protected void customServerAiStep() {
		super.customServerAiStep(); if (!Regie.kennt(this)) { discard(); return; } ServerPlayer p = Regie.held(); if (p == null) return;
		boolean weg = p.isPassenger(); if (weg != isInvisible()) { setInvisible(weg); if (!weg) hin(p); } if (weg) { getNavigation().stop(); setPos(p.position()); return; }
		double d = distanceToSqr(p); if ((d > 22 * 22 || Math.abs(getY() - p.getY()) > 6) && p.onGround()) { hin(p); return; }
		getLookControl().setLookAt(p.getX(), p.getEyeY() - 0.2, p.getZ(), 40, 40);
		if (tickCount % 8 == lage() * 4) { if (d > 26) getNavigation().moveTo(p, d > 90 ? 1.35 : 1.05); else if (d < 20) { getNavigation().stop(); if (d < 3) { Vec3 v = Regie.hinten(p, lage() == 0 ? 1.8 : -1.8); getNavigation().moveTo(v.x, v.y, v.z, 0.9); } } }
	}
	private void hin(ServerPlayer p) { Vec3 v = Regie.hinten(p, lage() == 0 ? 1.4 : -1.4); getNavigation().stop(); teleportTo(v.x, v.y, v.z); }
	@Override public boolean hurt(DamageSource q, float m) { return false; }
	@Override public boolean isPickable() { return false; }
	@Override public boolean isPushable() { return false; }
	@Override protected void pushEntities() { }
}
