package de.clutch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Bauplan eines Auftrags: eigene Missionen (je eine Datei in clutch/missionen) und die Nebenaufträge der Stadt haben denselben Aufbau. */
public final class Werk {
	public static final String TAETER = "taeter", BOSS = "boss", GEISEL = "geisel", PERSON = "person", BEWEIS = "beweis", KOFFER = "koffer", ATTRAPPE = "attrappe", ZIEL = "ziel", SCHEIBE = "scheibe", FUNK = "funk", FAHRZEUG = "fahrzeug", FLUCHT = "flucht", TUER = "tuer", HALTEN = "halten", BEUTE = "beute", GESUCHTER = "gesuchter", HELI = "heli", VERSTAERKUNG = "verstaerkung", FASS = "fass";
	/** Alles, was man im Editor setzen kann, in der Reihenfolge der Auswahl. */
	public static final List<String> ARTEN = List.of(TAETER, BOSS, GEISEL, PERSON, BEWEIS, KOFFER, ATTRAPPE, ZIEL, SCHEIBE, FUNK, FAHRZEUG, FLUCHT, TUER, HALTEN, BEUTE, GESUCHTER, HELI, VERSTAERKUNG, FASS);
	public static final int HOECHSTENS = 200, STEINE = 40000, SCHRITTE = 9;

	/** Ein Stück des Auftrags. ab = Schritt, in dem es erscheint; bei Personen ist text das, was sie sagen. */
	public static final class Teil {
		public int ab = 1; public String art = TAETER, name = "", text = ""; public double x, y, z; public float yaw; public int haut, waffe, zeit; public boolean wache;
		/** Erscheint erst, wenn jemand Alarm geschlagen hat. */
		public boolean alarm;
		public Teil() { }
		public Teil(String art, double x, double y, double z, float yaw) { this.art = art; this.x = x; this.y = y; this.z = z; this.yaw = yaw; }
		Teil in(int schritt) { ab = schritt; return this; }
		Teil sagt(String n, String t) { name = n; text = t; return this; }
	}
	/** Gebauter oder entfernter Block. */
	public record Stein(int x, int y, int z, String b) { }

	public String id = "", name = "", text = "", autor = ""; public int fassung = 1;
	/** Nebenauftrag: wird von einer Person in der Stadt vergeben, die Stadt lebt dabei weiter. */
	public boolean neben;
	/** So viele Kollegen kommen mit; seite 1 = Bande. */
	public int team, seite;
	/** 0 Nachmittag, 1 Abendrot, 2 Nacht, -1 wie es gerade ist. */
	public int uhr = -1, frist, lohn = 50;
	public double[] start, wagen; public Teil geber; public List<Teil> teile = new ArrayList<>(); public List<String> schritte = new ArrayList<>(); public List<Stein> steine = new ArrayList<>();
	/** Liegt als Datei im Spielordner und darf bearbeitet werden. */
	public transient boolean eigen;
	/** Nummer in den Folgen der Geschichte, sonst -1. */
	public transient int folge = -1;

