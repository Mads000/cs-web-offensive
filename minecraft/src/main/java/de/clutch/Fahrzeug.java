package de.clutch;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/** Auto oder Motorrad. Der Spieler fährt selbst (gerechnet auf seinem Rechner), Leute der Stadt folgen den Straßen. */
public class Fahrzeug extends Entity {
	/** spitze in Blöcken je Takt, preis in Euro (0 = von Anfang an da, -1 = nicht zu kaufen). */
	public record Typ(String name, float spitze, float zug, float wende, int sitze, int preis) { }
	public static final int JEEP = 0, LIMO = 1, MOTORRAD = 2, SPORT = 3, TAXI = 4, POLIZEI = 5, TRANSPORTER = 6, EINSATZ = 7, HELI = 8;
	public static final List<Typ> TYPEN = List.of(new Typ("jeep", 0.95f, 0.03f, 4.4f, 4, 0), new Typ("limo", 1.05f, 0.03f, 4.2f, 4, 300), new Typ("motorrad", 1.25f, 0.045f, 5.4f, 2, 150), new Typ("sport", 1.5f, 0.05f, 4.8f, 2, 900), new Typ("taxi", 0.95f, 0.028f, 4.2f, 4, 200), new Typ("polizei", 1.2f, 0.04f, 4.6f, 4, 600), new Typ("transporter", 0.8f, 0.022f, 3.8f, 2, 120), new Typ("einsatz", 1.05f, 0.03f, 3.9f, 6, 1400), new Typ("heli", 1.5f, 0.035f, 3.6f, 6, 2500));
	/** Farbtöne der Karosserie. */
	public static final int[] FARBEN = { 0xD9623A, 0x2C3440, 0xE8E8E4, 0xA62C2C, 0x2F6FA8, 0x3F7D4E, 0xE0B030, 0x8A8F96, 0x6A3F8F, 0x1FA39A };
	private static final EntityDataAccessor<Integer> ART = SynchedEntityData.defineId(Fahrzeug.class, EntityDataSerializers.INT), FARBE = SynchedEntityData.defineId(Fahrzeug.class, EntityDataSerializers.INT), LEBEN = SynchedEntityData.defineId(Fahrzeug.class, EntityDataSerializers.INT);
	/** Leertaste des Spielers, vom Client gesetzt. */
	public static boolean handbremse;
	float mitdrehen; public float tempo, lenkung, rad, radAlt, neigung; public boolean ton;
	int lerpSchritte; private int stoss, stockt; private double lx, ly, lz; private float lyaw;
	/** Strecke eines Fahrers aus der Stadt. */
	Verkehr.Fahrt fahrt; int parkplatz = -1; ServerPlayer besitzer; boolean flucht; int brennt; ServerPlayer zuender;

