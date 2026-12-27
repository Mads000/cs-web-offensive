package de.clutch;

import com.google.gson.Gson;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Die fertige Stadt: Blöcke je Chunk und alle Plätze, erzeugt von werkzeug/welt.py. */
public final class Stadt {
	/** Erhöhen, wenn sich die Stadt ändert: dann wird die gespeicherte Welt beim Start neu aufgebaut. */
	public static final int FASSUNG = 7;

	public record Eingang(String name, String info, int[] ort, float yaw) { }
	public record Plan(String id, String art, boolean nacht, List<Eingang> eingaenge, int[] sammeln, List<String> raeume, List<String> ruhig, int taeter, int geduld, int sollzeit, Map<String, List<int[]>> plaetze, int[] mitte) { }
	public record Zentrale(double[] start, double[] mission, List<double[]> skins, List<int[]> waffen, int[] kammer, int[] tuer) { }
	public record Ort(String name, int x, int z) { }
	/** Verkäufer hinter seiner Theke; art 0 Café, 1 Imbiss, 2 Kiosk, 3 Ausrüster. */
	public record Laden(double x, double z, float yaw, int art) { }
	/** Straße zwischen zwei Kreuzungen, Punkte in Zehntelblöcken. */
	public record Strasse(String a, String b, List<int[]> p) { }
	/** Haus, in dem sich jemand versteckt; Türen sind Öffnungen von zwei mal zwei Blöcken, f zeigt nach innen. */
	public record Tuer(int x, int z, boolean quer, String f) { }
	public record Versteck(String karte, int[] kasten, List<Tuer> tueren, List<int[]> plaetze) { }
	/** Plätze: x, Höhe über Y0, z und bei Figuren Blickrichtung, dahinter eine Art. kasten: x0, z0, x1, z1, unten, oben. */
	public record Wohnung(String name, int preis, int[] kasten, int[] tuer, int yaw, int[] schild, int[] tisch, int[] bett, List<int[]> wand, List<int[]> pokale, int[] garage, String innen, String boden) { }
	public record Casino(List<int[]> automaten, List<int[]> roulette, List<int[]> karten, List<int[]> personal, List<int[]> gaeste, int[] bar, int[] tuer) { }
	public record Club(List<double[]> personal, List<int[]> gaeste, List<int[]> tanz, List<int[]> buehne, List<double[]> pool, int[] dj, int[] pult, int[] bar, int[] vip, int[] tuer) { }
	public record Juwelier(int[] tuer, boolean quer, String facing, List<int[]> vitrinen, int[] tresor, int[] alarm, List<int[]> wachen, int[] verkauf, int[] vor, int[] kasten) { }
	/** Viertel im Gebietskampf mit Fahne und freien Bauplätzen. */
	public record Viertel(String id, String name, int[] posten, List<int[]> klein, List<int[]> gross) { }
	/** U-Bahn: Haltestellen mit Bahnsteig von x0 bis x1, Betriebsraum und Treppen nach oben; Höhen über Y0. */
	public record Halt(String k, String name, int farbe, int x0, int x1, int mitte, int[] raum, List<int[]> aus) { }
	public record Bahnlinie(List<Halt> stationen, int von, int bis, int gleis, int steig, double mitte, int kante) { }
	/** Hochbahn: Höhe des Wagenbodens über Y0, Punkte der Strecke und Halte (s = Weg entlang der Strecke, x und z auf dem Bahnsteig). */
	public record Steig(String name, double s, double x, double z) { }
	public record Hochstrecke(double y, List<double[]> p, List<Steig> halte) { }
	/** SWAT-Station: Ankunft, Lagetisch, Waffenkammer, Spinde, Fahrzeuge (x, z, Blickrichtung) und Leute (x, y, z, Blickrichtung, Art). */
	public record Station(double[] start, int[] tisch, int[] kammer, int[] spinde, List<double[]> wagen, List<double[]> leute, int[] tuer, double[] landeplatz) { }
	/** Bildschirm oder Plakat von CLUTCH TV: Mitte, Seite, Breite, Höhe und Programm. */
	public record Schirm(double x, double y, double z, String f, float b, float h, int art) { }
	/** Drehort in der Stadt mit seinen Leuten (x, y, z, Blickrichtung, Art) und Fans vor dem Sender. */
	public record Alles(int[] groesse, int y0, int tief, Bahnlinie bahn, List<Plan> missionen, Zentrale zentrale, List<int[]> gehweg, List<Ort> orte, List<Laden> laeden, List<double[]> baenke, List<int[]> klappen, List<Strasse> strassen, List<double[]> autos, List<Versteck> verstecke, List<Wohnung> wohnungen, Casino casino, Club club, Juwelier juwelier, List<Viertel> viertel, Hochstrecke hochbahn, Station station, List<Schirm> schirme, List<double[]> drehorte) { }
	public static final Alles A = lesen();
	public static final int SX = A.groesse[0], SY = A.groesse[1], SZ = A.groesse[2], Y0 = A.y0; /** Unterste Schicht, unter der Stadt liegt die U-Bahn. */ public static final int UNTEN = A.y0 - A.tief;

