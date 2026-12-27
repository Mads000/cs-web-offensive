package de.clutch;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Hubschrauber: selbst fliegen, Streife am Himmel, Unterstützung im Einsatz oder Gegner. */
public class Hubschrauber extends Fahrzeug {
	/** Bemalung; FREI trägt die gewählte Farbe. */
	public static final int FREI = 0, SWAT = 1, POLIZEI = 2, TV = 3, BANDE = 4;
	private static final int LAEUFT = 1, LICHT = 2, SEIL = 4, SINKT = 8;
	private static final EntityDataAccessor<Integer> MUSTER = SynchedEntityData.defineId(Hubschrauber.class, EntityDataSerializers.INT), LAGE = SynchedEntityData.defineId(Hubschrauber.class, EntityDataSerializers.INT); private static final EntityDataAccessor<Vector3f> STRAHL = SynchedEntityData.defineId(Hubschrauber.class, EntityDataSerializers.VECTOR3);
	/** Höhentasten des Spielers: 1 steigen, -1 sinken. Vom Client gesetzt. */
	public static int hoehe; public static final int DECKE = Stadt.Y0 + 105;
	public float dreh, drehAlt, drehzahl, nick, nickAlt, rollAlt; private float steigt; public Vec3 licht = Vec3.ZERO, lichtAlt = Vec3.ZERO;

	/** Was der Pilot tut, der kein Spieler ist. */
	private enum Plan { KEINER, KREISEN, ABSETZEN, FLUG, WEG, ABSTURZ }
	private Plan plan = Plan.KEINER; private Supplier<Vec3> mitte; private double weite = 34, hoch = 30, spitze = 0.75; private int dauer = -1, salve, drall = 1, feuer; private Vec3 v = Vec3.ZERO, absetzen; private final List<Entity> springer = new ArrayList<>(), amSeil = new ArrayList<>(); private Runnable abgesetzt;
	/** Schießt auf die Truppe des Einsatzes und lässt sich abschießen. */ boolean feind; /** Gehört zu diesem Einsatz und verschwindet mit ihm. */ Mission einsatz; Runnable unten;
	private static final List<Hubschrauber> OBEN = new ArrayList<>(); private static Hubschrauber dach; private static int naechster = 400;

