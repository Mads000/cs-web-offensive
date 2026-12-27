package de.clutch;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Kameradrohne: schwebt schräg über dem Helden und hält ihn im Bild. */
public class Drohne extends Entity {
	private int schritte, versperrt; private double lx, ly, lz; private float lyaw, lpitch;
	public Drohne(EntityType<? extends Drohne> t, Level w) { super(t, w); noPhysics = true; setNoGravity(true); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
	@Override public boolean isPickable() { return false; }
	@Override public boolean hurt(net.minecraft.world.damagesource.DamageSource q, float m) { return false; }
	@Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int s) { lx = x; ly = y; lz = z; lyaw = yaw; lpitch = pitch; schritte = 3; }
	/** Von auge aus so weit wie möglich nach ziel, ohne in eine Wand zu geraten. */
	public static Vec3 frei(Level w, Entity e, Vec3 auge, Vec3 ziel, double rand) { var h = w.clip(new ClipContext(auge, ziel, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)); Vec3 r = ziel.subtract(auge); double l = r.length(), d = h.getLocation().distanceTo(auge); return d >= l - 0.01 && h.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? ziel : auge.add(r.scale(Math.max(0, d - rand) / l)); }
	@Override public void tick() {
		super.tick(); if (level().isClientSide) { if (schritte > 0) { lerpPositionAndRotationStep(schritte, lx, ly, lz, lyaw, lpitch); schritte--; } return; }
		if (!Regie.kennt(this)) { discard(); return; } ServerPlayer p = Regie.held(); if (p == null) return;
		Vec3 a = p.getEyePosition(); double w = Math.toRadians(p.getYRot() + 180) + Math.sin(tickCount * 0.011) * 0.9, weit = p.isPassenger() ? 9 : 5; Vec3 soll = frei(level(), this, a, a.add(-Math.sin(w) * weit, p.isPassenger() ? 5 : 3 + Math.sin(tickCount * 0.05) * 0.2, Math.cos(w) * weit), 0.5);
		if (distanceToSqr(p) > 40 * 40) setPos(soll); versperrt = level().clip(new ClipContext(a, position(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 0 : versperrt + 1; if (versperrt > 12) { setPos(a.add(0, 0.4, 0)); versperrt = 0; }
		double g = p.isPassenger() ? 0.22 : 0.11; setPos(position().add(soll.subtract(position()).scale(g))); Vec3 b = a.subtract(position()); setYRot(getYRot() + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-b.x, b.z)) - getYRot()) * 0.3f); setXRot((float) -Math.toDegrees(Math.atan2(b.y, b.horizontalDistance())));
	}
}
