package de.clutch;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Eigene Wohnungen: kaufen, Möbel aufstellen und wieder abbauen, Wände und Böden ändern. */
public final class Wohnung {
	/** Teil eines Möbels: nach rechts, nach oben, nach hinten vom Platz aus, an den man es stellt. */
	public record Zelle(String block, int rechts, int hoch, int hinten) { }
	/** gruppe 0 Sitzen, 1 Schlafen, 2 Tische, 3 Schränke, 4 Licht, 5 Deko, 6 Spaß. */
	public record Stueck(String name, int gruppe, int preis, List<Zelle> zellen) {
		static Stueck eins(String n, int g, int p) { return new Stueck(n, g, p, List.of(new Zelle(n, 0, 0, 0))); }
		static Stueck hoch(String n, int g, int p, String a, String b) { return new Stueck(n, g, p, List.of(new Zelle(a, 0, 0, 0), new Zelle(b, 0, 1, 0))); }
	}
	public static final int GRUPPEN = 7, KAUFEN = 0, STELLEN = 1, ABBAUEN = 2, WAND = 3, BODEN = 4;
	public static final List<Stueck> KATALOG = katalog();
	public static final String[] WAENDE = { "white_terracotta", "calcite", "smooth_quartz", "light_gray_concrete", "gray_concrete", "cyan_terracotta", "blue_terracotta", "green_terracotta", "yellow_terracotta", "orange_terracotta", "red_terracotta", "pink_terracotta", "bricks", "stripped_oak_wood", "stripped_dark_oak_wood", "polished_blackstone" };
	public static final String[] BOEDEN = { "oak_planks", "spruce_planks", "birch_planks", "dark_oak_planks", "cherry_planks", "smooth_stone", "polished_andesite", "polished_diorite", "white_concrete", "gray_wool", "red_wool", "blue_wool" };
	public static final int MALEN = 40;

