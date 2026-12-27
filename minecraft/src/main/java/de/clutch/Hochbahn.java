package de.clutch;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Hochbahn S2 über der Stadt. Die Züge folgen einem festen Fahrplan nach der Weltzeit, darum müssen sie nicht übertragen werden; dieses Wesen ist nur der Sitzplatz eines Fahrgasts. */
public class Hochbahn extends Entity {
	public static final int ZUEGE = 3, WAGEN = 3, HALT = 180; private static final double SCHNELL = 0.95, ZUG = 0.009;
	private static final EntityDataAccessor<Integer> NR = SynchedEntityData.defineId(Hochbahn.class, EntityDataSerializers.INT), PLATZ = SynchedEntityData.defineId(Hochbahn.class, EntityDataSerializers.INT);
	private static final double[] L; private static final double[] STOP; /** Beginn jeder Fahrt zum nächsten Halt, Hin- und Rückweg. */ private static final double[] AB; public static final double RUNDE;
	static {
		List<double[]> p = Stadt.A.hochbahn().p(); L = new double[p.size()]; for (int i = 1; i < L.length; i++) L[i] = L[i - 1] + Math.hypot(p.get(i)[0] - p.get(i - 1)[0], p.get(i)[1] - p.get(i - 1)[1]);
		STOP = Stadt.A.hochbahn().halte().stream().mapToDouble(Stadt.Steig::s).toArray(); int n = STOP.length; AB = new double[2 * n - 1]; for (int i = 0; i < 2 * n - 2; i++) AB[i + 1] = AB[i] + HALT + dauer(Math.abs(stop(i + 1) - stop(i))); RUNDE = AB[2 * n - 2];
	}
	/** Uhr des Spielers, die der Weltzeit weich folgt; sonst ruckelt der Zug bei jedem Abgleich. */
	public static double uhr = -1;
	private static double stop(int i) { int n = STOP.length; i %= 2 * n - 2; return STOP[i < n ? i : 2 * n - 2 - i]; }
	private static double dauer(double d) { double a = SCHNELL * SCHNELL / ZUG; return d > a ? 2 * SCHNELL / ZUG + (d - a) / SCHNELL : 2 * Math.sqrt(d / ZUG); }
	/** Lage eines Zugs: Weg entlang der Strecke, Tempo, Haltestelle oder -1, Fahrtrichtung. */
	public record Lage(double s, double v, int halt, int richtung, int naechster) { }
	public static Lage lage(double t, int zug) {
		t = Mth.positiveModulo(t + zug * RUNDE / ZUEGE, RUNDE); int i = 0; while (t >= AB[i + 1]) i++; t -= AB[i]; double a = stop(i), b = stop(i + 1), d = Math.abs(b - a); int r = b > a ? 1 : -1, n = STOP.length, hier = i < n ? i : 2 * n - 2 - i, da = hier + r;
		if (t < HALT) return new Lage(a, 0, hier, r, da); t -= HALT; double ganz = dauer(d), an = Math.min(SCHNELL / ZUG, ganz / 2), v = an * ZUG, s = t < an ? ZUG * t * t / 2 : t > ganz - an ? d - ZUG * (ganz - t) * (ganz - t) / 2 : ZUG * an * an / 2 + (t - an) * v; return new Lage(a + r * s, t < an ? ZUG * t : t > ganz - an ? ZUG * (ganz - t) : v, -1, r, da);
	}
	/** Punkt und Richtung (Grad) an einer Stelle der Strecke. */
	public static double[] ort(double s) {
		s = Mth.clamp(s, 0, L[L.length - 1] - 0.01); int a = java.util.Arrays.binarySearch(L, s); if (a < 0) a = -a - 2; a = Math.min(a, L.length - 2); List<double[]> p = Stadt.A.hochbahn().p(); double f = (s - L[a]) / Math.max(1e-6, L[a + 1] - L[a]); double[] u = p.get(a), v = p.get(a + 1); return new double[] { u[0] + (v[0] - u[0]) * f, u[1] + (v[1] - u[1]) * f };
	}
	/** Mitte und Drehung eines Wagens; seine Enden liegen beide auf dem Gleis. */
	public static double[] wagen(double s, int nr) { double m = s + (nr - 1) * Bahn.LANG; double[] a = ort(m - 4.6), b = ort(m + 4.6); return new double[] { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, Math.toDegrees(Math.atan2(b[1] - a[1], b[0] - a[0])) }; }
	public static double boden() { return Stadt.Y0 + Stadt.A.hochbahn().y(); }
	/** Haltestelle, auf deren Bahnsteig diese Stelle liegt, oder -1. */
	public static int station(double x, double y, double z) { if (Math.abs(y - boden()) > 2.5) return -1; List<Stadt.Steig> l = Stadt.A.hochbahn().halte(); for (int i = 0; i < l.size(); i++) { double[] o = ort(l.get(i).s()); if (Math.hypot(x - o[0], z - o[1]) < 25) return i; } return -1; }

