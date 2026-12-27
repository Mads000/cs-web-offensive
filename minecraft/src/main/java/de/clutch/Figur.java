package de.clutch;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** Gemeinsames aller Menschen in der Stadt: Lage (stehend, ergeben ...) und Aussehen. */
public abstract class Figur extends PathfinderMob {
	protected static final EntityDataAccessor<Integer> LAGE = SynchedEntityData.defineId(Figur.class, EntityDataSerializers.INT), HALTUNG = SynchedEntityData.defineId(Figur.class, EntityDataSerializers.INT), HAUT = SynchedEntityData.defineId(Figur.class, EntityDataSerializers.INT);
	protected Figur(EntityType<? extends Figur> t, Level w) { super(t, w); setPersistenceRequired(); }
	static AttributeSupplier.Builder werte(double leben, double tempo) { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, leben).add(Attributes.MOVEMENT_SPEED, tempo).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 1.0); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LAGE, 0); b.define(HAUT, 0); b.define(HALTUNG, STEHT); }
	/** Was die Figur gerade mit ihrem Körper tut. */
	public static final int STEHT = 0, SITZT = 1, REDET = 2, WINKT = 3, TANZT = 4, HANDY = 5, MUSIK = 6, HOCH = 7, SCHWIMMT = 8, LIEGT = 9, SHOW = 10, KAMERA = 11, TON = 12, REGIE = 13, WACHE = 14, TIPPT = 15;
	public int haltung() { return entityData.get(HALTUNG); }
	void haltung(int h) { if (haltung() != h) entityData.set(HALTUNG, h); }
	public int lage() { return entityData.get(LAGE); }
	public int haut() { return entityData.get(HAUT); }
	void haut(int h) { entityData.set(HAUT, h); }
	/** Hände erhoben? */
	public boolean ergeben() { return false; }
	/** Hände gefesselt? */
	public boolean gefesselt() { return false; }
	/** Kann der Spieler hier etwas tun? Schlüssel des Hinweises unten im Bild oder null. */
	public String hinweis() { return null; }
	@Override public boolean removeWhenFarAway(double d) { return false; }
	@Override protected boolean shouldDropLoot() { return false; }
}
