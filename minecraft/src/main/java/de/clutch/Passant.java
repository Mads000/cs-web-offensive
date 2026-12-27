package de.clutch;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Mensch in der Stadt: läuft herum oder hat einen festen Platz. Nimmt keinen Schaden, rennt aber vor Schüssen weg. */
public class Passant extends Figur {
	public static final int LAEUFT = 0, PERSON = 1, GEBER = 2, LADEN = 3, SITZER = 4, MUSIKER = 5, TAENZER = 6, WARTET = 7, FAHRER = 8, PERSONAL = 9, GAST = 10, TRUPPE = 11, POLIZIST = 12, CREW = 13, FAN = 14;
	/** Personal (Feld laden): Croupier, Kartengeber, Casinobar, Clubbar, DJ, VIP-Ecke. Gäste: steht, sitzt, schwimmt, liegt. */
	static final int CROUPIER = 10, GEBERIN = 11, CASINOBAR = 12, CLUBBAR = 13, DJ = 14, VIP = 15, SITZGAST = 1, SCHWIMMER = 2, LIEGER = 3;
	private static final EntityDataAccessor<Integer> ROLLE = SynchedEntityData.defineId(Passant.class, EntityDataSerializers.INT);
	private static final int[] MELODIE = { 0, 4, 7, 12, 11, 7, 4, 7, -3, 0, 4, 9, 7, 4, 0, 4, 5, 9, 12, 17, 16, 12, 9, 12, 7, 11, 14, 19, 17, 14, 11, 7 };
	private int warten, angst, redet, winkt; private float tempo = 0.55f, blick; private Vec3 platz; private int grund = STEHT;
	/** Verkäufer: welcher Laden. Auftraggeber: sein Auftrag. */
	int laden; Werk werk; boolean mitgezaehlt;

