package de.clutch.client;

import de.clutch.Netz;
import de.clutch.Stadt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/** Wertung nach dem Einsatz. */
class Ergebnis extends Screen {
	private final Netz.Ende e; private int x, y; private static final int B = 340; private final int H; private final String id;
	Ergebnis(Netz.Ende e) { super(Stil.t(e.geschafft() ? "gewonnen" : "verloren")); this.e = e; id = e.mission() >= 0 ? Stadt.A.missionen().get(e.mission()).id() : e.name().startsWith("clutch.m.") ? e.name().substring(9) : ""; H = spur() ? 276 : 210; }
	/** Jede geschaffte Folge der Geschichte endet mit einer Spur zur nächsten. */
	private boolean spur() { return e.geschafft() && !id.isEmpty() && I18n.exists("clutch.m." + id + ".spur"); }
	@Override protected void init() {
		x = (width - B) / 2 - (width > B + 280 && Sendung.szenen() > 0 ? 95 : 0); y = (height - H) / 2; addRenderableWidget(new Stil.Knopf(x + 12, y + H - 34, 170, 24, Stil.t("menue.weiter"), true, this::onClose));
		addRenderableWidget(new Stil.Knopf(x + 188, y + H - 34, B - 200, 24, Stil.t("menue.nochmal"), false, () -> { ClutchClient.senden(Netz.START, e.mission(), 0); onClose(); }));
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		g.fill(0, 0, width, height, 0x900C1014); Stil.kasten(g, x, y, B, H, Stil.FLAECHE); int f = e.geschafft() ? Stil.GRUEN : Stil.AKZENT; g.fill(x, y, x + B, y + 3, f);
		g.drawString(font, id.isEmpty() ? Stil.roh(e.name()) : Stil.t("m." + id + ".folge").append("  ·  ").append(Stil.t("m." + id)), x + 14, y + 12, Stil.GELB); Stil.gross(g, font, title, x + 14, y + 24, 2, Stil.TEXT); g.drawString(font, Component.translatable(e.grund()), x + 14, y + 44, Stil.MATT);
		Object[][] z = { { "ende.punkte", e.punkte() }, { "ende.zeit", String.format("%d:%02d", e.zeit() / 60, e.zeit() % 60) }, { "ende.fest", e.fest() }, { "ende.aus", e.aus() } };
		for (int i = 0; i < 4; i++) { int yy = y + 64 + i * 16; g.fill(x + 14, yy, x + 210, yy + 14, i % 2 == 0 ? Stil.HELL : 0xFF202831); g.drawString(font, Stil.t((String) z[i][0]), x + 20, yy + 3, Stil.MATT); String w = "" + z[i][1]; g.drawString(font, w, x + 204 - font.width(w), yy + 3, Stil.TEXT); }
		int n = Sendung.szenen(), rx = x + B + 10; if (n > 0 && width - rx > 130) { int bb = Math.min(176, width - rx - 8), hh = bb * 9 / 16, zeigt = Math.min(n, Math.max(1, (H - 16) / (hh + 6))); g.drawString(font, Stil.t("ende.szenen"), rx, y, Stil.GELB); for (int i = 0; i < zeigt; i++) { int q = (i + (int) (net.minecraft.Util.getMillis() / 3500)) % n, yy = y + 13 + i * (hh + 6); g.fill(rx - 2, yy - 2, rx + bb + 2, yy + hh + 2, 0xFFF1F3F5); Sendung.szene(g, q, rx, yy, bb, hh); } }
		g.drawString(font, Stil.t("ende.quote", Sendung.zahl(Sendung.spitze), Sendung.praemie), x + 14, y + 149, Stil.GELB);
		if (spur()) { g.fill(x + 14, y + 162, x + B - 14, y + H - 42, Stil.HELL); g.fill(x + 14, y + 162, x + 16, y + H - 42, Stil.GELB); g.drawString(font, Stil.t("m." + id + ".spur"), x + 22, y + 167, Stil.GELB); g.drawWordWrap(font, Stil.t("m." + id + ".spur.text"), x + 22, y + 179, B - 48, Stil.TEXT); }
		if (e.geschafft()) { Stil.gross(g, font, Component.literal(e.note()), x + 250, y + 60, 8, Stil.GELB); if (e.leise()) g.drawString(font, Stil.t("ende.leise"), x + 14, y + 134, Stil.GRUEN); if (e.rekord()) g.drawString(font, Stil.t("ende.rekord"), x + 228, y + 134, Stil.GRUEN); }
	}
}
