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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Ein Einsatz an einem Ort der Stadt, für einen Spieler. Art und Plätze stehen in karten/stadt.json. */
public class Mission {
	static final int ZUENDER = 300, KURZ = 120, ENTSCHAERFEN = 100;    // Sekunden, Sekunden nach Alarm, Takte
	static Mission an;

	final ServerLevel welt; final ServerPlayer wer; private final int nr; final Stadt.Plan k;
	final List<Taeter> taeter = new ArrayList<>(); final List<Geisel> geiseln = new ArrayList<>(); final List<Ding> dinge = new ArrayList<>(); private final List<int[]> wege = new ArrayList<>();
	private Taeter boss; Ding arbeit; int gearbeitet;
	int zeit, alarm = -1, ende = -1, rufPause, punkte, fest, aus, frei, sicher, gesamt, fristBis = -1;

	private Mission(ServerPlayer p, int nr) { this(p, nr, Stadt.A.missionen().get(nr)); }
	Mission(ServerPlayer p, int nr, Stadt.Plan k) { wer = p; welt = p.server.overworld(); this.nr = nr; this.k = k; }

	// ── Ablauf ──
	static void starten(ServerPlayer p, int nr, int eingang) {
		if (an != null || Editor.im(p)) { sagen(p, "clutch.laeuft", ChatFormatting.RED); return; }
		if (!Stadt.ist(p.level())) { sagen(p, "clutch.keinewelt", ChatFormatting.RED); return; }
		if (p.isPassenger()) p.stopRiding();
		if (p.isSleeping() || !p.isAlive()) return;
		Mission m = an = new Mission(p, Sicherung.grenze(nr, Stadt.A.missionen().size())); m.halten(true);
		Stadt.Eingang e = m.k.eingaenge().get(Sicherung.grenze(eingang, m.k.eingaenge().size())); BlockPos o = Stadt.platz(e.ort());
		p.teleportTo(m.welt, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, e.yaw(), 0);
		p.setGameMode(GameType.ADVENTURE); p.setHealth(p.getMaxHealth()); p.clearFire(); p.resetFallDistance(); Leben.ausruesten(p, 0);
		m.welt.setDayTime(m.k.nacht() ? 18000 : 9000);
		m.besetzen(o);
		m.titel(Component.translatable("clutch.m." + m.k.id()), Component.translatable("clutch.auftrag." + m.k.art()), ChatFormatting.GOLD);
		m.stand(1); m.funk("funk");
	}
	/** Mara und Falko reden bei den Folgen der Geschichte mit; im Finale begrüßt dich Falko selbst. */
	private void funk(String was) { if (nr >= 0 && !k.id().equals("wohn")) Auftrag.funk(wer, was.equals("alarm") || k.id().equals("villa") ? "Falko" : "Mara", "clutch.m." + k.id() + "." + was); }

