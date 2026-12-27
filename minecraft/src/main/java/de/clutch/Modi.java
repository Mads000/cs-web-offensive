package de.clutch;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Spielarten neben den Missionen: Fahndung, Überfall und Gebiete. Jede baut einen frischen Auftrag aus denselben Bausteinen wie eigene Missionen. */
public final class Modi {
	public static final int FAHNDUNG = 0, UEBERFALL = 1, GEBIET = 2, BAU = 3, VERTEIDIGEN = 4, FOLGE = 5, STREIFE = 6, STREIFEN = 7;
	/** Gesuchte Personen: Gefahr 1 bis 5 und Belohnung; Namen und Taten stehen in den Texten. */
	public static final int[][] GESUCHTE = { { 1, 180 }, { 1, 220 }, { 2, 300 }, { 2, 340 }, { 3, 450 }, { 3, 520 }, { 4, 700 }, { 5, 1000 } };
	/** Belohnung oder Beute je Überfall: Bank, Juwelier, Villa. */
	public static final int[] LOHN = { 700, 400, 550 };
	private static final int EG = 5, BODEN = Stadt.Y0 + EG;

	static int seite(ServerPlayer p) { return Sicherung.profil(p).mehr[Netz.SEITE_NR]; }
	static void starten(ServerPlayer p, int art, int nr) {
		if (art == BAU) { Gebiet.bauen(p, nr); return; }
		if (Mission.im(p)) { Mission.sagen(p, "clutch.laeuft", ChatFormatting.RED); return; }
		switch (art) {
			case FAHNDUNG -> fahndung(p, Sicherung.grenze(nr, GESUCHTE.length)); case UEBERFALL -> { int n = Sicherung.grenze(nr, LOHN.length); if (seite(p) == 1) ueberfall(p, n); else { int[] v = n == 1 ? Stadt.A.juwelier().vor() : Stadt.A.missionen().stream().filter(m -> m.id().equals(n == 0 ? "bank" : "villa")).findFirst().get().sammeln(); Anfahrt.los(p, "ueberfall", "clutch.ueberfall." + n, Vec3.atBottomCenterOf(Stadt.platz(v)), 0, () -> ueberfall(p, n)); } }
			case STREIFE -> { int[] o = gehweg(new Random(), p.getX(), p.getZ(), 25, 90); if (o != null) streife(p, Sicherung.grenze(nr, STREIFEN), o[0], o[2]); }
			case GEBIET -> Gebiet.angreifen(p, Sicherung.grenze(nr, Stadt.A.viertel().size())); case FOLGE -> Anfahrt.folge(p, Werk.folgen().get(Sicherung.grenze(nr, Werk.folgen().size()))); default -> { }
		}
	}