	private double alt = Double.NaN;
	public Hochbahn(EntityType<? extends Hochbahn> t, Level w) { super(t, w); noPhysics = true; setNoGravity(true); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(NR, 0); b.define(PLATZ, 0); }
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
	@Override public boolean isPickable() { return false; }
	@Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int s) { }
	public Lage lage() { return lage(level().isClientSide ? uhr : level().getGameTime(), entityData.get(NR)); }

	/** E am Bahnsteig oder im Zug. */
	static void tun(ServerPlayer p) {
		if (p.getVehicle() instanceof Hochbahn h) { if (h.lage().halt() >= 0) p.stopRiding(); return; }
		int s = station(p.getX(), p.getY(), p.getZ()); if (s < 0 || p.isPassenger() || Mission.fern(p)) return;
		for (int i = 0; i < ZUEGE; i++) { Lage l = lage(p.level().getGameTime(), i); if (l.halt() != s) continue; Hochbahn h = Clutch.HOCHBAHN.create(p.serverLevel()); h.entityData.set(NR, i); h.entityData.set(PLATZ, p.serverLevel().getEntitiesOfClass(Hochbahn.class, p.getBoundingBox().inflate(40)).size()); h.stellen(); p.serverLevel().addFreshEntity(h); p.startRiding(h, true); p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.AMBIENT, 0.8f, 1); return; }
	}
	private void stellen() { Lage l = lage(); double[] o = wagen(l.s(), 1); double r = Math.toRadians(o[2]); int n = entityData.get(PLATZ); double a = n % 6 * 1.6 - 3.2, q = n % 2 == 0 ? 0.35 : -0.35; setPos(o[0] + Math.cos(r) * a - Math.sin(r) * q, boden() + 0.12, o[1] + Math.sin(r) * a + Math.cos(r) * q); setYRot((float) o[2]); }
	@Override public void tick() {
		super.tick(); stellen(); if (level().isClientSide) return; if (getPassengers().isEmpty()) { if (tickCount > 3) discard(); return; }
		Lage l = lage(); int h = l.halt(); if (getFirstPassenger() instanceof ServerPlayer p) { List<Stadt.Steig> n = Stadt.A.hochbahn().halte(); if (h >= 0 && alt < 0) { p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.AMBIENT, 0.8f, 1); p.displayClientMessage(Component.translatable("clutch.bahn.da", n.get(h).name()), true); } else if (h < 0 && alt >= 0) p.displayClientMessage(Component.translatable("clutch.bahn.naechster", n.get(l.naechster()).name()), true); if (tickCount % 30 == 0 && h < 0) p.playNotifySound(Clutch.TON_BAHN, SoundSource.AMBIENT, 0.35f + (float) l.v() * 0.4f, 0.8f + (float) l.v() * 0.3f); }
		alt = h;
	}
	@Override protected Vec3 getPassengerAttachmentPoint(Entity e, net.minecraft.world.entity.EntityDimensions d, float gr) { return Vec3.ZERO; }
	@Override protected void positionRider(Entity e, MoveFunction f) { super.positionRider(e, f); float d = Mth.wrapDegrees(getYRot() - yRotO); if (level().isClientSide && d != 0 && Math.abs(d) < 20) { e.setYRot(e.getYRot() + d); e.setYHeadRot(e.getYHeadRot() + d); } }
	@Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
		Stadt.Steig n = null; double d = 1e9; for (Stadt.Steig h : Stadt.A.hochbahn().halte()) { double k = Math.hypot(h.x() - getX(), h.z() - getZ()); if (k < d) { d = k; n = h; } } return new Vec3(n.x(), boden(), n.z());
	}
}