	/** Hält den Einsatzort geladen, damit alle Figuren auch weit weg weiterlaufen. */
	void halten(boolean ja) {
		int cx = k.mitte()[0] >> 4, cz = k.mitte()[1] >> 4;
		for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) welt.setChunkForced(cx + x, cz + z, ja);
	}

	private void besetzen(BlockPos start) {
		Random z = new Random(); List<String> h = new ArrayList<>(k.raeume()); Collections.shuffle(h, z);
		k.plaetze().forEach((n, l) -> { if (!k.ruhig().contains(n)) wege.addAll(l); });
		int n = switch (k.art()) { case "geiseln" -> k.id().equals("bank") ? 4 : 3; case "beweise", "bombe" -> 4; case "zugriff" -> 1; default -> 0; }; gesamt = n;
		int echt = z.nextInt(4);
		for (int i = 0; i < n; i++) {
			List<int[]> l = new ArrayList<>(k.plaetze().get(h.get(i % h.size()))); Collections.shuffle(l, z); int[] g = l.get(0);
			switch (k.art()) {
				case "geiseln" -> { Geisel a = setzen(Clutch.GEISEL.create(welt), g, z); a.haut(4 + z.nextInt(12)); geiseln.add(a); }
				case "zugriff" -> chef(g, z);
				default -> { Ding d = Clutch.DING.create(welt); BlockPos p = Stadt.platz(g); d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, z.nextInt(360), 0); if (k.art().equals("bombe")) { d.art(Ding.KOFFER); d.echt = i == echt; } dinge.add(d); }
			}
			int wachen = i == 0 ? 2 : 1;
			for (int[] o : l) {
				if (wachen == 0 || taeter.size() >= k.taeter()) break;
				double d = Math.hypot(o[0] - g[0], o[2] - g[2]); if (o[1] != g[1] || d < 2 || d > 9) continue;
				Taeter t = neu(o, z); t.wache = true; wachen--;
			}
		}
		if (k.id().equals("lager")) { List<int[]> l = k.plaetze().getOrDefault("Versand", wege); chef(l.get(z.nextInt(l.size())), z); }
		List<int[]> l = new ArrayList<>(wege); Collections.shuffle(l, z);
		for (int[] o : l) { if (taeter.size() >= k.taeter()) break; if (Stadt.platz(o).distSqr(start) >= 22 * 22) neu(o, z); }
		if (k.art().equals("razzia")) gesamt = taeter.size();
		if (k.art().equals("bombe")) fristBis = ZUENDER * 20;
		taeter.forEach(welt::addFreshEntity); geiseln.forEach(welt::addFreshEntity); dinge.forEach(welt::addFreshEntity);
	}
	static final Waffe[] W = { Clutch.STRIKER, Clutch.STRIKER, Clutch.PHANTOM, Clutch.BREACHER, Clutch.REAPER, Clutch.GOLIATH };
	private Taeter neu(int[] o, Random z) { Taeter t = setzen(Clutch.TAETER.create(welt), o, z); t.haut(z.nextInt(3)); t.bewaffnen(W[taeter.size() % W.length]); taeter.add(t); return t; }
	private void chef(int[] o, Random z) { boss = neu(o, z); boss.boss = boss.wache = true; boss.haut(3); boss.bewaffnen(Clutch.REAPER); boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50); boss.setHealth(50); }
	private static <T extends Mob> T setzen(T m, int[] o, Random z) {
		BlockPos p = Stadt.platz(o); float r = z.nextInt(360); m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r, 0); m.setYHeadRot(r); m.yBodyRot = r; return m;
	}

	static void takt() { if (an != null) an.schritt(); }
	/** Was in jedem Auftrag je Takt gleich ist; false, wenn gerade nichts weiter zu prüfen ist. */
	boolean laeuft() {
		if (wer.hasDisconnected()) { schliessen(false); return false; }
		if (ende >= 0) { if (--ende < 0) schliessen(true); return false; }
		zeit++; if (rufPause > 0) rufPause--;
		wer.getFoodData().setFoodLevel(17); entschaerfen(); return true;       // rennen geht, von selbst heilen nicht
	}
	void schritt() {
		if (!laeuft()) return;
		if (wer.getY() < Stadt.Y0 - 6) { Vec3 w = wagen(); wer.teleportTo(w.x, w.y, w.z); wer.resetFallDistance(); }
		if (Math.hypot(wer.getX() - k.mitte()[0], wer.getZ() - k.mitte()[1]) > 130 && !Testmodus.ist()) { verloren("clutch.verloren.weg"); return; }
		if (fristBis >= 0 && zeit > fristBis && !Testmodus.an(Testmodus.OHNE_ZEIT) && !abgelaufen()) return;
		boolean durch = switch (k.art()) {
			case "geiseln" -> sicher >= gesamt; case "razzia" -> uebrig() == 0; case "beweise" -> frei >= gesamt && wer.position().distanceToSqr(wagen()) < 64; default -> sicher >= 1;
		};
		if (durch) { gewonnen(); return; }
		if (zeit % 5 == 0) stand(1);
	}
	/** Testmodus: das nächste Ziel gilt als erledigt. */
	void ueberspringen() {
		switch (k.art()) {
			case "geiseln" -> { for (Geisel g : List.copyOf(geiseln)) if (g.lage() != Geisel.SICHER) { if (g.lage() == Geisel.GEFESSELT) frei++; sicher++; geiseln.remove(g); g.discard(); return; } }
			case "razzia" -> { for (Taeter t : taeter) if (t.frei()) { t.discard(); taeter.remove(t); return; } }
			case "beweise" -> { for (Ding d : dinge) if (d.art() == Ding.BEWEIS) { nehmen(d); return; } Vec3 w = wagen(); wer.teleportTo(w.x, w.y, w.z); }
			default -> sicher = 1;
		}
	}
	/** Die Zeit ist um. Gibt false zurück, wenn der Einsatz damit verloren ist. */
	private boolean abgelaufen() {
		switch (k.art()) {
			case "geiseln" -> { for (Geisel g : geiseln) if (g.lage() == Geisel.GEFESSELT && taeter.stream().anyMatch(t -> t.frei() && t.distanceToSqr(g) < 100)) { verloren("clutch.verloren.zeit"); return false; } return true; }
			case "beweise" -> { if (frei >= gesamt) return true; verloren("clutch.verloren.beweise"); return false; }
			case "bombe" -> { Vec3 o = dinge.stream().filter(d -> d.echt).findFirst().map(Entity::position).orElse(wer.position()); welt.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, o.x, o.y + 1, o.z, 3, 1, 1, 1, 0); verloren("clutch.verloren.bombe"); return false; }
			case "zugriff" -> { if (boss.lage() >= Taeter.ERGEBEN) return true; verloren("clutch.verloren.boss"); return false; }
			default -> { return true; }
		}
	}
	private void entschaerfen() {
		if (arbeit == null) return;
		if (wer.distanceToSqr(arbeit) > 9) { arbeit = null; gearbeitet = 0; sagen(wer, "clutch.bombe.weg", ChatFormatting.RED); return; }
		if (++gearbeitet % 12 == 0) welt.playSound(null, arbeit.blockPosition(), Clutch.TON_LEER, SoundSource.PLAYERS, 0.5f, 1.6f);
		if (gearbeitet >= ENTSCHAERFEN) { arbeit.art(Ding.LEER); arbeit = null; gearbeitet = 0; sicher = 1; punkte += 800; }
	}
	void stand(int phase) {
		int f = fristBis < 0 ? -1 : Math.max(0, (fristBis - zeit) / 20); boolean geisel = k.art().equals("geiseln");
		int fertig = switch (k.art()) { case "geiseln", "zugriff" -> sicher; case "razzia" -> gesamt - uebrig(); default -> frei; };
		ServerPlayNetworking.send(wer, new Netz.Stand(phase, nr, fertig, gesamt, geisel ? frei - sicher : 0, uebrig(), zeit / 20, f, gearbeitet * 100 / ENTSCHAERFEN, k.sammeln()[0], k.sammeln()[2]));
	}
	void gewonnen() {
		punkte += Math.max(0, k.sollzeit() - zeit / 20) * 2 + 400; if (alarm < 0) punkte += 500;
		String note = punkte >= 2900 ? "S" : punkte >= 2300 ? "A" : punkte >= 1700 ? "B" : "C"; Sicherung.Profil f = Sicherung.profil(wer); boolean rekord = punkte > f.best[nr];
		if (rekord) f.best[nr] = punkte; f.geld += punkte / 10; Sicherung.melden(wer); fertig(true, "clutch.gewonnen.info", note, rekord);
	}
	void verloren(String grund) { if (ende < 0) fertig(false, grund, "-", false); }
	private void fertig(boolean ja, String grund, String note, boolean rekord) {
		titel(Component.translatable(ja ? "clutch.gewonnen" : "clutch.verloren"), Component.translatable(grund), ja ? ChatFormatting.GREEN : ChatFormatting.RED); stand(2); ende = 60;
		letztes = new Netz.Ende(nr, "", ja, grund, Math.max(0, punkte), note, fest, aus, zeit / 20, alarm < 0, rekord);
	}
	Netz.Ende letztes;
	void schliessen(boolean heim) {
		taeter.forEach(Entity::discard); geiseln.forEach(Entity::discard); dinge.forEach(Entity::discard); halten(false); an = null; Leben.uhr(welt, Sicherung.von(welt.getServer()).uhr);
		zuletzt(heim);
	}
	void zuletzt(boolean heim) {
		if (!heim) return;
		ServerPlayNetworking.send(wer, Netz.Stand.KEINER); Leben.heim(wer); if (letztes != null) ServerPlayNetworking.send(wer, letztes);
	}

	// ── Ereignisse ──
	static void abbrechen(ServerPlayer p) { if (im(p)) an.schliessen(true); }
	static void verlassen(ServerPlayer p) { if (im(p)) an.schliessen(false); }
	static void vergessen() { an = null; }
	/** Spieler hätte sterben müssen: Einsatz verloren statt Tod. */
	static boolean umgefallen(ServerPlayer p) {
		if (!im(p)) { if (!Stadt.ist(p.level())) return false; Leben.heim(p); return true; }
		p.setHealth(p.getMaxHealth()); an.verloren("clutch.verloren.spieler"); return true;
	}
	static void gestorben(LivingEntity e) {
		if (an == null || an.ende >= 0) return;
		if (e instanceof Geisel g && an.geiseln.contains(g)) an.verloren("clutch.verloren.geisel");
		else if (e instanceof Taeter t && an.taeter.contains(t)) {
			if (t.lage() >= Taeter.ERGEBEN) { an.punkte -= 300; sagen(an.wer, "clutch.unbewaffnet", ChatFormatting.RED); } else { an.aus++; an.punkte += 100; }
		}
	}
	static void festgenommen(Taeter t) {
		if (an == null) return;
		an.fest++; an.punkte += 200; sagen(an.wer, t.boss ? "clutch.boss.fest" : "clutch.festgenommen", ChatFormatting.AQUA);
		if (t.gesucht && an.treffpunkt().y > 0) t.mitkommen();
		if (t.boss) { an.punkte += 700; if (an.k.art().equals("zugriff")) an.sicher = 1; }
		if (an.k.art().equals("bombe")) an.dinge.stream().filter(d -> d.art() == Ding.KOFFER && !d.echt).findFirst().ifPresent(d -> { d.art(Ding.LEER); an.frei++; sagen(an.wer, "clutch.bombe.verrat", ChatFormatting.AQUA); });
	}
	/** Ein Flüchtender hat sein Ziel erreicht. */
	static void entkommen(Taeter t) { if (an != null && an.ende < 0) an.verloren("clutch.verloren.entkommen"); }
	static void leise(ServerPlayer p) { if (im(p)) { an.punkte += 60; sagen(p, "clutch.messer.leise", ChatFormatting.AQUA); } }
	static void bossGibtAuf() { if (an != null) sagen(an.wer, "clutch.boss.gibtauf", ChatFormatting.AQUA); }
	static void befreit() { if (an != null) { an.frei++; sagen(an.wer, "clutch.befreit", ChatFormatting.GREEN); } }
	static void gerettet() { if (an != null) { an.sicher++; an.punkte += 400; sagen(an.wer, "clutch.gerettet", ChatFormatting.GREEN); } }
	static void ding(Ding d) { if (d.art() == Ding.KLAPPE) return; if (an != null && an.ende < 0 && an.dinge.contains(d)) an.fund(d); }
	void fund(Ding d) {
		if (d.art() == Ding.BEWEIS) { nehmen(d); sagen(wer, frei >= gesamt ? "clutch.beweise.alle" : "clutch.beweis", ChatFormatting.GREEN); } else koffer(d);
	}
	void nehmen(Ding d) { dinge.remove(d); d.discard(); frei++; punkte += 300; welt.playSound(null, d.blockPosition(), Clutch.TON_LADEN, SoundSource.PLAYERS, 0.5f, 1.4f); }
	void koffer(Ding d) {
		if (d.echt) { if (arbeit == null) { arbeit = d; gearbeitet = 0; sagen(wer, "clutch.bombe.echt", ChatFormatting.GOLD); } }
		else { d.art(Ding.LEER); frei++; punkte += 50; sagen(wer, "clutch.bombe.falsch", ChatFormatting.GRAY); }
	}
	static void rufen(ServerPlayer p) {
		if (!im(p)) { if (Stadt.ist(p.level()) && !p.getCooldowns().isOnCooldown(Clutch.MESSER)) { p.getCooldowns().addCooldown(Clutch.MESSER, 40); sagen(p, "clutch.ruf", ChatFormatting.WHITE); Leben.haendeHoch(p); } return; }
		if (an.ende >= 0 || an.rufPause > 0) return;
		an.rufPause = 40; sagen(p, "clutch.ruf", ChatFormatting.WHITE);
		p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PILLAGER_CELEBRATE, SoundSource.PLAYERS, 0.8f, 1.1f);
		boolean ja = false;
		for (Taeter t : an.taeter) if (t.frei() && t.distanceToSqr(p) < 144) { if (t.hasLineOfSight(p)) ja |= t.rufen(p); else t.alarm(p.position()); }
		if (ja) sagen(p, "clutch.ergibt", ChatFormatting.AQUA);
	}
	static void geraeusch(ServerPlayer p, int weit) {
		if (Bahn.laut(p)) weit /= 3;                                             // der Zug übertönt fast alles
		if (!im(p)) { Leben.schreck(p.position(), weit); return; } if (Testmodus.an(Testmodus.UNSICHTBAR)) return;
		Taeter wer = null;
		for (Taeter t : an.taeter) if (t.frei() && t.distanceToSqr(p) < weit * weit) { t.alarm(p.position()); wer = t; }
		if (wer != null && weit > 20) alarm(wer);
	}
	static void alarm(Taeter t) {
		if (an == null || an.alarm >= 0) return;
		an.alarm = an.zeit; an.welt.playSound(null, an.wer.blockPosition(), Clutch.TON_ALARM, SoundSource.AMBIENT, 0.8f, 1); sagen(an.wer, "clutch.alarm", ChatFormatting.RED);
		an.funk("alarm"); an.alarmiert();
	}
	void alarmiert() { if (k.art().equals("bombe")) fristBis = Math.min(fristBis, zeit + KURZ * 20); else if (!k.art().equals("razzia")) fristBis = zeit + k.geduld() * 20; }

	// ── Auskunft für die Figuren ──
	static boolean im(ServerPlayer p) { return an != null && an.wer == p; }
	/** Nicht in der lebendigen Stadt, sondern in einem Einsatz, für den Passanten und Zentrale ruhen. */
	static boolean fern(ServerPlayer p) { return im(p) && !an.nebenbei(); }
	boolean nebenbei() { return false; }
	/** Spielt der Auftrag auf den Straßen, sodass der Verkehr weiterläuft? */
	boolean unterwegs() { return false; }
	boolean hat(Entity e) { return taeter.contains(e) || geiseln.contains(e) || dinge.contains(e); }
	static boolean gehoert(Entity e) { return an != null && an.hat(e) || Editor.kennt(e); }
	static ServerPlayer spieler() { return an == null || an.ende >= 0 ? null : an.wer; }
	static int uebrig() { return an == null ? 0 : (int) an.taeter.stream().filter(Taeter::frei).count(); }
	static boolean mutlos() { return an != null && uebrig() <= 3; }
	static BlockPos streife(Taeter t) { return an.weg(t); }
	BlockPos weg(Taeter t) { return Stadt.platz(wege.get(t.getRandom().nextInt(wege.size()))); }
	static Vec3 wagen() { return an.treffpunkt(); }
	Vec3 treffpunkt() { return Vec3.atBottomCenterOf(Stadt.platz(k.sammeln())); }

	void titel(Component oben, Component unten, ChatFormatting f) {
		wer.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 16));
		wer.connection.send(new ClientboundSetSubtitleTextPacket(unten)); wer.connection.send(new ClientboundSetTitleTextPacket(oben.copy().withStyle(f)));
	}
	static void sagen(ServerPlayer p, String s, ChatFormatting f) { p.sendSystemMessage(Component.translatable(s).withStyle(f)); }
}
