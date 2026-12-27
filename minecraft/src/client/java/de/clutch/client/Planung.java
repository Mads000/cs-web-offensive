package de.clutch.client;

import com.mojang.blaze3d.systems.RenderSystem;
import de.clutch.Clutch;
import de.clutch.Gebiet;
import de.clutch.Modi;
import de.clutch.Netz;
import de.clutch.Stadt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;

/** Planung neben den Missionen: Fahndung, Überfall, Gebiete und auf welcher Seite man steht. */
class Planung extends Screen {
	static final String[] REITER = { "fahndung", "ueberfall", "gebiete", "eigene" };
	private static int offen = -1; private static final int[] WAHL = new int[3];
	private final int art; private int x, y, b, h, xr, br, zeile, platz;
	Planung(int art) { super(Stil.t("planung." + REITER[art])); this.art = art; offen = art; }

	/** Zuletzt benutztes Blatt. */
	static Screen zuletzt() { return offen < 0 ? new Missionsmenue() : offen == 3 ? new Eigene() : new Planung(offen); }
	/** Umschalter zwischen Missionen und den anderen Spielarten, oben rechts in jedem Blatt. */
	static void reiter(Screen s, int jetzt, Consumer<Stil.Knopf> dazu) {
		int b = Math.min(s.width - 20, 560), h = Math.min(s.height - 16, 330), x = (s.width - b) / 2, y = (s.height - h) / 2, n = REITER.length + 1, w = Math.min(84, (b - 130) / n - 3);
		for (int i = 0; i < n; i++) { int k = i - 1; dazu.accept(new Stil.Knopf(x + b - (n - i) * (w + 3) + 3, y - 1, w, 17, Stil.t(k < 0 ? "menue.missionen" : "planung." + REITER[k]), false, () -> { offen = k; net.minecraft.client.Minecraft.getInstance().setScreen(zuletzt()); }).wenn(() -> k == jetzt)); }
	}
	private static boolean bande() { return ClutchClient.profil.mehr()[Netz.SEITE_NR] == 1; }
	private int anzahl() { return art == 0 ? Modi.GESUCHTE.length : art == 1 ? Modi.LOHN.length : Stadt.A.viertel().size(); }
	private Component eintrag(int i) { return art == 0 ? Stil.t((bande() ? "befreiung." : "fahndung.") + i) : art == 1 ? Stil.t("raub.ort." + i) : Component.literal(Stadt.A.viertel().get(i).name()); }

