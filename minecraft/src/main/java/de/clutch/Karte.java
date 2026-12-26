package de.clutch;

import com.google.gson.Gson;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Die Altstadt: Blöcke und Plätze kommen fertig aus werkzeug/karte.py. */
public final class Karte {
	/** Erhöhen, wenn sich die Karte ändert: dann baut sich die Stadt in vorhandenen Welten neu. */
	static final int FASSUNG = 1;
	/** Höhe, auf der die unterste Schicht der Karte liegt. */
	static final int Y0 = 61;

	public record Eingang(String name, String info, int[] ort, float yaw) { }
	public record Plan(int[] groesse, List<Eingang> eingaenge, int[] sammeln, List<String> haeuser, List<String> ruhig, int taeter, Map<String, List<int[]>> plaetze) { }
	public static final Plan PLAN = lesen();

	private static InputStream datei(String n) { return Karte.class.getResourceAsStream("/karten/" + n); }
	private static Plan lesen() {
		try (InputStreamReader r = new InputStreamReader(datei("altstadt.json"), StandardCharsets.UTF_8)) { return new Gson().fromJson(r, Plan.class); }
		catch (IOException e) { throw new IllegalStateException("Karte fehlt", e); }
	}
	static BlockPos platz(int[] o) { return new BlockPos(o[0], o[1] + Y0, o[2]); }

	static ServerLevel welt(MinecraftServer s) { return s.getLevel(Clutch.STADT); }

	/** Baut die Stadt, wenn sie in dieser Welt noch fehlt oder veraltet ist. */
	static void bauen(MinecraftServer s, boolean neu) {
		Sicherung si = Sicherung.von(s); ServerLevel w = welt(s);
		if (!neu && si.fassung == FASSUNG) return;
		boolean leer = si.fassung == 0;
		try (DataInputStream d = new DataInputStream(new BufferedInputStream(new GZIPInputStream(datei("altstadt.blk.gz")), 1 << 16))) {
			int sx = d.readInt(), sy = d.readInt(), sz = d.readInt(); BlockState[] pal = new BlockState[d.readInt()];
			for (int i = 0; i < pal.length; i++) pal[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), d.readUTF(), false).blockState();
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) {
				BlockState b = pal[d.readUnsignedShort()];
				if (!leer || !b.isAir()) w.setBlock(p.set(x, y + Y0, z), b, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS, 0);
			}
		} catch (IOException | CommandSyntaxException e) { throw new IllegalStateException("Karte ist beschädigt", e); }
		si.fassung = FASSUNG; si.setDirty();
	}

	/** Hält die ganze Stadt geladen, damit Täter und Geiseln auch weit weg weiterlaufen. */
	static void halten(ServerLevel w, boolean an) {
		for (int x = 0; x <= PLAN.groesse[0] >> 4; x++) for (int z = 0; z <= PLAN.groesse[2] >> 4; z++) w.setChunkForced(x, z, an);
	}
	private Karte() { }
}
