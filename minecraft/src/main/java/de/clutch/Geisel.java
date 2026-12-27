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
		if (!level().isClientSide) { entityData.set(LAGE, FOLGT); wem = (ServerPlayer) p; Mission.befreit(); }
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private int haengt; private ServerPlayer wem;
	private net.minecraft.world.phys.Vec3 zuletzt = net.minecraft.world.phys.Vec3.ZERO;
	@Override protected void customServerAiStep() {
		super.customServerAiStep();
		if (!Mission.gehoert(this)) { discard(); return; }
		ServerPlayer p = wem != null && Mission.im(wem) && !Mission.liegt(wem) ? wem : Mission.spieler(this);
		if (lage() != FOLGT || p == null) return;
		if (position().distanceToSqr(Mission.wagen()) < 49) { entityData.set(LAGE, SICHER); getNavigation().stop(); Mission.gerettet(); return; }
		if (tickCount % 8 == 0) { if (distanceToSqr(p) > 9) getNavigation().moveTo(p, distanceToSqr(p) > 64 ? 1.25 : 1); else getNavigation().stop(); }
		// Hängt die Geisel irgendwo fest, holt sie nach sechs Sekunden zum Spieler auf
		if (tickCount % 40 == 0) {
			haengt = distanceToSqr(p) > 36 && position().distanceToSqr(zuletzt) < 1 ? haengt + 1 : 0; zuletzt = position();
			if (haengt >= 3 && p.onGround()) { haengt = 0; getNavigation().stop(); teleportTo(p.getX(), p.getY(), p.getZ()); }
		}
	}
}
