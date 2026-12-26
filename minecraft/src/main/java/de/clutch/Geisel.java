package de.clutch;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Geisel: sitzt gefesselt da, läuft nach dem Befreien mit bis zum Einsatzwagen. */
public class Geisel extends PathfinderMob {
	public static final int GEFESSELT = 0, FOLGT = 1, SICHER = 2;
	private static final EntityDataAccessor<Integer> LAGE = SynchedEntityData.defineId(Geisel.class, EntityDataSerializers.INT);

	public Geisel(EntityType<? extends Geisel> t, Level w) { super(t, w); setPersistenceRequired(); }
	static AttributeSupplier.Builder werte() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 96); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LAGE, GEFESSELT); }
	public int lage() { return entityData.get(LAGE); }

	@Override protected InteractionResult mobInteract(Player p, InteractionHand h) {
		if (lage() != GEFESSELT || h != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (!level().isClientSide) { entityData.set(LAGE, FOLGT); Mission.befreit(); }
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	@Override protected void customServerAiStep() {
		super.customServerAiStep();
		if (!Mission.gehoert(this)) { discard(); return; }
		ServerPlayer p = Mission.spieler();
		if (lage() != FOLGT || p == null) return;
		if (position().distanceToSqr(Mission.wagen()) < 49) { entityData.set(LAGE, SICHER); getNavigation().stop(); Mission.gerettet(); return; }
		if (tickCount % 8 == 0) { if (distanceToSqr(p) > 9) getNavigation().moveTo(p, distanceToSqr(p) > 64 ? 1.25 : 1); else getNavigation().stop(); }
	}
	@Override public boolean removeWhenFarAway(double d) { return false; }
	@Override protected boolean shouldDropLoot() { return false; }
}
