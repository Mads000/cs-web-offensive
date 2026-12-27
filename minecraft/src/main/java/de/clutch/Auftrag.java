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
	private final Map<Ding, Integer> gehalten = new java.util.IdentityHashMap<>(); private final List<List<BlockPos>> tueren = new ArrayList<>(); private int knackt; private ServerPlayer dieb; private List<BlockPos> schloss;
	/** Anfahrt als Teil der Geschichte. */ boolean geschichte; java.util.function.BooleanSupplier angekommen; java.util.function.IntConsumer nebenher; /** Was der Gegner nach dem Alarm nachlegt: 1 Transporter, 2 dazu ein Hubschrauber. */ int schwer; void wagen(Fahrzeug f) { wagen.add(f); }
	/** Läuft nach dem Erfolg, für Fahndung, Überfall und Gebiete; der Wert ist 1, wenn der Gesuchte lebt, sonst 0. */
	java.util.function.IntConsumer danach; Runnable daneben; /** Statt eines Ergebnisses geht es sofort damit weiter, etwa nach der Anfahrt. */ Runnable nachher; int beute; private boolean lebend;
	private int schrittGesamt; private final List<Fahrzeug> wagen = new ArrayList<>();

	private Auftrag(ServerPlayer p, Werk w) { super(p, -1, plan(p, w)); this.w = w; bau = w.steine.isEmpty() ? null : new Bauen(welt, w.steine); }
	private static Stadt.Plan plan(ServerPlayer p, Werk w) {
		double[] o = w.wagen != null ? w.wagen : w.start != null ? w.start : new double[] { p.getX(), p.getY(), p.getZ() }; int[] m = { (int) o[0], (int) o[1] - Stadt.Y0, (int) o[2] };
		return new Stadt.Plan("werk", "werk", w.uhr == 2, List.of(), m, List.of(), List.of(), 0, 0, 300, Map.of(), m);
	}

	static Auftrag starten(ServerPlayer p, Werk w) {
		if (an != null || Editor.im(p)) { sagen(p, "clutch.laeuft", ChatFormatting.RED); return null; }
		if (!Stadt.ist(p.level()) || p.isSleeping() || !p.isAlive()) return null;
		if (w.teile.stream().noneMatch(t -> !t.art.equals(Werk.FUNK))) { sagen(p, "clutch.werk.leer", ChatFormatting.RED); return null; }
		Auftrag a = new Auftrag(p, w); an = a; if (a.bau != null) a.bau.setzen(true);
		if (!w.neben) {
			if (w.start != null) a.halten(w.start[0], w.start[2]); double[] o = w.start != null ? w.start : new double[] { p.getX(), p.getY(), p.getZ(), p.getYRot() }; a.sammeln(o[0], o[1], o[2], (float) o[3]);
		} else p.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(Clutch.MESSER));
		if (w.uhr >= 0) Leben.uhr(a.welt, w.uhr);
		if (w.frist > 0) a.fristBis = w.frist * 20;
		Component ziel = Component.translatable(!w.schritte.isEmpty() && !w.schritte.get(0).isBlank() ? w.schritte.get(0) : w.text.isBlank() || w.text.length() > 60 || w.neben && w.text.startsWith("clutch.n.") ? "clutch.werk.los" : w.text); if (w.neben) a.titel(Component.translatable(w.name), ziel, ChatFormatting.GOLD); a.naechster(); if (an != a) return a;
		a.team(w.team - a.truppe.size() + 1, w.seite == 1); if (w.team > 0 || !w.neben || !w.id.isEmpty()) if (w.folge >= 0) a.schwer = w.id.contains("ubahn") ? 0 : w.id.contains("jagd") ? 2 : 1; Regie.start(a, w.name, ((net.minecraft.network.chat.contents.TranslatableContents) ziel.getContents()).getKey());
		return a;
	}
	@Override int seite() { return w.seite; }
	@Override boolean nebenbei() { return w.neben; }
	@Override void halten(boolean ja) { if (!ja) { geladen.forEach(c -> welt.setChunkForced(c.x, c.z, false)); geladen.clear(); } }
	private void halten(double x, double z) { for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { ChunkPos c = new ChunkPos(((int) x >> 4) + i, ((int) z >> 4) + j); if (geladen.add(c)) welt.setChunkForced(c.x, c.z, true); } }

	/** Nächster Schritt mit Inhalt; ohne weiteren ist der Auftrag geschafft. */
	private void naechster() {
		offen.clear(); seit = 0; int alt = ab;
		while (++ab <= Werk.SCHRITTE) { int n = ab; if (w.teile.stream().anyMatch(t -> t.ab == n && !t.alarm)) break; }
		if (ab > Werk.SCHRITTE) { stand(1); if (nachher != null) { schliessen(true); nachher.run(); return; } gewonnen(); return; }
		if (alt > 0) { punkte += 250; ton(1.3f); Regie.ereignis(Regie.SCHRITT); }
		for (Werk.Teil t : w.teile) if (t.ab == ab && (!t.alarm || alarm >= 0)) setzen(t);
		schrittGesamt = offen.size(); if (schrittGesamt == 0) { taeter.stream().filter(Taeter::frei).forEach(offen::add); schrittGesamt = offen.size(); }
		stand(1);
	}
	private void ton(float h) { jeder(p -> p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, h)); }
	@Override boolean unterwegs() { return w.teile.stream().anyMatch(t -> t.art.equals(Werk.FAHRZEUG) || t.art.equals(Werk.FLUCHT)); }
	private void setzen(Werk.Teil t) {
		if (t.art.equals(Werk.FUNK)) { jeder(p -> funk(p, t.name, t.text)); return; }
		if (t.art.equals(Werk.FAHRZEUG)) { Fahrzeug f = Fahrzeug.neu(welt, t.waffe % Fahrzeug.TYPEN.size(), t.haut % Fahrzeug.FARBEN.length); f.moveTo(t.x, t.y, t.z, t.yaw, 0); f.besitzer = wer; welt.addFreshEntity(f); wagen.add(f); return; }
		if (t.art.equals(Werk.FLUCHT)) { Fahrzeug f = Verkehr.fliehen(welt, new Vec3(t.x, t.y, t.z), t.waffe % Fahrzeug.TYPEN.size(), t.haut % Fahrzeug.FARBEN.length); wagen.add(f); teile.put(f, t); offen.add(f); return; }
		if (t.art.equals(Werk.HELI)) { Hubschrauber h = Hubschrauber.angreifen(this); teile.put(h, t); offen.add(h); return; }
		if (t.art.equals(Werk.VERSTAERKUNG)) { verstaerken(new Vec3(t.x, t.y, t.z), 3); return; }
		if (t.art.equals(Werk.FASS)) { halten(t.x, t.z); Knall.aufstellen(welt, BlockPos.containing(t.x, t.y, t.z)); return; }
		halten(t.x, t.z); if (t.art.equals(Werk.TUER)) { schliessen(t); return; }
		Entity e = switch (t.art) {
			case Werk.TAETER, Werk.BOSS, Werk.GESUCHTER -> {
				Taeter a = Clutch.TAETER.create(welt); a.haut(t.art.equals(Werk.BOSS) ? 3 : t.haut); if (t.art.equals(Werk.GESUCHTER)) { a.gesucht = true; a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(32); a.setHealth(32); offen.add(a); } if (t.alarm) a.zieht = wer.position(); else if (t.zeit > 0) for (Werk.Teil o : w.teile) if (o.ab == t.ab && o.art.equals(Werk.HALTEN)) a.zieht = new Vec3(o.x, o.y, o.z); a.bewaffnen(waffe(t.waffe)); a.wache = t.wache; taeter.add(a);
				if (t.art.equals(Werk.BOSS)) { a.boss = a.wache = true; a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50); a.setHealth(50); offen.add(a); } yield a;
			}
			case Werk.GEISEL -> { Geisel a = Clutch.GEISEL.create(welt); a.haut(t.haut); geiseln.add(a); offen.add(a); yield a; }
			case Werk.PERSON -> { Passant a = Clutch.PASSANT.create(welt); a.haut(t.haut); a.fest(Passant.PERSON, t.name); figuren.add(a); offen.add(a); yield a; }
			case Werk.SCHEIBE -> { Scheibe a = Clutch.SCHEIBE.create(welt); figuren.add(a); offen.add(a); yield a; }
			default -> { Ding d = Clutch.DING.create(welt); d.art(switch (t.art) { case Werk.BEWEIS -> Ding.BEWEIS; case Werk.ZIEL -> Ding.ZIEL; case Werk.HALTEN -> Ding.HALTEN; case Werk.BEUTE -> Ding.BEUTE; default -> Ding.KOFFER; }); d.echt = t.art.equals(Werk.KOFFER); dinge.add(d); if (!t.art.equals(Werk.ATTRAPPE)) offen.add(d); yield d; }
		};
		e.moveTo(t.x, t.y, t.z, t.yaw, 0); if (e instanceof Mob m) { m.setYHeadRot(t.yaw); m.yBodyRot = t.yaw; } teile.put(e, t); welt.addFreshEntity(e);
	}
	static Waffe waffe(int nr) { return nr < Clutch.AUSWAHL.size() ? Clutch.AUSWAHL.get(nr) : Clutch.ZWEIT.get(Math.min(nr - Clutch.AUSWAHL.size(), Clutch.ZWEIT.size() - 1)); }

	@Override void schritt() {
		if (!laeuft()) return; if (nebenher != null) nebenher.accept(zeit); if (schwer > 0) nachlegen(schwer > 1, wer.position());
		if (w.neben && zeit % 20 == 0) for (ServerPlayer p : welt.players()) if (p.distanceToSqr(wer) < 60 * 60) dazu(p);                    // wer in der Nähe ist, macht mit
		if (wer.getY() < Stadt.Y0 - 24) { verloren("clutch.verloren.weg"); return; }
		if (fristBis >= 0 && zeit > fristBis && !Testmodus.an(Testmodus.OHNE_ZEIT)) {
			for (Ding d : dinge) if (d.echt && d.art() == Ding.KOFFER) { welt.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, d.getX(), d.getY() + 1, d.getZ(), 3, 1, 1, 1, 0); verloren("clutch.verloren.bombe"); return; }
			verloren("clutch.verloren.uhr"); return;
		}
		for (Entity e : List.copyOf(offen)) if (e instanceof Fahrzeug f && !(f instanceof Hubschrauber) && zeit % 20 == 0) { halten(f.getX(), f.getZ()); if (truppe.stream().allMatch(p -> f.distanceToSqr(p) > 190 * 190)) { verloren("clutch.verloren.flucht"); return; } }
		schloss(); if (zeit % 20 == 0 && erkannt()) for (Taeter t : taeter) t.setGlowingTag(t.frei() && zeit < 20 * 600);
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
			case Taeter t when t.gesucht -> { if (!t.isAlive()) { lebend = false; yield true; } boolean da = w.wagen == null ? t.gefesselt() : t.lage() == Taeter.KOMMT_MIT && t.position().distanceToSqr(treffpunkt()) < 64; if (da) { lebend = true; punkte += 900; } yield da; }
			case Taeter t -> !t.frei() && (!t.boss || t.lage() == Taeter.GEFESSELT);
			case Geisel g -> w.wagen == null ? g.lage() != Geisel.GEFESSELT : g.lage() == Geisel.SICHER;
			case Ding d -> {
				if (d.art() == Ding.HALTEN) { boolean da = truppe.stream().anyMatch(p -> d.distanceToSqr(p) < 20 && !p.isPassenger() && !liegt(p)); int n = Math.max(0, gehalten.getOrDefault(d, 0) + (da ? 1 : -1)), ganz = Math.max(1, teile.get(d).zeit) * 20; gehalten.put(d, n); if (da) prozent = n * 100 / ganz; if (n >= ganz) { nehmen(d); ton(1.6f); melden(d); prozent = 0; yield true; } if (!da && n > 0) prozent = 0; yield false; }
				if (d.art() == Ding.ZIEL && angekommen != null) { if (angekommen.getAsBoolean()) nehmen(d); yield d.isRemoved(); }
				if (d.art() != Ding.ZIEL) yield d.isRemoved() || d.art() == Ding.LEER;
				boolean da = truppe.stream().anyMatch(p -> { Vec3 v = p.position().subtract(d.position()); boolean luft = p.getVehicle() instanceof Hubschrauber; return v.x * v.x + v.z * v.z < (luft ? 144 : p.isPassenger() ? 36 : 9) && Math.abs(v.y) < (luft ? 16 : 4); }); if (da) { nehmen(d); ton(1.6f); melden(d); } yield da;
			}
			case Hubschrauber h -> { if (h.abgeschossen()) { punkte += 900; melden(h); } yield h.abgeschossen() || h.isRemoved(); }
			case Fahrzeug f -> { if (f.leben() == 0) { punkte += 600; melden(f); } yield f.leben() == 0 || f.isRemoved(); }
			default -> e.isRemoved();
		};
	}
	private void melden(Entity e) { Werk.Teil t = teile.get(e); if (t != null && !t.text.isBlank()) jeder(p -> funk(p, t.name.isBlank() ? "Mara" : t.name, t.text)); }
	private int prozent;
	@Override void fund(Ding d, ServerPlayer p) {
		if (d.art() == Ding.BEUTE) { int g = Math.max(20, teile.get(d).zeit * 10); beute += g; nehmen(d); p.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 0.9f); jeder(q -> q.displayClientMessage(Component.translatable("clutch.beute", beute).withStyle(ChatFormatting.GOLD), true)); melden(d); return; }
		if (d.art() == Ding.BEWEIS) { nehmen(d); melden(d); } else if (d.art() == Ding.KOFFER) koffer(d, p);
	}
	/** Jemand aus dem Auftrag wird angesprochen. */
	static boolean ansprechen(ServerPlayer p, Passant k) {
		if (!(an instanceof Auftrag a) || !a.figuren.contains(k)) return false; Werk.Teil t = a.teile.get(k);
		Rede.zeigen(p, k, Component.translatable(t.text.isBlank() ? "clutch.rede.danke" : t.text), List.of(new Rede.Wahl(Component.translatable("clutch.rede.verstanden"), q -> { if (a.offen.remove(k)) { a.punkte += 200; a.ton(1.6f); } }))); return true;
	}
	static void getroffen(Scheibe s) { if (an instanceof Auftrag a && a.offen.remove(s)) { a.punkte += 100; s.umfallen(); } }

	@Override boolean hat(Entity e) { return super.hat(e) || figuren.contains(e); }
	@Override void alarmiert() {
		for (Werk.Teil t : w.teile) if (t.ab == ab && t.alarm) setzen(t);
		for (Taeter t : taeter) if (t.gesucht && t.frei() && !tueren.isEmpty() && t.getRandom().nextInt(2) == 0) {      // haut durch die hintere Tür ab
			List<BlockPos> weit = tueren.stream().max(java.util.Comparator.comparingDouble(l -> l.get(0).distToCenterSqr(wer.position()))).get(); oeffnen(weit, false); Vec3 v = Vec3.atBottomCenterOf(weit.get(0)), r = v.subtract(t.position()).multiply(1, 0, 1).normalize();
			int[] o = null; for (int[] g : Stadt.A.gehweg()) { double d = Math.hypot(g[0] - v.x - r.x * 60, g[2] - v.z - r.z * 60); if (o == null || d < Math.hypot(o[0] - v.x - r.x * 60, o[2] - v.z - r.z * 60)) o = g; }
			t.flieht = Vec3.atBottomCenterOf(Stadt.platz(o)); jeder(p -> funk(p, "clutch.funk.zentrale", "clutch.funk.flieht"));
		}
	}
	// ── Türen ──
	private void schliessen(Werk.Teil t) {
		boolean quer = t.waffe == 1; net.minecraft.core.Direction f = net.minecraft.core.Direction.fromYRot(t.yaw); List<BlockPos> l = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			BlockPos u = BlockPos.containing(t.x, t.y, t.z).offset(quer ? i : 0, 0, quer ? 0 : i); boolean links = (i == 0) == (f == net.minecraft.core.Direction.NORTH || f == net.minecraft.core.Direction.EAST);
			for (int k = 0; k < 3; k++) { l.add(u.above(k)); welt.setBlock(u.above(k), Bauen.lesen(k == 2 ? "iron_block" : "iron_door[half=" + (k == 0 ? "lower" : "upper") + ",facing=" + f.getName() + ",hinge=" + (links ? "left" : "right") + "]"), 2 | 16); }
		}
		tueren.add(l);
	}
	private void oeffnen(List<BlockPos> l, boolean laut) {
		tueren.remove(l); if (schloss == l) schloss = null; for (BlockPos b : l) { if (laut) welt.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState()), b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.1); welt.setBlock(b, Stadt.urzustand(b), 2 | 16); }
	}
	/** E an einer verschlossenen Tür: rammen, geduckt leise öffnen. */
	static void tuer(ServerPlayer p, BlockPos b) {
		if (!im(p) || !(an instanceof Auftrag a) || a.ende >= 0 || p.distanceToSqr(Vec3.atCenterOf(b)) > 36) return;
		for (List<BlockPos> l : a.tueren) if (l.contains(b)) {
			if (p.isCrouching()) { a.schloss = l; a.dieb = p; a.knackt = 0; return; }
			Vec3 m = Vec3.atCenterOf(l.get(0)); a.oeffnen(l, true); a.welt.playSound(null, b, net.minecraft.sounds.SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 0.8f); a.welt.playSound(null, b, net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 0.7f);
			for (Taeter t : a.taeter) if (t.position().distanceToSqr(m) < 42) t.blenden(50); geraeusch(p, 26); Regie.ereignis(Regie.TUER); a.spruch("tuer", 1); return;
		}
	}
	private void schloss() {
		if (schloss == null) return; Vec3 m = Vec3.atCenterOf(schloss.get(0)); if (!dieb.isCrouching() || dieb.position().distanceToSqr(m) > 16) { schloss = null; prozent = 0; return; }
		prozent = ++knackt * 100 / 60; if (knackt % 12 == 0) welt.playSound(null, dieb.blockPosition(), Clutch.TON_LEER, net.minecraft.sounds.SoundSource.PLAYERS, 0.2f, 1.8f);
		if (knackt >= 60) { oeffnen(schloss, false); prozent = 0; punkte += 100; welt.playSound(null, dieb.blockPosition(), net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, net.minecraft.sounds.SoundSource.PLAYERS, 0.3f, 1.4f); }
	}
	/** Seit dem Beobachten kennt man die Leute im Haus. */
	private boolean erkannt() { return w.teile.stream().anyMatch(t -> t.art.equals(Werk.HALTEN) && t.wache && t.ab < ab); }
	@Override BlockPos weg(Taeter t) { Werk.Teil g = teile.get(t); Vec3 o = g == null ? t.position() : new Vec3(g.x, g.y, g.z); var z = t.getRandom(); return BlockPos.containing(o.x + z.nextInt(17) - 8, o.y, o.z + z.nextInt(17) - 8); }
	@Override Vec3 treffpunkt() { return w.wagen == null ? new Vec3(0, -999, 0) : new Vec3(w.wagen[0], w.wagen[1], w.wagen[2]); }

	@Override void stand(int phase) {
		int fertig = schrittGesamt - offen.size(), f = fristBis < 0 ? -1 : Math.max(0, (fristBis - zeit) / 20);
		Netz.Stand s = new Netz.Stand(phase, -1, fertig, schrittGesamt, (int) geiseln.stream().filter(g -> g.lage() == Geisel.FOLGT).count(), uebrig(), zeit / 20, f, gearbeitet > 0 ? gearbeitet * 100 / ENTSCHAERFEN : Math.min(100, prozent), 0, 0); jeder(p -> ServerPlayNetworking.send(p, s));
		List<int[]> l = new ArrayList<>(); if (w.wagen != null && (geiseln.stream().anyMatch(g -> g.lage() == Geisel.FOLGT) || taeter.stream().anyMatch(t -> t.lage() == Taeter.KOMMT_MIT))) l.add(new int[] { (int) w.wagen[0], (int) w.wagen[1], (int) w.wagen[2] });
		for (Entity e : offen) if (l.size() < 12 && (w.neben || e instanceof Fahrzeug || e instanceof Passant || e instanceof Taeter t && t.gesucht && (erkannt() || t.flieht != null) || e instanceof Ding d && (d.art() == Ding.ZIEL || d.art() == Ding.HALTEN || d.art() == Ding.BEUTE))) l.add(new int[] { e.getBlockX(), e.getBlockY(), e.getBlockZ() });
		String z = ab >= 1 && ab <= w.schritte.size() ? w.schritte.get(ab - 1) : ""; Netz.Lage n = new Netz.Lage(w.name, z.isBlank() ? standard() : z, w.neben, l); jeder(p -> ServerPlayNetworking.send(p, n));
	}
	/** Zieltext, wenn im Bauplan keiner steht. */
	private String standard() {
		for (Werk.Teil t : w.teile) if (t.ab == ab && !t.art.equals(Werk.TAETER) && !t.art.equals(Werk.FUNK) && !t.art.equals(Werk.FASS) && !t.art.equals(Werk.VERSTAERKUNG) && !t.art.equals(Werk.ATTRAPPE) && !t.art.equals(Werk.FAHRZEUG)) return "clutch.werk.ziel." + t.art; return "clutch.werk.ziel.taeter";
	}
	@Override void gewonnen() {
		if (ende >= 0) return; Sicherung.Profil f = Sicherung.profil(wer); if (w.frist > 0) punkte += Math.max(0, (fristBis - zeit) / 20) * 10; boolean rekord = punkte > f.werke.getOrDefault(w.id, 0), erstes = !f.werke.containsKey(w.id); boolean gesucht = w.teile.stream().anyMatch(t -> t.art.equals(Werk.GESUCHTER)); int lohn = beute + (danach != null ? gesucht && !lebend ? w.lohn / 2 : w.lohn : w.eigen || !erstes && w.neben ? w.lohn / 2 : w.lohn);
		jeder(p -> { Sicherung.Profil g = Sicherung.profil(p); if (!w.id.isEmpty() && danach == null) g.werke.merge(w.id, Math.max(1, punkte), Math::max); if (w.folge >= 0) g.mehr[Netz.FOLGEN + w.folge] = Math.max(g.mehr[Netz.FOLGEN + w.folge], Math.max(1, punkte)); g.geld += lohn; Sicherung.melden(p); }); String note = alarm < 0 && !taeter.isEmpty() ? "S" : zeit < 20 * 240 ? "A" : "B";
		titel(Component.translatable(w.neben ? "clutch.werk.fertig" : "clutch.gewonnen"), Component.translatable("clutch.werk.lohn", lohn), ChatFormatting.GREEN); stand(2); ende = w.neben ? 30 : 70; ton(2); Regie.schluss(true); if (danach != null) danach.accept(lebend ? 1 : 0);
		if (!w.neben) letztes = new Netz.Ende(-1, w.name, true, "clutch.gewonnen.info", punkte, note, fest, aus, zeit / 20, alarm < 0 && !taeter.isEmpty(), rekord);
	}
	@Override void verloren(String grund) {
		if (ende >= 0) return; if (daneben != null) daneben.run(); gefallen = grund.equals("clutch.verloren.spieler"); titel(Component.translatable(w.neben ? "clutch.werk.verpasst" : "clutch.verloren"), Component.translatable(grund), ChatFormatting.RED); stand(2); ende = w.neben ? 50 : 70; Regie.schluss(false);
		if (!w.neben) letztes = new Netz.Ende(-1, w.name, false, grund, punkte, "-", fest, aus, zeit / 20, false, false);
	}
	@Override void schliessen(boolean heim) { for (List<BlockPos> l : List.copyOf(tueren)) oeffnen(l, false); figuren.forEach(Entity::discard); wagen.forEach(f -> { if (f.getControllingPassenger() == null || !w.neben) { List.copyOf(f.getPassengers()).forEach(e -> { if (e instanceof Passant) e.discard(); else e.stopRiding(); }); f.discard(); } }); if (bau != null) bau.setzen(false); super.schliessen(heim); }
	@Override void zuletzt(boolean heim) {
		if (!heim) return; if (letztes != null) Netz.zuletzt = w;
		jeder(p -> { aufrichten(p); ServerPlayNetworking.send(p, Netz.Stand.KEINER); if (!w.neben || gefallen) Leben.heim(p); else Leben.ausruesten(p, p.getInventory().selected); if (letztes != null) ServerPlayNetworking.send(p, letztes); });
	}
	static void funk(ServerPlayer p, String name, String text) { Regie.gesprochen(150); ServerPlayNetworking.send(p, new Netz.Funk(name, text)); }
}