	private static int cx, cz; private static BlockState[] palette; private static byte[][] teile;

	public static InputStream datei(String n) { return Stadt.class.getResourceAsStream("/karten/" + n); }
	private static Alles lesen() {
		try (InputStreamReader r = new InputStreamReader(datei("stadt.json"), StandardCharsets.UTF_8)) { return new Gson().fromJson(r, Alles.class); }
		catch (IOException e) { throw new IllegalStateException("Stadtplan fehlt", e); }
	}
	private static synchronized void laden() {
		if (teile != null) return;
		try (DataInputStream d = new DataInputStream(new java.io.BufferedInputStream(datei("stadt.blk"), 1 << 16))) {
			cx = d.readInt(); cz = d.readInt(); d.readInt(); d.readInt(); BlockState[] pal = new BlockState[d.readInt()];
			for (int i = 0; i < pal.length; i++) {
				String b = d.readUTF();
				try { pal[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), b, false).blockState(); }
				catch (CommandSyntaxException e) { Clutch.LOG.error("Unbekannter Block {}: {}", b, e.getMessage()); pal[i] = Blocks.AIR.defaultBlockState(); }
			}
			int[] l = new int[cx * cz]; for (int i = 0; i < l.length; i++) l[i] = d.readInt();
			byte[][] t = new byte[l.length][]; for (int i = 0; i < l.length; i++) t[i] = d.readNBytes(l[i]);
			palette = pal; teile = t;
		} catch (IOException e) { throw new IllegalStateException("Stadt ist beschädigt", e); }
	}
	public static BlockState[] palette() { laden(); return palette; }
	/** Blocknummern eines Chunks in der Reihenfolge y, z, x; null außerhalb der Stadt. */
	public static short[] chunk(int x, int z) {
		laden(); if (x < 0 || z < 0 || x >= cx || z >= cz) return null;
		byte[] roh = new byte[SY * 512]; Inflater i = new Inflater(); i.setInput(teile[z * cx + x]);
		try { int n = 0; while (n < roh.length && !i.finished()) n += i.inflate(roh, n, roh.length - n); } catch (DataFormatException e) { throw new IllegalStateException("Stadt ist beschädigt", e); } finally { i.end(); }
		short[] r = new short[SY * 256]; ByteBuffer.wrap(roh).order(ByteOrder.BIG_ENDIAN).asShortBuffer().get(r); return r;
	}

	private static final java.util.LinkedHashMap<Long, short[]> GEMERKT = new java.util.LinkedHashMap<>();
	/** Der Block, wie ihn die Stadt an dieser Stelle vorsieht. */
	static synchronized BlockState urzustand(BlockPos p) {
		int y = p.getY() - UNTEN; if (y < 0 || y >= SY) return Blocks.AIR.defaultBlockState(); int x = p.getX() >> 4, z = p.getZ() >> 4; long k = net.minecraft.world.level.ChunkPos.asLong(x, z);
		short[] c = GEMERKT.get(k); if (c == null) { c = chunk(x, z); if (c == null) return Blocks.AIR.defaultBlockState(); if (GEMERKT.size() > 40) GEMERKT.remove(GEMERKT.keySet().iterator().next()); GEMERKT.put(k, c); }
		return palette()[c[y << 8 | (p.getZ() & 15) << 4 | p.getX() & 15] & 0xFFFF];
	}

	/** Ist das die Clutch-Stadt (und nicht irgendeine andere Minecraft-Welt)? */
	public static boolean ist(Level l) { return l != null && l.dimensionTypeRegistration().is(Clutch.WELTART); }
	static BlockPos platz(int[] o) { return new BlockPos(o[0], o[1] + Y0, o[2]); }
	static Vec3 punkt(double[] o) { return new Vec3(o[0], o[1] + Y0, o[2]); }
	private Stadt() { }
}