	private static final Gson G = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	public static Path ordner() { return FabricLoader.getInstance().getGameDir().resolve("clutch").resolve("missionen"); }
	public static List<Werk> stadt() { return mitgeliefert("auftraege.json"); }
	private static List<Werk> folgen;
	/** Folgen und Zugaben, die über Bauplan statt über einen Einsatzort laufen. */
	public static List<Werk> folgen() { if (folgen == null) { folgen = mitgeliefert("folgen.json"); for (int i = 0; i < folgen.size(); i++) folgen.get(i).folge = i; } return folgen; }
	private static List<Werk> mitgeliefert(String datei) {
		try (InputStreamReader r = new InputStreamReader(Stadt.datei(datei), StandardCharsets.UTF_8)) { Werk[] l = G.fromJson(r, Werk[].class); for (Werk w : l) w.pruefen(); return List.of(l); }
		catch (IOException e) { throw new IllegalStateException("Aufträge fehlen", e); }
	}
	/** Alle eigenen Missionen; kaputte Dateien werden übersprungen. */
	public static List<Werk> eigene() {
		List<Werk> l = new ArrayList<>(); if (!Files.isDirectory(ordner())) return l;
		try (Stream<Path> s = Files.list(ordner())) {
			for (Path p : s.filter(q -> q.getFileName().toString().endsWith(".json")).sorted(Comparator.comparing(q -> q.getFileName().toString())).limit(500).toList()) try {
				if (Files.size(p) > 8_000_000) throw new JsonParseException("zu groß");
				Werk w = lesen(Files.readString(p)); w.eigen = true; w.id = p.getFileName().toString().replaceFirst("\\.json$", ""); l.add(w);
			} catch (IOException | RuntimeException e) { Clutch.LOG.warn("Eigene Mission {} ist nicht lesbar: {}", p.getFileName(), e.getMessage()); }
		} catch (IOException e) { Clutch.LOG.warn("Eigene Missionen lassen sich nicht lesen", e); }
		return l;
	}
	public static Werk lesen(String s) { Werk w = G.fromJson(s, Werk.class); if (w == null) throw new JsonParseException("leer"); w.pruefen(); return w; }
	public String schreiben() { return G.toJson(this); }
	/** Dateiname aus dem Titel, damit man die Datei im Ordner wiederfindet. */
	static String kennung(String name) {
		String k = name.toLowerCase(Locale.ROOT).replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", ""); if (k.length() > 40) k = k.substring(0, 40); if (k.isEmpty()) k = "mission";
		String f = k; for (int i = 2; Files.exists(ordner().resolve(f + ".json")); i++) f = k + "-" + i; return f;
	}
	void speichern() throws IOException {
		Files.createDirectories(ordner()); if (id.isEmpty()) id = kennung(name); Path z = ordner().resolve(id + ".json"), n = ordner().resolve(id + ".neu"); Files.writeString(n, schreiben()); Files.move(n, z, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
	}
	void loeschen() throws IOException { Files.deleteIfExists(ordner().resolve(id + ".json")); }

	/** Dateien von Freunden können alles enthalten: Werte begrenzen, Unbekanntes weglassen. */
	void pruefen() {
		id = kurz(id, 60).replaceAll("[^A-Za-z0-9_-]", ""); name = kurz(name, 40); text = kurz(text, 400); autor = kurz(autor, 30); uhr = Math.clamp(uhr, -1, 2); frist = Math.clamp(frist, 0, 3600); lohn = Math.clamp(lohn, 0, 5000); team = Math.clamp(team, 0, 3); seite = Math.clamp(seite, 0, 1);
		if (teile == null) teile = new ArrayList<>(); if (schritte == null) schritte = new ArrayList<>(); if (steine == null) steine = new ArrayList<>();
		teile.removeIf(t -> t == null || !ARTEN.contains(t.art) || !drin(t.x, t.y, t.z)); if (teile.size() > HOECHSTENS) teile = new ArrayList<>(teile.subList(0, HOECHSTENS)); teile.forEach(Werk::pruefen);
		schritte.replaceAll(s -> kurz(s, 90)); if (schritte.size() > SCHRITTE) schritte = new ArrayList<>(schritte.subList(0, SCHRITTE));
		steine.removeIf(s -> s == null || s.b == null || !drin(s.x, s.y, s.z)); if (steine.size() > STEINE) steine = new ArrayList<>(steine.subList(0, STEINE));
		if (start != null && (start.length != 4 || !drin(start[0], start[1], start[2]) || !Double.isFinite(start[3]))) start = null; if (wagen != null && (wagen.length != 3 || !drin(wagen[0], wagen[1], wagen[2]))) wagen = null;
		if (geber != null) if (drin(geber.x, geber.y, geber.z)) pruefen(geber); else geber = null;
	}
	private static void pruefen(Teil t) { t.ab = Math.clamp(t.ab, 1, SCHRITTE); t.name = kurz(t.name, 30); t.text = kurz(t.text, 240); t.haut = Math.clamp(t.haut, 0, 15); t.waffe = Math.clamp(t.waffe, 0, 8); t.zeit = Math.clamp(t.zeit, 0, 300); if (!Float.isFinite(t.yaw)) t.yaw = 0; }
	private static String kurz(String s, int n) { if (s == null) return ""; s = s.replace('\u00a7', ' '); return s.length() > n ? s.substring(0, n) : s; }
	static boolean drin(double x, double y, double z) { return x >= 1 && z >= 1 && x < Stadt.SX - 1 && z < Stadt.SZ - 1 && y >= Stadt.Y0 - 20 && y < 250; }
	int letzter() { int n = 1; for (Teil t : teile) n = Math.max(n, t.ab); return n; }
}