	public Passant(EntityType<? extends Passant> t, Level w) { super(t, w); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ROLLE, LAEUFT); }
	public int rolle() { return entityData.get(ROLLE); }
	/** Fester Platz statt Herumlaufen. */
	void fest(int rolle, String name) { entityData.set(ROLLE, rolle); if (!name.isBlank()) setCustomName(Component.translatable(name)); haltung(rolle == POLIZIST ? laden == 2 ? TIPPT : laden == 4 ? REDET : laden == 5 ? WACHE : STEHT : rolle == CREW ? laden == 0 ? KAMERA : laden == 1 ? TON : laden == 2 ? REGIE : REDET : rolle == FAN ? WINKT : rolle == TRUPPE ? SHOW : rolle == GAST ? laden == SITZGAST ? SITZT : laden == SCHWIMMER ? SCHWIMMT : laden == LIEGER ? LIEGT : STEHT : rolle == SITZER ? SITZT : rolle == MUSIKER ? MUSIK : rolle == TAENZER ? TANZT : STEHT); grund = haltung(); if (rolle == SITZER || rolle >= GAST) setNoGravity(true); }
	@Override public String hinweis() { return rolle() == FAHRER || rolle() == TRUPPE || rolle() == PERSONAL && getCustomName() == null ? null : rolle() == LADEN ? "clutch.taste.kaufen" : "clutch.taste.reden"; }
	@Override protected InteractionResult mobInteract(Player p, InteractionHand h) {
		if (h != InteractionHand.MAIN_HAND || angst > 0 || hinweis() == null) return InteractionResult.PASS;
		if (p instanceof ServerPlayer s) Rede.ansprechen(s, this); return InteractionResult.sidedSuccess(level().isClientSide);
	}
	/** Bleibt stehen und schaut den Spieler an, solange geredet wird. */
	void redet(Entity mit) { redet = 100; getNavigation().stop(); if (rolle() != SITZER && !isNoGravity()) { getLookControl().setLookAt(mit, 40, 40); if (rolle() == LAEUFT || rolle() == WARTET) haltung(REDET); } }
	/** Muss aus dem Auto aussteigen und läuft danach zu Fuß weiter. */
	void ausgestiegen() { entityData.set(ROLLE, LAEUFT); setNoGravity(false); platz = null; haltung(HOCH); winkt = 60; }
	void winken() { winkt = 50; haltung(WINKT); }
	void haendeHoch(Vec3 o) { if (rolle() == LAEUFT || rolle() == WARTET) { haltung(HOCH); winkt = 70; getNavigation().stop(); } }
	void fliehen(Vec3 o) {
		if (rolle() != LAEUFT && rolle() != WARTET && rolle() != TAENZER) return; haltung(STEHT); winkt = redet = 0;
		angst = 200; Vec3 weg = position().subtract(o).multiply(1, 0, 1); weg = weg.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : weg.normalize();
		getNavigation().moveTo(getX() + weg.x * 24, getY(), getZ() + weg.z * 24, 1.2);
	}
	@Override protected void customServerAiStep() {
		super.customServerAiStep(); int r = rolle(); if (platz == null) { platz = position(); blick = getYRot(); }
		if (r == FAHRER) { if (!isPassenger() && tickCount > 5) discard(); return; }
		if (r == PERSON && !Mission.gehoert(this) || r != PERSON && r != LAEUFT && !Leben.kennt(this)) { discard(); return; }
		if (angst > 0) angst--;
		if (winkt > 0) { if (--winkt == 0) haltung(r == LAEUFT ? STEHT : r == SITZER ? SITZT : r == TAENZER ? TANZT : grund); return; }
		if (redet > 0) { if (--redet == 0 && haltung() == REDET) haltung(STEHT); return; }
		if (r != LAEUFT) {
			if (r == SITZER || isNoGravity()) { if (grund == SCHWIMMT) { double w = (tickCount + getId() * 37) * 0.02; setPos(platz.x + Math.cos(w) * 0.7, platz.y, platz.z + Math.sin(w) * 0.7); blick = (float) Math.toDegrees(w); } setYRot(blick); yBodyRot = blick; setYHeadRot(blick); return; }
			if (r == MUSIKER && tickCount % 5 == 0) { int n = tickCount / 5 % 64; if (n < 60 && n % 4 != 3) { level().playSound(null, getX(), getY() + 1, getZ(), SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.RECORDS, 0.7f, (float) Math.pow(2, (MELODIE[n % 32] - 6) / 12.0)); if (n % 8 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.NOTE, getX(), getY() + 2.2, getZ(), 1, 0.4, 0.1, 0.4, 1); } }
			if (angst == 0 && position().distanceToSqr(platz) > 2 && getNavigation().isDone()) getNavigation().moveTo(platz.x, platz.y, platz.z, 0.6);
			else if (getNavigation().isDone() && tickCount % 20 == 0) {
				ServerPlayer p = (ServerPlayer) level().getNearestPlayer(this, 7); if (p != null && r != MUSIKER && r != TAENZER) getLookControl().setLookAt(p, 30, 30); else { setYRot(blick); yBodyRot = blick; setYHeadRot(blick); }
				if (r == GEBER && p != null && random.nextInt(8) == 0) winken(); else if (r == WARTET && angst == 0) haltung(tickCount % 300 < 160 ? laden == 1 ? HANDY : REDET : STEHT);
			}
			return;
		}
		if (!getNavigation().isDone()) return;
		if (--warten > 0) { if (angst == 0 && warten == 30 && random.nextInt(3) == 0) haltung(HANDY); return; }
		if (haltung() != STEHT) haltung(STEHT);
		warten = angst > 0 ? 5 : 20 + random.nextInt(100); int[] z = Leben.ziel(random, position());
		if (z != null) { if (random.nextInt(4) == 0) tempo = 0.5f + random.nextFloat() * 0.2f; getNavigation().moveTo(z[0] + 0.5, z[1] + Stadt.Y0, z[2] + 0.5, angst > 0 ? 1.1 : tempo); }
	}
	@Override public boolean hurt(DamageSource q, float m) { if (!level().isClientSide && q.getSourcePosition() != null) fliehen(q.getSourcePosition()); return false; }
	@Override public boolean isPushable() { return rolle() == LAEUFT; }
}
