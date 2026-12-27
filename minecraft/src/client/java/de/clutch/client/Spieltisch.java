package de.clutch.client;

import de.clutch.Casino;
import de.clutch.Clutch;
import de.clutch.Netz;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Automat, Roulette und Blackjack im Casino. Gewürfelt wird auf dem Server, hier ist nur das Bild dazu. */
class Spieltisch extends Screen {
	static final int AUTOMAT = 0, ROULETTE = 1, KARTEN = 2;
	private static final Item[] ZEICHEN = { Items.SWEET_BERRIES, Items.MELON_SLICE, Items.GOLD_INGOT, Items.EMERALD, Items.DIAMOND, Items.NETHER_STAR };
	private static final int[] KESSEL = { 0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26 };
	private static int einsatz = 1; private final int art; private int x, y, b, h, geld = ClutchClient.profil.geld();
	/** Letztes Ergebnis und wann es kam; bis dauer vorbei ist, läuft das Bild noch. */
	private int[] werte = null, rollen = { 0, 1, 2 }, chips = new int[Casino.FELDER]; private long seit; private int dauer, gewinn = -1, zahl = -1, tick; private boolean laeuft;
	Spieltisch(int art) { super(Stil.t("casino." + art)); this.art = art; }

	void neu(Netz.Spiel n) {
		int[] w = n.werte(); seit = Util.getMillis(); laeuft = true; gewinn = -1;
		if (n.art() == Casino.AUTOMAT && art == AUTOMAT) { rollen = new int[] { w[0], w[1], w[2] }; gewinnSpaeter = w[3]; dauer = 1900; }
		else if (n.art() == Casino.DREHEN && art == ROULETTE) { if (w[0] < 0) { System.arraycopy(w, 2, chips, 0, chips.length); laeuft = false; } else { zahl = w[0]; gewinnSpaeter = w[1]; dauer = 4200; } }
		else if (n.art() == Casino.KARTEN && art == KARTEN) { werte = w; gewinnSpaeter = w[2]; dauer = w[0] == 1 ? 700 : 0; if (w[0] == 0) laeuft = false; minecraft.player.playSound(Clutch.TON_STIFT, 0.3f, 1.4f); }
		else laeuft = false;
		knoepfe();
	}
	private int gewinnSpaeter;
	private float lauf() { return laeuft ? Math.min(1, (Util.getMillis() - seit) / (float) Math.max(1, dauer)) : 1; }
	private boolean runde() { return werte != null && werte[0] == 0; }
	private void spiel(int was, int wert) { ClutchClient.senden(Netz.SPIELEN, was, wert); }

