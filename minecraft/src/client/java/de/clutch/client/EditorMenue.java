package de.clutch.client;

import com.google.gson.Gson;
import de.clutch.Clutch;
import de.clutch.Editor;
import de.clutch.Fahrzeug;
import de.clutch.Werk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Menü des Missionseditors: was gesetzt wird, Einstellungen für das angeschaute Teil, die Mission und ihre Schritte. */
class EditorMenue extends Screen {
	private static final String[] REITER = { "setzen", "teil", "mission", "schritte" }; private static int reiter;
	/** Stand vom Server oder null, wenn der Editor zu ist; art = was die Taste zum Setzen hinstellt. */
	static Editor.Stand stand; static String art = Werk.TAETER;
	private int x, y, b, h, zeile;
	EditorMenue() { super(Stil.t("editor")); }

	static void empfangen(String text) { stand = text.isEmpty() ? null : new Gson().fromJson(text, Editor.Stand.class); if (Minecraft.getInstance().screen instanceof EditorMenue e) if (stand == null) e.onClose(); else e.rebuildWidgets(); }
	/** Öffnet das Menü und fragt, worauf gerade geschaut wird. */
	static void oeffnen(Minecraft mc) { Eigene.senden(Editor.WAHL, ""); mc.setScreen(new EditorMenue()); }
	private static void wert(String feld, Object v) { Eigene.senden(Editor.WERT, feld + "\t" + v); }
	private static void teil(String feld, Object v) { Eigene.senden(Editor.TEIL, feld + "\t" + v); }
	private Werk.Teil gewaehlt() { int i = stand.wahl, n = stand.werk.teile.size(); return i < 0 ? null : i < n ? stand.werk.teile.get(i) : i == n + 2 ? stand.werk.geber : null; }
	static Component name(String a) { return Stil.t("editor.art." + a); }

