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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bewaffneter Täter: steht Wache oder läuft Streife, schießt nach kurzer Reaktion, kann sich ergeben. */
public class Taeter extends Figur {
	public static final int RUHIG = 0, ALARM = 1, ERGEBEN = 2, GEFESSELT = 3, KOMMT_MIT = 4;
	boolean wache;                       // bewacht eine Geisel und verlässt den Raum nicht
	boolean leise;                       // von hinten mit dem Messer erwischt, macht keinen Lärm
	boolean boss;                        // gibt angeschlagen auf, statt umzufallen
	boolean gesucht;                     // wird gesucht: lebend abführen zählt mehr
	Vec3 flieht;                         // läuft vor dem Zugriff davon, dorthin
	Vec3 zieht;                          // greift einen Ort an, statt Streife zu gehen
	private Vec3 spur;                   // zuletzt gesehen oder gehört
	private static final EntityDataAccessor<Boolean> BLIND = SynchedEntityData.defineId(Taeter.class, EntityDataSerializers.BOOLEAN);
	private int blind, gesehen, pause, salve, warten = 40, gerufen;

	public Taeter(EntityType<? extends Taeter> t, Level w) { super(t, w); }
	@Override public boolean ergeben() { return lage() == ERGEBEN; }
	@Override public boolean gefesselt() { return lage() >= GEFESSELT; }
	@Override public String hinweis() { return lage() == ERGEBEN ? "clutch.taste.festnehmen" : null; }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(BLIND, false); }
	/** Von einer Blendgranate getroffen: hält sich die Augen zu. */
	public boolean geblendet() { return entityData.get(BLIND); }
	void blenden(int takte) { if (frei()) { blind = Math.max(blind, takte); entityData.set(BLIND, true); getNavigation().stop(); } }
	public boolean frei() { return isAlive() && lage() < ERGEBEN; }
	void bewaffnen(Waffe w) { ItemStack s = new ItemStack(w); s.set(Clutch.LACK, 6); setItemSlot(EquipmentSlot.MAINHAND, s); setDropChance(EquipmentSlot.MAINHAND, 0); }

	/** Wird nach der Festnahme zum Einsatzwagen gebracht. */
	void mitkommen() { entityData.set(LAGE, KOMMT_MIT); setNoAi(false); }
	private void abfuehren() {
		ServerPlayer p = Mission.spieler(this); if (p == null || tickCount % 8 != 0) return; double d = distanceToSqr(p);
		if (d > 7) getNavigation().moveTo(p, d > 64 ? 1.3 : 1); else getNavigation().stop(); if (d > 26 * 26 && p.onGround()) teleportTo(p.getX(), p.getY(), p.getZ());
	}
	/** Hat etwas gehört oder gesehen und geht hin. */
	void alarm(Vec3 ort) { if (frei()) { entityData.set(LAGE, ALARM); spur = ort; } }

	/** Jemand ruft "Hände hoch!". */
	boolean rufen(ServerPlayer p) {
		if (!frei()) return false;
		float mut = lage() == RUHIG ? 0.6f : 0.25f;                          // überrascht gibt er eher auf
		if (blind > 0) mut += 0.45f;
		if (getHealth() < getMaxHealth() * 0.6f) mut += 0.35f;
		if (Mission.mutlos()) mut += 0.2f;
		mut += 0.12f * gerufen++;                                             // dranbleiben hilft
		if (boss && getHealth() > getMaxHealth() * 0.4f && Mission.uebrig() > 1) mut = 0;
		if (random.nextFloat() >= mut) { alarm(p.position()); return false; }
		aufgeben(); return true;
	}
	private void aufgeben() { flieht = null; entityData.set(LAGE, ERGEBEN); entityData.set(BLIND, false); setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); getNavigation().stop(); }

	@Override protected InteractionResult mobInteract(Player p, InteractionHand h) {
		if (lage() != ERGEBEN || h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level().isClientSide) { entityData.set(LAGE, GEFESSELT); Mission.festgenommen(this); }
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private boolean sieht(ServerPlayer p) {
		if (Testmodus.an(Testmodus.UNSICHTBAR) || !p.isAlive() || Mission.liegt(p) || p.isSpectator()) return false;
		double d = distanceTo(p), weit = lage() == ALARM ? 40 : p.isCrouching() ? 12 : 26;
		if (d > weit || !hasLineOfSight(p) || Wurf.verdeckt(getEyePosition(), p.getEyePosition())) return false;
		Vec3 zu = p.getEyePosition().subtract(getEyePosition()).normalize();
		return d < 2.5 || Vec3.directionFromRotation(0, getYHeadRot()).dot(zu) > (lage() == ALARM ? -0.2 : 0.35);
	}

	@Override protected void customServerAiStep() {
		super.customServerAiStep();
		if (!Mission.gehoert(this)) { discard(); return; }                   // Rest aus einem abgebrochenen Einsatz
		if (lage() == KOMMT_MIT) { abfuehren(); return; }
		if (!frei() || Testmodus.an(Testmodus.STARR)) { getNavigation().stop(); return; }
		if (blind > 0) { if (--blind == 0) entityData.set(BLIND, false); gesehen = 0; if (blind % 14 == 0) { setYRot(getYRot() + random.nextInt(121) - 60); setYHeadRot(getYRot()); } return; }
		ServerPlayer p = null; for (ServerPlayer q : Mission.alleSpieler()) if ((p == null || distanceToSqr(q) < distanceToSqr(p)) && sieht(q)) p = q; if (pause > 0) pause--;
		if (flieht != null) { if (position().distanceToSqr(flieht) < 9) { Mission.entkommen(this); return; } if (tickCount % 10 == 0) laufe(flieht, 1.2); return; }
		if (p != null) {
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
		if (zieht != null) { if (position().distanceToSqr(zieht) < 36) zieht = null; else if (tickCount % 20 == 0) laufe(zieht, 1.1); return; }
		if (--warten > 0) return;
		warten = 80 + random.nextInt(140);
		if (wache) { setYHeadRot(getYHeadRot() + random.nextInt(181) - 90); yBodyRot = getYHeadRot(); setYRot(getYHeadRot()); }
		else laufe(Vec3.atBottomCenterOf(Mission.streife(this)), 0.65);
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
			if (t.wer() != null) p.hurt(welt.damageSources().source(Clutch.SCHUSS, this), wa.w.kugeln() > 1 ? 1.5f : 2.5f); if (t.wer() == p) Regie.ereignis(Regie.GETROFFEN);
		}
		welt.playSound(null, getX(), getEyeY(), getZ(), wa.w.ton(), SoundSource.HOSTILE, wa.w.laut() > 20 ? 3f : 0.8f, 0.92f + random.nextFloat() * 0.1f);
		swing(InteractionHand.MAIN_HAND);
		salve++; int lang = wa.w.dauerfeuer() ? 5 : 3;
		pause = salve % lang == 0 ? 24 + random.nextInt(18) : Math.max(wa.w.takt() + 1, wa.w.dauerfeuer() ? 3 : 8);
	}

	@Override public boolean hurt(DamageSource q, float m) {
		if (boss && !level().isClientSide && getHealth() - m < 6) { if (frei()) { aufgeben(); setHealth(6); Mission.bossGibtAuf(); } return false; }
		if (gesucht && !level().isClientSide && frei() && getHealth() - m < 6 && random.nextInt(5) > 1) { flieht = null; aufgeben(); setHealth(6); Mission.alleSpieler().forEach(p -> Mission.sagen(p, "clutch.ergibt", net.minecraft.ChatFormatting.AQUA)); return false; }
		boolean r = super.hurt(q, m); if (leise) return r;
		if (r && !level().isClientSide && q.getEntity() != null) alarm(q.getEntity().position());
		return r;
	}
}
