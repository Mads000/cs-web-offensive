package de.clutch;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Gebietskampf: Viertel einnehmen, halten, ausbauen und an die Stadt anbauen. */
public final class Gebiet {
	private record Bauplan(int g, int h, List<String> pal, int[] b) { }
	/** Kleine Bauten 1 bis 4, große 1 bis 3; Preis und Ertrag je Minute. */
	public static final String[] KLEIN = { "turm", "werkstatt", "laden", "mauer" }, GROSS = { "haus1", "haus2", "turmhaus" };
	public static final int[] PREIS_K = { 250, 300, 220, 120 }, PREIS_G = { 500, 500, 1100 }, ERTRAG_K = { 0, 3, 5, 0 }, ERTRAG_G = { 6, 6, 14 };
	public static final int GRUND = 4;
	private static Map<String, Bauplan> plaene; private static int bedroht = -1, frist;

	public static boolean eigen(int[] mehr, int v) { return (mehr[Netz.VIERTEL] >> v & 1) != 0; }
	/** Was auf einem Bauplatz steht: 0 nichts, sonst Nummer des Baus; Plätze 0 bis 2 klein, 3 und 4 groß. */
	public static int bau(int[] mehr, int v, int platz) { return mehr[Netz.AUSBAU + v] >> platz * 3 & 7; }
	public static int ertrag(int[] mehr) { int n = 0; for (int v = 0; v < Stadt.A.viertel().size(); v++) if (eigen(mehr, v)) { n += GRUND; for (int i = 0; i < 5; i++) { int b = bau(mehr, v, i); if (b > 0) n += i < 3 ? ERTRAG_K[b - 1] : ERTRAG_G[b - 1]; } } return n; }
	private static int schutz(int[] mehr, int v) { int n = 0; for (int i = 0; i < 3; i++) { int b = bau(mehr, v, i); if (b == 1) n += 2; else if (b == 4) n++; } return n; }

	private static void gegner(Werk w, int ab, Stadt.Viertel v, int n, Random z, double min, double max, boolean zieht) { for (int i = 0; i < n; i++) { int[] o = Modi.draussen(z, v.posten()[0], v.posten()[2], min, max); if (o == null) continue; Werk.Teil t = Modi.gegner(w, ab, o, z, !zieht && i % 3 != 0); if (zieht) t.zeit = 1; } }
	static void angreifen(ServerPlayer p, int nr) {
		Sicherung.Profil f = Sicherung.profil(p); if (eigen(f.mehr, nr)) { if (bedroht == nr) verteidigen(p); return; }
		Stadt.Viertel v = Stadt.A.viertel().get(nr); Random z = new Random(); Werk w = Modi.neu("gebiet", p); w.lohn = 150; w.schritte.addAll(List.of("clutch.gebiet.s1", "clutch.gebiet.s2")); int stark = 7 + Integer.bitCount(f.mehr[Netz.VIERTEL]) / 2;
		int[] o = v.posten(); Modi.teil(w, 1, Werk.FUNK, o).sagt("clutch.funk.zentrale", w.seite == 1 ? "clutch.gebiet.funk.b" : "clutch.gebiet.funk.s"); gegner(w, 1, v, stark, z, 5, 32, false);
		Modi.teil(w, 2, Werk.HALTEN, new int[] { o[0], o[1], o[2] + 2 }).zeit = 35; gegner(w, 2, v, 5, z, 32, 55, true); 
		for (int i = 0; i < 4; i++) { int[] q = Modi.draussen(z, o[0], o[2], 7, 26); if (q != null) Modi.faesser(w, 1, q, z); } Auftrag a = Auftrag.starten(p, w); if (a == null) return; a.schwer = 2;
		a.danach = x -> { f.mehr[Netz.VIERTEL] |= 1 << nr; f.mehr[Netz.RUF] += 15; Sicherung.melden(p); fahne(p.serverLevel(), nr, f.mehr); p.sendSystemMessage(Component.translatable("clutch.gebiet.unser", v.name()).withStyle(ChatFormatting.GREEN)); };
	}
	private static void verteidigen(ServerPlayer p) {
		int nr = bedroht; bedroht = -1; if (nr < 0) return; Sicherung.Profil f = Sicherung.profil(p); Stadt.Viertel v = Stadt.A.viertel().get(nr); Random z = new Random(); Werk w = Modi.neu("abwehr", p); w.lohn = 120; w.schritte.add("clutch.gebiet.s2"); w.frist = 200; int[] o = v.posten(); int s = schutz(f.mehr, nr); w.team = Math.min(3, 2 + s / 2);
		Modi.teil(w, 1, Werk.HALTEN, new int[] { o[0], o[1], o[2] + 2 }).zeit = Math.max(20, 45 - s * 6); gegner(w, 1, v, Math.max(4, 9 - s), z, 26, 55, true);
		Auftrag a = Auftrag.starten(p, w); if (a == null) return; a.schwer = 1; a.danach = x -> { f.mehr[Netz.RUF] += 8; Sicherung.melden(p); }; a.daneben = () -> verlieren(p, nr);
	}
	private static void verlieren(ServerPlayer p, int nr) { Sicherung.Profil f = Sicherung.profil(p); f.mehr[Netz.VIERTEL] &= ~(1 << nr); Sicherung.melden(p); fahne(p.serverLevel(), nr, f.mehr); p.sendSystemMessage(Component.translatable("clutch.gebiet.weg", Stadt.A.viertel().get(nr).name()).withStyle(ChatFormatting.RED)); }

