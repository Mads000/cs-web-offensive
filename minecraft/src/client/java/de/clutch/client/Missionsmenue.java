package de.clutch.client;

import de.clutch.Modi;
import de.clutch.Netz;
import de.clutch.Stadt;
import de.clutch.Werk;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Lagetisch: links alle Missionen, rechts Bild, Lage, Einstieg und Start. */
class Missionsmenue extends Screen {
	private static int wahl, eingang; private int x, y, b, h, zeile, xr, br;
	Missionsmenue() { super(Stil.t("menue.missionen")); }
	/** Reihenfolge der Geschichte, danach die Zugaben; ab 100 stehen die Folgen aus Werk.folgen(). */
	private static final int[] REIHE = { 0, 1, 2, 3, 4, 5, 6, 100, 101, 7, 102, 103, 8, 104 };
	private static Stadt.Plan plan() { return wahl < 100 ? Stadt.A.missionen().get(wahl) : null; }
	static String kennung(int nr) { return nr < 100 ? Stadt.A.missionen().get(nr).id() : Werk.folgen().get(nr - 100).id.substring(2); }
	private static int bestwert(int nr) { var p = ClutchClient.profil; return nr >= 100 ? p.mehr()[Netz.FOLGEN + nr - 100] : nr < p.best().length ? p.best()[nr] : 0; }
	/** Was bisher geschah: erst wenn die Folge davor geschafft ist, sonst nur die Lage. */
	private static Component lage() { String id = kennung(wahl); int i = 0; while (REIHE[i] != wahl) i++; return Stil.t("m." + id + (i < 10 && (i == 0 || bestwert(REIHE[i - 1]) > 0) ? ".vor" : ".lage")); }

	@Override protected void init() {
		Planung.reiter(this, -1, k -> addRenderableWidget(k));
		b = Math.min(width - 20, 560); h = Math.min(height - 16, 330); x = (width - b) / 2; y = (height - h) / 2; zeile = Math.min(30, (h - 34) / REIHE.length); int bl = Math.min(190, b * 36 / 100); xr = x + bl + 12; br = b - bl - 12;
		for (int i = 0; i < REIHE.length; i++) { int k = REIHE[i]; addRenderableWidget(new Eintrag(k, x, y + 28 + i * zeile, bl, zeile - 2, () -> { wahl = k; eingang = 0; rebuildWidgets(); })); }
		int n = plan() == null ? 0 : plan().eingaenge().size(), be = n == 0 ? 0 : (br - (n - 1) * 4) / n;
		for (int i = 0; i < n; i++) { int k = i; addRenderableWidget(new Stil.Knopf(xr + i * (be + 4), y + h - 66, be, 18, Stil.t("m." + plan().id() + ".e" + i), false, () -> eingang = k).wenn(() -> eingang == k)); }
		int bs = br * 60 / 100;
		if (ClutchClient.stand.phase() != 0) addRenderableWidget(new Stil.Knopf(xr, y + h - 32, bs, 30, Stil.t("menue.abbruch"), true, () -> { ClutchClient.senden(Netz.ABBRUCH, 0, 0); onClose(); }));
		else {
			addRenderableWidget(new Stil.Knopf(xr, y + h - 32, bs, 30, Stil.t("menue.start"), true, () -> { if (wahl < 100) ClutchClient.senden(Netz.START, wahl, eingang); else ClutchClient.senden(Netz.MODUS, Modi.FOLGE, wahl - 100); onClose(); }));
			addRenderableWidget(new Stil.Knopf(xr + bs + 4, y + h - 32, br - bs - 4, 30, Stil.t("menue.ausruesten"), false, () -> minecraft.setScreen(new Ausruestung(1, this))));
		}
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y + 2); Stadt.Plan p = plan(); String id = kennung(wahl); Component lage = lage(); int bild = Math.max(50, h - 172);
		Stil.kasten(g, xr, y + 2, br, h - 72, Stil.FLAECHE); Stil.bild(g, Stil.missionsbild(id), xr, y + 2, br, bild, 16f / 9, 0, 1); g.fillGradient(xr, y + 2 + bild - 44, xr + br, y + 2 + bild, 0x001A2028, 0xF01A2028);
		Stil.gross(g, font, Stil.t("m." + id), xr + 10, y + bild - 22, 2, Stil.TEXT); g.drawString(font, Stil.t("m." + id + ".folge").append("  ·  ").append(Stil.t("m." + id + ".ort")), xr + 10, y + bild - 33, Stil.GELB);
		int yy = y + bild + 7; int leute = p == null ? (int) Werk.folgen().get(wahl - 100).teile.stream().filter(k -> k.art.equals(Werk.TAETER) && !k.alarm).count() : p.taeter(); boolean nacht = p == null ? Werk.folgen().get(wahl - 100).uhr == 2 : p.nacht(); Component info = Stil.t("menue.taeter", leute).append("   ").append(Stil.t(nacht ? "menue.nacht" : "menue.tag")); g.drawString(font, info, xr + br - 10 - font.width(info), y + bild - 33, Stil.MATT);
		g.drawWordWrap(font, lage, xr + 10, yy, br - 20, 0xFFD6DCE2); int zeilen = font.split(lage, br - 20).size();
		if (yy + zeilen * 9 + 14 < y + h - 78) g.drawString(font, p == null ? Stil.t("auftrag." + id) : Stil.t("auftrag." + p.art()), xr + 10, yy + zeilen * 9 + 5, Stil.GELB);
		if (p != null) g.drawString(font, Stil.t("menue.eingang").append(": ").append(Stil.t("m." + id + ".e" + eingang + ".info")), xr + 1, y + h - 45, Stil.MATT);
	}
	private class Eintrag extends Stil.Knopf {
		private final int nr;
		Eintrag(int nr, int x, int y, int b, int h, Runnable los) { super(x, y, b, h, Stil.t("m." + kennung(nr)), false, los); this.nr = nr; wenn(() -> wahl == nr); }
		@Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			Component c = getMessage(); setMessage(Component.empty()); super.renderWidget(g, mx, my, t); setMessage(c); String id = kennung(nr); int bb = Math.round((height - 4) * 16f / 9);
			Stil.bild(g, Stil.missionsbild(id), getX() + 5, getY() + 2, bb, height - 4, 16f / 9, 0, 1); int tx = getX() + bb + 11, best = bestwert(nr); if (height <= 22 && best > 0) g.fill(getX() + width - 5, getY() + 3, getX() + width - 2, getY() + height - 3, Stil.GRUEN);
			g.drawString(font, c, tx, getY() + (height > 22 ? height / 2 - 9 : (height - 8) / 2), wahl == nr ? Stil.GELB : Stil.TEXT);
			if (height > 22) g.drawString(font, best > 0 ? Stil.t("menue.best", best) : Stil.t("m." + id + ".folge"), tx, getY() + height / 2 + 1, best > 0 ? Stil.GRUEN : Stil.MATT);
		}
	}
	@Override public boolean isPauseScreen() { return false; }
}
