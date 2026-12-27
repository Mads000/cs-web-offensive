package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Random;

/** Der Weg zum Einsatzort gehört zur Folge: im Hubschrauber mit Abseilen oder selbst am Steuer, mit Funk zur Geschichte und CLUTCH TV in der Luft. */
final class Anfahrt {
	/** FLUG und FAHRT; mit Gegnern: BESCHUSS in der Luft, SPERRE auf der Straße. */
	private static final int FLUG = 0, FAHRT = 1, BESCHUSS = 2, SPERRE = 3;
	private static final Map<String, Integer> WEG = Map.ofEntries(Map.entry("geisel", FAHRT), Map.entry("labor", FLUG), Map.entry("bombe", FAHRT), Map.entry("bank", FLUG), Map.entry("bad", SPERRE), Map.entry("lager", BESCHUSS), Map.entry("klinik", FLUG), Map.entry("villa", BESCHUSS), Map.entry("wohn", FAHRT), Map.entry("seite", FAHRT), Map.entry("seite2", FAHRT), Map.entry("seite3", FAHRT), Map.entry("jagd", FLUG), Map.entry("ubahn", SPERRE), Map.entry("ueberfall", FLUG));
	/** Dieselbe Folge gleich noch einmal beginnt ohne Anfahrt. */
	private static String zuletzt = ""; private static long wann;

	static void vergessen() { zuletzt = ""; }
	static void mission(ServerPlayer p, int nr, int eingang) {
		Stadt.Plan k = Stadt.A.missionen().get(Sicherung.grenze(nr, Stadt.A.missionen().size())); Vec3 o = Vec3.atBottomCenterOf(Stadt.platz(k.eingaenge().get(Sicherung.grenze(eingang, k.eingaenge().size())).ort()));
		los(p, k.id(), "clutch.m." + k.id(), o, Modi.seite(p), () -> Mission.starten(p, nr, eingang));
	}
	static void folge(ServerPlayer p, Werk w) { if (w.start == null) { Auftrag.starten(p, w); return; } los(p, w.id.startsWith("f_") ? w.id.substring(2) : w.id, w.name, new Vec3(w.start[0], w.start[1], w.start[2]), w.seite, () -> Auftrag.starten(p, w)); }

	/** Bringt die Truppe nach ziel und startet dort danach. */
	static void los(ServerPlayer p, String id, String name, Vec3 ziel, int seite, Runnable danach) {
		long jetzt = p.level().getGameTime(); boolean schon = id.equals(zuletzt) && Math.abs(jetzt - wann) < 20 * 60 * 12; zuletzt = id; wann = jetzt; int art = WEG.getOrDefault(id, -1);
		if (art < 0 || schon || Mission.an != null || Editor.im(p) || !Stadt.ist(p.level()) || !p.isAlive() || p.isSleeping() || p.isPassenger() || Bahn.unten(p) || Math.hypot(p.getX() - ziel.x, p.getZ() - ziel.z) < 70) { danach.run(); return; }
		boolean luft = art == FLUG || art == BESCHUSS; Random z = new Random(); int[] s = Modi.strasse(ziel.x, ziel.z, 0), platz = luft ? landen(z, ziel) : null; if (platz == null) luft = false; Vec3 hin = luft ? Vec3.atBottomCenterOf(Stadt.platz(platz)) : new Vec3(s[0], Stadt.Y0 + 5, s[1]);
		Werk w = Modi.neu("anfahrt", p); w.name = name; w.seite = seite; w.team = 3; w.schritte.add(luft ? "clutch.anfahrt.flug" : "clutch.anfahrt.fahrt"); Modi.teil(w, 1, Werk.ZIEL, hin.x, hin.y, hin.z);
		if (!luft && art == SPERRE) { int[] q = Modi.strasse(ziel.x, ziel.z, 42); for (int i = 0; i < 4; i++) { int[] o = Modi.draussen(z, q[0], q[1], 0, 14); if (o == null) continue; Modi.gegner(w, 1, o, z, true); Modi.faesser(w, 1, o, z); } }
		Vec3 ab = p.position(); double[] h = null; if (!luft) { h = Leitstelle.halle(p); p.teleportTo(p.serverLevel(), h[0], Stadt.Y0 + 5.2, h[1], (float) h[2], 5); }
		Auftrag a = Auftrag.starten(p, w); if (a == null) return; a.nachher = danach; a.geschichte = true; Hubschrauber[] flug = new Hubschrauber[1];
		if (luft) { Hubschrauber f = flug[0] = Hubschrauber.mitnehmen(a, ab, hin); a.angekommen = f::abgesetzt; }
		else { Fahrzeug f = Fahrzeug.neu(p.serverLevel(), seite == 1 ? Fahrzeug.LIMO : Fahrzeug.EINSATZ, 1); f.moveTo(h[0], Stadt.Y0 + 5, h[1], (float) h[2], 0); f.besitzer = p; p.serverLevel().addFreshEntity(f); a.jeder(q -> q.startRiding(f, true)); ServerPlayNetworking.send(p, new Netz.Punkt((int) hin.x, (int) hin.z)); a.wagen(f); }
		Hubschrauber.begleiten(a, () -> flug[0] != null && !flug[0].isRemoved() ? flug[0].position().add(0, -4, 0) : p.position()); p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8f, 1.2f); boolean feind = luft && art == BESCHUSS;
		a.nebenher = t -> { if (t >= 50 && (t - 50) % 170 == 0 && (t - 50) / 170 < 3) { int n = (t - 50) / 170; a.jeder(q -> Auftrag.funk(q, "clutch.anfahrt." + id + "." + n + ".wer", "clutch.anfahrt." + id + "." + n)); } if (feind && t == 210) Hubschrauber.verfolgen(a, flug[0]); };
	}
	/** Platz am Ziel, über dem bis zum Himmel nichts im Weg ist. */
	private static int[] landen(Random z, Vec3 o) { int[] r = null; for (int i = 0; i < 160; i++) { int[] q = Modi.draussen(z, o.x, o.z, Math.max(0, i / 4.0 - 9), 8 + i / 4.0); if (q == null) continue; r = q; if (offen(q)) return q; } return r; }
	private static boolean offen(int[] q) { for (int x = -3; x < 4; x += 3) for (int k = -3; k < 4; k += 3) for (int h = 1; h < 45; h++) if (Stadt.urzustand(Stadt.platz(q).offset(x, h, k)).blocksMotion()) return false; return true; }
	/** Taste N: gleich an den Einsatzort. */
	static void ueberspringen(ServerPlayer p) { if (Mission.im(p) && Mission.an instanceof Auftrag a && a.geschichte && a.ende < 0) a.ueberspringen(); }
	private Anfahrt() { }
}