	// ── Bausteine ──
	static Werk.Teil teil(Werk w, int ab, String art, double x, double y, double z) { Werk.Teil t = new Werk.Teil(art, x, y, z, 0); t.ab = ab; w.teile.add(t); return t; }
	static Werk.Teil teil(Werk w, int ab, String art, int[] o) { return teil(w, ab, art, o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5); }
	static Werk neu(String name, ServerPlayer p) { Werk w = new Werk(); w.id = name; w.name = "clutch." + name; w.neben = true; w.seite = seite(p); w.team = 2; return w; }
	/** Freier Platz draußen auf Straßenhöhe, unabhängig davon, ob die Gegend geladen ist. */
	static int[] draussen(Random z, double cx, double cz, double min, double max) {
		for (int i = 0; i < 500; i++) {
			double a = z.nextDouble() * Math.PI * 2, d = min + z.nextDouble() * (max - min); int x = (int) (cx + Math.cos(a) * d), y = BODEN, k = (int) (cz + Math.sin(a) * d); boolean ja = x > 40 && k > 40 && x < Stadt.SX - 40 && k < Stadt.SZ - 40 && Stadt.urzustand(new BlockPos(x, y - 1, k)).blocksMotion();
			for (int u = -1; u < 2 && ja; u++) for (int v = -1; v < 2 && ja; v++) for (int h = 0; h < 9 && ja; h += h < 2 ? 1 : 3) ja = !Stadt.urzustand(new BlockPos(x + u, y + h, k + v)).blocksMotion();
			if (ja) return new int[] { x, EG, k };
		}
		return null;
	}
	static int[] gehweg(Random z, double cx, double cz, double min, double max) {
		List<int[]> l = new ArrayList<>(); for (int[] o : Stadt.A.gehweg()) { double d = Math.hypot(o[0] - cx, o[2] - cz); if (d >= min && d <= max) l.add(o); } return l.isEmpty() ? draussen(z, cx, cz, min, max) : l.get(z.nextInt(l.size()));
	}
	/** Kollegen aus dem Gegenlager: Bande gegen SWAT und umgekehrt. */
	static Werk.Teil gegner(Werk w, int ab, int[] o, Random z, boolean wache) { Werk.Teil t = teil(w, ab, Werk.TAETER, o); t.haut = (w.seite == 1 ? 4 : 0) + z.nextInt(3); t.waffe = new int[] { 7, 1, 7, 2, 3, 1 }[z.nextInt(6)]; t.wache = wache; t.yaw = z.nextInt(360); return t; }
	static void tueren(Werk w, int ab, Stadt.Versteck v) {
		for (Stadt.Tuer t : v.tueren()) { Direction f = Direction.byName(t.f()); Werk.Teil a = teil(w, ab, Werk.TUER, t.x() + (f == Direction.WEST ? 1 : 0) + 0.5, BODEN, t.z() + (f == Direction.NORTH ? 1 : 0) + 0.5); a.waffe = t.quer() ? 1 : 0; a.yaw = f.toYRot(); }
	}
	/** Plätze im Haus, mindestens drei Blöcke auseinander. */
	private static List<int[]> verteilt(List<int[]> alle, Random z, int n) {
		List<int[]> l = new ArrayList<>(alle), r = new ArrayList<>(); Collections.shuffle(l, z); for (int[] o : l) if (r.size() < n && r.stream().allMatch(q -> q[1] != o[1] || Math.hypot(q[0] - o[0], q[2] - o[2]) > 3)) r.add(o); return r;
	}
	private static void ruf(ServerPlayer p, int n) { Sicherung.Profil f = Sicherung.profil(p); f.mehr[Netz.RUF] += n; Sicherung.melden(p); }

	// ── Fahndung ──
	private static void fahndung(ServerPlayer p, int nr) {
		Random z = new Random(); Stadt.Versteck v = Stadt.A.verstecke().get(z.nextInt(Stadt.A.verstecke().size())); int gefahr = GESUCHTE[nr][0]; double cx = (v.kasten()[0] + v.kasten()[2]) / 2.0, cz = (v.kasten()[1] + v.kasten()[3]) / 2.0;
		boolean bande = seite(p) == 1; Werk w = neu((bande ? "befreiung." : "fahndung.") + nr, p); w.lohn = GESUCHTE[nr][1]; w.team = gefahr > 1 ? 2 : 1; String s = bande ? "clutch.befreiung.s" : "clutch.fahndung.s"; for (int i = 1; i < 4; i++) w.schritte.add(s + i);
		List<int[]> zeugen = new ArrayList<>(); for (int i = 0; i < 40 && zeugen.size() < 3; i++) { int[] o = gehweg(z, cx, cz, 45, 130); if (o != null && zeugen.stream().allMatch(q -> Math.hypot(q[0] - o[0], q[2] - o[2]) > 18)) zeugen.add(o); }
		for (int i = 0; i < zeugen.size(); i++) { Werk.Teil t = teil(w, 1, Werk.PERSON, zeugen.get(i)); t.haut = 4 + z.nextInt(12); t.sagt("clutch.rede.name." + z.nextInt(30), "clutch.zeuge." + (bande ? "b" : "s") + i); }
		teil(w, 1, Werk.FUNK, zeugen.get(0)).sagt("clutch.funk.zentrale", bande ? "clutch.befreiung.funk" : "clutch.fahndung.funk");
		int[] blick = draussen(z, cx, cz, 26, 48), wagen = gehweg(z, cx, cz, 22, 75); if (blick == null) blick = wagen; Werk.Teil h = teil(w, 2, Werk.HALTEN, blick); h.wache = true; h.zeit = 8; h.sagt("clutch.funk.zentrale", bande ? "clutch.befreiung.gesehen" : "clutch.fahndung.gesehen");
		w.wagen = new double[] { wagen[0] + 0.5, wagen[1] + Stadt.Y0, wagen[2] + 0.5 }; List<int[]> l = verteilt(v.plaetze(), z, 4 + gefahr * 2); l.sort(Comparator.comparingInt(o -> -o[1])); tueren(w, 2, v);
		Werk.Teil e = teil(w, 3, bande ? Werk.GEISEL : Werk.GESUCHTER, l.get(0)); e.haut = bande ? 4 + nr : 8 + nr; e.waffe = gefahr > 3 ? 3 : 7; e.wache = true;
		for (int i = 1; i < l.size(); i++) gegner(w, 3, l.get(i), z, i % 3 != 0);
		for (int i = 0; i < gefahr; i++) { int[] o = draussen(z, cx, cz, 40, 60); if (o != null) { gegner(w, 3, o, z, false).alarm = true; faesser(w, 3, o, z); } }
		Auftrag a = Auftrag.starten(p, w); if (a == null) return; a.schwer = gefahr > 2 ? 2 : gefahr > 1 ? 1 : 0;
		a.danach = lebt -> { Sicherung.Profil f = Sicherung.profil(p); f.mehr[Netz.GEFASST] |= 1 << nr; ruf(p, bande || lebt == 1 ? gefahr * 10 : gefahr * 4); };
	}

