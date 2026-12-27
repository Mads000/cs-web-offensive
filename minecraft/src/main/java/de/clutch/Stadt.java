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
	public static final int FASSUNG = 4;

	public record Eingang(String name, String info, int[] ort, float yaw) { }
	public record Plan(String id, String art, boolean nacht, List<Eingang> eingaenge, int[] sammeln, List<String> raeume, List<String> ruhig, int taeter, int geduld, int sollzeit, Map<String, List<int[]>> plaetze, int[] mitte) { }
	public record Zentrale(double[] start, double[] mission, List<double[]> skins, List<int[]> waffen, int[] kammer, int[] tuer) { }
	public record Ort(String name, int x, int z) { }
	/** Verkäufer hinter seiner Theke; art 0 Café, 1 Imbiss, 2 Kiosk, 3 Ausrüster. */
	public record Laden(double x, double z, float yaw, int art) { }
	/** Straße zwischen zwei Kreuzungen, Punkte in Zehntelblöcken. */
	public record Strasse(String a, String b, List<int[]> p) { }
	public record Alles(int[] groesse, int y0, List<Plan> missionen, Zentrale zentrale, List<int[]> gehweg, List<Ort> orte, List<Laden> laeden, List<double[]> baenke, List<int[]> klappen, List<Strasse> strassen, List<double[]> autos) { }
	public static final Alles A = lesen();
	public static final int SX = A.groesse[0], SY = A.groesse[1], SZ = A.groesse[2], Y0 = A.y0;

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
		int y = p.getY() - Y0; if (y < 0 || y >= SY) return Blocks.AIR.defaultBlockState(); int x = p.getX() >> 4, z = p.getZ() >> 4; long k = net.minecraft.world.level.ChunkPos.asLong(x, z);
		short[] c = GEMERKT.get(k); if (c == null) { c = chunk(x, z); if (c == null) return Blocks.AIR.defaultBlockState(); if (GEMERKT.size() > 40) GEMERKT.remove(GEMERKT.keySet().iterator().next()); GEMERKT.put(k, c); }
		return palette()[c[y << 8 | (p.getZ() & 15) << 4 | p.getX() & 15] & 0xFFFF];
	}

	/** Ist das die Clutch-Stadt (und nicht irgendeine andere Minecraft-Welt)? */
	public static boolean ist(Level l) { return l != null && l.dimensionTypeRegistration().is(Clutch.WELTART); }
	static BlockPos platz(int[] o) { return new BlockPos(o[0], o[1] + Y0, o[2]); }
	static Vec3 punkt(double[] o) { return new Vec3(o[0], o[1] + Y0, o[2]); }
	private Stadt() { }
}
