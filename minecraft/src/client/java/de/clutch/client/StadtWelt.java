package de.clutch.client;

import de.clutch.Clutch;
import de.clutch.Stadt;
import de.clutch.StadtGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Die eine Welt, in der Clutch spielt: beim ersten Start angelegt, danach wieder geöffnet. */
public final class StadtWelt {
	public static final String ORDNER = "clutch-stadt";

	static void starten(Screen von) {
		Minecraft mc = Minecraft.getInstance(); Licht.vorladen(); Path w = mc.getLevelSource().getBaseDir().resolve(ORDNER), f = w.resolve("clutch-fassung.txt");
		try {
			if (Files.exists(w.resolve("level.dat"))) {
				String alt = Files.exists(f) ? Files.readString(f).trim() : "";
				if (!alt.equals("" + Stadt.FASSUNG)) { for (String o : List.of("region", "entities", "poi")) leeren(w.resolve(o)); Files.writeString(f, "" + Stadt.FASSUNG); }   // nur die Bauten, Spielstände bleiben
				mc.createWorldOpenFlows().openWorld(ORDNER, () -> mc.setScreen(von)); return;
			}
			Files.createDirectories(w); Files.writeString(f, "" + Stadt.FASSUNG);
		} catch (IOException e) { Clutch.LOG.error("Clutch-Welt lässt sich nicht vorbereiten", e); }
		mc.createWorldOpenFlows().createFreshLevel(ORDNER, new LevelSettings("Clutch", GameType.ADVENTURE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false),
			r -> new WorldDimensions(Map.of(LevelStem.OVERWORLD, new LevelStem(r.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(Clutch.WELTART), new StadtGenerator(new FixedBiomeSource(r.registryOrThrow(Registries.BIOME).getHolderOrThrow(Clutch.BIOM)))))), von);
	}
	private static void leeren(Path o) throws IOException {
		if (!Files.isDirectory(o)) return;
		try (Stream<Path> s = Files.walk(o)) { for (Path p : s.sorted(Comparator.reverseOrder()).toList()) Files.delete(p); }
	}
	private StadtWelt() { }
}
