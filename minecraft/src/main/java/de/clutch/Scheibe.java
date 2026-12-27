package de.clutch;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Zielscheibe am Schießstand: klappt beim Treffer nach hinten. */
public class Scheibe extends Figur {
	private int weg = -1;
	public Scheibe(EntityType<? extends Scheibe> t, Level w) { super(t, w); setNoAi(true); setNoGravity(true); setSilent(true); }
	void umfallen() { entityData.set(LAGE, 1); weg = 14; level().playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, 1.5f); }
	@Override public boolean hurt(DamageSource q, float m) { if (level().isClientSide || lage() != 0 || !(q.getEntity() instanceof net.minecraft.server.level.ServerPlayer)) return false; Auftrag.getroffen(this); return true; }
	@Override public void tick() { super.tick(); if (!level().isClientSide && (!Mission.gehoert(this) || weg >= 0 && --weg < 0)) discard(); }
	@Override public boolean isPushable() { return false; }
	@Override protected void doPush(Entity e) { }
}
