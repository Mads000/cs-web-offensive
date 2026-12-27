package de.clutch.client;

import de.clutch.Netz;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Lichteffekte, Tastenhinweise, Tageszeit. */
class Einstellungen extends Screen {
	private static final Path DATEI = FabricLoader.getInstance().getConfigDir().resolve("clutch.txt"); static boolean hilfe = true, sendung = true;
	private final Screen von;
	Einstellungen(Screen von) { super(Stil.t("titel.einstellungen")); this.von = von; }
	static void laden() { try { if (Files.exists(DATEI)) { String[] s = Files.readString(DATEI).trim().split(" "); Licht.stufe = Math.clamp(Integer.parseInt(s[0]), 0, 2); hilfe = s[1].equals("1"); sendung = s.length < 3 || s[2].equals("1"); } } catch (IOException | RuntimeException e) { de.clutch.Clutch.LOG.warn("Clutch-Einstellungen unlesbar", e); } }
	private static void merken() { try { Files.writeString(DATEI, Licht.stufe + " " + (hilfe ? 1 : 0) + " " + (sendung ? 1 : 0)); } catch (IOException e) { de.clutch.Clutch.LOG.warn("Clutch-Einstellungen nicht gespeichert", e); } }
	@Override protected void init() {
		int b = 300, x = (width - b) / 2, y = height / 2 - 92, d = b / 3;
		for (int i = 0; i < 3; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x + i * d, y + 12, d - 4, 20, Stil.t("licht." + i), false, () -> { Licht.stufe = k; merken(); }).wenn(() -> Licht.stufe == k)); }
		for (int i = 0; i < 2; i++) { boolean k = i == 0; addRenderableWidget(new Stil.Knopf(x + i * b / 2, y + 52, b / 2 - 4, 20, Stil.t(k ? "an" : "aus"), false, () -> { hilfe = k; merken(); }).wenn(() -> hilfe == k)); }
		for (int i = 0; i < 2; i++) { boolean k = i == 0; addRenderableWidget(new Stil.Knopf(x + i * b / 2, y + 92, b / 2 - 4, 20, Stil.t(k ? "an" : "aus"), false, () -> { sendung = k; merken(); }).wenn(() -> sendung == k)); }
		if (minecraft.level != null && ClutchClient.stadt()) for (int i = 0; i < 3; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x + i * d, y + 132, d - 4, 20, Stil.t("uhr." + i), false, () -> ClutchClient.senden(Netz.UHR, k, 0)).wenn(() -> ClutchClient.profil.uhr() == k)); }
		addRenderableWidget(new Stil.Knopf(x, y + 164, b / 2 - 4, 22, Stil.t("menue.mcoptionen"), false, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)))); addRenderableWidget(new Stil.Knopf(x + b / 2, y + 164, b / 2 - 4, 22, Stil.t("menue.zurueck"), true, this::onClose));
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		if (minecraft.level == null) Stil.bild(g, Stil.HIMMEL, 0, 0, width, height, 16f / 9, 0, 1.08f); Stil.grund(g, this); int x = (width - 300) / 2, y = height / 2 - 92; Stil.kopf(g, font, title, x, y - 26);
		g.drawString(font, Stil.t("menue.licht"), x, y, Stil.MATT); g.drawString(font, Stil.t("menue.hilfe"), x, y + 40, Stil.MATT); g.drawString(font, Stil.t("menue.sendung"), x, y + 80, Stil.MATT); if (minecraft.level != null && ClutchClient.stadt()) g.drawString(font, Stil.t("menue.uhr"), x, y + 120, Stil.MATT);
	}
	@Override public void onClose() { minecraft.setScreen(von); }
}
