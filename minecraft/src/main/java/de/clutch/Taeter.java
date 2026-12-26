package de.clutch;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bewaffneter Täter: steht Wache oder läuft Streife, schießt nach kurzer Reaktion, kann sich ergeben. */
public class Taeter extends PathfinderMob {
	public static final int RUHIG = 0, ALARM = 1, ERGEBEN = 2, GEFESSELT = 3;
	private static final EntityDataAccessor<Integer> LAGE = SynchedEntityData.defineId(Taeter.class, EntityDataSerializers.INT);
	boolean wache;                       // bewacht eine Geisel und verlässt den Raum nicht
	private Vec3 spur;                   // zuletzt gesehen oder gehört
	private int gesehen, pause, salve, warten = 40, gerufen;

	public Taeter(EntityType<? extends Taeter> t, Level w) { super(t, w); setPersistenceRequired(); }
	static AttributeSupplier.Builder werte() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 64); }

	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LAGE, RUHIG); }
	public int lage() { return entityData.get(LAGE); }
	boolean frei() { return isAlive() && lage() < ERGEBEN; }
	void bewaffnen(Waffe w) { setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(w)); setDropChance(EquipmentSlot.MAINHAND, 0); }

	/** Hat etwas gehört oder gesehen und geht hin. */
	void alarm(Vec3 ort) { if (frei()) { entityData.set(LAGE, ALARM); spur = ort; } }

	/** Jemand ruft "Hände hoch!". */
	boolean rufen(ServerPlayer p) {
		if (!frei()) return false;
		float mut = lage() == RUHIG ? 0.6f : 0.25f;                          // überrascht gibt er eher auf
		if (getHealth() < getMaxHealth() * 0.6f) mut += 0.35f;
		if (Mission.mutlos()) mut += 0.2f;
		mut += 0.12f * gerufen++;                                             // dranbleiben hilft
		if (random.nextFloat() >= mut) { alarm(p.position()); return false; }
		entityData.set(LAGE, ERGEBEN); setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); getNavigation().stop(); return true;
	}

	@Override protected InteractionResult mobInteract(Player p, InteractionHand h) {
		if (lage() != ERGEBEN || h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level().isClientSide) { entityData.set(LAGE, GEFESSELT); Mission.festgenommen(this); }
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private boolean sieht(ServerPlayer p) {
		if (p == null || !p.isAlive() || p.isSpectator()) return false;
		double d = distanceTo(p), weit = lage() == ALARM ? 40 : p.isCrouching() ? 12 : 26;
		if (d > weit || !hasLineOfSight(p)) return false;
		Vec3 zu = p.getEyePosition().subtract(getEyePosition()).normalize();
		return d < 2.5 || Vec3.directionFromRotation(0, getYHeadRot()).dot(zu) > (lage() == ALARM ? -0.2 : 0.35);
	}

	@Override protected void customServerAiStep() {
		super.customServerAiStep();
		if (!Mission.gehoert(this)) { discard(); return; }                   // Rest aus einem abgebrochenen Einsatz
		if (!frei()) { getNavigation().stop(); return; }
		ServerPlayer p = Mission.spieler(); if (pause > 0) pause--;
		if (sieht(p)) {
			getLookControl().setLookAt(p, 40, 40); spur = p.position(); gesehen++;
			int reaktion = lage() == ALARM ? 14 : 22;
			if (distanceTo(p) > 22 && !wache) laufe(spur, 1.1); else getNavigation().stop();
			if (gesehen == reaktion) { entityData.set(LAGE, ALARM); Mission.alarm(this); }
			if (gesehen >= reaktion && pause == 0) schiessen(p);
			return;
		}
		gesehen = Math.max(0, gesehen - 1);
		if (spur != null) {
			if (wache) { getLookControl().setLookAt(spur.x, spur.y + 1.5, spur.z); return; }
			if (position().distanceToSqr(spur) < 6 || (getNavigation().isDone() && !laufe(spur, 1.15))) spur = null;
			return;
		}
		if (--warten > 0) return;
		warten = 80 + random.nextInt(140);
		if (wache) { setYHeadRot(getYHeadRot() + random.nextInt(181) - 90); yBodyRot = getYHeadRot(); setYRot(getYHeadRot()); }
		else laufe(Vec3.atBottomCenterOf(Mission.streife(random)), 0.65);
	}
	private boolean laufe(Vec3 o, double tempo) { return getNavigation().moveTo(o.x, o.y, o.z, tempo); }

	private void schiessen(ServerPlayer p) {
		if (!(getMainHandItem().getItem() instanceof Waffe wa)) return;
		ServerLevel welt = (ServerLevel) level(); Vec3 von = getEyePosition().add(0, -0.1, 0), zu = p.position().add(0, p.getBbHeight() * 0.65, 0).subtract(von).normalize();
		double streu = 0.05 + (p.isSprinting() ? 0.03 : 0) + (wa.w.kugeln() > 1 ? 0.03 : 0);
		int kugeln = Math.min(wa.w.kugeln(), 4);
		for (int i = 0; i < kugeln; i++) {
			Schuetze.Treffer t = Schuetze.strahl(welt, this, von, Schuetze.streuen(zu, streu, random), e -> e == p);
			Schuetze.spur(welt, von.add(zu.scale(0.9)), t.ort(), t);
			if (t.wer() != null) p.hurt(welt.damageSources().source(Clutch.SCHUSS, this), wa.w.kugeln() > 1 ? 1.5f : 2.5f);
		}
		welt.playSound(null, getX(), getEyeY(), getZ(), wa.w.ton(), SoundSource.HOSTILE, wa.w.laut() > 20 ? 3f : 0.8f, 0.92f + random.nextFloat() * 0.1f);
		swing(InteractionHand.MAIN_HAND);
		salve++; int lang = wa.w.dauerfeuer() ? 5 : 3;
		pause = salve % lang == 0 ? 24 + random.nextInt(18) : Math.max(wa.w.takt() + 1, wa.w.dauerfeuer() ? 3 : 8);
	}

	@Override public boolean hurt(DamageSource q, float m) {
		boolean r = super.hurt(q, m);
		if (r && !level().isClientSide && q.getEntity() != null) alarm(q.getEntity().position());
		return r;
	}
	@Override public boolean removeWhenFarAway(double d) { return false; }
	@Override protected boolean shouldDropLoot() { return false; }
}
