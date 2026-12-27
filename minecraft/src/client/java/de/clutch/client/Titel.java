package de.clutch.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Hauptmenü: Spielen führt ohne Umweg in die fertige Stadt. */
public class Titel extends Screen {
	/** Der Spieler wollte das normale Minecraft-Menü sehen. */
	public static boolean minecraft;
	private final long seit = Util.getMillis();
	public Titel() { super(Stil.t("titel.unter")); }
	@Override protected void init() {
		int x = Math.max(18, width / 14), y = Math.min(height / 2 - 26, height - 164), b = 170;
		addRenderableWidget(new Stil.Knopf(x, y, b, 34, Stil.t("titel.spielen"), true, () -> StadtWelt.starten(this, false)));
		addRenderableWidget(new Stil.Knopf(x, y + 40, b, 20, Stil.t("titel.test"), false, () -> StadtWelt.starten(this, true)));
		addRenderableWidget(new Stil.Knopf(x, y + 64, b, 20, Stil.t("koop"), false, () -> minecraftScreen(new Koop(this))));
		addRenderableWidget(new Stil.Knopf(x, y + 88, b, 20, Stil.t("titel.einstellungen"), false, () -> minecraftScreen(new Einstellungen(this))));
		addRenderableWidget(new Stil.Knopf(x, y + 112, b, 20, Stil.t("titel.minecraft"), false, () -> { minecraft = true; minecraftScreen(new TitleScreen()); }));
		addRenderableWidget(new Stil.Knopf(x, y + 136, b, 20, Stil.t("titel.ende"), false, () -> super.minecraft.stop()));
	}
	private void minecraftScreen(Screen s) { super.minecraft.setScreen(s); }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		float z = (Util.getMillis() - seit) / 1000f; Stil.bild(g, Stil.HIMMEL, 0, 0, width, height, 16f / 9, (float) Math.sin(z / 16) * 0.9f, 1.08f);
		int b = width / 2; for (int i = 0; i < b; i += 4) g.fill(i, 0, i + 4, height, (int) (215 * (1 - (float) i / b)) << 24 | 0x0C1014);
		g.fillGradient(0, height - 60, width, height, 0x000C1014, 0xC00C1014);
	}
	@Override public void render(GuiGraphics g, int mx, int my, float t) {
		super.render(g, mx, my, t); int x = Math.max(18, width / 14), y = Math.min(height / 2 - 26, height - 164) - 64; float s = height > 260 ? 6 : 5;
		Stil.gross(g, font, net.minecraft.network.chat.Component.literal("CLUTCH"), x + 2, y + 2, s, 0xA0000000); Stil.gross(g, font, net.minecraft.network.chat.Component.literal("CLUTCH"), x, y, s, Stil.TEXT);
		g.fill(x, y + (int) (s * 8) + 2, x + 60, y + (int) (s * 8) + 5, Stil.AKZENT); g.drawString(font, title, x + 68, y + (int) (s * 8), Stil.GELB);
	}
	@Override public boolean shouldCloseOnEsc() { return false; }
}
