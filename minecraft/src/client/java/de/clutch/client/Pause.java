package de.clutch.client;

import de.clutch.Netz;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pausenmenü in der Stadt. */
public class Pause extends Screen {
	public Pause() { super(Component.literal("CLUTCH")); }
	@Override protected void init() {
		int x = Math.max(18, width / 14), y = height / 2 - 74, b = 180; boolean einsatz = ClutchClient.stand.phase() != 0;
		addRenderableWidget(new Stil.Knopf(x, y, b, 28, Stil.t("menue.weiter"), true, this::onClose));
		if (ClutchClient.test >= 0) addRenderableWidget(new Stil.Knopf(x + b + 8, y, 130, 28, Stil.t("titel.test"), false, () -> minecraft.setScreen(new Testmenue())));
		addRenderableWidget(new Stil.Knopf(x, y + 34, b, 20, Stil.t("menue.missionen"), false, () -> minecraft.setScreen(new Missionsmenue())));
		addRenderableWidget(new Stil.Knopf(x, y + 58, b, 20, Stil.t("menue.karte"), false, () -> minecraft.setScreen(new Stadtkarte())));
		addRenderableWidget(new Stil.Knopf(x, y + 82, b, 20, Stil.t(einsatz ? "menue.abbruch" : "menue.heim"), false, () -> { ClutchClient.senden(einsatz ? Netz.ABBRUCH : Netz.HEIM, 0, 0); onClose(); }));
		addRenderableWidget(new Stil.Knopf(x, y + 106, b, 20, Stil.t("titel.einstellungen"), false, () -> minecraft.setScreen(new Einstellungen(this))));
		if (minecraft.hasSingleplayerServer()) addRenderableWidget(new Stil.Knopf(x, y + 130, b, 20, Stil.t("koop"), false, () -> minecraft.setScreen(new Koop(this))));
		addRenderableWidget(new Stil.Knopf(x, y + 154, b, 20, Stil.t("titel.ende"), false, () -> { minecraft.level.disconnect(); if (minecraft.isLocalServer()) minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel"))); else minecraft.disconnect(); minecraft.setScreen(new Titel()); }));
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		int b = width / 2; for (int i = 0; i < b; i += 4) g.fill(i, 0, i + 4, height, (int) (235 * (1 - (float) i / b)) << 24 | 0x0C1014); g.fill(0, 0, width, height, 0x500C1014); int x = Math.max(18, width / 14), y = Math.max(4, height / 2 - 122);
		Stil.gross(g, font, title, x, y, 4, Stil.TEXT); g.fill(x, y + 34, x + 60, y + 37, Stil.AKZENT);
	}
}
