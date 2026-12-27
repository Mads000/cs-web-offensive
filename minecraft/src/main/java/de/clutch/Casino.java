package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Casino mit dem Spielgeld aus den Einsätzen: Automaten, Roulette und Blackjack. Der Server würfelt und rechnet ab. */
public final class Casino {
	public static final int AUTOMAT = 0, SETZEN = 1, DREHEN = 2, KARTEN = 3, KARTE = 4, HALTEN = 5, DOPPELT = 6, RAEUMEN = 7;
	/** Felder beim Roulette: 0 bis 36 Zahlen, danach rot, schwarz, gerade, ungerade, 1 bis 18, 19 bis 36, erstes bis drittes Dutzend. */
	public static final int ROT = 37, SCHWARZ = 38, GERADE = 39, UNGERADE = 40, TIEF = 41, HOCH = 42, DUTZEND = 43, FELDER = 46, HOECHSTENS = 500;
	public static final int[] EINSATZ = { 5, 10, 25, 50, 100, 250 };
	/** Wie oft jedes der sechs Zeichen auf einer Walze steht und was drei gleiche bringen. */
	private static final int[] WALZE = { 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 4, 4, 5 }; public static final int[] DREI = { 4, 8, 16, 35, 90, 400 };
	private static final SecureRandom Z = new SecureRandom();
	private static final class Runde { int einsatz; final List<Integer> ich = new ArrayList<>(), bank = new ArrayList<>(), stapel = new ArrayList<>(); }
	private static final Map<UUID, Map<Integer, Integer>> TISCH = new HashMap<>(); private static final Map<UUID, Runde> RUNDEN = new HashMap<>();

	public static boolean rot(int n) { return n > 0 && (n < 11 || n > 18 && n < 29 ? n % 2 == 1 : n % 2 == 0); }
	/** Vielfaches des Einsatzes, das ein Feld bei dieser Zahl auszahlt, Einsatz eingeschlossen. */
	public static int zahlt(int feld, int n) {
		if (feld < 37) return feld == n ? 36 : 0; if (n == 0) return 0; if (feld >= DUTZEND) return (n - 1) / 12 == feld - DUTZEND ? 3 : 0;
		return switch (feld) { case ROT -> rot(n); case SCHWARZ -> !rot(n); case GERADE -> n % 2 == 0; case UNGERADE -> n % 2 == 1; case TIEF -> n < 19; default -> n > 18; } ? 2 : 0;
	}
	/** Punkte einer Hand; Karte 0 bis 51, Wert = Karte durch 4. */
	public static int punkte(List<Integer> l) { int s = 0, asse = 0; for (int k : l) { int w = k / 4; s += w == 0 ? 11 : Math.min(10, w + 1); if (w == 0) asse++; } while (s > 21 && asse-- > 0) s -= 10; return s; }

