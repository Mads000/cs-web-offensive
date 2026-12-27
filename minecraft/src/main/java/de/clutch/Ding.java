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
	public static final int BEWEIS = 0, KOFFER = 1, LEER = 2;
	private static final EntityDataAccessor<Integer> ART = SynchedEntityData.defineId(Ding.class, EntityDataSerializers.INT);
	boolean echt;
	public Ding(EntityType<? extends Ding> t, Level w) { super(t, w); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ART, BEWEIS); }
	public int art() { return entityData.get(ART); }
	void art(int a) { entityData.set(ART, a); }
	public String hinweis() { return art() == BEWEIS ? "clutch.taste.sichern" : art() == KOFFER ? "clutch.taste.koffer" : null; }
	@Override public boolean isPickable() { return true; }
	@Override public InteractionResult interact(Player p, InteractionHand h) {
		if (h != InteractionHand.MAIN_HAND || art() == LEER) return InteractionResult.PASS;
		if (!level().isClientSide) Mission.ding(this); return InteractionResult.sidedSuccess(level().isClientSide);
	}
	@Override public void tick() { super.tick(); if (!level().isClientSide) { if (!Mission.gehoert(this)) discard(); else if (tickCount % 10 == 0) { var p = Mission.spieler(); setGlowingTag(p != null && art() != LEER && distanceToSqr(p) < 100); } } }
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
}
