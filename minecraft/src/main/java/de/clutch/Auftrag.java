package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Spielt einen Bauplan (Werk) Schritt für Schritt: Nebenaufträge der Stadt und eigene Missionen. */
final class Auftrag extends Mission {
	private final Werk w; private final Bauen bau; private int ab, seit; private boolean gefallen;
	private final Set<Entity> offen = new HashSet<>(); private final List<Figur> figuren = new ArrayList<>(); private final Set<ChunkPos> geladen = new HashSet<>(); private final Map<Entity, Werk.Teil> teile = new java.util.IdentityHashMap<>();
	private int schrittGesamt; private final List<Fahrzeug> wagen = new ArrayList<>();

	private Auftrag(ServerPlayer p, Werk w) { super(p, -1, plan(p, w)); this.w = w; bau = w.steine.isEmpty() ? null : new Bauen(welt, w.steine); }
	private static Stadt.Plan plan(ServerPlayer p, Werk w) {
		double[] o = w.wagen != null ? w.wagen : w.start != null ? w.start : new double[] { p.getX(), p.getY(), p.getZ() }; int[] m = { (int) o[0], (int) o[1] - Stadt.Y0, (int) o[2] };
		return new Stadt.Plan("werk", "werk", w.uhr == 2, List.of(), m, List.of(), List.of(), 0, 0, 300, Map.of(), m);
	}

