package de.clutch.client;

import de.clutch.Fahrzeug;
import de.clutch.Netz;
import de.clutch.Modi;
import de.clutch.Stadt;
import de.clutch.Testmodus;
import de.clutch.Werk;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Schaltpult der Testwelt: Schalter für den Spieler, Orte, Einsätze, Gegner und Welt. */
class Testmenue extends Screen {
	private static final String[] REITER = { "ich", "einsatz", "orte", "modi", "leben", "action", "welt" }; private static int reiter; private static List<Werk> werke;
	private int x, y, b, h, nr;
	Testmenue() { super(Stil.t("test")); }
	private static void tun(int was, int wert) { ClutchClient.senden(Netz.TEST, was, wert); }

	/** Ein Knopf im Raster, vier Spalten breit. */
	private Stil.Knopf feld(Component c, Runnable los) { int s = 4, w = (b - 130 - (s - 1) * 4) / s, xx = x + 130 + nr % s * (w + 4), yy = y + 30 + nr / s * 23; nr++; return addRenderableWidget(new Stil.Knopf(xx, yy, w, 20, c, false, los)); }
	private void schalter(String n, int bit) { feld(Stil.t("test." + n), () -> tun(Testmodus.SCHALTER, bit)).wenn(() -> (ClutchClient.test & bit) != 0); }
	private void zeile() { while (nr % 4 != 0) nr++; }
	private Runnable zu(Runnable r) { return () -> { r.run(); onClose(); }; }