	// ── Streife ──
	/** Kleine Einsätze, zu denen die Leitstelle ruft: Einbruch, Geiselnahme im Haus, verdächtige Koffer, Raser. */
	static void streife(ServerPlayer p, int nr, double x, double y) {
		Random z = new Random(); Werk w = neu("streife." + nr, p); w.seite = 0; w.team = 3; w.lohn = new int[] { 160, 240, 200, 180, 320, 300, 280 }[nr]; Stadt.Versteck v = Stadt.A.verstecke().stream().min(Comparator.comparingDouble(h -> Math.hypot((h.kasten()[0] + h.kasten()[2]) / 2.0 - x, (h.kasten()[1] + h.kasten()[3]) / 2.0 - y))).get(); double cx = (v.kasten()[0] + v.kasten()[2]) / 2.0, cz = (v.kasten()[1] + v.kasten()[3]) / 2.0;
		w.schritte.add("clutch.streife." + nr + ".ziel"); teil(w, 1, Werk.FUNK, new int[] { (int) x, EG, (int) y }).sagt("clutch.funk.zentrale", "clutch.streife." + nr + ".funk"); List<int[]> l = verteilt(v.plaetze(), z, 7);
		switch (nr) {
			case 0 -> { tueren(w, 1, v); for (int i = 0; i < Math.min(5, l.size()); i++) gegner(w, 1, l.get(i), z, i > 1); if (l.size() > 5) teil(w, 1, Werk.BEWEIS, l.get(5)); }
			case 1 -> { int[] g = gehweg(z, cx, cz, 14, 60); w.wagen = new double[] { g[0] + 0.5, g[1] + Stadt.Y0, g[2] + 0.5 }; tueren(w, 1, v); for (int i = 0; i < Math.min(2, l.size()); i++) teil(w, 1, Werk.GEISEL, l.get(i)).haut = 4 + z.nextInt(12); for (int i = 2; i < l.size(); i++) gegner(w, 1, l.get(i), z, true); }
			case 2 -> { w.frist = 210; for (int i = 0; i < 4; i++) { int[] o = gehweg(z, x, y, 4 + i * 5, 34); if (o != null) teil(w, 1, i == 0 ? Werk.KOFFER : Werk.ATTRAPPE, o); } for (int i = 0; i < 4; i++) { int[] o = draussen(z, x, y, 10, 32); if (o != null) gegner(w, 1, o, z, true); } }
			case 4 -> { teil(w, 1, Werk.HELI, new int[] { (int) x, EG, (int) y }); for (int i = 0; i < 5; i++) { int[] o = draussen(z, x, y, 6, 34); if (o != null) { gegner(w, 1, o, z, i < 3); faesser(w, 1, o, z); } } }
			case 5 -> { for (int i = 0; i < 3; i++) { int[] s = strasse(p.getX(), p.getZ(), 34 + i * 16); Werk.Teil f = teil(w, 1, Werk.FLUCHT, s[0], BODEN, s[1]); f.waffe = new int[] { 6, 3, 1 }[i]; f.haut = 1 + z.nextInt(5); } wagen(w, p, Fahrzeug.EINSATZ); }
			case 6 -> { w.schritte.add("clutch.streife.6.ziel2"); w.schritte.add("clutch.streife.6.ziel3"); Werk.Teil h = teil(w, 1, Werk.HALTEN, gehweg(z, x, y, 0, 40)); h.zeit = 20; h.sagt("clutch.funk.zentrale", "clutch.streife.6.funk2"); for (int i = 0; i < 6; i++) { int[] o = draussen(z, x, y, 8, 30); if (o != null) { gegner(w, 1, o, z, i < 4); faesser(w, 1, o, z); } } teil(w, 2, Werk.VERSTAERKUNG, h.x, h.y, h.z); teil(w, 2, Werk.VERSTAERKUNG, h.x + 60, h.y, h.z + 30); teil(w, 2, Werk.HALTEN, h.x, h.y, h.z).zeit = 25; teil(w, 3, Werk.HELI, h.x, h.y, h.z); }
			default -> { int[] s = strasse(p.getX(), p.getZ(), 40); Werk.Teil f = teil(w, 1, Werk.FLUCHT, s[0], BODEN, s[1]); f.waffe = 3; f.haut = 1 + z.nextInt(5); wagen(w, p, Fahrzeug.POLIZEI); }
		}
		Auftrag a = Auftrag.starten(p, w); if (a != null) a.danach = q -> ruf(p, 6);
	}

