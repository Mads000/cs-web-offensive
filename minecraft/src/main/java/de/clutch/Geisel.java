package de.clutch;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Geisel: sitzt gefesselt da, läuft nach dem Befreien mit bis zum Einsatzwagen. */
public class Geisel extends Figur {
	public static final int GEFESSELT = 0, FOLGT = 1, SICHER = 2;

	public Geisel(EntityType<? extends Geisel> t, Level w) { super(t, w); }
	@Override public boolean gefesselt() { return lage() == GEFESSELT; }
	@Override public String hinweis() { return lage() == GEFESSELT ? "clutch.taste.befreien" : null; }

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
}
