package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Folge 1, Geiselnahme: ein Einsatz zur Zeit, für einen Spieler. */
public final class Mission {
	private static final int GEDULD = 150 * 20, SOLLZEIT = 300;             // Takte nach dem Alarm, Sekunden für den Zeitbonus
	private static Mission an;

	private final ServerLevel welt; private ServerPlayer wer;
	private final List<Taeter> taeter = new ArrayList<>(); private final List<Geisel> geiseln = new ArrayList<>(); private final List<int[]> wege = new ArrayList<>();
	private int zeit, alarm = -1, ende = -1, rufPause, punkte, fest, aus, frei, sicher;

	private Mission(ServerPlayer p) { wer = p; welt = Karte.welt(p.server); }

	// ── Ablauf ──
	static void starten(ServerPlayer p, int waffe, int eingang) {
		if (an != null) { sagen(p, "clutch.laeuft", ChatFormatting.RED); return; }
		if (Karte.welt(p.server) == null) { sagen(p, "clutch.keinewelt", ChatFormatting.RED); return; }
		if (p.isPassenger()) p.stopRiding();
		if (p.isSleeping() || !p.isAlive()) return;
		Karte.bauen(p.server, false);
		Mission m = an = new Mission(p); Karte.halten(m.welt, true);
		Sicherung.merken(p);
		Karte.Eingang e = Karte.PLAN.eingaenge().get(Math.clamp(eingang, 0, Karte.PLAN.eingaenge().size() - 1)); BlockPos o = Karte.platz(e.ort());
		p.closeContainer(); p.getInventory().clearContent();
		p.teleportTo(m.welt, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, e.yaw(), 0);
		p.setGameMode(GameType.ADVENTURE); p.setHealth(p.getMaxHealth()); p.clearFire(); p.resetFallDistance();
		p.getInventory().add(new ItemStack(Clutch.AUSWAHL.get(Math.clamp(waffe, 0, Clutch.AUSWAHL.size() - 1)))); p.getInventory().add(new ItemStack(Clutch.WHISPER));
		p.getInventory().selected = 0; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(0));
		m.besetzen(o);
		m.titel("clutch.folge", "clutch.ort", ChatFormatting.GOLD);
		for (String z : List.of("clutch.auftrag1", "clutch.auftrag2", "clutch.auftrag3")) sagen(p, z, ChatFormatting.GRAY);
	}

	/** Verteilt drei Geiseln auf drei Häuser, je eine bis zwei Wachen, der Rest läuft Streife. */
	private void besetzen(BlockPos start) {
		Karte.Plan k = Karte.PLAN; Random z = new Random(); List<String> h = new ArrayList<>(k.haeuser()); Collections.shuffle(h, z);
		k.plaetze().forEach((n, l) -> { if (!k.ruhig().contains(n)) wege.addAll(l); });
		Waffe[] w = { Clutch.STRIKER, Clutch.STRIKER, Clutch.PHANTOM, Clutch.BREACHER }; int nr = 0;
		for (int i = 0; i < 3; i++) {
			List<int[]> l = new ArrayList<>(k.plaetze().get(h.get(i))); Collections.shuffle(l, z); int[] g = l.get(0);
			geiseln.add(setzen(Clutch.GEISEL.create(welt), g, z));
			int wachen = i == 0 ? 2 : 1;
			for (int[] o : l) {
				if (wachen == 0) break;
				double d = Math.hypot(o[0] - g[0], o[2] - g[2]); if (o[1] != g[1] || d < 2 || d > 9) continue;
				Taeter t = setzen(Clutch.TAETER.create(welt), o, z); t.wache = true; t.bewaffnen(w[nr++ % w.length]); taeter.add(t); wachen--;
			}
		}
		List<int[]> l = new ArrayList<>(wege); Collections.shuffle(l, z);
		for (int[] o : l) {
			if (taeter.size() >= k.taeter()) break;
			if (Karte.platz(o).distSqr(start) < 22 * 22) continue;
			Taeter t = setzen(Clutch.TAETER.create(welt), o, z); t.bewaffnen(w[nr++ % w.length]); taeter.add(t);
		}
		for (Taeter t : taeter) welt.addFreshEntity(t);
		for (Geisel g : geiseln) welt.addFreshEntity(g);
	}
	private static <T extends Mob> T setzen(T m, int[] o, Random z) {
		BlockPos p = Karte.platz(o); float r = z.nextInt(360); m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r, 0); m.setYHeadRot(r); m.yBodyRot = r; return m;
	}

	static void takt() { if (an != null) an.schritt(); }
	private void schritt() {
		if (wer.hasDisconnected()) { schliessen(false); return; }
		if (wer.level() != welt) { schliessen(true); return; }
		if (ende >= 0) { if (--ende < 0) schliessen(true); return; }
		zeit++; if (rufPause > 0) rufPause--;
		wer.getFoodData().setFoodLevel(17);                                    // rennen geht, von selbst heilen nicht
		if (wer.getY() < Karte.Y0 - 4 || wer.getX() < -4 || wer.getZ() < -4 || wer.getX() > Karte.PLAN.groesse()[0] + 4 || wer.getZ() > Karte.PLAN.groesse()[2] + 4) {
			Vec3 w = wagen(); wer.teleportTo(w.x, w.y, w.z); wer.resetFallDistance();
		}
		if (alarm >= 0 && zeit - alarm > GEDULD) for (Geisel g : geiseln)
			if (g.lage() == Geisel.GEFESSELT && taeter.stream().anyMatch(t -> t.frei() && t.distanceToSqr(g) < 100)) { verloren("clutch.verloren.zeit"); return; }
		if (sicher >= geiseln.size()) { gewonnen(); return; }
		if (zeit % 10 == 0) stand(1);
	}
	private void stand(int phase) {
		int f = alarm < 0 ? -1 : Math.max(0, (GEDULD - (zeit - alarm)) / 20);
		ServerPlayNetworking.send(wer, new Netz.Stand(phase, frei, sicher, (int) taeter.stream().filter(Taeter::frei).count(), zeit / 20, f));
	}
	private void gewonnen() {
		int bonus = Math.max(0, SOLLZEIT - zeit / 20) * 2; punkte += bonus; if (alarm < 0) punkte += 500;
		String note = punkte >= 2900 ? "S" : punkte >= 2300 ? "A" : punkte >= 1800 ? "B" : "C";
		titel("clutch.gewonnen", "clutch.gewonnen.info", ChatFormatting.GREEN);
		wer.sendSystemMessage(Component.translatable("clutch.wertung", punkte, note, fest, aus, String.format("%d:%02d", zeit / 1200, zeit / 20 % 60)).withStyle(ChatFormatting.GOLD));
		stand(2); ende = 160;
	}
	private void verloren(String grund) {
		if (ende >= 0) return;
		titel("clutch.verloren", grund, ChatFormatting.RED); stand(2); ende = 100;
	}
	private void schliessen(boolean heim) {
		taeter.forEach(Entity::discard); geiseln.forEach(Entity::discard); Karte.halten(welt, false); an = null;
		if (heim) { ServerPlayNetworking.send(wer, new Netz.Stand(0, 0, 0, 0, 0, -1)); Sicherung.zurueck(wer); }
	}

	// ── Ereignisse ──
	static void abbrechen(ServerPlayer p) { if (an != null && an.wer == p) an.schliessen(true); }
	static void verlassen(ServerPlayer p) { if (an != null && an.wer == p) an.schliessen(false); }   // Rückgabe beim nächsten Betreten
	static void vergessen() { an = null; }
	/** Spieler hätte sterben müssen: Einsatz verloren statt Tod. */
	static boolean umgefallen(ServerPlayer p) {
		if (an == null || an.wer != p) return false;
		p.setHealth(p.getMaxHealth()); an.verloren("clutch.verloren.spieler"); return true;
	}
	static void gestorben(LivingEntity e) {
		if (an == null || an.ende >= 0) return;
		if (e instanceof Geisel g && an.geiseln.contains(g)) an.verloren("clutch.verloren.geisel");
		else if (e instanceof Taeter t && an.taeter.contains(t)) {
			if (t.lage() >= Taeter.ERGEBEN) { an.punkte -= 300; sagen(an.wer, "clutch.unbewaffnet", ChatFormatting.RED); } else { an.aus++; an.punkte += 100; }
		}
	}
	static void festgenommen(Taeter t) { if (an != null) { an.fest++; an.punkte += 200; sagen(an.wer, "clutch.festgenommen", ChatFormatting.AQUA); } }
	static void befreit() { if (an != null) { an.frei++; sagen(an.wer, "clutch.befreit", ChatFormatting.GREEN); } }
	static void gerettet() { if (an != null) { an.sicher++; an.punkte += 500; sagen(an.wer, "clutch.gerettet", ChatFormatting.GREEN); } }

	static void rufen(ServerPlayer p) {
		if (an == null || an.wer != p || an.ende >= 0 || an.rufPause > 0) return;
		an.rufPause = 40; sagen(p, "clutch.ruf", ChatFormatting.WHITE);
		p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PILLAGER_CELEBRATE, SoundSource.PLAYERS, 0.8f, 1.1f);
		boolean ja = false;
		for (Taeter t : an.taeter) if (t.frei() && t.distanceToSqr(p) < 144) { if (t.hasLineOfSight(p)) ja |= t.rufen(p); else t.alarm(p.position()); }
		if (ja) sagen(p, "clutch.ergibt", ChatFormatting.AQUA);
	}
	static void geraeusch(ServerPlayer p, int weit) {
		if (an == null || an.wer != p) return;
		Taeter wer = null;
		for (Taeter t : an.taeter) if (t.frei() && t.distanceToSqr(p) < weit * weit) { t.alarm(p.position()); wer = t; }
		if (wer != null && weit > 20) alarm(wer);
	}
	static void alarm(Taeter t) {
		if (an == null || an.alarm >= 0) return;
		an.alarm = an.zeit; an.welt.playSound(null, an.wer.blockPosition(), Clutch.TON_ALARM, SoundSource.AMBIENT, 0.8f, 1); sagen(an.wer, "clutch.alarm", ChatFormatting.RED);
	}

	// ── Auskunft für die Figuren ──
	static boolean gehoert(Entity e) { return an != null && (an.taeter.contains(e) || an.geiseln.contains(e)); }
	static ServerPlayer spieler() { return an == null || an.ende >= 0 ? null : an.wer; }
	static boolean mutlos() { return an != null && an.taeter.stream().filter(Taeter::frei).count() <= 3; }
	static BlockPos streife(RandomSource z) { return Karte.platz(an.wege.get(z.nextInt(an.wege.size()))); }
	static Vec3 wagen() { return Vec3.atBottomCenterOf(Karte.platz(Karte.PLAN.sammeln())); }

	private void titel(String oben, String unten, ChatFormatting f) {
		wer.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 16));
		wer.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(unten))); wer.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(oben).withStyle(f)));
	}
	private static void sagen(ServerPlayer p, String s, ChatFormatting f) { p.sendSystemMessage(Component.translatable(s).withStyle(f)); }
}