	@Override protected void init() {
		b = Math.min(width - 16, 600); h = Math.min(height - 12, 300); x = (width - b) / 2; y = (height - h) / 2; nr = 0;
		for (int i = 0; i < REITER.length; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x, y + 30 + i * 24, 120, 21, Stil.t("test.reiter." + REITER[i]), false, () -> { reiter = k; rebuildWidgets(); }).wenn(() -> reiter == k)); }
		switch (reiter) {
			case 0 -> {
				schalter("unverwundbar", Testmodus.UNVERWUNDBAR); schalter("munition", Testmodus.MUNITION); schalter("fliegen", Testmodus.FLIEGEN); schalter("schnell", Testmodus.SCHNELL); schalter("stark", Testmodus.STARK); schalter("unsichtbar", Testmodus.UNSICHTBAR); zeile();
				for (int g : new int[] { 100, 1000, 10000 }) feld(Stil.t("test.geld", g), () -> tun(Testmodus.GELD, g)); feld(Stil.t("test.arm"), () -> tun(Testmodus.GELD, -1));
				feld(Stil.t("test.waffen"), () -> minecraft.setScreen(new Ausruestung(1, this))); feld(Stil.t("test.skins"), () -> minecraft.setScreen(new Ausruestung(0, this))); feld(Stil.t("test.heilen"), () -> tun(Testmodus.HEILEN, 0)); feld(Stil.t("test.autos"), () -> tun(Testmodus.AUTOS, 0));
				for (int i = 0; i < Fahrzeug.TYPEN.size(); i++) { int k = i; feld(Stil.t("auto." + i), zu(() -> tun(Testmodus.FAHRZEUG, k))); } zeile(); feld(Stil.t("test.neu"), () -> tun(Testmodus.NEU, 0));
			}
			case 1 -> {
				feld(Stil.t("test.weiter"), zu(() -> tun(Testmodus.WEITER, 0))); feld(Stil.t("test.geschafft"), zu(() -> tun(Testmodus.GESCHAFFT, 0))); feld(Stil.t("test.abbruch"), zu(() -> ClutchClient.senden(Netz.ABBRUCH, 0, 0))); schalter("ohnezeit", Testmodus.OHNE_ZEIT);
				for (int i = 0; i < Stadt.A.missionen().size(); i++) { int k = i; feld(Stil.t("m." + Stadt.A.missionen().get(i).id()), zu(() -> tun(Testmodus.EINSATZ, k))); } zeile();
				if (werke == null) werke = Werk.stadt(); for (int i = 0; i < werke.size(); i++) { int k = i; feld(Stil.roh(werke.get(i).name), zu(() -> tun(Testmodus.AUFTRAG, k))); }
			}
			case 2 -> {
				feld(Stil.t("zentrale"), zu(() -> ClutchClient.senden(Netz.HEIM, 0, 0))); var w = feld(Stil.t("test.wegpunkt"), zu(() -> tun(Testmodus.WEGPUNKT, (int) ClutchClient.wegpunkt[0] << 12 | (int) ClutchClient.wegpunkt[1]))); w.active = ClutchClient.wegpunkt != null; feld(Stil.t("test.karte"), () -> minecraft.setScreen(new Stadtkarte())); zeile();
				for (int i = 0; i < Stadt.A.orte().size(); i++) { int k = i; feld(Component.literal(Stadt.A.orte().get(i).name()), zu(() -> tun(Testmodus.ORT, k))); } zeile();
				for (int i = 0; i < Stadt.A.missionen().size(); i++) { int k = i; feld(Stil.t("m." + Stadt.A.missionen().get(i).id()), zu(() -> tun(Testmodus.EINGANG, k))); }
			}
			case 3 -> {
				for (int i = 0; i < Modi.GESUCHTE.length; i++) { int k = i; feld(Stil.t((ClutchClient.profil.mehr()[Netz.SEITE_NR] == 1 ? "befreiung." : "fahndung.") + i), zu(() -> { ClutchClient.senden(Netz.ABBRUCH, 0, 0); ClutchClient.senden(Netz.MODUS, Modi.FAHNDUNG, k); })); }
				for (int i = 0; i < Werk.folgen().size(); i++) { int k = i; feld(Stil.roh(Werk.folgen().get(i).name), zu(() -> { ClutchClient.senden(Netz.ABBRUCH, 0, 0); ClutchClient.senden(Netz.MODUS, Modi.FOLGE, k); })); }
				for (int i = 0; i < Modi.LOHN.length; i++) { int k = i; feld(Stil.t("raub.ort." + i), zu(() -> { ClutchClient.senden(Netz.ABBRUCH, 0, 0); ClutchClient.senden(Netz.MODUS, Modi.UEBERFALL, k); })); }
				feld(Stil.t("seite." + ClutchClient.profil.mehr()[Netz.SEITE_NR]), () -> { ClutchClient.senden(Netz.SEITE, 1 - ClutchClient.profil.mehr()[Netz.SEITE_NR], 0); onClose(); }); feld(Stil.t("test.anruf"), zu(() -> tun(Testmodus.ANRUF, 0))); for (int i = 0; i < Modi.STREIFEN; i++) { int k = i; feld(Stil.t("streife." + i), zu(() -> tun(Testmodus.STREIFE, k))); } feld(Stil.t("test.viertel"), () -> tun(Testmodus.VIERTEL, 0)); feld(Stil.t("test.angriff"), zu(() -> tun(Testmodus.ANGRIFF, 0))); feld(Stil.t("planung.gebiete"), () -> minecraft.setScreen(new Planung(2)));
			}
			case 4 -> {
				for (int i = 0; i < 10; i++) { int k = i; feld(Stil.t("test.haus." + i), zu(() -> tun(Testmodus.HAUS, k))); } zeile();
				for (int i = 0; i < 3; i++) { int k = i; feld(Stil.t("casino." + i), zu(() -> { tun(Testmodus.HAUS, 3); ClutchClient.spaeter = new Spieltisch(k); })); } feld(Stil.t("garage"), () -> minecraft.setScreen(new Garage()));
			}
			case 5 -> { for (int i = 0; i < 13; i++) { int k = i; feld(Stil.t("test.action." + i), zu(() -> tun(Testmodus.ACTION, k))); } feld(Stil.t("streife.4"), zu(() -> tun(Testmodus.STREIFE, 4))); feld(Stil.t("streife.5"), zu(() -> tun(Testmodus.STREIFE, 5))); feld(Stil.t("streife.6"), zu(() -> tun(Testmodus.STREIFE, 6))); }
			default -> {
				for (int i = 0; i < 3; i++) { int k = i; feld(Stil.t("uhr." + i), () -> ClutchClient.senden(Netz.UHR, k, 0)).wenn(() -> ClutchClient.profil.uhr() == k); } zeile();
				schalter("ohneleute", Testmodus.OHNE_LEUTE); schalter("ohneautos", Testmodus.OHNE_AUTOS); schalter("starr", Testmodus.STARR); schalter("unsichtbar", Testmodus.UNSICHTBAR);
				for (int n : new int[] { 1, 5, 12 }) feld(Stil.t("test.gegner", n), zu(() -> tun(Testmodus.GEGNER, n))); feld(Stil.t("test.raeumen"), zu(() -> tun(Testmodus.RAEUMEN, 0)));
			}
		}
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y + 4); Component c = Stil.t("geld", ClutchClient.profil.geld()); g.drawString(font, c, x + b - font.width(c), y + 10, Stil.GELB);
		g.drawWordWrap(font, Stil.t("test.info"), x, y + 30 + REITER.length * 24 + 6, 118, Stil.MATT);
	}
	@Override public boolean isPauseScreen() { return false; }
}
