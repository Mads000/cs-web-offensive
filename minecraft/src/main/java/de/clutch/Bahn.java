package de.clutch;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Zug der U1: pendelt zwischen den Haltestellen, hält überall und nimmt mit, wer am Bahnsteig einsteigt. */
public class Bahn extends Entity {
	public static final int EINSTEIGEN = 0, RUFEN = 1, AUSSTEIGEN = 2, WAGEN = 3; public static final float LANG = 14.4f;
	private static final double SCHNELL = 1.05, ZUG = 0.011; private static final int PAUSE = 160;
	private static final EntityDataAccessor<Integer> HALT = SynchedEntityData.defineId(Bahn.class, EntityDataSerializers.INT), RICHTUNG = SynchedEntityData.defineId(Bahn.class, EntityDataSerializers.INT);
	static Bahn an;
	private double v; private int ziel, warten, schritte; private double lx, ly, lz;
	/** Wie weit die Türen offen sind, nur fürs Bild. */
	public float tuer, tuerAlt; public double tempo;

	public Bahn(EntityType<? extends Bahn> t, Level w) { super(t, w); noPhysics = true; setNoGravity(true); noCulling = true; }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(HALT, -1); b.define(RICHTUNG, 1); }
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
	@Override public boolean shouldRenderAtSqrDistance(double d) { return d < 170 * 170; }
	/** Haltestelle, in der der Zug gerade steht, oder -1. */
	public int halt() { return entityData.get(HALT); }
	public int richtung() { return entityData.get(RICHTUNG); }
	public static Stadt.Bahnlinie linie() { return Stadt.A.bahn(); }
	public static double steig() { return Stadt.Y0 + linie().steig(); }
	/** Station, an deren Bahnsteig oder Gleis diese Stelle liegt, oder -1. */
	public static int station(double x, double y, double z) { if (y > Stadt.Y0 - 1.5 || y < Stadt.Y0 - 12) return -1; for (int i = 0; i < linie().stationen().size(); i++) { Stadt.Halt h = linie().stationen().get(i); if (x > h.x0() - 1 && x < h.x1() + 2 && z > 650 && z < 692) return i; } return -1; }
	/** Rumpelt der Zug gerade in der Nähe vorbei? */
	static boolean laut(Entity e) { return an != null && !an.isRemoved() && unten(e) && an.halt() < 0 && an.v > 0.25 && Math.abs(an.getX() - e.getX()) < 45; }
	public static boolean unten(Entity e) { return e.getY() < Stadt.Y0 - 1.5; }

	private static int steht, zuletzt;
	/** Der Zug fährt nur, solange jemand unten ist. Bleibt er am Rand der geladenen Welt stehen, kommt bald der nächste. */
	static void takt(ServerLevel w) {
		boolean jemand = w.players().stream().anyMatch(p -> unten(p) && !p.isSpectator()); if (an != null && an.isRemoved()) an = null;
		if (an != null) { steht = an.tickCount == zuletzt ? steht + 1 : 0; zuletzt = an.tickCount; if (steht > 10) { an.discard(); an = null; steht = 0; } }
		if (!jemand) { if (an != null) { an.discard(); an = null; } return; }
		if (an == null) { ServerPlayer p = w.players().stream().filter(Bahn::unten).findFirst().get(); int s = Math.max(0, station(p.getX(), p.getY(), p.getZ())); Bahn b = Clutch.BAHN.create(w); b.holen(s); w.addFreshEntity(b); an = b; }
	}
	/** Kommt gleich in diese Station. */
	private void holen(int s) {
		Stadt.Halt h = linie().stationen().get(s); boolean ost = h.mitte() - linie().von() > 150; int r = ost ? 1 : -1; if (s == linie().stationen().size() - 1) r = 1; if (s == 0) r = -1;
		ziel = s; v = 0.7; warten = 0; entityData.set(RICHTUNG, r); entityData.set(HALT, -1); double x = Mth.clamp(h.mitte() - r * Math.min(95, Math.min(((ServerLevel) level()).getServer().getPlayerList().getViewDistance(), ((ServerLevel) level()).getServer().getPlayerList().getSimulationDistance()) * 16 - 28), linie().von() + WAGEN * LANG / 2 + 1, linie().bis() - WAGEN * LANG / 2 - 1); setPos(x, steig(), linie().mitte());
	}
	static void tun(ServerPlayer p, int was) {
		if (an == null || Mission.im(p) && !Mission.an.nebenbei()) { if (was != AUSSTEIGEN) return; } int s = station(p.getX(), p.getY(), p.getZ());
		switch (was) {
			case EINSTEIGEN -> { if (an.halt() >= 0 && Math.abs(p.getX() - an.getX()) < WAGEN * LANG / 2 + 1 && Math.abs(p.getZ() - an.getZ()) < 5 && !p.isPassenger()) { p.startRiding(an, true); an.warten = Math.min(an.warten, 50); } }
			case RUFEN -> { if (s < 0 || an.halt() == s || !an.getPassengers().isEmpty() || an.ziel == s && Math.abs(an.getX() - linie().stationen().get(s).mitte()) < 130) return; an.holen(s); p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.AMBIENT, 0.7f, 1.2f); }
			default -> { if (p.getVehicle() instanceof Bahn b && b.halt() >= 0) p.stopRiding(); }
		}
	}
	private void ansage(String s, Object... a) { for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) { p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.AMBIENT, 0.8f, 1); p.displayClientMessage(Component.translatable(s, a).withStyle(ChatFormatting.GOLD), true); } }

	@Override public void tick() {
		super.tick();
		if (level().isClientSide) { tempo = getX() - xo; tuerAlt = tuer; tuer = Mth.approach(tuer, halt() >= 0 ? 1 : 0, 0.07f); if (schritte > 0) { setPos(getX() + (lx - getX()) / schritte, getY() + (ly - getY()) / schritte, getZ() + (lz - getZ()) / schritte); schritte--; } return; }
		if (an != this) { discard(); return; } List<Stadt.Halt> l = linie().stationen();
		if (halt() >= 0) {
			if (--warten > 0) return; int r = richtung(); if (ziel + r < 0 || ziel + r >= l.size()) { r = -r; entityData.set(RICHTUNG, r); } ziel += r; entityData.set(HALT, -1); v = 0; level().playSound(null, this, SoundEvents.IRON_DOOR_CLOSE, SoundSource.AMBIENT, 1.2f, 0.7f); ansage("clutch.bahn.naechster", l.get(ziel).name()); return;
		}
		double weg = l.get(ziel).mitte() - getX(), s = Math.signum(weg), d = Math.abs(weg); double soll = Math.min(SCHNELL, Math.sqrt(2 * ZUG * d) * 0.96 + 0.02); v = v < soll ? Math.min(soll, v + ZUG) : soll;
		if (d < 0.08) { setPos(l.get(ziel).mitte(), getY(), getZ()); v = 0; warten = PAUSE; entityData.set(HALT, ziel); level().playSound(null, this, SoundEvents.IRON_DOOR_OPEN, SoundSource.AMBIENT, 1.2f, 0.7f); ansage("clutch.bahn.da", l.get(ziel).name()); return; }
		setPos(getX() + s * Math.min(d, v), getY(), getZ()); if (tickCount % 30 == 0) level().playSound(null, this, Clutch.TON_BAHN, SoundSource.AMBIENT, 0.4f + (float) v, 0.7f + (float) v * 0.4f);
		if (v > 0.15) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(getX() - WAGEN * LANG / 2 - 0.5, getY() - 2, getZ() - 1.7, getX() + WAGEN * LANG / 2 + 0.5, getY() + 1.8, getZ() + 1.7), e -> e.getVehicle() != this)) { e.hurt(damageSources().flyIntoWall(), 14); e.teleportTo(e.getX(), getY() + 0.1, linie().kante() + 1.2); }
	}
	@Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int s) { lx = x; ly = y; lz = z; schritte = 3; }

	// ── Fahrgäste ──
	@Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < 12; }
	/** Sitzplätze an den Fenstern im mittleren Wagen, dann vorn und hinten. */
	@Override protected Vec3 getPassengerAttachmentPoint(Entity e, net.minecraft.world.entity.EntityDimensions d, float gr) { int i = Math.max(0, getPassengers().indexOf(e)); return new Vec3((i % 6) * 1.6 - 4 + (i >= 6 ? 14.4 : 0), 0.12, i % 2 == 0 ? 0.35 : -0.35); }
	@Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
		Stadt.Halt n = null; for (Stadt.Halt h : linie().stationen()) if (n == null || Math.abs(h.mitte() - getX()) < Math.abs(n.mitte() - getX())) n = h; return new Vec3(halt() >= 0 ? Mth.clamp(e.getX(), n.x0() + 2, n.x1() - 2) : n.mitte(), steig(), linie().kante() + 2);
	}
	@Override public boolean isPickable() { return false; }
	@Override public boolean hurt(net.minecraft.world.damagesource.DamageSource q, float m) { return false; }
}