	@Override protected void init() {
		b = Math.min(width - 20, 460); h = Math.min(height - 16, 280); x = (width - b) / 2; y = (height - h) / 2; if (art == KARTEN && werte == null) spiel(Casino.KARTEN, 0); knoepfe();
	}
	private void knoepfe() {
		if (minecraft == null) return; clearWidgets();
		for (int i = 0; i < Casino.EINSATZ.length; i++) { int k = i; var q = addRenderableWidget(new Stil.Knopf(x + i * 40, y + h - 26, 37, 22, Component.literal("" + Casino.EINSATZ[i]), false, () -> einsatz = k).wenn(() -> einsatz == k)); q.active = !runde(); }
		int r = x + 250, br = b - 250; boolean frei = !laeuft;
		if (art == AUTOMAT) knopf(r, br, "drehen", frei, () -> spiel(Casino.AUTOMAT, Casino.EINSATZ[einsatz]));
		else if (art == ROULETTE) {
			knopf(r, br * 6 / 10 - 3, "kugel", frei && java.util.Arrays.stream(chips).sum() > 0, () -> spiel(Casino.DREHEN, 0)); knopf(r + br * 6 / 10, br * 4 / 10, "raeumen", frei, () -> spiel(Casino.RAEUMEN, 0));
			int w = (b - 30) / 13, hh = 21, oben = y + 116; feld(0, x + 10, oben, w - 2, hh * 3 - 2); for (int n = 1; n < 37; n++) feld(n, x + 10 + w + (n - 1) / 3 * w, oben + (2 - (n - 1) % 3) * hh, w - 2, hh - 2);
			for (int i = 0; i < 3; i++) feld(Casino.DUTZEND + i, x + 10 + w + i * w * 4, oben + hh * 3, w * 4 - 2, 17); for (int i = 0; i < 6; i++) feld(new int[] { Casino.TIEF, Casino.GERADE, Casino.ROT, Casino.SCHWARZ, Casino.UNGERADE, Casino.HOCH }[i], x + 10 + w + i * w * 2, oben + hh * 3 + 19, w * 2 - 2, 17);
		} else if (runde()) { knopf(r, br / 3 - 2, "karte", true, () -> spiel(Casino.KARTE, 0)); knopf(r + br / 3, br / 3 - 2, "halten", true, () -> spiel(Casino.HALTEN, 0)); knopf(r + br / 3 * 2, br / 3, "doppelt", werte[3] == 2 && ClutchClient.profil.geld() >= werte[1], () -> spiel(Casino.DOPPELT, 0)); }
		else knopf(r, br, "geben", frei, () -> spiel(Casino.KARTEN, Casino.EINSATZ[einsatz]));
	}
	private void knopf(int xx, int w, String n, boolean an, Runnable los) { var k = addRenderableWidget(new Stil.Knopf(xx, y + h - 26, w, 22, Stil.t("casino." + n), true, los) { @Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) { super.renderWidget(g, mx, my, t); if (height <= 24) g.drawString(font, getMessage(), getX() + (width - font.width(getMessage())) / 2, getY() + 7, active ? Stil.TEXT : 0xFF66707A); } }); k.active = an; }
	private void feld(int nr, int xx, int yy, int w, int hh) {
		Component c = nr < 37 ? Component.literal("" + nr) : Stil.t("casino.feld." + (nr - 37)); int farbe = nr == 0 ? 0xFF1F7A45 : nr == Casino.ROT || nr < 37 && Casino.rot(nr) ? 0xFFB2332E : nr == Casino.SCHWARZ || nr < 37 ? 0xFF1C2026 : 0xFF21543A;
		addRenderableWidget(new Stil.Knopf(xx, yy, w, hh, c, false, () -> spiel(Casino.SETZEN, nr | Casino.EINSATZ[einsatz] << 6)) { @Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			boolean treffer = !laeuft && zahl >= 0 && Casino.zahlt(nr, zahl) > 0; g.fill(getX(), getY(), getX() + width, getY() + height, isHovered() && active ? Stil.Knopf.misch(farbe, 0xFFFFFFFF, 0.25f) : farbe); if (treffer) Stil.rahmen(g, getX(), getY(), width, height, Stil.GELB); g.drawString(font, getMessage(), getX() + (width - font.width(getMessage())) / 2 + 1, getY() + (height - 8) / 2, Stil.TEXT);
			if (chips[nr] > 0) { String s = "" + chips[nr]; int cw = font.width(s) + 6; g.fill(getX() + width - cw, getY() - 3, getX() + width + 2, getY() + 8, 0xFF7A4A10); g.fill(getX() + width - cw + 1, getY() - 2, getX() + width + 1, getY() + 7, Stil.GELB); g.drawString(font, s, getX() + width - cw + 4, getY() - 1, 0xFF14181C, false); }
		} }).active = !laeuft;
	}
	@Override public void tick() {
		if (laeuft) { if (lauf() >= 1) { laeuft = false; gewinn = gewinnSpaeter; if (gewinn > 0) minecraft.player.playSound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 0.8f); if (art == ROULETTE) chips = new int[Casino.FELDER]; geld = ClutchClient.profil.geld(); knoepfe(); } else if (art != KARTEN && tick++ % (lauf() > 0.6f ? 4 : 2) == 0) minecraft.player.playSound(Clutch.TON_WALZE, 0.4f, art == AUTOMAT ? 1 : 1.5f); } else geld = ClutchClient.profil.geld();
	}
	@Override public void onClose() { if (art == ROULETTE) spiel(Casino.RAEUMEN, 0); super.onClose(); }

	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y); Component c = Stil.t("geld", geld); g.drawString(font, c, x + b - font.width(c), y + 6, Stil.GELB); Stil.kasten(g, x, y + 24, b, h - 56, art == AUTOMAT ? Stil.FLAECHE : 0xFF17452E); int unten = art == ROULETTE ? y + 97 : y + h - 43; g.drawString(font, Stil.t("casino.spielgeld"), x + 10, unten, 0xFF7F9A8C);
		if (gewinn >= 0) { Component e = gewinn > 0 ? Stil.t("casino.gewonnen", gewinn) : Stil.t("casino.verloren"); Stil.gross(g, font, e, x + b - 10 - font.width(e) * 1.5f, unten - 4, 1.5f, gewinn > 0 ? Stil.GELB : Stil.MATT); }
		if (art == AUTOMAT) automat(g); else if (art == ROULETTE) kugel(g); else karten(g);
	}
	private void automat(GuiGraphics g) {
		int gr = 62, xx = x + 24, yy = y + 52; float l = lauf(); g.fill(xx - 8, yy - 8, xx + 3 * (gr + 6) + 2, yy + gr + 8, 0xFFB8862A); g.fill(xx - 5, yy - 5, xx + 3 * (gr + 6) - 1, yy + gr + 5, 0xFF12161B);
		for (int i = 0; i < 3; i++) {
			int bx = xx + i * (gr + 6); g.fill(bx, yy, bx + gr, yy + gr, 0xFFF0EBDD); float ende = 0.45f + i * 0.27f, q = Math.min(1, l / ende); float weg = (1 - q) * (1 - q) * 22; int voll = (int) weg; float rest = weg - voll; g.enableScissor(bx, yy, bx + gr, yy + gr);
			for (int k = -1; k <= 1; k++) { int z = Math.floorMod(rollen[i] + voll + k, 6); g.pose().pushPose(); g.pose().translate(bx + 7, yy + 7 + (rest - k) * gr, 0); g.pose().scale(3, 3, 1); g.renderItem(new ItemStack(ZEICHEN[z]), 0, 0); g.pose().popPose(); } g.disableScissor();
		}
		int tx = x + b - 150; g.drawString(font, Stil.t("casino.plan"), tx, y + 34, Stil.MATT); for (int i = 0; i < 6; i++) { int ty = y + 46 + (5 - i) * 19; for (int k = 0; k < 3; k++) g.renderItem(new ItemStack(ZEICHEN[i]), tx + k * 17, ty); g.drawString(font, "x " + Casino.DREI[i], tx + 60, ty + 4, i == 5 ? Stil.GELB : Stil.TEXT); }
		g.drawWordWrap(font, Stil.t("casino.zwei"), xx - 6, yy + gr + 16, 210, Stil.MATT);
	}
	/** Zahlen des Kessels als Band, das unter dem Zeiger ausrollt. */
	private void kugel(GuiGraphics g) {
		int w = 34, m = x + b / 2, yy = y + 44, platz = 0; for (int i = 0; i < 37; i++) if (KESSEL[i] == zahl) platz = i; float q = 1 - lauf(), ort = platz + (zahl < 0 ? 0 : q * q * q * 111); int mitte = Math.round(ort); g.enableScissor(x + 10, yy - 4, x + b - 10, yy + 46);
		for (int k = -8; k <= 8; k++) { int n = KESSEL[Math.floorMod(mitte + k, 37)]; int bx = Math.round(m + (mitte + k - ort) * w - w / 2f); g.fill(bx + 1, yy, bx + w - 1, yy + 40, n == 0 ? 0xFF1F7A45 : Casino.rot(n) ? 0xFFB2332E : 0xFF1C2026); Stil.gross(g, font, Component.literal("" + n), bx + w / 2f - font.width("" + n), yy + 13, 2, Stil.TEXT); } g.disableScissor();
		g.fill(m - 1, yy - 6, m + 1, yy + 46, Stil.GELB); g.fill(m - 4, yy - 8, m + 4, yy - 5, Stil.GELB);
	}
	private void karten(GuiGraphics g) {
		g.drawString(font, Stil.t("casino.bank"), x + 14, y + 34, 0xFFBFD6C9); g.drawString(font, Stil.t("casino.du"), x + 14, y + 122, 0xFFBFD6C9); g.drawString(font, Stil.t("casino.regel"), x + b - 14 - font.width(Stil.t("casino.regel")), y + 34, 0xFF7F9A8C); if (werte == null) return;
		List<Integer> ich = new java.util.ArrayList<>(), bank = new java.util.ArrayList<>(); for (int i = 4; i < werte.length; i++) (i < 4 + werte[3] ? ich : bank).add(werte[i]);
		for (int i = 0; i < bank.size(); i++) karte(g, bank.get(i), x + 60 + i * 44, y + 32); for (int i = 0; i < ich.size(); i++) karte(g, ich.get(i), x + 60 + i * 44, y + 120);
		Stil.gross(g, font, Component.literal("" + Casino.punkte(ich)), x + 14, y + 138, 2, Stil.TEXT); bank.remove(Integer.valueOf(-1)); Stil.gross(g, font, Component.literal("" + Casino.punkte(bank)), x + 14, y + 50, 2, Stil.TEXT); Component e = Stil.t("casino.einsatz", werte[1]); g.drawString(font, e, x + b - 14 - font.width(e), y + 122, Stil.GELB);
	}
	private void karte(GuiGraphics g, int k, int xx, int yy) {
		g.fill(xx + 2, yy + 2, xx + 42, yy + 60, 0x60000000); g.fill(xx, yy, xx + 40, yy + 58, 0xFFF4F1E8); if (k < 0) { g.fill(xx + 3, yy + 3, xx + 37, yy + 55, 0xFF27303A); for (int i = 0; i < 4; i++) Stil.rahmen(g, xx + 6 + i * 4, yy + 6 + i * 6, 28 - i * 8, 46 - i * 12, Stil.AKZENT); return; }
		String[] n = { "A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K" }; int f = k % 4, farbe = f < 2 ? 0xFFB2332E : 0xFF14181C; Stil.gross(g, font, Component.literal(n[k / 4]), xx + 4, yy + 4, 1.5f, farbe); farbzeichen(g, f, xx + 20, yy + 38, farbe);
	}
	/** Herz, Karo, Pik, Kreuz aus Rechtecken. */
	private static void farbzeichen(GuiGraphics g, int f, int x, int y, int c) {
		String[][] z = { { ".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..." }, { "...X...", "..XXX..", ".XXXXX.", "..XXX..", "...X...", "......." }, { "...X...", "..XXX..", ".XXXXX.", "XXXXXXX", "XX.X.XX", "..XXX.." }, { "..XXX..", "..XXX..", "XXXXXXX", "XXXXXXX", "...X...", "..XXX.." } };
		for (int r = 0; r < 6; r++) for (int s = 0; s < 7; s++) if (z[f][r].charAt(s) == 'X') g.fill(x - 10 + s * 3, y - 9 + r * 3, x - 7 + s * 3, y - 6 + r * 3, c);
	}
	@Override public boolean isPauseScreen() { return false; }
}