	/** Neues Fahrzeug dieser Art; Hubschrauber sind eine eigene Klasse. */
	public static Fahrzeug neu(Level w, int art, int farbe) { return (art == HELI ? new Hubschrauber(Clutch.HUBSCHRAUBER, w) : new Fahrzeug(Clutch.FAHRZEUG, w)).machen(art, farbe); }
	public Fahrzeug(EntityType<? extends Fahrzeug> t, Level w) { super(t, w); blocksBuilding = true; }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ART, JEEP); b.define(FARBE, 0); b.define(LEBEN, 100); }
	public int art() { return entityData.get(ART); }
	public Typ typ() { return TYPEN.get(Math.clamp(art(), 0, TYPEN.size() - 1)); }
	public int farbe() { return FARBEN[Math.clamp(entityData.get(FARBE), 0, FARBEN.length - 1)]; }
	public int leben() { return entityData.get(LEBEN); }
	Fahrzeug machen(int art, int farbe) { entityData.set(ART, art); entityData.set(FARBE, farbe); return this; }
	/** Für das Drehmodell in der Garage. */
	public void zeigen(int art, int farbe) { machen(art, farbe); }
	public boolean motorrad() { return art() == MOTORRAD; }
	public String hinweis() { return getPassengers().isEmpty() ? "clutch.taste.einsteigen" : getFirstPassenger() instanceof Passant && !flucht ? "clutch.taste.anhalten" : null; }

	@Override public boolean isPickable() { return !isRemoved(); }
	@Override public boolean canBeCollidedWith() { return true; }
	@Override public boolean canCollideWith(Entity e) { return e instanceof Fahrzeug && !isPassengerOfSameVehicle(e); }
	@Override public boolean isPushable() { return false; }
	@Override public float maxUpStep() { return 1.05f; }
	@Override protected double getDefaultGravity() { return 0.06; }
	@Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof Player p ? p : null; }
	@Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < typ().sitze(); }
	@Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }

	@Override protected void positionRider(Entity e, MoveFunction f) {
		int i = getPassengers().indexOf(e); if (i < 0) return; boolean m = motorrad(); double x = m ? 0 : i % 2 == 0 ? 0.42 : -0.42, z = m ? -0.12 - i * 0.55 : art() == TRANSPORTER ? 0.95 : art() == EINSATZ ? 1.05 - i / 2 * 1.15 : i < 2 ? 0.05 : -0.85;
		Vec3 o = new Vec3(x, m ? 0.18 : art() == JEEP || art() == TRANSPORTER ? -0.08 : art() == EINSATZ ? 0.12 : -0.26, z).yRot(-getYRot() * Mth.DEG_TO_RAD); f.accept(e, getX() + o.x, getY() + o.y, getZ() + o.z);
		if (mitdrehen != 0 && e == getControllingPassenger()) { e.setYRot(e.getYRot() + mitdrehen); e.setYHeadRot(e.getYHeadRot() + mitdrehen); mitdrehen = 0; }     // erst hier, damit der Blick zwischen zwei Takten weich mitdreht
		if (e instanceof LivingEntity l && !(e instanceof Player)) { l.setYRot(getYRot()); l.yBodyRot = l.yBodyRotO = getYRot(); l.setYHeadRot(getYRot()); } else if (e instanceof LivingEntity l) l.yBodyRot = getYRot();
	}
	@Override public Vec3 getDismountLocationForPassenger(LivingEntity e) {
		for (double w : new double[] { 1.9, -1.9, 2.6, -2.6 }) { Vec3 o = position().add(new Vec3(w, 0, 0).yRot(-getYRot() * Mth.DEG_TO_RAD)); for (double h : new double[] { 0, 1 }) { AABB b = e.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(o.x, o.y + h + 0.01, o.z); if (level().noCollision(e, b)) return new Vec3(o.x, o.y + h, o.z); } }
		return new Vec3(getX(), getY() + 2, getZ());
	}
	@Override public InteractionResult interact(Player p, InteractionHand h) {
		if (h != InteractionHand.MAIN_HAND || p.isPassenger() || flucht) return InteractionResult.PASS;
		if (!level().isClientSide) {
			if (getFirstPassenger() instanceof Passant k && !Mission.im((ServerPlayer) p)) { Auftrag.funk((ServerPlayer) p, "clutch.rede.name." + Math.floorMod(k.getUUID().hashCode(), 30), "clutch.auto.nein." + random.nextInt(3)); return InteractionResult.CONSUME; }      // nur im Einsatz darf man Autos anfordern
			if (getFirstPassenger() instanceof Passant k) { k.stopRiding(); Vec3 o = getDismountLocationForPassenger(k); k.teleportTo(o.x, o.y, o.z); k.ausgestiegen(); fahrt = null; tempo = 0; Auftrag.funk((ServerPlayer) p, "clutch.rede.name." + Math.floorMod(k.getUUID().hashCode(), 30), "clutch.auto.raus." + random.nextInt(4)); }
			Verkehr.genommen(this); besitzer = (ServerPlayer) p; p.setYRot(getYRot()); p.startRiding(this);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	@Override public void tick() {
		super.tick(); radAlt = rad; if (stoss > 0) stoss--;
		if (getControllingPassenger() instanceof Player p) { if (p.isLocalPlayer()) { lerpSchritte = 0; fahren(p.zza, p.xxa, p); syncPacketPositionCodec(getX(), getY(), getZ()); } else if (level().isClientSide) gleiten(); }
		else if (level().isClientSide) gleiten();
		else if (fahrt != null) fahrt.takt(this);
		else rollen();
		double dx = getX() - xo, dz = getZ() - zo; float w = getYRot() * Mth.DEG_TO_RAD; double vor = -Mth.sin(w) * dx + Mth.cos(w) * dz; if (level().isClientSide) { rad += (float) vor / 0.38f; if (!isControlledByLocalInstance()) { tempo = Mth.lerp(0.4f, tempo, (float) vor); lenkung = Mth.lerp(0.3f, lenkung, Mth.clamp(Mth.wrapDegrees(yRotO - getYRot()) / -4, -1, 1)); } }
		else anfahren(Math.sqrt(dx * dx + dz * dz));
		if (brennt > 0 && !level().isClientSide) { ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 8, 0.7, 0.3, 0.7, 0.02); if (--brennt == 0) { ejectPassengers(); Verkehr.genommen(this); discard(); Knall.zuenden((ServerLevel) level(), position().add(0, 0.8, 0), zuender, 1.2f); return; } }
		neigung = Mth.lerp(0.2f, neigung, lenkung * Math.min(1, Math.abs(tempo) * 1.4f));
		if (!level().isClientSide && leben() <= 35 && tickCount % 4 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX() - Mth.sin(w) * 1.6, getY() + 1.1, getZ() + Mth.cos(w) * 1.6, 2, 0.2, 0.1, 0.2, 0.01);
	}
	void gleiten() { if (lerpSchritte > 0) { lerpPositionAndRotationStep(lerpSchritte, lx, ly, lz, lyaw, 0); lerpSchritte--; } }
	@Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int s) { lx = x; ly = y; lz = z; lyaw = yaw; lerpSchritte = 4; }
	private void rollen() { Vec3 v = getDeltaMovement(); tempo *= 0.9f; setDeltaMovement(v.x * 0.86, onGround() ? 0 : v.y - 0.06, v.z * 0.86); if (getDeltaMovement().lengthSqr() > 1e-5 || !onGround()) move(MoverType.SELF, getDeltaMovement().add(0, -0.02, 0)); }

	/** Fahrgefühl: Gas, Bremse, Rückwärtsgang, Lenken und Rutschen mit der Handbremse. */
	private void fahren(float gas, float seite, Player p) {
		Typ t = typ(); boolean hand = handbremse; float rolle = 0.988f;
		if (gas > 0.01f) tempo += t.zug * (tempo < 0 ? 2.4f : 1 - Math.max(0, tempo) / t.spitze); else if (gas < -0.01f) tempo -= tempo > 0.02f ? 0.06f : t.zug * (1 + tempo / 0.35f); else rolle = 0.972f;
		if (hand) rolle = 0.93f; tempo = Mth.clamp(tempo * rolle, -0.35f, t.spitze); if (Math.abs(tempo) < 0.004f) tempo = 0;
		lenkung += (-Math.signum(Math.abs(seite) < 0.01f ? 0 : seite) - lenkung) * 0.24f; float dreh = lenkung * t.wende * Mth.clamp(tempo * 3.4f, -1, 1) * (1 - 0.42f * Math.abs(tempo) / t.spitze) * (hand ? 1.45f : 1);
		setYRot(getYRot() + dreh); mitdrehen = dreh;
		float w = getYRot() * Mth.DEG_TO_RAD, halt = !onGround() ? 0.02f : hand ? 0.09f : motorrad() ? 0.5f : 0.34f; Vec3 v = getDeltaMovement(); double zx = -Mth.sin(w) * tempo, zz = Mth.cos(w) * tempo;
		setDeltaMovement(v.x + (zx - v.x) * halt, onGround() ? -0.05 : v.y - 0.06, v.z + (zz - v.z) * halt); Vec3 vorher = position(), will = getDeltaMovement(); move(MoverType.SELF, will);
		double kam = position().subtract(vorher).horizontalDistance(), soll = will.horizontalDistance();
		if (horizontalCollision && soll > 0.05 && kam < soll * 0.75) { if (Math.abs(tempo) > 0.3f) level().playLocalSound(getX(), getY(), getZ(), Clutch.TON_BLECH, SoundSource.PLAYERS, Math.min(1, Math.abs(tempo)), 0.9f + random.nextFloat() * 0.2f, false); tempo *= (float) Math.max(0.2, kam / soll) * 0.8f; setDeltaMovement(getDeltaMovement().multiply(0.3, 1, 0.3)); }
		if (onGround() && (hand && Math.abs(tempo) > 0.25f || Math.abs(dreh) > 3.6f && tempo > 0.8f)) for (int i = -1; i < 2; i += 2) level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + Mth.sin(w) * 1.5 + Mth.cos(w) * i * 0.8, getY() + 0.1, getZ() - Mth.cos(w) * 1.5 + Mth.sin(w) * i * 0.8, 0, 0.01, 0);
	}

	/** Server: was das fahrende Auto trifft. Passanten springen zur Seite, Täter fallen um, Fluchtwagen nehmen Schaden. */
	private void anfahren(double v) {
		if (v < 0.12 || v > 4) return;
		for (Entity e : level().getEntities(this, getBoundingBox().inflate(0.45, 0, 0.45), x -> !hasPassenger(x))) {
			if (e instanceof Passant k && !k.isPassenger()) { Vec3 s = k.position().subtract(position()); float w = getYRot() * Mth.DEG_TO_RAD; double re = s.x * Mth.cos(w) + s.z * Mth.sin(w); int r = re < 0 ? -1 : 1; k.setDeltaMovement(Mth.cos(w) * r * 0.55, 0.3, Mth.sin(w) * r * 0.55); k.hasImpulse = true; k.fliehen(position()); }
			else if (e instanceof Taeter t && v > 0.3 && getControllingPassenger() instanceof ServerPlayer p && t.invulnerableTime <= 0) { t.hurt(level().damageSources().source(Clutch.SCHUSS, p), (float) v * 34); t.setDeltaMovement(getDeltaMovement().add(0, 0.35, 0)); }
			else if (e instanceof Fahrzeug f && stoss == 0) { stoss = 12; f.stoss = 12; level().playSound(null, f.blockPosition(), Clutch.TON_BLECH, SoundSource.PLAYERS, (float) Math.min(1.2, v), 0.9f + random.nextFloat() * 0.2f); if (f.flucht && getControllingPassenger() instanceof ServerPlayer) f.schaden((int) (10 + v * 22)); else if (f.fahrt == null && f.getPassengers().isEmpty()) { Vec3 s = f.position().subtract(position()).multiply(1, 0, 1).normalize().scale(v * 0.5); f.setDeltaMovement(s.x, 0.05, s.z); } }
		}
	}
	void schaden(int n) { entityData.set(LEBEN, Math.clamp(leben() - n, 0, 100)); if (leben() == 0 && fahrt != null) { fahrt = null; tempo = 0; ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1, getZ(), 3, 0.6, 0.4, 0.6, 0); } }
	@Override public boolean hurt(DamageSource q, float m) { if (level().isClientSide || isRemoved()) return false; if (flucht) schaden(Math.round(m * 0.7f)); else if (getFirstPassenger() instanceof Passant && fahrt != null) fahrt.eilig(); else if (getPassengers().isEmpty() && brennt == 0) { schaden(Math.round(m * 0.6f)); if (leben() == 0) { brennt = 50; if (q.getEntity() instanceof ServerPlayer p) zuender = p; } } return true; }
	/** Nächstes Fahrzeug auf der Schusslinie. */
	static Fahrzeug getroffen(ServerLevel w, Entity schuetze, Vec3 von, Vec3 bis) {
		Fahrzeug n = null; double nah = von.distanceToSqr(bis); for (Fahrzeug f : w.getEntitiesOfClass(Fahrzeug.class, new AABB(von, bis).inflate(2), f -> f != schuetze.getVehicle())) { Optional<Vec3> o = f.getBoundingBox().inflate(f instanceof Hubschrauber ? 0.7 : 0).clip(von, bis); if (o.isPresent() && von.distanceToSqr(o.get()) < nah) { nah = von.distanceToSqr(o.get()); n = f; } } return n;
	}
	/** Hinderniss vor dem Kühler? */
	boolean versperrt(double weit) {
		float w = getYRot() * Mth.DEG_TO_RAD; Vec3 m = position().add(-Mth.sin(w) * (1.8 + weit / 2), 0.8, Mth.cos(w) * (1.8 + weit / 2)); AABB b = new AABB(m, m).inflate(0.9 + Math.abs(Mth.sin(w)) * weit / 2, 0.8, 0.9 + Math.abs(Mth.cos(w)) * weit / 2);
		return !level().getEntities(this, b, e -> !hasPassenger(e) && !(e instanceof Player p && p.isSpectator()) && (e instanceof LivingEntity && !(e instanceof Puppe) || e instanceof Fahrzeug && stockt < 90)).isEmpty() ? ++stockt < 150 || (stockt = 0) == 0 : (stockt = 0) != 0;
	}
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
}