	static void starten(ServerPlayer p, Werk w) {
		if (an != null) { sagen(p, "clutch.laeuft", ChatFormatting.RED); return; }
		if (!Stadt.ist(p.level()) || p.isSleeping() || !p.isAlive()) return;
		if (w.teile.stream().noneMatch(t -> !t.art.equals(Werk.FUNK))) { sagen(p, "clutch.werk.leer", ChatFormatting.RED); return; }
		Auftrag a = new Auftrag(p, w); an = a; if (a.bau != null) a.bau.setzen(true);
		if (!w.neben) {
			if (p.isPassenger()) p.stopRiding();
			if (w.start != null) { a.halten(w.start[0], w.start[2]); p.teleportTo(a.welt, w.start[0], w.start[1], w.start[2], (float) w.start[3], 0); }
			p.setGameMode(GameType.ADVENTURE); p.setHealth(p.getMaxHealth()); p.clearFire(); p.resetFallDistance(); Leben.ausruesten(p, 0);
		} else p.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(Clutch.MESSER));
		if (w.uhr >= 0) Leben.uhr(a.welt, w.uhr);
		if (w.frist > 0) a.fristBis = w.frist * 20;
		a.titel(Component.translatable(w.name), Component.translatable(!w.schritte.isEmpty() && !w.schritte.get(0).isBlank() ? w.schritte.get(0) : w.text.isBlank() || w.text.length() > 60 || w.neben && w.text.startsWith("clutch.n.") ? "clutch.werk.los" : w.text), ChatFormatting.GOLD); a.naechster();
	}
	@Override boolean nebenbei() { return w.neben; }
	@Override void halten(boolean ja) { if (!ja) { geladen.forEach(c -> welt.setChunkForced(c.x, c.z, false)); geladen.clear(); } }
	private void halten(double x, double z) { for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { ChunkPos c = new ChunkPos(((int) x >> 4) + i, ((int) z >> 4) + j); if (geladen.add(c)) welt.setChunkForced(c.x, c.z, true); } }

	/** Nächster Schritt mit Inhalt; ohne weiteren ist der Auftrag geschafft. */
	private void naechster() {
		offen.clear(); seit = 0; int alt = ab;
		while (++ab <= Werk.SCHRITTE) { int n = ab; if (w.teile.stream().anyMatch(t -> t.ab == n)) break; }
		if (ab > Werk.SCHRITTE) { stand(1); gewonnen(); return; }
		if (alt > 0) { punkte += 250; ton(1.3f); }
		for (Werk.Teil t : w.teile) if (t.ab == ab) setzen(t);
		schrittGesamt = offen.size(); if (schrittGesamt == 0) { taeter.stream().filter(Taeter::frei).forEach(offen::add); schrittGesamt = offen.size(); }
		stand(1);
	}
	private void ton(float h) { wer.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, h); }
	@Override boolean unterwegs() { return w.teile.stream().anyMatch(t -> t.art.equals(Werk.FAHRZEUG) || t.art.equals(Werk.FLUCHT)); }
	private void setzen(Werk.Teil t) {
		if (t.art.equals(Werk.FUNK)) { funk(wer, t.name, t.text); return; }
		if (t.art.equals(Werk.FAHRZEUG)) { Fahrzeug f = Clutch.FAHRZEUG.create(welt).machen(t.waffe % Fahrzeug.TYPEN.size(), t.haut % Fahrzeug.FARBEN.length); f.moveTo(t.x, t.y, t.z, t.yaw, 0); f.besitzer = wer; welt.addFreshEntity(f); wagen.add(f); return; }
		if (t.art.equals(Werk.FLUCHT)) { Fahrzeug f = Verkehr.fliehen(welt, new Vec3(t.x, t.y, t.z), t.waffe % Fahrzeug.TYPEN.size(), t.haut % Fahrzeug.FARBEN.length); wagen.add(f); teile.put(f, t); offen.add(f); return; }
		halten(t.x, t.z);
		Entity e = switch (t.art) {
			case Werk.TAETER, Werk.BOSS -> {
				Taeter a = Clutch.TAETER.create(welt); a.haut(t.art.equals(Werk.BOSS) ? 3 : t.haut % 3); a.bewaffnen(waffe(t.waffe)); a.wache = t.wache; taeter.add(a);
				if (t.art.equals(Werk.BOSS)) { a.boss = a.wache = true; a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50); a.setHealth(50); offen.add(a); } yield a;
			}
			case Werk.GEISEL -> { Geisel a = Clutch.GEISEL.create(welt); a.haut(t.haut); geiseln.add(a); offen.add(a); yield a; }
			case Werk.PERSON -> { Passant a = Clutch.PASSANT.create(welt); a.haut(t.haut); a.fest(Passant.PERSON, t.name); figuren.add(a); offen.add(a); yield a; }
			case Werk.SCHEIBE -> { Scheibe a = Clutch.SCHEIBE.create(welt); figuren.add(a); offen.add(a); yield a; }
			default -> { Ding d = Clutch.DING.create(welt); d.art(switch (t.art) { case Werk.BEWEIS -> Ding.BEWEIS; case Werk.ZIEL -> Ding.ZIEL; default -> Ding.KOFFER; }); d.echt = t.art.equals(Werk.KOFFER); dinge.add(d); if (!t.art.equals(Werk.ATTRAPPE)) offen.add(d); yield d; }
		};
		e.moveTo(t.x, t.y, t.z, t.yaw, 0); if (e instanceof Mob m) { m.setYHeadRot(t.yaw); m.yBodyRot = t.yaw; } teile.put(e, t); welt.addFreshEntity(e);
	}
	static Waffe waffe(int nr) { return nr < Clutch.AUSWAHL.size() ? Clutch.AUSWAHL.get(nr) : Clutch.ZWEIT.get(Math.min(nr - Clutch.AUSWAHL.size(), Clutch.ZWEIT.size() - 1)); }

	@Override void schritt() {
		if (!laeuft()) return;
		if (wer.getY() < Stadt.Y0 - 24) { verloren("clutch.verloren.weg"); return; }
		if (fristBis >= 0 && zeit > fristBis && !Testmodus.an(Testmodus.OHNE_ZEIT)) {
			for (Ding d : dinge) if (d.echt && d.art() == Ding.KOFFER) { welt.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, d.getX(), d.getY() + 1, d.getZ(), 3, 1, 1, 1, 0); verloren("clutch.verloren.bombe"); return; }
			verloren("clutch.verloren.uhr"); return;
		}
		for (Entity e : offen) if (e instanceof Fahrzeug f && zeit % 20 == 0) { halten(f.getX(), f.getZ()); if (f.distanceToSqr(wer) > 190 * 190) { verloren("clutch.verloren.flucht"); return; } }
		seit++; offen.removeIf(this::erledigt);
		if (offen.isEmpty() && seit > (schrittGesamt == 0 ? 60 : 10)) { naechster(); return; }
		if (zeit % 5 == 0) stand(1);
	}
	@Override void ueberspringen() {
		for (Entity e : List.copyOf(offen)) { if (e instanceof Fahrzeug f) f.getPassengers().forEach(Entity::discard); e.discard(); }
		taeter.removeIf(t -> { if (t.frei()) { t.discard(); return true; } return false; }); naechster();
	}
	private boolean erledigt(Entity e) {
		return switch (e) {
			case Taeter t -> !t.frei() && (!t.boss || t.lage() == Taeter.GEFESSELT);
			case Geisel g -> w.wagen == null ? g.lage() != Geisel.GEFESSELT : g.lage() == Geisel.SICHER;
			case Ding d -> {
				if (d.art() != Ding.ZIEL) yield d.isRemoved() || d.art() == Ding.LEER;
				Vec3 v = wer.position().subtract(d.position()); boolean da = v.x * v.x + v.z * v.z < (wer.isPassenger() ? 36 : 9) && Math.abs(v.y) < 4; if (da) { nehmen(d); ton(1.6f); melden(d); } yield da;
			}
			case Fahrzeug f -> { if (f.leben() == 0) { punkte += 600; melden(f); } yield f.leben() == 0 || f.isRemoved(); }
			default -> e.isRemoved();
		};
	}
	private void melden(Entity e) { Werk.Teil t = teile.get(e); if (t != null && !t.text.isBlank()) funk(wer, t.name.isBlank() ? "Mara" : t.name, t.text); }
	@Override void fund(Ding d) {
		if (d.art() == Ding.BEWEIS) { nehmen(d); melden(d); } else if (d.art() == Ding.KOFFER) koffer(d);
	}
	/** Jemand aus dem Auftrag wird angesprochen. */
	static boolean ansprechen(ServerPlayer p, Passant k) {
		if (!(an instanceof Auftrag a) || !a.figuren.contains(k)) return false; Werk.Teil t = a.teile.get(k);
		Rede.zeigen(p, k, Component.translatable(t.text.isBlank() ? "clutch.rede.danke" : t.text), List.of(new Rede.Wahl(Component.translatable("clutch.rede.verstanden"), q -> { if (a.offen.remove(k)) { a.punkte += 200; a.ton(1.6f); } }))); return true;
	}
	static void getroffen(Scheibe s) { if (an instanceof Auftrag a && a.offen.remove(s)) { a.punkte += 100; s.umfallen(); } }

	@Override boolean hat(Entity e) { return super.hat(e) || figuren.contains(e); }
	@Override void alarmiert() { }
	@Override BlockPos weg(Taeter t) { Werk.Teil o = teile.get(t); var z = t.getRandom(); return BlockPos.containing(o.x + z.nextInt(17) - 8, o.y, o.z + z.nextInt(17) - 8); }
	@Override Vec3 treffpunkt() { return w.wagen == null ? new Vec3(0, -999, 0) : new Vec3(w.wagen[0], w.wagen[1], w.wagen[2]); }

	@Override void stand(int phase) {
		int fertig = schrittGesamt - offen.size(), f = fristBis < 0 ? -1 : Math.max(0, (fristBis - zeit) / 20);
		ServerPlayNetworking.send(wer, new Netz.Stand(phase, -1, fertig, schrittGesamt, (int) geiseln.stream().filter(g -> g.lage() == Geisel.FOLGT).count(), uebrig(), zeit / 20, f, gearbeitet * 100 / ENTSCHAERFEN, 0, 0));
		List<int[]> l = new ArrayList<>(); if (w.wagen != null && geiseln.stream().anyMatch(g -> g.lage() == Geisel.FOLGT)) l.add(new int[] { (int) w.wagen[0], (int) w.wagen[1], (int) w.wagen[2] });
		for (Entity e : offen) if (l.size() < 12 && (w.neben || e instanceof Fahrzeug || e instanceof Passant || e instanceof Ding d && d.art() == Ding.ZIEL)) l.add(new int[] { e.getBlockX(), e.getBlockY(), e.getBlockZ() });
		String z = ab >= 1 && ab <= w.schritte.size() ? w.schritte.get(ab - 1) : ""; ServerPlayNetworking.send(wer, new Netz.Lage(w.name, z.isBlank() ? standard() : z, w.neben, l));
	}
	/** Zieltext, wenn im Bauplan keiner steht. */
	private String standard() {
		for (Werk.Teil t : w.teile) if (t.ab == ab && !t.art.equals(Werk.TAETER) && !t.art.equals(Werk.FUNK) && !t.art.equals(Werk.ATTRAPPE) && !t.art.equals(Werk.FAHRZEUG)) return "clutch.werk.ziel." + t.art; return "clutch.werk.ziel.taeter";
	}
	@Override void gewonnen() {
		if (ende >= 0) return; Sicherung.Profil f = Sicherung.profil(wer); if (w.frist > 0) punkte += Math.max(0, (fristBis - zeit) / 20) * 10; boolean rekord = punkte > f.werke.getOrDefault(w.id, 0), erstes = !f.werke.containsKey(w.id); int lohn = w.eigen || !erstes && w.neben ? w.lohn / 2 : w.lohn;
		if (rekord && !w.id.isEmpty()) f.werke.put(w.id, Math.max(1, punkte)); f.geld += lohn; Sicherung.melden(wer); String note = alarm < 0 && !taeter.isEmpty() ? "S" : zeit < 20 * 240 ? "A" : "B";
		titel(Component.translatable(w.neben ? "clutch.werk.fertig" : "clutch.gewonnen"), Component.translatable("clutch.werk.lohn", lohn), ChatFormatting.GREEN); stand(2); ende = w.neben ? 30 : 60; ton(2);
		if (!w.neben) letztes = new Netz.Ende(-1, w.name, true, "clutch.gewonnen.info", punkte, note, fest, aus, zeit / 20, alarm < 0 && !taeter.isEmpty(), rekord);
	}
	@Override void verloren(String grund) {
		if (ende >= 0) return; gefallen = grund.equals("clutch.verloren.spieler"); titel(Component.translatable(w.neben ? "clutch.werk.verpasst" : "clutch.verloren"), Component.translatable(grund), ChatFormatting.RED); stand(2); ende = 50;
		if (!w.neben) letztes = new Netz.Ende(-1, w.name, false, grund, punkte, "-", fest, aus, zeit / 20, false, false);
	}
	@Override void schliessen(boolean heim) { figuren.forEach(Entity::discard); wagen.forEach(f -> { if (f.getControllingPassenger() == null || !w.neben) { List.copyOf(f.getPassengers()).forEach(e -> { if (e instanceof Passant) e.discard(); else e.stopRiding(); }); f.discard(); } }); if (bau != null) bau.setzen(false); super.schliessen(heim); }
	@Override void zuletzt(boolean heim) {
		if (!heim) return; ServerPlayNetworking.send(wer, Netz.Stand.KEINER);
		if (!w.neben || gefallen) Leben.heim(wer); else Leben.ausruesten(wer, wer.getInventory().selected);
		if (letztes != null) { Netz.zuletzt = w; ServerPlayNetworking.send(wer, letztes); }
	}
	static void funk(ServerPlayer p, String name, String text) { ServerPlayNetworking.send(p, new Netz.Funk(name, text)); }
}