	private static List<Stueck> katalog() {
		List<Stueck> l = new ArrayList<>();
		for (String f : new String[] { "rot", "blau", "petrol", "senf", "grau", "leder" }) { l.add(new Stueck("sofa_" + f, 0, 60, List.of(new Zelle("sofa_links_" + f, 1, 0, 0), new Zelle("sofa_mitte_" + f, 0, 0, 0), new Zelle("sofa_rechts_" + f, -1, 0, 0)))); l.add(Stueck.eins("sessel_" + f, 0, 25)); }
		for (String f : new String[] { "stuhl_holz", "stuhl_dunkel", "stuhl_hell", "buerostuhl", "hocker", "bank_holz" }) l.add(Stueck.eins(f, 0, 12));
		for (String f : new String[] { "rot", "blau", "gruen", "grau", "rosa", "senf" }) l.add(new Stueck("bett_" + f, 1, 50, List.of(new Zelle("bett_kopf_" + f, 0, 0, 1), new Zelle("bett_fuss_" + f, 0, 0, 0)))); l.add(Stueck.eins("nachttisch", 1, 15));
		for (String f : new String[] { "tisch_holz", "tisch_dunkel", "tisch_hell", "couchtisch_holz", "couchtisch_dunkel", "couchtisch_hell", "schreibtisch", "lagetisch", "werkbank" }) l.add(Stueck.eins(f, 2, 18));
		l.add(Stueck.eins("kommode", 3, 25)); l.add(Stueck.hoch("schrank_holz", 3, 40, "schrank_unten_holz", "schrank_oben_holz")); l.add(Stueck.hoch("schrank_weiss", 3, 40, "schrank_unten_weiss", "schrank_oben_weiss")); l.add(Stueck.hoch("regal_buecher", 3, 35, "regal_buecher", "regal_buecher")); l.add(Stueck.hoch("regal_akten", 3, 35, "regal_akten", "regal_akten"));
		for (String f : new String[] { "kleiderstange", "tresor", "vitrine", "kiste_metall", "tvbank" }) l.add(Stueck.eins(f, 3, 30));
		l.add(Stueck.hoch("stehlampe", 4, 20, "stehlampe_unten", "stehlampe_oben")); for (String f : new String[] { "tischlampe", "deckenlampe", "deckenlampe_kalt", "haengelampe", "wandlampe" }) l.add(Stueck.eins(f, 4, 12));
		for (String f : new String[] { "pflanze_gross", "pflanze_busch", "pflanze_klein", "teppich_rot", "teppich_blau", "teppich_grau", "bild_0", "bild_1", "bild_2", "bild_3", "spiegel", "pinnwand", "lagekarte", "obstschale", "kaffeemaschine", "pokal", "heizung", "schwimmreif", "wasserball" }) l.add(Stueck.eins(f, 5, 10));
		for (String f : new String[] { "fernseher", "monitor", "laptop", "klavier", "billard", "kamerawand", "server_rack", "mischpult", "boxe", "discokugel" }) l.add(Stueck.eins(f, 6, 70)); l.add(Stueck.hoch("spielautomat", 6, 120, "spielautomat_unten", "spielautomat_oben"));
		return List.copyOf(l);
	}
	public static BlockState zustand(String block, Direction d) { return BuiltInRegistries.BLOCK.get(Clutch.id(block)).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d); }
	/** Lage einer Zelle, wenn das Möbel in Richtung d schaut. */
	public static BlockPos zelle(BlockPos o, Zelle z, Direction d) { return o.relative(d.getCounterClockWise(), z.rechts).above(z.hoch).relative(d.getOpposite(), z.hinten); }
	/** Wohnung an dieser Stelle oder -1. */
	public static int in(double x, double y, double z) { for (int i = 0; i < Stadt.A.wohnungen().size(); i++) { int[] k = Stadt.A.wohnungen().get(i).kasten(); if (x > k[0] && x < k[2] + 1 && z > k[1] && z < k[3] + 1 && y >= k[4] + Stadt.Y0 && y <= k[5] + Stadt.Y0) return i; } return -1; }
	public static boolean eigen(int[] mehr, int nr) { return nr >= 0 && (mehr[Netz.WOHNUNG] >> nr & 1) != 0; }
	public static int packen(BlockPos p) { return p.getX() << 18 | p.getZ() << 8 | p.getY() - Stadt.Y0; }
	public static BlockPos lesen(int a) { return new BlockPos(a >> 18 & 1023, (a & 255) + Stadt.Y0, a >> 8 & 1023); }

	private static boolean zahlen(ServerPlayer p, Sicherung.Profil f, int preis) { if (f.geld < preis) { Mission.sagen(p, "clutch.zuteuer", ChatFormatting.RED); return false; } f.geld -= preis; return true; }
	static void tun(ServerPlayer p, int a, int b) {
		int was = b & 7, wert = b >> 3; Sicherung.Profil f = Sicherung.profil(p); if (Mission.im(p)) return; ServerLevel w = p.serverLevel();
		if (was == KAUFEN) {
			if (a < 0 || a >= Stadt.A.wohnungen().size() || eigen(f.mehr, a)) return; Stadt.Wohnung o = Stadt.A.wohnungen().get(a); if (!zahlen(p, f, o.preis())) return; f.mehr[Netz.WOHNUNG] |= 1 << a; schild(w, a, true); Sicherung.melden(p);
			p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1); Mission.sagen(p, "clutch.wohnung.gekauft", ChatFormatting.GREEN); return;
		}
		int nr = in(p.getX(), p.getY(), p.getZ()); if (!eigen(f.mehr, nr)) return; BlockPos o = lesen(a);
		switch (was) {
			case STELLEN -> {
				int k = wert >> 2; Direction d = Direction.from2DDataValue(wert & 3); if (k < 0 || k >= KATALOG.size() || p.distanceToSqr(o.getCenter()) > 100 || f.moebel.size() > 1500) return; Stueck s = KATALOG.get(k);
				for (Zelle z : s.zellen) { BlockPos q = zelle(o, z, d); if (in(q.getX() + 0.5, q.getY() + 0.1, q.getZ() + 0.5) != nr || !w.isEmptyBlock(q) || !w.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(q)).isEmpty() && s.gruppe != 5) return; }
				if (!zahlen(p, f, s.preis)) return; f.moebel.add(a); f.moebel.add(wert); setzen(w, a, wert, true); w.playSound(null, o, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.8f, 1);
			}
			case ABBAUEN -> {
				for (int i = 0; i < f.moebel.size(); i += 2) { int q = f.moebel.getInt(i), v = f.moebel.getInt(i + 1); Stueck s = KATALOG.get(v >> 2); Direction d = Direction.from2DDataValue(v & 3); if (s.zellen.stream().noneMatch(z -> zelle(lesen(q), z, d).equals(o))) continue; setzen(w, q, v, false); f.moebel.removeInt(i); f.moebel.removeInt(i); f.geld += s.preis / 2; w.playSound(null, o, SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.8f, 1); break; }
			}
			case WAND, BODEN -> { String[] l = was == WAND ? WAENDE : BOEDEN; if (wert < 0 || wert >= l.length || farbe(f, nr, was) == wert + 1 || !zahlen(p, f, MALEN)) return; f.mehr[Netz.FARBEN + nr] = was == WAND ? f.mehr[Netz.FARBEN + nr] & ~255 | wert + 1 : f.mehr[Netz.FARBEN + nr] & 255 | wert + 1 << 8; malen(w, nr, f); w.playSound(null, p.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.6f, 1.2f); }
			default -> { return; }
		}
		Sicherung.melden(p);
	}
	private static int farbe(Sicherung.Profil f, int nr, int was) { return was == WAND ? f.mehr[Netz.FARBEN + nr] & 255 : f.mehr[Netz.FARBEN + nr] >> 8 & 255; }
	private static void setzen(ServerLevel w, int a, int v, boolean ja) { Stueck s = KATALOG.get(v >> 2); Direction d = Direction.from2DDataValue(v & 3); for (Zelle z : s.zellen) { BlockPos q = zelle(lesen(a), z, d); w.setBlock(q, ja ? zustand(z.block, d) : Stadt.urzustand(q), 2 | 16); } }
	/** Streicht alle Innenwände oder legt den Boden neu; nur dort, wo die Stadt dieses Material vorsieht. */
	private static void malen(ServerLevel w, int nr, Sicherung.Profil f) {
		Stadt.Wohnung o = Stadt.A.wohnungen().get(nr); int[] k = o.kasten(); int wand = farbe(f, nr, WAND), boden = farbe(f, nr, BODEN);
		for (int x = k[0]; x <= k[2]; x++) for (int z = k[1]; z <= k[3]; z++) for (int y = k[4]; y <= k[5]; y++) {
			BlockPos p = new BlockPos(x, y + Stadt.Y0, z); Block u = Stadt.urzustand(p).getBlock(); String n = BuiltInRegistries.BLOCK.getKey(u).getPath();
			if (wand > 0 && y > k[4] && n.equals(o.innen())) w.setBlock(p, BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(WAENDE[wand - 1])).defaultBlockState(), 2 | 16); else if (boden > 0 && y == k[4] && n.equals(o.boden())) w.setBlock(p, BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(BOEDEN[boden - 1])).defaultBlockState(), 2 | 16);
		}
	}
	private static void schild(ServerLevel w, int nr, boolean weg) { BlockPos s = Stadt.platz(Stadt.A.wohnungen().get(nr).schild()); w.setBlock(s, weg ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : Stadt.urzustand(s), 2); }
	/** Nach einem Neubau der Stadt alles wieder einräumen. */
	static void herstellen(ServerPlayer p) {
		Sicherung.Profil f = Sicherung.profil(p); ServerLevel w = p.serverLevel(); for (int i = 0; i < Stadt.A.wohnungen().size(); i++) if (eigen(f.mehr, i)) { schild(w, i, true); malen(w, i, f); }
		for (int i = 0; i + 1 < f.moebel.size(); i += 2) if (f.moebel.getInt(i + 1) >> 2 < KATALOG.size()) setzen(w, f.moebel.getInt(i), f.moebel.getInt(i + 1), true);
	}
	private Wohnung() { }
}
