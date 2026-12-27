package de.clutch.client;

import de.clutch.Editor;
import de.clutch.Netz;
import de.clutch.Werk;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

/** Selbst gebaute Missionen: spielen, bearbeiten, löschen, neue anfangen. Jede liegt als Datei im Ordner clutch/missionen. */
class Eigene extends Screen {
	private static int wahl, seite; private List<Werk> alle = List.of(); private int x, y, b, h, xr, br; private boolean sicher;
	Eigene() { super(Stil.t("planung.eigene")); }
	static void senden(int was, String text) { ClientPlayNetworking.send(new Netz.Editor(was, text)); }
	private Werk werk() { return wahl >= 0 && wahl < alle.size() ? alle.get(wahl) : null; }

	@Override protected void init() {
		b = Math.min(width - 20, 560); h = Math.min(height - 16, 330); x = (width - b) / 2; y = (height - h) / 2; Planung.reiter(this, 3, this::addRenderableWidget); alle = Werk.eigene(); int bl = Math.min(190, b * 36 / 100), je = (h - 86) / 24; xr = x + bl + 12; br = b - bl - 12; seite = Math.clamp(seite, 0, Math.max(0, (alle.size() - 1) / je)); wahl = Math.clamp(wahl, 0, Math.max(0, alle.size() - 1));
		for (int i = seite * je; i < Math.min(alle.size(), (seite + 1) * je); i++) { int k = i; Werk w = alle.get(i); addRenderableWidget(new Stil.Knopf(x, y + 28 + (i - seite * je) * 24, bl, 21, Component.literal(font.plainSubstrByWidth(w.name, bl - 12)), false, () -> { wahl = k; sicher = false; rebuildWidgets(); }).wenn(() -> wahl == k)); }
		if (alle.size() > je) for (int i = 0; i < 2; i++) { int d = i * 2 - 1; addRenderableWidget(new Stil.Knopf(x + i * (bl / 2 + 2), y + h - 54, bl / 2 - 2, 18, Component.literal(i == 0 ? "<" : ">"), false, () -> { seite += d; rebuildWidgets(); })); }
		boolean frei = ClutchClient.stand.phase() == 0;
		addRenderableWidget(new Stil.Knopf(x, y + h - 32, bl, 30, Stil.t("eigene.neu"), true, () -> { onClose(); senden(Editor.OEFFNEN, ""); })).active = frei;
		int w = (br - 8) / 3; Werk k = werk(); if (k != null) {
			addRenderableWidget(new Stil.Knopf(xr, y + h - 32, w, 30, Stil.t("eigene.spielen"), false, () -> { onClose(); senden(Editor.SPIELEN, k.id); })).active = frei; addRenderableWidget(new Stil.Knopf(xr + w + 4, y + h - 32, w, 30, Stil.t("eigene.bearbeiten"), false, () -> { onClose(); senden(Editor.OEFFNEN, k.id); })).active = frei;
			addRenderableWidget(new Stil.Knopf(xr + 2 * w + 8, y + h - 32, w, 30, Stil.t(sicher ? "eigene.sicher" : "eigene.loeschen"), false, () -> { if (!sicher) { sicher = true; rebuildWidgets(); return; } senden(Editor.DATEIWEG, k.id); sicher = false; minecraft.tell(() -> minecraft.setScreen(new Eigene())); }));
		}
		addRenderableWidget(new Stil.Knopf(xr + 10, y + h - 62, 150, 20, Stil.t("eigene.ordner"), false, () -> { try { Files.createDirectories(Werk.ordner()); net.minecraft.Util.getPlatform().openPath(Werk.ordner()); } catch (IOException e) { de.clutch.Clutch.LOG.warn("Ordner lässt sich nicht öffnen", e); } })); addRenderableWidget(new Stil.Knopf(xr + 164, y + h - 62, 90, 20, Stil.t("eigene.neuladen"), false, this::rebuildWidgets));
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y); Stil.kasten(g, xr, y + 26, br, h - 64, Stil.FLAECHE); Werk w = werk(); int yy = y + 38, xx = xr + 12;
		if (w == null) { g.drawWordWrap(font, Stil.t("eigene.leer"), xx, yy, br - 24, Stil.TEXT); return; }
		Stil.gross(g, font, Component.literal(font.plainSubstrByWidth(w.name, (br - 24) / 2)), xx, yy, 2, Stil.TEXT); yy += 22; Component a = Stil.t(w.neben ? "eigene.neben" : "eigene.mission").append(w.autor.isBlank() ? "" : "  ·  " + w.autor); g.drawString(font, a, xx, yy, Stil.GELB); yy += 14;
		if (!w.text.isBlank()) { g.drawWordWrap(font, Component.literal(w.text), xx, yy, br - 24, 0xFFD6DCE2); yy += font.split(Component.literal(w.text), br - 24).size() * 9 + 6; }
		int schritte = w.teile.stream().mapToInt(q -> q.ab).max().orElse(0); g.drawString(font, Stil.t("eigene.inhalt", schritte, w.teile.size(), w.steine.size()), xx, yy, Stil.MATT); yy += 16; if (yy < y + h - 92) g.drawWordWrap(font, Stil.t("eigene.teilen"), xx, yy, br - 24, Stil.MATT);
	}
	@Override public boolean isPauseScreen() { return false; }
}
