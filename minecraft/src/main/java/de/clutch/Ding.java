package de.clutch;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Missionsgegenstand: Beweis zum Mitnehmen oder verdächtiger Koffer zum Prüfen. */
public class Ding extends Entity {
	public static final int BEWEIS = 0, KOFFER = 1, LEER = 2, ZIEL = 3, KLAPPE = 4, BEUTE = 5, HALTEN = 6;
	private static final EntityDataAccessor<Integer> ART = SynchedEntityData.defineId(Ding.class, EntityDataSerializers.INT);
	boolean echt; int nr;
	public Ding(EntityType<? extends Ding> t, Level w) { super(t, w); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ART, BEWEIS); }
	public int art() { return entityData.get(ART); }
	void art(int a) { entityData.set(ART, a); }
	public String hinweis() { return art() == BEWEIS ? "clutch.taste.sichern" : art() == KOFFER ? "clutch.taste.koffer" : art() == KLAPPE ? "clutch.taste.klappe" : art() == BEUTE ? "clutch.taste.beute" : null; }
	@Override public boolean isPickable() { return art() != ZIEL && art() != HALTEN; }
	@Override public boolean shouldRenderAtSqrDistance(double d) { return d < (art() == ZIEL || art() == HALTEN ? 160 * 160 : 64 * 64); }
	@Override public InteractionResult interact(Player p, InteractionHand h) {
		if (h != InteractionHand.MAIN_HAND || art() == LEER || art() == ZIEL || art() == HALTEN) return InteractionResult.PASS;
		if (!level().isClientSide) { if (art() == KLAPPE) Leben.klappe((net.minecraft.server.level.ServerPlayer) p, this); else Mission.ding(this, (net.minecraft.server.level.ServerPlayer) p); } return InteractionResult.sidedSuccess(level().isClientSide);
	}
	@Override public void tick() { super.tick(); if (!level().isClientSide) { if (art() == KLAPPE ? !Leben.kennt(this) : !Mission.gehoert(this)) discard(); else if (tickCount % 10 == 0) { var p = Mission.spieler(this); setGlowingTag(p != null && art() != LEER && art() != ZIEL && art() != HALTEN && distanceToSqr(p) < 100); } } }
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
}