	/** Einmal je Sekunde für einen Spieler: Einnahmen jede Minute, ab und zu ein Angriff. */
	static void takt(ServerPlayer p, int sekunde) {
		Sicherung.Profil f = Sicherung.profil(p); int n = Integer.bitCount(f.mehr[Netz.VIERTEL]); if (n == 0) { bedroht = -1; return; }
		if (sekunde % 60 == 0) { int e = ertrag(f.mehr); f.geld += e; Sicherung.melden(p); p.displayClientMessage(Component.translatable("clutch.gebiet.geld", e).withStyle(ChatFormatting.GOLD), true); }
		if (bedroht >= 0) {
			int[] o = Stadt.A.viertel().get(bedroht).posten(); if (Math.hypot(p.getX() - o[0], p.getZ() - o[2]) < 40 && !Mission.im(p) && !p.isPassenger()) { verteidigen(p); return; }
			if (!Mission.im(p) && --frist <= 0) { int v = bedroht; bedroht = -1; if (p.getRandom().nextInt(6) < 1 + schutz(f.mehr, v)) p.sendSystemMessage(Component.translatable("clutch.gebiet.gehalten", Stadt.A.viertel().get(v).name()).withStyle(ChatFormatting.GREEN)); else verlieren(p, v); } return;
		}
		if (sekunde % 60 == 30 && !Mission.im(p) && p.getRandom().nextInt(14) == 0) bedrohen(p, -1);
	}
	static void bedrohen(ServerPlayer p, int nr) {
		Sicherung.Profil f = Sicherung.profil(p); if (f.mehr[Netz.VIERTEL] == 0) return; int v = nr; while (v < 0 || !eigen(f.mehr, v)) v = p.getRandom().nextInt(Stadt.A.viertel().size());
		bedroht = v; frist = 210; Stadt.Viertel a = Stadt.A.viertel().get(v); Auftrag.funk(p, "clutch.funk.zentrale", "clutch.gebiet.angriff"); p.sendSystemMessage(Component.translatable("clutch.gebiet.alarm", a.name()).withStyle(ChatFormatting.RED)); net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Netz.Punkt(a.posten()[0], a.posten()[2]));
	}
	static void leeren() { bedroht = -1; }

	// ── Bauen ──
	/** nr = Viertel · 64 + Platz · 8 + Bau; Bau 0 reißt ab. */
	static void bauen(ServerPlayer p, int nr) {
		int v = nr >> 6, platz = nr >> 3 & 7, was = nr & 7; if (v < 0 || v >= Stadt.A.viertel().size() || platz > 4 || was > (platz < 3 ? 4 : 3) || !frei(v, platz)) return; Sicherung.Profil f = Sicherung.profil(p); if (!eigen(f.mehr, v) || Mission.im(p)) return;
		int alt = bau(f.mehr, v, platz); if (alt == was || was > 0 && alt > 0) return; int preis = was == 0 ? -(platz < 3 ? PREIS_K : PREIS_G)[alt - 1] / 2 : (platz < 3 ? PREIS_K : PREIS_G)[was - 1]; if (f.geld < preis) { Mission.sagen(p, "clutch.zuteuer", ChatFormatting.RED); return; }
		f.geld -= preis; f.mehr[Netz.AUSBAU + v] = f.mehr[Netz.AUSBAU + v] & ~(7 << platz * 3) | was << platz * 3; stellen(p.serverLevel(), v, platz, was); Sicherung.melden(p); p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.4f, 1.3f);
	}
	private static boolean frei(int v, int platz) { Stadt.Viertel a = Stadt.A.viertel().get(v); return platz < 3 ? platz < a.klein().size() : platz - 3 < a.gross().size(); }
	private static void stellen(ServerLevel w, int v, int platz, int was) {
		if (plaene == null) try (InputStreamReader r = new InputStreamReader(Stadt.datei("plaene.json"), StandardCharsets.UTF_8)) { plaene = new Gson().fromJson(r, new TypeToken<Map<String, Bauplan>>() { }.getType()); } catch (IOException e) { throw new IllegalStateException("Baupläne fehlen", e); }
		Stadt.Viertel a = Stadt.A.viertel().get(v); int[] o = platz < 3 ? a.klein().get(platz) : a.gross().get(platz - 3); int g = platz < 3 ? 11 : 15; BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(); int art = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
		if (was == 0) { for (int y = 0; y < 32; y++) for (int z = 0; z < g; z++) for (int x = 0; x < g; x++) { b.set(o[0] + x, Stadt.Y0 + 4 + y, o[1] + z); w.setBlock(b, Stadt.urzustand(b), art); } return; }
		Bauplan k = plaene.get((platz < 3 ? KLEIN : GROSS)[was - 1]); BlockState[] pal = k.pal.stream().map(s -> { BlockState z = Bauen.lesen(s); return z == null ? Blocks.AIR.defaultBlockState() : z; }).toArray(BlockState[]::new); int i = 0;
		for (int y = 0; y < k.h; y++) for (int z = 0; z < k.g; z++) for (int x = 0; x < k.g; x++) { b.set(o[0] + x, Stadt.Y0 + 4 + y, o[1] + z); w.setBlock(b, pal[k.b[i++]], art); }
	}
	/** Fahne am Posten: blau SWAT, rot Bande, weiß niemand. */
	private static void fahne(ServerLevel w, int v, int[] mehr) {
		int[] o = Stadt.A.viertel().get(v).posten(); Block f = !eigen(mehr, v) ? Blocks.WHITE_WOOL : mehr[Netz.SEITE_NR] == 1 ? Blocks.RED_WOOL : Blocks.BLUE_WOOL;
		for (int x = 1; x < 4; x++) for (int y = 5; y < 7; y++) w.setBlock(new BlockPos(o[0] + x, o[1] + Stadt.Y0 + y, o[2]), f.defaultBlockState(), 2);
	}
	/** Nach einem Neubau der Stadt alles wieder hinstellen, was dem Spieler gehört. */
	static void herstellen(ServerPlayer p) { Sicherung.Profil f = Sicherung.profil(p); for (int v = 0; v < Stadt.A.viertel().size(); v++) { for (int i = 0; i < 5; i++) { int b = bau(f.mehr, v, i); if (b > 0 && frei(v, i)) stellen(p.serverLevel(), v, i, b); } fahne(p.serverLevel(), v, f.mehr); } }
	private Gebiet() { }
}