	private static void wagen(Werk w, ServerPlayer p, int art) { if (p.isPassenger()) return; int[] a = strasse(p.getX(), p.getZ(), 0); Werk.Teil e = teil(w, 1, Werk.FAHRZEUG, a[0], BODEN, a[1]); e.yaw = a[2]; e.waffe = art; e.haut = 2; }
	/** Ein bis drei rote Fässer neben einem Gegner. */
	static void faesser(Werk w, int ab, int[] o, Random z) { int n = z.nextInt(4); for (int i = 0; i < n; i++) teil(w, ab, Werk.FASS, new int[] { o[0] + 1 + i % 2, o[1], o[2] + 1 + i / 2 }); }

	// ── Überfall ──
	private static void ueberfall(ServerPlayer p, int nr) {
		Random z = new Random(); boolean bande = seite(p) == 1; Werk w = neu((bande ? "coup." : "ueberfall.") + nr, p); w.lohn = bande ? 100 : LOHN[nr]; Stadt.Juwelier j = Stadt.A.juwelier();
		List<int[]> innen = new ArrayList<>(); int[] tresor, alarm, vor; double cx, cz;
		if (nr == 1) { int[] k = j.kasten(); innen.addAll(j.wachen()); for (int[] o : j.vitrinen()) innen.add(new int[] { o[0], o[1], o[2] + 1 }); innen.removeIf(o -> !frei(o)); tresor = j.tresor(); alarm = j.alarm(); vor = j.vor(); cx = (k[0] + k[2]) / 2.0; cz = (k[1] + k[3]) / 2.0; }
		else {
			Stadt.Plan k = Stadt.A.missionen().stream().filter(m -> m.id().equals(nr == 0 ? "bank" : "villa")).findFirst().get(); for (String r : k.raeume()) innen.addAll(k.plaetze().get(r));
			tresor = k.plaetze().get(nr == 0 ? "Tresorraum" : "Büro").get(0); alarm = k.plaetze().get(nr == 0 ? "Chefetage" : "Garage").get(1); vor = k.sammeln(); cx = k.mitte()[0]; cz = k.mitte()[1];
		}
		int stark = nr == 1 ? 5 : 9; List<int[]> l = verteilt(innen, z, stark + 3); for (int i = 0; i < 20 && l.size() < stark + 3; i++) { int[] o = draussen(z, cx, cz, 8, 24); if (o != null) l.add(o); } int[] auto = strasse(vor[0], vor[2], 0);
		if (!bande) {                                                            // SWAT: Räuber stoppen, Geiseln holen, Fluchtwagen anhalten
			for (int i = 1; i <= 2; i++) w.schritte.add("clutch.ueberfall.s" + i); w.wagen = new double[] { vor[0] + 0.5, vor[1] + Stadt.Y0, vor[2] + 0.5 }; Werk.Teil f = teil(w, 1, Werk.FAHRZEUG, auto[0], BODEN, auto[1]); f.yaw = auto[2]; f.waffe = Fahrzeug.POLIZEI;
			teil(w, 1, Werk.FUNK, vor).sagt("clutch.funk.zentrale", "clutch.ueberfall.funk." + nr);
			for (int i = 0; i < l.size(); i++) if (i < 2) teil(w, 1, Werk.GEISEL, l.get(i)).haut = 4 + z.nextInt(12); else gegner(w, 1, l.get(i), z, i % 2 == 0);
			for (int i = 0; i < 3; i++) { int[] o = draussen(z, cx, cz, 30, 50); if (o != null) { gegner(w, 1, o, z, false).alarm = true; faesser(w, 1, o, z); } }
			int[] weg = strasse(vor[0], vor[2], 45); Werk.Teil g = teil(w, 2, Werk.FLUCHT, weg[0], BODEN, weg[1]); g.waffe = 1; g.haut = 1 + z.nextInt(5); g.sagt("clutch.funk.zentrale", "clutch.ueberfall.ende"); teil(w, 2, Werk.FUNK, vor).sagt("clutch.funk.zentrale", "clutch.ueberfall.flucht");
		} else {                                                                 // Bande: ausspähen, Alarm kappen, Tresor, Beute, weg
			for (int i = 1; i <= 5; i++) w.schritte.add("clutch.coup.s" + i); teil(w, 1, Werk.FUNK, vor).sagt("clutch.funk.zentrale", "clutch.coup.funk." + nr);
			int[] blick = draussen(z, cx, cz, 34, 60); Werk.Teil h = teil(w, 1, Werk.HALTEN, blick == null ? vor : blick); h.wache = true; h.zeit = 8; h.sagt("clutch.funk.zentrale", "clutch.coup.gesehen");
			Werk.Teil f = teil(w, 1, Werk.FAHRZEUG, auto[0], BODEN, auto[1]); f.yaw = auto[2]; f.waffe = 1; f.haut = 5;
			teil(w, 2, Werk.HALTEN, alarm).zeit = 5; for (int i = 0; i < stark; i++) gegner(w, 2, l.get(i), z, i % 3 != 0);
			Werk.Teil t = teil(w, 3, Werk.HALTEN, tresor); t.zeit = 25; t.sagt("clutch.funk.zentrale", "clutch.coup.offen");
			for (int s = 2; s < 6; s++) for (int i = 0; i < 4; i++) { int[] o = draussen(z, cx, cz, 34, 60); if (o != null) gegner(w, s, o, z, false).alarm = true; }
			List<int[]> b = new ArrayList<>(); if (nr == 1) { for (int[] o : j.vitrinen()) b.add(new int[] { o[0], o[1] + 1, o[2] }); b.add(tresor); } else { b.add(tresor); b.addAll(verteilt(Stadt.A.missionen().get(nr == 0 ? 3 : 7).plaetze().get(nr == 0 ? "Tresorraum" : "Büro"), z, 5)); }
			for (int[] o : b) teil(w, 4, Werk.BEUTE, o).zeit = LOHN[nr] / 10 / b.size() * 3 / 2;
			int[] weit = gehweg(z, cx, cz, 170, 260); teil(w, 5, Werk.ZIEL, weit); w.team = 2;
		}
		Auftrag a = Auftrag.starten(p, w); if (a != null) a.schwer = nr == 1 ? 1 : 2; if (a != null) a.danach = x -> ruf(p, 20 + (a.alarm < 0 ? 15 : 0));
	}
	private static boolean frei(int[] o) { BlockPos b = Stadt.platz(o); return !Stadt.urzustand(b).blocksMotion() && !Stadt.urzustand(b.above()).blocksMotion(); }
	/** Stelle auf der nächsten Straße, wahlweise ein Stück weiter; dazu die Richtung. */
	static int[] strasse(double x, double z, double weiter) {
		int[] r = null; double n = 1e9; for (Stadt.Strasse s : Stadt.A.strassen()) for (int i = 0; i + 1 < s.p().size(); i++) { int[] a = s.p().get(i), b = s.p().get(i + 1); double d = Math.abs(Math.hypot(a[0] / 10.0 - x, a[1] / 10.0 - z) - weiter); if (d < n) { n = d; r = new int[] { a[0] / 10, a[1] / 10, (int) Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1])) }; } } return r;
	}
	private Modi() { }
}