	@Override protected void init() {
		b = Math.min(width - 20, 560); h = Math.min(height - 16, 330); x = (width - b) / 2; y = (height - h) / 2; reiter(this, art, this::addRenderableWidget); int bl = Math.min(190, b * 36 / 100); xr = x + bl + 12; br = b - bl - 12; zeile = Math.min(30, (h - 66) / anzahl());
		for (int i = 0; i < anzahl(); i++) { int k = i; addRenderableWidget(new Eintrag(i, x, y + 28 + i * zeile, bl, zeile - 3, () -> { WAHL[art] = k; platz = 0; rebuildWidgets(); })); }
		for (int i = 0; i < 2; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x + i * (bl / 2 + 2), y + h - 24, bl / 2 - 2, 22, Stil.t("seite." + i), false, () -> { ClutchClient.senden(Netz.SEITE, k, 0); }).wenn(() -> (bande() ? 1 : 0) == k)); }
		int nr = WAHL[art]; int[] m = ClutchClient.profil.mehr();
		if (ClutchClient.stand.phase() != 0) { addRenderableWidget(new Stil.Knopf(xr, y + h - 32, br * 6 / 10, 30, Stil.t("menue.abbruch"), true, () -> { ClutchClient.senden(Netz.ABBRUCH, 0, 0); onClose(); })); return; }
		if (art == 2) {
			var v = Stadt.A.viertel().get(nr);
			if (Gebiet.eigen(m, nr)) {
				for (int i = 0; i < 5; i++) { int k = i; if (i < 3 ? i >= v.klein().size() : i - 3 >= v.gross().size()) continue; int bb = Gebiet.bau(m, nr, i), w = (br - 20) / 5; addRenderableWidget(new Stil.Knopf(xr + 10 + i * w, y + 86, w - 3, 20, bb == 0 ? Stil.t("bau.frei") : Stil.t("bau." + (i < 3 ? Gebiet.KLEIN : Gebiet.GROSS)[bb - 1]), false, () -> { platz = k; rebuildWidgets(); }).wenn(() -> platz == k)); }
				int da = Gebiet.bau(m, nr, platz); String[] n = platz < 3 ? Gebiet.KLEIN : Gebiet.GROSS; int w = (br - 20) / n.length;
				if (da == 0) for (int i = 0; i < n.length; i++) { int k = i; int preis = (platz < 3 ? Gebiet.PREIS_K : Gebiet.PREIS_G)[i]; var q = addRenderableWidget(new Stil.Knopf(xr + 10 + i * w, y + 146, w - 3, 22, Stil.t("bau." + n[i]), false, () -> bau(nr, k + 1))); q.active = ClutchClient.profil.geld() >= preis; }
				else addRenderableWidget(new Stil.Knopf(xr + 10, y + 146, 140, 20, Stil.t("bau.weg", (platz < 3 ? Gebiet.PREIS_K : Gebiet.PREIS_G)[da - 1] / 2), false, () -> bau(nr, 0)));
			}
			addRenderableWidget(new Stil.Knopf(xr + br * 6 / 10 + 4, y + h - 32, br * 4 / 10 - 4, 30, Stil.t("planung.markieren"), false, () -> { ClutchClient.wegpunkt = new double[] { v.posten()[0], v.posten()[2] }; onClose(); }));
			if (Gebiet.eigen(m, nr)) return;
		}
		addRenderableWidget(new Stil.Knopf(xr, y + h - 32, br * 6 / 10, 30, Stil.t("planung.los." + art), true, () -> { ClutchClient.senden(Netz.MODUS, art, nr); onClose(); }));
	}
	private void bau(int nr, int was) { ClutchClient.senden(Netz.MODUS, Modi.BAU, nr << 6 | platz << 3 | was); }
	/** Nach einer Änderung vom Server. */
	void neu() { rebuildWidgets(); }

	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y); Stil.kasten(g, xr, y + 26, br, h - 64, Stil.FLAECHE); int nr = WAHL[art], xx = xr + 12, yy = y + 36; int[] m = ClutchClient.profil.mehr(); Component geld = Stil.t("geld", ClutchClient.profil.geld()); g.drawString(font, geld, xr + br - 10 - font.width(geld), y + 34, Stil.GELB);
		Stil.gross(g, font, eintrag(nr), xx, yy, 2, Stil.TEXT); yy += 22;
		if (art == 0) {
			gesicht(g, nr, xr + br - 74, y + 50, 60); int gef = Modi.GESUCHTE[nr][0]; g.drawString(font, Stil.t("planung.gefahr"), xx, yy, Stil.MATT); for (int i = 0; i < 5; i++) g.fill(xx + 60 + i * 11, yy, xx + 69 + i * 11, yy + 7, i < gef ? 0xFFE0503A : Stil.RAND); yy += 14;
			g.drawString(font, Stil.t(bande() ? "planung.lohn.b" : "planung.lohn", Modi.GESUCHTE[nr][1], Modi.GESUCHTE[nr][1] / 2), xx, yy, Stil.GELB); yy += 16; g.drawWordWrap(font, Stil.t((bande() ? "befreiung." : "fahndung.") + nr + ".tat"), xx, yy, br - 100, 0xFFD6DCE2); yy = Math.max(yy + 46, y + 132);
			if ((m[Netz.GEFASST] >> nr & 1) != 0) { g.drawString(font, Stil.t("planung.gefasst"), xx, yy - 14, Stil.GRUEN); } g.drawWordWrap(font, Stil.t(bande() ? "befreiung.wie" : "fahndung.wie"), xx, yy, br - 24, Stil.MATT);
		} else if (art == 1) {
			Stil.bild(g, nr == 1 ? Stil.STADT : Stil.missionsbild(nr == 0 ? "bank" : "villa"), xr + 1, yy + 2, br - 2, 90, nr == 1 ? 1 : 16f / 9, 0, nr == 1 ? 8 : 1); yy += 100; g.drawWordWrap(font, Stil.t("raub." + (bande() ? "b." : "s.") + nr), xx, yy, br - 24, 0xFFD6DCE2); yy += 40; g.drawString(font, Stil.t("planung.lohn.r", Modi.LOHN[nr]), xx, yy, Stil.GELB);
		} else {
			boolean mein = Gebiet.eigen(m, nr); g.drawString(font, Stil.t(mein ? "gebiet.dein" : bande() ? "gebiet.fremd.b" : "gebiet.fremd.s"), xx, yy, mein ? Stil.GRUEN : 0xFFFF7050); yy += 12; g.drawString(font, Stil.t("gebiet.ertrag", Gebiet.ertrag(m)), xx, yy, Stil.GELB);
			if (mein) { boolean kl = platz < 3; g.drawString(font, Stil.t(kl ? "bau.klein" : "bau.gross"), xx, y + 112, Stil.MATT); int da = Gebiet.bau(m, nr, platz); if (da == 0) { String[] n = kl ? Gebiet.KLEIN : Gebiet.GROSS; int w = (br - 20) / n.length; for (int i = 0; i < n.length; i++) { int preis = (kl ? Gebiet.PREIS_K : Gebiet.PREIS_G)[i]; g.drawString(font, Stil.t("geld", preis), xr + 12 + i * w, y + 172, ClutchClient.profil.geld() >= preis ? Stil.GELB : 0xFFFF6040); } } g.drawWordWrap(font, Stil.t("bau.info"), xx, y + 190, br - 24, Stil.MATT); }
			else g.drawWordWrap(font, Stil.t("gebiet.wie"), xx, yy + 18, br - 24, 0xFFD6DCE2);
		}
	}
	/** Fahndungsfoto aus dem Gesicht der Figur. */
	private void gesicht(GuiGraphics g, int nr, int xx, int yy, int gr) {
		ResourceLocation r = Clutch.id("textures/entity/" + (bande() ? "skin/" + (4 + nr) : "taeter/" + (8 + nr)) + ".png"); g.fill(xx - 3, yy - 3, xx + gr + 3, yy + gr + 14, 0xFFE8E2D2); g.fill(xx, yy, xx + gr, yy + gr, 0xFF5A6672); int k = gr - 14;
		RenderSystem.enableBlend(); g.blit(r, xx + 7, yy + 9, k, k, 8, 8, 8, 8, 64, 64); g.blit(r, xx + 7, yy + 9, k, k, 40, 8, 8, 8, 64, 64); Component c = Stil.t(bande() ? "planung.frei" : "planung.gesucht"); g.drawString(font, c, xx + (gr - font.width(c)) / 2, yy + gr + 3, 0xFF8A2A20, false);
	}
	private class Eintrag extends Stil.Knopf {
		private final int nr;
		Eintrag(int nr, int x, int y, int b, int h, Runnable los) { super(x, y, b, h, eintrag(nr), false, los); this.nr = nr; wenn(() -> WAHL[art] == nr); }
		@Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			setMessage(eintrag(nr)); super.renderWidget(g, mx, my, t); int[] m = ClutchClient.profil.mehr(); boolean da = art == 0 && (m[Netz.GEFASST] >> nr & 1) != 0 || art == 2 && Gebiet.eigen(m, nr); if (da) g.fill(getX() + width - 14, getY() + height / 2 - 3, getX() + width - 7, getY() + height / 2 + 4, Stil.GRUEN);
		}
	}
	@Override public boolean isPauseScreen() { return false; }
}