	private static boolean nah(ServerPlayer p) { int[] t = Stadt.A.casino().bar(); return p.distanceToSqr(t[0], t[1] + Stadt.Y0, t[2]) < 45 * 45 && !Mission.im(p); }
	private static boolean zahlen(ServerPlayer p, int n) { Sicherung.Profil f = Sicherung.profil(p); if (f.geld < n) { Mission.sagen(p, "clutch.zuteuer", ChatFormatting.RED); return false; } f.geld -= n; return true; }
	private static void senden(ServerPlayer p, int art, int... w) { Sicherung.melden(p); ServerPlayNetworking.send(p, new Netz.Spiel(art, w)); }
	private static void gewinn(ServerPlayer p, int n) { if (n > 0) { Sicherung.profil(p).geld += n; p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 0.9f); } }

	static void tun(ServerPlayer p, int art, int b) {
		if (!nah(p)) return; UUID u = p.getUUID();
		switch (art) {
			case AUTOMAT -> {
				if (b < 1 || b > HOECHSTENS || !zahlen(p, b)) return; int[] r = { WALZE[Z.nextInt(WALZE.length)], WALZE[Z.nextInt(WALZE.length)], WALZE[Z.nextInt(WALZE.length)] };
				int n = r[0] == r[1] && r[1] == r[2] ? DREI[r[0]] * b : r[0] == r[1] || r[1] == r[2] ? (r[1] > 2 ? 3 : 1) * b : 0; Sicherung.profil(p).geld += n; senden(p, AUTOMAT, r[0], r[1], r[2], n);
			}
			case SETZEN -> {
				int feld = b & 63, e = b >> 6; Map<Integer, Integer> t = TISCH.computeIfAbsent(u, x -> new HashMap<>()); if (feld >= FELDER || e < 1 || e > HOECHSTENS || t.getOrDefault(feld, 0) + e > HOECHSTENS || !zahlen(p, e)) return; t.merge(feld, e, Integer::sum); tisch(p, -1, 0);
			}
			case RAEUMEN -> { Map<Integer, Integer> t = TISCH.remove(u); if (t != null) Sicherung.profil(p).geld += t.values().stream().mapToInt(x -> x).sum(); tisch(p, -1, 0); }
			case DREHEN -> { Map<Integer, Integer> t = TISCH.get(u); if (t == null || t.isEmpty()) return; int n = Z.nextInt(37), g = 0; for (var e : t.entrySet()) g += e.getValue() * zahlt(e.getKey(), n); Sicherung.profil(p).geld += g; TISCH.remove(u); tisch(p, n, g); }
			case KARTEN -> {
				Runde alt = RUNDEN.get(u); if (alt != null) { zeigen(p, alt, false, 0); return; } if (b < 1 || b > HOECHSTENS || !zahlen(p, b)) return; Runde r = new Runde(); r.einsatz = b; for (int i = 0; i < 52; i++) r.stapel.add(i); java.util.Collections.shuffle(r.stapel, Z);
				for (int i = 0; i < 2; i++) { r.ich.add(r.stapel.removeLast()); r.bank.add(r.stapel.removeLast()); } RUNDEN.put(u, r); if (punkte(r.ich) == 21) fertig(p, r); else zeigen(p, r, false, 0);
			}
			case KARTE -> { Runde r = RUNDEN.get(u); if (r == null) return; r.ich.add(r.stapel.removeLast()); if (punkte(r.ich) >= 21) fertig(p, r); else zeigen(p, r, false, 0); }
			case DOPPELT -> { Runde r = RUNDEN.get(u); if (r == null || r.ich.size() != 2 || !zahlen(p, r.einsatz)) return; r.einsatz *= 2; r.ich.add(r.stapel.removeLast()); fertig(p, r); }
			case HALTEN -> { Runde r = RUNDEN.get(u); if (r != null) fertig(p, r); }
			default -> { }
		}
	}
	private static void tisch(ServerPlayer p, int zahl, int gewinn) { Map<Integer, Integer> t = TISCH.getOrDefault(p.getUUID(), Map.of()); int[] w = new int[2 + FELDER]; w[0] = zahl; w[1] = gewinn; t.forEach((f, e) -> w[2 + f] = e); senden(p, DREHEN, w); }
	private static void fertig(ServerPlayer p, Runde r) {
		RUNDEN.remove(p.getUUID()); int ich = punkte(r.ich); boolean schwarz = ich == 21 && r.ich.size() == 2; if (ich <= 21 && !schwarz) while (punkte(r.bank) < 17) r.bank.add(r.stapel.removeLast()); int bank = punkte(r.bank); boolean bs = bank == 21 && r.bank.size() == 2;
		int g = ich > 21 ? 0 : schwarz ? bs ? r.einsatz : r.einsatz * 5 / 2 : bs ? 0 : bank > 21 || ich > bank ? r.einsatz * 2 : ich == bank ? r.einsatz : 0; gewinn(p, g); zeigen(p, r, true, g);
	}
	/** Werte: vorbei, Einsatz, Gewinn, Zahl eigener Karten, eigene Karten, Karten der Bank; -1 = verdeckt. */
	private static void zeigen(ServerPlayer p, Runde r, boolean vorbei, int gewinn) { List<Integer> l = new ArrayList<>(List.of(vorbei ? 1 : 0, r.einsatz, gewinn, r.ich.size())); l.addAll(r.ich); if (vorbei) l.addAll(r.bank); else { l.add(r.bank.get(0)); l.add(-1); } senden(p, KARTEN, l.stream().mapToInt(x -> x).toArray()); }
	/** Wer geht, bekommt seine offenen Einsätze zurück. */
	static void verlassen(ServerPlayer p) { Map<Integer, Integer> t = TISCH.remove(p.getUUID()); Runde r = RUNDEN.remove(p.getUUID()); int n = (t == null ? 0 : t.values().stream().mapToInt(x -> x).sum()) + (r == null ? 0 : r.einsatz); if (n > 0) { Sicherung.profil(p).geld += n; Sicherung.von(p.server).setDirty(); } }
	private Casino() { }
}