	public Hubschrauber(EntityType<? extends Hubschrauber> t, Level w) { super(t, w); setNoGravity(true); machen(HELI, 1); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MUSTER, FREI); b.define(LAGE, 0); b.define(STRAHL, new Vector3f()); }
	public int muster() { return entityData.get(MUSTER); }
	private boolean lage(int b) { return (entityData.get(LAGE) & b) != 0; }
	private void lage(int b, boolean an) { entityData.set(LAGE, an ? entityData.get(LAGE) | b : entityData.get(LAGE) & ~b); }
	public boolean laeuft() { return lage(LAEUFT) || !getPassengers().isEmpty(); }
	public boolean leuchtet() { return lage(LICHT) && laeuft(); }
	public boolean seil() { return lage(SEIL); }
	public boolean stuerzt() { return lage(SINKT); }
	/** Für die Anzeige: Gegner in der Luft. */
	public boolean gegner() { return muster() == BANDE && lage(LAEUFT); }
	void licht() { lage(LICHT, !lage(LICHT)); }
	@Override public boolean canCollideWith(Entity e) { return false; }
	@Override public boolean canBeCollidedWith() { return plan == Plan.KEINER && !laeuft(); }
	@Override public float maxUpStep() { return 0; }
	@Override protected double getDefaultGravity() { return 0; }
	@Override public boolean shouldRenderAtSqrDistance(double d) { return d < 260 * 260; }
	@Override public String hinweis() { return getPassengers().isEmpty() && plan == Plan.KEINER ? "clutch.taste.einsteigen" : null; }
	@Override public InteractionResult interact(Player p, InteractionHand h) { if (plan != Plan.KEINER || !getPassengers().isEmpty() && !(getFirstPassenger() instanceof Player)) return InteractionResult.PASS; if (!level().isClientSide && this == dach) dach = null; return super.interact(p, h); }

	private Entity pilot() { for (Entity e : getPassengers()) if (e instanceof Passant) return e; return null; }
	/** Sitzt ein Pilot drin, fliegt er: Minecraft setzt Spieler sonst immer auf den ersten Platz. */
	@Override public LivingEntity getControllingPassenger() { return pilot() == null ? super.getControllingPassenger() : null; }
	@Override protected void positionRider(Entity e, MoveFunction f) {
		int i = getPassengers().indexOf(e); if (i < 0) return; Entity v = pilot(); if (v != null) i = e == v ? 0 : i < getPassengers().indexOf(v) ? i + 1 : i; boolean tuer = i == 1 && plan != Plan.KEINER && plan != Plan.FLUG && !(e instanceof Player); double x = tuer ? drall * 0.95 : i % 2 == 0 ? 0.45 : -0.45, z = i < 2 && !tuer ? 1.15 : 0.1 - Math.max(0, i / 2 - 1) * 0.9;
		Vec3 o = new Vec3(x, 0.42, z).yRot(-getYRot() * Mth.DEG_TO_RAD); f.accept(e, getX() + o.x, getY() + o.y, getZ() + o.z);
		if (mitdrehen != 0 && e == getControllingPassenger()) { e.setYRot(e.getYRot() + mitdrehen); e.setYHeadRot(e.getYHeadRot() + mitdrehen); mitdrehen = 0; }
		if (e instanceof LivingEntity l) { float y = getYRot() - (tuer ? drall * 80 : 0); if (!(e instanceof Player)) { l.setYRot(y); l.setYHeadRot(y); } l.yBodyRot = y; }
	}

	@Override public void tick() {
		baseTick(); drehAlt = dreh; nickAlt = nick; rollAlt = neigung; lichtAlt = licht; double vx = getX(), vy = getY(), vz = getZ();
		if (getControllingPassenger() instanceof Player p) { if (p.isLocalPlayer()) { lerpSchritte = 0; steuern(p.zza, p.xxa); syncPacketPositionCodec(getX(), getY(), getZ()); } else if (level().isClientSide) gleiten(); }
		else if (level().isClientSide) gleiten();
		else if (plan != Plan.KEINER) { if (!planen()) return; }
		else { Vec3 d = getDeltaMovement(); boolean stand = onGround(); setDeltaMovement(d.x * 0.94, stand ? 0 : Math.max(-0.22, d.y - 0.01), d.z * 0.94); if (!stand || d.lengthSqr() > 1e-4) move(MoverType.SELF, getDeltaMovement().add(0, -0.02, 0)); tempo *= 0.94f; }
		if (level().isClientSide) aussehen(getX() - vx, getZ() - vz); else server(vx, vy, vz);
	}
	/** Neigung, Rotor und Scheinwerfer für das Bild. */
	private void aussehen(double dx, double dz) {
		float w = getYRot() * Mth.DEG_TO_RAD; double vor = -Mth.sin(w) * dx + Mth.cos(w) * dz; if (!isControlledByLocalInstance()) { tempo = Mth.lerp(0.4f, tempo, (float) vor); lenkung = Mth.lerp(0.2f, lenkung, Mth.clamp(Mth.wrapDegrees(yRotO - getYRot()) / -3, -1, 1)); }
		nick = Mth.lerp(0.12f, nick, onGround() ? 0 : Mth.clamp(tempo * 17, -12, 22)); neigung = Mth.lerp(0.12f, neigung, onGround() ? 0 : lenkung * Math.min(1, 0.25f + Math.abs(tempo)) * 24); if (stuerzt()) { nick = Mth.lerp(0.05f, nick, 32); neigung = Mth.lerp(0.05f, neigung, 26); }
		drehzahl = Mth.lerp(laeuft() ? 0.035f : 0.012f, drehzahl, laeuft() ? 1 : 0); dreh += drehzahl * 47; Vector3f s = entityData.get(STRAHL); Vec3 z = new Vec3(s.x, s.y, s.z); if (getControllingPassenger() instanceof Player p) { Vec3 a = position().add(0, 0.5, 0); z = level().clip(new net.minecraft.world.level.ClipContext(a, a.add(p.getViewVector(1).add(0, -0.25, 0).normalize().scale(110)), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getLocation(); }
		licht = licht == Vec3.ZERO || licht.distanceToSqr(z) > 90 * 90 ? z : licht.lerp(z, 0.18);
		if (drehzahl > 0.7f && tickCount % 2 == 0) { int b = boden(getX(), getZ()); if (getY() - b < 9 && !level().isEmptyBlock(BlockPos.containing(getX(), b - 1, getZ()))) for (int i = 0; i < 3; i++) { double a = random.nextDouble() * Math.PI * 2, r = 2.5 + random.nextDouble() * 2; level().addParticle(ParticleTypes.CLOUD, getX() + Math.cos(a) * r, b + 0.15, getZ() + Math.sin(a) * r, Math.cos(a) * 0.35, 0.02, Math.sin(a) * 0.35); } }
	}
	/** Flug mit den Tasten: vor und zurück, drehen, steigen und sinken. */
	private void steuern(float gas, float seite) {
		Typ t = typ(); boolean unten = onGround(); if (drehzahl < 0.55f) { setDeltaMovement(Vec3.ZERO); tempo = 0; return; }
		tempo += gas > 0.01f && !unten ? t.zug() * (1 - Math.max(0, tempo) / t.spitze()) : gas < -0.01f && !unten ? -0.024f : 0; tempo *= unten ? 0.8f : Math.abs(gas) < 0.01f ? 0.975f : 0.995f; tempo = Mth.clamp(tempo, -0.45f, t.spitze()); if (Math.abs(tempo) < 0.003f) tempo = 0;
		lenkung += (-Math.signum(Math.abs(seite) < 0.01f ? 0 : seite) - lenkung) * 0.16f; float dreh = unten ? 0 : lenkung * t.wende(); setYRot(getYRot() + dreh); mitdrehen = dreh;
		steigt += ((hoehe > 0 ? 0.52f : hoehe < 0 ? -0.46f : 0) - steigt) * 0.09f; if (unten && steigt < 0) steigt = 0; if (getY() > DECKE && steigt > 0) steigt = 0; float w = getYRot() * Mth.DEG_TO_RAD; Vec3 v = getDeltaMovement(); double zx = -Mth.sin(w) * tempo, zz = Mth.cos(w) * tempo;
		double x = v.x + (zx - v.x) * 0.09, z = v.z + (zz - v.z) * 0.09; if (getX() < 12 && x < 0 || getX() > Stadt.SX - 12 && x > 0) x = 0; if (getZ() < 12 && z < 0 || getZ() > Stadt.SZ - 12 && z > 0) z = 0;
		Vec3 will = new Vec3(x, steigt + (unten ? 0 : Math.sin(tickCount * 0.07) * 0.004), z); setDeltaMovement(will); Vec3 vorher = position(); move(MoverType.SELF, will); double kam = position().subtract(vorher).horizontalDistance(), soll = will.horizontalDistance();
		if (horizontalCollision && soll > 0.08 && kam < soll * 0.7) { level().playLocalSound(getX(), getY(), getZ(), Clutch.TON_BLECH, SoundSource.PLAYERS, (float) Math.min(1, soll), 0.8f, false); tempo *= -0.25f; setDeltaMovement(getDeltaMovement().scale(-0.3)); } if (verticalCollision) steigt = 0;
	}

	private void server(double vx, double vy, double vz) {
		if (plan == Plan.KEINER && leben() < 100 && tickCount % 30 == 0 && brennt == 0) schaden(-2);
		if (leben() <= 40 && tickCount % 3 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2.3, getZ(), 3, 0.3, 0.2, 0.3, 0.01);
		if (brennt > 0 && --brennt == 0) knallen();
	}
	private void knallen() { Vec3 o = position().add(0, 0.8, 0); ServerPlayer z = zuender; List<Entity> l = List.copyOf(getPassengers()); ejectPassengers(); l.forEach(e -> { if (!(e instanceof Player)) e.discard(); }); discard(); Knall.zuenden((ServerLevel) level(), o, z, 1.7f); }
	int boden(double x, double z) { return level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)); }

	// ── Pilot der Stadt ──
	/** Ein Schritt des Piloten; false, wenn der Hubschrauber weg ist. */
	private boolean planen() {
		ServerLevel w = (ServerLevel) level(); if (dauer > 0 && --dauer == 0 && plan == Plan.KREISEN) plan = Plan.WEG; if (einsatz != null && (Mission.an != einsatz || einsatz.ende >= 0) && plan != Plan.ABSTURZ) { einsatz = null; feind = false; lage(SEIL, false); springer.clear(); amSeil.clear(); plan = Plan.WEG; }
		switch (plan) {
			case KREISEN -> { Vec3 m = mitte.get(), r = position().subtract(m).multiply(1, 0, 1); double a = Math.atan2(r.z, r.x) + drall * 0.42, y = m.y + hoch + Math.sin(tickCount * 0.013) * 3; fliegen(new Vec3(m.x + Math.cos(a) * weite, y, m.z + Math.sin(a) * weite), spitze, 7); licht(w, m); if (feind) feindlich(w); else if (einsatz != null && muster() != TV && muster() != POLIZEI) helfen(w); }
			case ABSETZEN -> { double weg = position().subtract(absetzen).horizontalDistance(); fliegen(new Vec3(absetzen.x, absetzen.y + 13, absetzen.z), weg < 26 ? 0.32 : 0.95, weg < 14 ? 2 : 7); licht(w, absetzen); if (weg < 1.6 && Math.abs(getY() - absetzen.y - 13) < 3) abseilen(w); }
			case FLUG -> { if (!flug(w)) return false; }
			case WEG -> { lage(LICHT, false); Vec3 r = v.multiply(1, 0, 1).lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : v.multiply(1, 0, 1).normalize(); fliegen(position().add(r.scale(60)).add(0, 14, 0), 1.1, 7); if (w.players().stream().allMatch(p -> p.distanceToSqr(this) > 150 * 150) || --feuer < -900) { weg(); return false; } }
			case ABSTURZ -> { v = v.multiply(0.985, 1, 0.985).add(0, -0.014, 0); setYRot(getYRot() + drall * Math.min(22, 4 + tickCount % 1000 * 0.02f + feuer++ * 0.35f)); setPos(position().add(v)); w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 6, 0.5, 0.4, 0.5, 0.02); w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.8, getZ(), 5, 0.4, 0.3, 0.4, 0.04); if (getY() <= boden(getX(), getZ()) + 0.4 || feuer > 160) { Runnable r = unten; knallen(); if (r != null) r.run(); return false; } }
			default -> { }
		}
		return true;
	}
	private void weg() { getPassengers().forEach(Entity::discard); springer.forEach(Entity::discard); amSeil.forEach(e -> { if (e instanceof Mob m) m.setNoAi(false); }); discard(); }
	/** Weich zum Punkt, über den Dächern bleiben, Nase in Flugrichtung. */
	private void fliegen(Vec3 zu, double schnell, int abstand) {
		Vec3 d = zu.subtract(position()); double l = d.length(); Vec3 soll = l < 0.01 ? Vec3.ZERO : d.scale(Math.min(schnell, l * 0.05) / l); double q = v.horizontalDistance(); int b = boden(getX(), getZ()); for (int i = 1; i < 4; i++) if (q > 0.05) b = Math.max(b, boden(getX() + v.x / q * i * 9, getZ() + v.z / q * i * 9));
		if (getY() < b + abstand) soll = new Vec3(soll.x * 0.6, 0.45, soll.z * 0.6); else if (getY() + soll.y * 14 < b + abstand) soll = new Vec3(soll.x, Math.max(0, soll.y), soll.z); Vec3 a = soll.subtract(v); double n = a.length(), zug = 0.022; v = n < zug ? soll : v.add(a.scale(zug / n)); setPos(position().add(v)); setDeltaMovement(v);
		if (v.horizontalDistance() > 0.12) { float will = (float) Math.toDegrees(Math.atan2(-v.x, v.z)); setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(will - getYRot()) * 0.12f, -4, 4)); }
	}
	private void licht(ServerLevel w, Vec3 m) {
		boolean nacht = w.getDayTime() % 24000 > 12500; lage(LICHT, muster() != TV && nacht); if (!nacht || tickCount % 3 != 0) return; Vec3 z = m; double n = 60 * 60;
		if (einsatz != null && !feind) for (Taeter t : einsatz.taeter) if (t.frei() && t.distanceToSqr(this) < n && w.canSeeSky(t.blockPosition())) { n = t.distanceToSqr(this); z = t.position(); }
		if (z == m && !feind) z = m.add(Math.cos(tickCount * 0.03) * 9, 0, Math.sin(tickCount * 0.041) * 9); entityData.set(STRAHL, new Vector3f((float) z.x, (float) z.y, (float) z.z));
	}
	private Vec3 rohr() { return position().add(new Vec3(drall * 1.2, 1.1, 0.1).yRot(-getYRot() * Mth.DEG_TO_RAD)); }
	/** Salven auf den nächsten Spieler, der nicht unter einem Dach steht. */
	private void feindlich(ServerLevel w) {
		ServerPlayer p = einsatz.nah(this); if (p == null || Testmodus.an(Testmodus.UNSICHTBAR)) return; salve++; int i = salve % 95; if (i < 60 || i % 3 != 0 || salve < 100) return; Vec3 von = rohr(), zu = p.position().add(0, p.getBbHeight() * 0.6, 0).subtract(von); if (zu.length() > 85 || Wurf.verdeckt(von, p.getEyePosition())) return;
		Schuetze.Treffer t = Schuetze.strahl(w, this, von, Schuetze.streuen(zu.normalize(), p.isPassenger() || p.isSprinting() ? 0.05 : 0.034, random), e -> e instanceof ServerPlayer); Schuetze.spur(w, von, t.ort(), t); if (t.block() != null) w.sendParticles(ParticleTypes.CRIT, t.ort().x, t.ort().y, t.ort().z, 5, 0.1, 0.1, 0.1, 0.3);
		if (t.wer() instanceof ServerPlayer s) { s.hurt(w.damageSources().source(Clutch.SCHUSS, this), 2); Regie.ereignis(Regie.GETROFFEN); } w.playSound(null, getX(), getY(), getZ(), Clutch.TON_GEWEHR, SoundSource.HOSTILE, 5, 0.8f + random.nextFloat() * 0.08f);
	}
	/** Der Schütze an der Tür hilft bei Gegnern draußen, wenn der Einsatz schon laut ist. */
	private void helfen(ServerLevel w) {
		for (Hubschrauber h : OBEN) if (h.feind && h.einsatz == einsatz) return; if (einsatz.alarm < 0 || ++salve % 45 != 0) return; Vec3 von = rohr(); Taeter n = null; for (Taeter t : einsatz.taeter) if (t.frei() && !t.gesucht && !t.boss && t.distanceToSqr(this) < 75 * 75 && w.canSeeSky(t.blockPosition()) && (n == null || t.distanceToSqr(this) < n.distanceToSqr(this))) n = t; if (n == null) return;
		Taeter z = n; Vec3 zu = n.position().add(0, 1.1, 0).subtract(von).normalize(); Schuetze.Treffer t = Schuetze.strahl(w, this, von, Schuetze.streuen(zu, 0.012, random), e -> e == z); Schuetze.spur(w, von, t.ort(), t); if (t.wer() != null) t.wer().hurt(w.damageSources().source(Clutch.SCHUSS, this), 9); w.playSound(null, getX(), getY(), getZ(), Clutch.TON_SCHROT, SoundSource.PLAYERS, 4, 1.25f);
	}
	/** Leute nacheinander am Seil hinunterlassen. */
	private void abseilen(ServerLevel w) {
		lage(SEIL, true); salve++;
		for (Entity e : List.copyOf(amSeil)) { double y = e.getY() - 0.42; if (y <= absetzen.y + 0.1 || !w.noCollision(e, e.getBoundingBox().move(0, -0.42, 0))) { amSeil.remove(e); if (e instanceof Mob m) m.setNoAi(false); e.resetFallDistance(); w.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(), e.getZ(), 6, 0.3, 0.05, 0.3, 0.02); } else e.setPos(e.getX(), y, e.getZ()); }
		if (!springer.isEmpty() && salve % 14 == 5) { Entity e = springer.remove(0); double s = springer.size() % 2 == 0 ? 0.9 : -0.9, r = getYRot() * Mth.DEG_TO_RAD; e.setPos(getX() + Math.cos(r) * s, getY() - 1.6, getZ() + Math.sin(r) * s); if (e instanceof Mob m) m.setNoAi(true); w.addFreshEntity(e); amSeil.add(e); w.playSound(null, e.blockPosition(), Clutch.TON_AUFPRALL, SoundSource.PLAYERS, 0.7f, 0.7f); }
		if (springer.isEmpty() && amSeil.isEmpty()) { lage(SEIL, false); salve = 0; if (abgesetzt != null) abgesetzt.run(); if (dauer == 0) plan = Plan.WEG; else plan = Plan.KREISEN; }
	}
	@Override public boolean hurt(DamageSource q, float m) {
		if (level().isClientSide || isRemoved() || plan == Plan.ABSTURZ || q.getEntity() == this) return false;
		if (feind) { schaden(Math.max(1, Math.round(m * 0.65f * (Testmodus.an(Testmodus.STARK) ? 50 : 1)))); if (leben() == 0) { zuender = q.getEntity() instanceof ServerPlayer p ? p : null; plan = Plan.ABSTURZ; feuer = 0; lage(SINKT, true); lage(LICHT, false); level().playSound(null, blockPosition(), Clutch.TON_SPLITTER, SoundSource.HOSTILE, 5, 0.8f); Regie.ereignis(Regie.LUFT); } return true; }
		if (plan == Plan.KEINER && getPassengers().isEmpty() && brennt == 0) { schaden(Math.round(m * 0.3f)); if (leben() == 0) { brennt = 50; zuender = q.getEntity() instanceof ServerPlayer p ? p : null; } } return true;
	}
	boolean abgeschossen() { return feind && (plan == Plan.ABSTURZ || isRemoved()); }

	// ── Aufträge ──
	private static Hubschrauber los(ServerLevel w, int muster, Vec3 zu, double fern) {
		Hubschrauber h = new Hubschrauber(Clutch.HUBSCHRAUBER, w); h.entityData.set(MUSTER, muster); h.lage(LAEUFT, true); double a = w.random.nextDouble() * Math.PI * 2; h.drall = w.random.nextBoolean() ? 1 : -1; Vec3 o = null;
		for (int i = 0; i < 12; i++) { double b = a + i * 0.52; Vec3 k = zu.add(Math.cos(b) * fern, 0, Math.sin(b) * fern); if (o == null || w.isPositionEntityTicking(BlockPos.containing(k))) { o = k; if (w.isPositionEntityTicking(BlockPos.containing(k))) break; } } if (!w.isPositionEntityTicking(BlockPos.containing(o))) o = zu.add(o.subtract(zu).scale(0.45));
		h.moveTo(o.x, Math.max(zu.y + 36, h.boden(o.x, o.z) + 14), o.z, (float) Math.toDegrees(Math.atan2(-(zu.x - o.x), zu.z - o.z)), 0); h.v = zu.subtract(o).multiply(1, 0, 1).normalize().scale(0.7); w.addFreshEntity(h); int haut = muster == BANDE ? 0 : muster == TV ? 31 : 4; Verkehr.fahrer(w, h, haut); Verkehr.fahrer(w, h, haut + 1); OBEN.add(h); return h;
	}
	/** Kreist um etwas herum, dauer in Takten oder -1. */
	static Hubschrauber kreisen(ServerLevel w, int muster, Supplier<Vec3> mitte, double weite, double hoch, int dauer) { Hubschrauber h = los(w, muster, mitte.get(), 95); h.plan = Plan.KREISEN; h.mitte = mitte; h.weite = weite; h.hoch = hoch; h.dauer = dauer; return h; }
	/** Gegner in der Luft für den laufenden Einsatz. */
	static Hubschrauber angreifen(Mission m) { Hubschrauber h = kreisen(m.welt, BANDE, () -> { ServerPlayer p = m.wer; return p.position(); }, 27, 19, -1); h.feind = true; h.einsatz = m; h.spitze = 0.6; return h; }
	/** Bringt Leute an diese Stelle und bleibt danach dauer Takte in der Luft (0 = fliegt gleich weg). */
	static Hubschrauber bringen(Mission m, int muster, Vec3 ort, List<? extends Entity> leute, int dauer, Runnable abgesetzt) { Hubschrauber h = los(m.welt, muster, ort, 95); h.plan = Plan.ABSETZEN; h.absetzen = ort; h.springer.addAll(leute); h.dauer = dauer; h.einsatz = m; h.abgesetzt = abgesetzt; h.mitte = () -> m.wer.position(); h.hoch = 26; h.weite = 26; h.spitze = 0.6; return h; }

	private int unterwegs, steht, gelandet = -1; private Auftrag fahrgast;
	/** Holt die ganze Truppe ab, fliegt nach ziel und lässt sie dort am Seil hinunter. */
	static Hubschrauber mitnehmen(Auftrag m, Vec3 ab, Vec3 ziel) {
		ServerLevel w = m.welt; double[] d = Stadt.A.station().landeplatz(); boolean oben = m.seite() == 0 && Math.hypot(ab.x - d[0], ab.z - d[2]) < 130; int[] o = oben ? null : Modi.draussen(new java.util.Random(), ab.x, ab.z, 0, 60); Vec3 s = oben ? new Vec3(d[0], d[1] + Stadt.Y0, d[2]) : o == null ? ab.add(0, 14, 0) : Vec3.atBottomCenterOf(Stadt.platz(o));
		if (oben && dach != null) { dach.discard(); dach = null; } Hubschrauber h = new Hubschrauber(Clutch.HUBSCHRAUBER, w); h.entityData.set(MUSTER, m.seite() == 1 ? BANDE : SWAT); h.lage(LAEUFT, true); h.moveTo(s.x, s.y, s.z, oben ? (float) d[3] : (float) Math.toDegrees(Math.atan2(-(ziel.x - s.x), ziel.z - s.z)), 0); h.plan = Plan.FLUG; h.absetzen = ziel; h.fahrgast = m;
		m.jeder(p -> p.teleportTo(w, s.x + 1.5, s.y, s.z, h.getYRot(), 8)); w.addFreshEntity(h); Verkehr.fahrer(w, h, m.seite() == 1 ? 1 : 5); OBEN.add(h); m.jeder(p -> p.startRiding(h, true)); return h;
	}
	private boolean flug(ServerLevel w) {
		boolean da = Mission.an == fahrgast && fahrgast.ende < 0; if (!da) { fahrgast = null; for (Entity e : List.copyOf(getPassengers())) if (!(e instanceof Passant)) e.stopRiding(); lage(SEIL, false); dauer = 0; feuer = 0; plan = Plan.WEG; return true; }
		if (++unterwegs < 55) { setDeltaMovement(Vec3.ZERO); return true; } double weg = position().subtract(absetzen).horizontalDistance(); fliegen(new Vec3(absetzen.x, absetzen.y + (weg > 40 ? 34 : 13), absetzen.z), 1.15, weg < 14 ? 2 : 9);
		steht = weg < 2 && v.lengthSqr() < 1e-3 ? steht + 1 : 0; if (gelandet < 0 && !(weg < 2 && Math.abs(getY() - absetzen.y - 13) < 3) && steht < 60) { for (ServerPlayer p : fahrgast.truppe) if (p.getVehicle() == null && p.distanceToSqr(this) < 80 * 80 && getPassengers().size() < 6) p.startRiding(this, true); }
		else if (gelandet < 0) { gelandet = 0; lage(SEIL, true); for (Entity e : List.copyOf(getPassengers())) if (!(e instanceof Passant)) { e.stopRiding(); if (e instanceof LivingEntity l) l.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 100, 0, false, false)); } w.playSound(null, blockPosition(), Clutch.TON_AUFPRALL, SoundSource.PLAYERS, 1, 0.7f); }
		else gelandet++;
		if (unterwegs % 11 == 0) for (Hubschrauber h : OBEN) if (h.feind && !h.isRemoved() && h.plan != Plan.ABSTURZ && h.distanceToSqr(this) < 70 * 70) { Vec3 von = rohr(), zu = h.position().add(0, 1.2, 0); Schuetze.spur(w, von, zu, new Schuetze.Treffer(zu, null, null)); w.playSound(null, getX(), getY(), getZ(), Clutch.TON_GEWEHR, SoundSource.PLAYERS, 4, 0.9f); h.hurt(w.damageSources().source(Clutch.SCHUSS, fahrgast.wer), 5); break; }
		return true;
	}
	/** Sind alle unten? */
	boolean abgesetzt() { return gelandet > 15 && (gelandet > 110 || fahrgast != null && fahrgast.truppe.stream().allMatch(p -> p.onGround() || p.distanceToSqr(absetzen) > 60 * 60)); }
	/** Gegner, der sich auf der Anfahrt an einen Hubschrauber hängt. */
	static void verfolgen(Mission m, Hubschrauber wen) { m.jeder(p -> Auftrag.funk(p, "clutch.funk.pilot", "clutch.anfahrt.beschuss")); Hubschrauber h = kreisen(m.welt, BANDE, wen::position, 24, 3, -1); h.feind = true; h.einsatz = m; h.spitze = 1.35; }
	/** CLUTCH TV fliegt den ganzen Einsatz mit. */
	static void begleiten(Mission m, Supplier<Vec3> wo) { Hubschrauber h = kreisen(m.welt, TV, wo, 25, m instanceof Auftrag a && a.geschichte ? 10 : 34, -1); h.einsatz = m; h.spitze = 1.35; }

	/** Bei Einsätzen kreisen CLUTCH TV oder die Polizei, sonst bleibt der Himmel leer; dazu die Maschine auf dem Dach der Station. */
	static void takt(ServerLevel w) {
		OBEN.removeIf(Entity::isRemoved); for (Hubschrauber h : List.copyOf(OBEN)) if (h.einsatz != null && h.einsatz != Mission.an && w.players().stream().allMatch(q -> q.distanceToSqr(h) > 120 * 120)) h.discard(); List<ServerPlayer> l = w.players(); if (l.isEmpty() || w.getGameTime() % 20 != 0) return; ServerPlayer p = l.get(w.random.nextInt(l.size())); double[] o = Stadt.A.station().landeplatz();
		if (dach != null && (dach.isRemoved() || !dach.getPassengers().isEmpty())) dach = null; if (dach == null && !Mission.im(p) && Math.hypot(p.getX() - o[0], p.getZ() - o[2]) < 90 && w.isPositionEntityTicking(BlockPos.containing(o[0], 70, o[2])) && w.getEntitiesOfClass(Hubschrauber.class, new net.minecraft.world.phys.AABB(o[0] - 9, Stadt.Y0, o[2] - 9, o[0] + 9, Stadt.Y0 + 40, o[2] + 9)).isEmpty()) { dach = new Hubschrauber(Clutch.HUBSCHRAUBER, w); dach.entityData.set(MUSTER, SWAT); dach.moveTo(o[0], o[1] + Stadt.Y0, o[2], (float) o[3], 0); w.addFreshEntity(dach); }
		if (!Mission.im(p)) { naechster = 100; return; }                         // von allein fliegen sie nur bei Einsätzen
		if (Testmodus.an(Testmodus.OHNE_AUTOS) || Bahn.unten(p) || (naechster -= 20) > 0) return; if (OBEN.stream().anyMatch(h -> h.muster() == TV && h.einsatz == Mission.an)) return; if (!Mission.an.nebenbei()) { begleiten(Mission.an, p::position); return; } naechster = 20 * (70 + w.random.nextInt(80)); if (OBEN.stream().anyMatch(h -> h.distanceToSqr(p) < 160 * 160)) return; boolean tv = w.random.nextInt(4) > 0; Hubschrauber h0 = kreisen(w, tv ? TV : POLIZEI, p::position, tv ? 42 : 36, tv ? 36 : 30, 20 * (45 + w.random.nextInt(30))); h0.einsatz = Mission.an;
	}
	/** Zum Anschauen im Testmodus. */
	static void zeigen(ServerPlayer p, int muster) { naechster = 20 * 90; kreisen(p.serverLevel(), muster, p::position, 24, 20, 20 * 60); }
	static void leeren() { OBEN.clear(); dach = null; naechster = 400; }
}