	@Override protected void init() {
		if (stand == null) return; b = Math.min(width - 20, 560); h = Math.min(height - 16, 320); x = (width - b) / 2; y = (height - h) / 2; zeile = 0;
		for (int i = 0; i < REITER.length; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x, y + 28 + i * 27, 104, 24, Stil.t("editor." + REITER[i]), false, () -> { reiter = k; rebuildWidgets(); }).wenn(() -> reiter == k)); }
		String[] n = { "speichern", "testen", "beenden" }; int[] was = { Editor.SPEICHERN, Editor.TESTEN, Editor.BEENDEN }; int w = b / 3; for (int i = 0; i < 3; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x + i * w, y + h - 32, w - 4, 30, Stil.t("editor." + n[i]), i == 0, () -> { if (k > 0) onClose(); Eigene.senden(was[k], ""); })); }
		int xx = x + 116, breit = b - 116;
		switch (reiter) {
			case 0 -> {
				List<String> l = new ArrayList<>(List.of(Editor.START, Editor.WAGEN, Editor.GEBER)); l.addAll(Werk.ARTEN); int s = 4, wb = breit / s; for (int i = 0; i < l.size(); i++) { String a = l.get(i); addRenderableWidget(new Stil.Knopf(xx + i % s * wb, y + 58 + i / s * 24, wb - 4, 21, name(a), false, () -> { art = a; onClose(); }).wenn(() -> art.equals(a))); }
				for (int i = 1; i <= Werk.SCHRITTE; i++) { int k = i; addRenderableWidget(new Stil.Knopf(xx + 70 + (i - 1) * 24, y + 28, 21, 21, Component.literal("" + i), false, () -> Eigene.senden(Editor.SCHRITT, "" + k)).wenn(() -> stand.ab == k)); }
			}
			case 1 -> {
				Werk.Teil t = gewaehlt(); if (stand.wahl < 0) return; if (t != null) {
					boolean mensch = List.of(Werk.TAETER, Werk.BOSS, Werk.GESUCHTER, Werk.GEISEL, Werk.PERSON).contains(t.art), feind = mensch && !t.art.equals(Werk.GEISEL) && !t.art.equals(Werk.PERSON), auto = t.art.equals(Werk.FAHRZEUG) || t.art.equals(Werk.FLUCHT);
					feld("name", t.name, 30, v -> teil("name", v)); feld("text", t.text, 240, v -> teil("text", v)); if (stand.wahl < stand.werk.teile.size()) zahl(Stil.t("editor.ab", t.ab), v -> teil("ab", t.ab + v));
					if (mensch || auto) zahl(Stil.t("editor.haut", t.haut + 1), v -> teil("haut", t.haut + v)); if (feind) zahl(Stil.t("editor.waffe").append(": ").append((t.waffe < Clutch.AUSWAHL.size() ? Clutch.AUSWAHL.get(t.waffe) : Clutch.ZWEIT.get(t.waffe - Clutch.AUSWAHL.size())).getDescription()), v -> teil("waffe", t.waffe + v)); if (auto) zahl(Stil.t("auto." + t.waffe % Fahrzeug.TYPEN.size()), v -> teil("waffe", Math.floorMod(t.waffe % Fahrzeug.TYPEN.size() + v, Fahrzeug.TYPEN.size())));
					if (t.art.equals(Werk.HALTEN)) zahl(Stil.t("editor.zeit", t.zeit), v -> teil("zeit", Math.max(1, t.zeit + v * 5))); if (t.art.equals(Werk.BEUTE)) zahl(Stil.t("editor.beute", Math.max(20, t.zeit * 10)), v -> teil("zeit", Math.max(1, t.zeit + v)));
					zahl(Stil.t("editor.dreh", Math.round(t.yaw)), v -> teil("yaw", Math.round(t.yaw) + v * 15)); if (feind) { an(Stil.t("editor.wache"), t.wache, () -> teil("wache", t.wache ? 0 : 1)); an(Stil.t("editor.alarm"), t.alarm, () -> teil("alarm", t.alarm ? 0 : 1)); }
				}
				addRenderableWidget(new Stil.Knopf(x + b - 104, y + 28, 100, 19, Stil.t("editor.weg"), false, () -> Eigene.senden(Editor.LOESCHEN, "wahl")));
			}
			case 2 -> {
				Werk k = stand.werk; feld("name", k.name, 40, v -> wert("name", v)); feld("text", k.text, 400, v -> wert("text", v)); zahl(k.uhr < 0 ? Stil.t("editor.uhr.egal") : Stil.t("uhr." + k.uhr), v -> wert("uhr", Math.floorMod(k.uhr + 1 + v, 4) - 1)); zahl(k.frist == 0 ? Stil.t("editor.frist.ohne") : Stil.t("editor.frist", k.frist), v -> wert("frist", Math.max(0, k.frist + v * 15)));
				zahl(Stil.t("editor.lohn", k.lohn), v -> wert("lohn", Math.max(0, k.lohn + v * 25))); zahl(Stil.t("editor.team", k.team), v -> wert("team", Math.floorMod(k.team + v, 4))); an(Stil.t("seite." + k.seite), k.seite == 1, () -> wert("seite", 1 - k.seite));
			}
			default -> { for (int i = 0; i < Werk.SCHRITTE; i++) { int k = i; feld("" + (i + 1), i < stand.werk.schritte.size() ? stand.werk.schritte.get(i) : "", 90, v -> wert("schritt" + k, v)); } }
		}
	}
	private int oben() { return y + 28 + zeile++ * hoch(); }
	private int hoch() { return reiter == 3 ? Math.min(24, (h - 62) / 9) : 24; }
	private void feld(String n, String v, int lang, java.util.function.Consumer<String> los) {
		int yy = oben(); boolean kurz = n.length() == 1; EditBox e = new EditBox(font, x + (kurz ? 136 : 176), yy + 1, b - (kurz ? 140 : 180) - (reiter == 1 && zeile == 1 ? 108 : 0), 18, Component.literal(n)); e.setMaxLength(lang); e.setValue(v.startsWith("clutch.") ? Component.translatable(v).getString() : v); e.moveCursorToStart(false); e.setResponder(los); addRenderableWidget(e);
	}
	private void zahl(Component c, IntConsumer los) { int yy = oben(), xx = x + 116; addRenderableWidget(new Stil.Knopf(xx, yy, 24, 20, Component.literal("-"), false, () -> los.accept(-1))); var m = addRenderableWidget(new Stil.Knopf(xx + 27, yy, 220, 20, c, false, () -> los.accept(1))); m.active = true; addRenderableWidget(new Stil.Knopf(xx + 250, yy, 24, 20, Component.literal("+"), false, () -> los.accept(1))); }
	private void an(Component c, boolean an, Runnable los) { addRenderableWidget(new Stil.Knopf(x + 116, oben(), 274, 20, c, false, los).wenn(() -> an)); }

	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, Component.literal(stand == null ? "" : stand.werk.name), x, y); if (stand == null) return; int xx = x + 116; Component r = Stil.t(stand.gespeichert ? "editor.ist.gespeichert" : "editor.ist.offen"); g.drawString(font, r, x + b - font.width(r), y + 6, stand.gespeichert ? Stil.GRUEN : Stil.GELB);
		if (reiter == 0) { g.drawString(font, Stil.t("editor.schritt"), xx, y + 34, Stil.MATT); g.drawWordWrap(font, Stil.t("editor.hilfe.setzen"), xx, y + 58 + 5 * 24 + 6, b - 120, Stil.MATT); }
		if (reiter == 1) { Werk.Teil k = gewaehlt(); if (stand.wahl < 0) g.drawWordWrap(font, Stil.t("editor.hilfe.teil"), xx, y + 32, b - 120, Stil.TEXT); else if (k == null) g.drawString(font, name(stand.wahl == stand.werk.teile.size() ? Editor.START : Editor.WAGEN), xx, y + 34, Stil.GELB); else { g.drawString(font, Stil.t("editor.name"), xx, y + 34, Stil.MATT); g.drawString(font, Stil.t("editor.text"), xx, y + 58, Stil.MATT); Component a = name(stand.wahl > stand.werk.teile.size() ? Editor.GEBER : k.art); g.drawString(font, a, x + b - 4 - font.width(a), y + 86, Stil.GELB); } }
		if (reiter == 2) { g.drawString(font, Stil.t("editor.name"), xx, y + 34, Stil.MATT); g.drawString(font, Stil.t("editor.text"), xx, y + 58, Stil.MATT); }
		if (reiter == 3) for (int i = 0; i < Werk.SCHRITTE; i++) g.drawString(font, "" + (i + 1), xx + 6, y + 34 + i * hoch(), stand.ab == i + 1 ? Stil.GELB : Stil.MATT);
		g.drawWordWrap(font, Stil.t("editor.zahlen", stand.werk.teile.size(), stand.bloecke), x, y + 28 + 4 * 27 + 6, 104, Stil.MATT);
	}
	/** Kasten oben links, solange gebaut wird. */
	static void malen(GuiGraphics g) {
		var f = Minecraft.getInstance().font; var o = Minecraft.getInstance().options; Stil.kasten(g, 6, 6, 216, 40, 0xD0101418); g.fill(6, 6, 9, 46, Stil.AKZENT); g.drawString(f, f.plainSubstrByWidth(stand.werk.name, 190), 15, 12, Stil.TEXT); g.drawString(f, Stil.t("editor.jetzt", stand.ab, name(art)), 15, 24, Stil.GELB); int u = g.guiHeight() - 17, xx = 6;
		Object[][] k = { { ClutchClient.laden, "setzen" }, { ClutchClient.messer, "weg" }, { ClutchClient.menue, "menue" }, { o.keyInventory, "bloecke" } }; int l = 8; for (Object[] q : k) l += Math.max(13, f.width(Anzeige.name((net.minecraft.client.KeyMapping) q[0])) + 6) + 14 + f.width(Stil.t("editor.taste." + q[1])); g.fill(0, 48, l, 66, 0xC0101418); for (Object[] q : k) xx += Stil.taste(g, f, Anzeige.name((net.minecraft.client.KeyMapping) q[0]), Stil.t("editor.taste." + q[1]), xx, 50) + 10;
	}
	@Override public boolean isPauseScreen() { return false; }
}
