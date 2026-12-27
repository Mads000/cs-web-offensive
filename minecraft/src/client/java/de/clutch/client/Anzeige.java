package de.clutch.client;

import de.clutch.Clutch;
import de.clutch.Granate;
import de.clutch.Netz;
import de.clutch.Stadt;
import de.clutch.Waffe;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Alles, was während des Spiels im Bild steht: Leben, Waffe, Auftrag, Minimap, Kompass, Tasten. */
final class Anzeige {
	private record Taste(Component k, Component was) { }

	private static Object welt;
	private static long beginn, fertig;
	/** Deckt das Bild beim Betreten der Stadt zu, bis die Umgebung wirklich da ist, und blendet dann weich ein. */
	private static void einblenden(GuiGraphics g, Minecraft mc) {
		long jetzt = net.minecraft.Util.getMillis();
		if (welt != mc.level) { welt = mc.level; beginn = jetzt; fertig = 0; }
		if (fertig == 0 && (jetzt - beginn > 5000 || jetzt - beginn > 900 && mc.levelRenderer.countRenderedSections() > 40 && mc.levelRenderer.hasRenderedAllSections())) fertig = jetzt;
		ClutchClient.bedeckt = fertig == 0; float a = fertig == 0 ? 1 : 1 - (jetzt - fertig) / 700f; if (a <= 0.03f) return;
		int b = g.guiWidth(), h = g.guiHeight(), d = (int) (a * 255) << 24; g.fill(0, 0, b, h, d | 0x0C1014); if (a < 0.2f) return;
		Font f = mc.font; Component c = Component.literal("CLUTCH"); Stil.gross(g, f, c, b / 2 - f.width(c) * 2, h / 2 - 22, 4, d | 0xF2F4F6); g.fill(b / 2 - 40, h / 2 + 16, b / 2 + 40, h / 2 + 17, d | 0x2A3440);
		int x = (int) ((jetzt / 6) % 110) - 30; g.fill(b / 2 - 40 + Mth.clamp(x, 0, 80), h / 2 + 16, b / 2 - 40 + Mth.clamp(x + 30, 0, 80), h / 2 + 17, d | Stil.AKZENT & 0xFFFFFF);
	}
	static void malen(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player; if (!ClutchClient.bedeckt) { sicht(g, mc); anzeigen(g, mc, p); } if (p != null && ClutchClient.stadt()) { g.flush(); Stil.alphaAn(); einblenden(g, mc); }
	}
	private static void anzeigen(GuiGraphics g, Minecraft mc, LocalPlayer p) {
		if (p == null || mc.options.hideGui || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) return;
		if (EditorMenue.stand != null) { EditorMenue.malen(g); return; } Font f = mc.font; int b = g.guiWidth(), h = g.guiHeight(); boolean stadt = ClutchClient.stadt() && !p.isSpectator(); ItemStack st = p.getMainHandItem(); Stil.alphaAn(); if (stadt && Sendung.anzeigen(g, f, b, h, mc.getTimer().getGameTimeDeltaPartialTick(false))) return;
		if (stadt) { leben(g, f, p, h); tasten(g, f, mc, p, b, h); minimap(g, f, p, b); kompass(g, f, p, b); }
		visier(g, p, st, b, h); granaten(g, f, p, b, h);
		if (st.getItem() instanceof Granate || st.getItem() instanceof de.clutch.Messer) { Component c = st.getHoverName(); g.drawString(f, c, b - 10 - f.width(c), h - 38, Stil.TEXT); }
		else if (st.getItem() instanceof Waffe w) waffe(g, f, p, st, w, b, h); else if (stadt) g.drawString(f, Stil.t("haende"), b - 10 - f.width(Stil.t("haende")), h - 38, Stil.MATT);
		if (ClutchClient.treffer > 0) {
			int x = b / 2, y = h / 2, c = ClutchClient.trefferArt == Netz.AUS ? 0xFFFF4040 : ClutchClient.trefferArt == Netz.KOPF ? Stil.GELB : 0xFFFFFFFF;
			for (int i = 3; i < 7; i++) { g.fill(x - i - 1, y - i - 1, x - i, y - i, c); g.fill(x + i - 1, y - i - 1, x + i, y - i, c); g.fill(x - i - 1, y + i - 1, x - i, y + i, c); g.fill(x + i - 1, y + i - 1, x + i, y + i, c); }
		}
		if (ClutchClient.stand.phase() == 1) { if (ClutchClient.stand.mission() < 0) werk(g, f, ClutchClient.stand, b, h); else auftrag(g, f, ClutchClient.stand, b, h); }
		if (p.getVehicle() instanceof de.clutch.Fahrzeug a) { Component c = Component.literal("" + Math.round(Math.abs(a.tempo) * 88)); int x = b / 2 - 40, y = h - 52; Stil.kasten(g, x, y, 80, 28, 0xA0101418); Stil.gross(g, f, c, x + 34 - f.width(c) * 2, y + 7, 2, Stil.TEXT); g.drawString(f, "km/h", x + 42, y + 14, Stil.MATT); if (a instanceof de.clutch.Hubschrauber u) { Component d = Stil.t("hoehe", Math.max(0, Math.round(u.getY() - u.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, u.getBlockX(), u.getBlockZ())))); Stil.kasten(g, x + 84, y, f.width(d) + 12, 28, 0xA0101418); g.drawString(f, d, x + 90, y + 10, Stil.TEXT); } g.fill(x, y + 26, x + Math.round(74 * Math.min(1, Math.abs(a.tempo) / a.typ().spitze())), y + 28, Stil.AKZENT); }
		int balken = 40; for (var a : p.clientLevel.getEntitiesOfClass(de.clutch.Fahrzeug.class, p.getBoundingBox().inflate(190), a -> a instanceof de.clutch.Hubschrauber u ? u.gegner() && u.leben() < 100 && !u.stuerzt() : a.leben() < 100 && a.leben() > 0 && a.getFirstPassenger() instanceof de.clutch.Passant)) { int x = b / 2 - 60; g.drawCenteredString(f, Stil.t(a instanceof de.clutch.Hubschrauber ? "flucht.heli" : "flucht.wagen"), b / 2, balken, 0xFFFF6040); Stil.kasten(g, x, balken + 11, 120, 6, 0xC0101418); g.fill(x + 1, balken + 12, x + 1 + 118 * a.leben() / 100, balken + 16, 0xFFFF6040); if ((balken += 21) > 90) break; }
		if (ClutchClient.test >= 0) { Component c = Stil.t("test.marke", name(ClutchClient.testen)); int br = f.width(c) + 14; Stil.kasten(g, b - 8 - br, 110, br, 16, 0xA0101418); g.drawString(f, c, b - 1 - br, 114, Stil.GELB); }
		if (stadt) { geld(g, f, b); funk(g, f, b, h); }
	}
	private static void waffe(GuiGraphics g, Font f, LocalPlayer p, ItemStack st, Waffe w, int b, int h) {
		boolean laedt = p.getCooldowns().isOnCooldown(w); int m = Waffe.magazin(st), x = b - 124, y = h - 52; Stil.kasten(g, x, y, 116, 32, 0xA0101418); g.fill(x, y, x + 2, y + 32, Stil.AKZENT);
		g.drawString(f, st.getHoverName(), x + 8, y + 5, Stil.TEXT); Component c = laedt ? Stil.t("laedt") : Component.literal("" + m);
		if (laedt) { g.drawString(f, c, x + 8, y + 18, 0xFFFF6040); g.fill(x + 60, y + 21, x + 108, y + 23, Stil.RAND); g.fill(x + 60, y + 21, x + 60 + Math.round(48 * (1 - p.getCooldowns().getCooldownPercent(w, 0))), y + 23, Stil.GELB); }
		else { Stil.gross(g, f, c, x + 8, y + 15, 1.6f, m * 4 <= w.w.magazin() ? 0xFFFF6040 : Stil.GELB); g.drawString(f, "/ " + Waffe.reserve(st), x + 14 + Math.round(f.width(c) * 1.6f), y + 19, Stil.MATT); }
	}
	/** Leuchtpunkt beim Zielen, beim Scharfschützengewehr der Blick durchs Fernrohr. */
	private static void visier(GuiGraphics g, LocalPlayer p, ItemStack st, int b, int h) {
		int x = b / 2, y = h / 2; if (!ClutchClient.angelegt()) { if (Waffe.laser(st) && st.getItem() instanceof Waffe && !st.has(Clutch.LAEDT) && !p.isSprinting()) { g.fill(x - 2, y - 2, x + 2, y + 2, 0x50FF2020); g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFF4040); } return; }
		if (!Hand.fernrohr(st)) { g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFF3A2A); return; }
		if (Hand.ziel() < 0.85f) return; float r = h * 0.46f;
		for (int i = 0; i < h; i++) { float d = i + 0.5f - h / 2f, w = Math.abs(d) < r ? Mth.sqrt(r * r - d * d) : 0; int l = Math.round(b / 2f - w), k = Math.round(b / 2f + w); g.fill(0, i, l, i + 1, 0xFF050607); g.fill(k, i, b, i + 1, 0xFF050607); if (w > 0) { g.fill(l, i, l + 3, i + 1, 0x90050607); g.fill(k - 3, i, k, i + 1, 0x90050607); } }
		int q = Math.round(r); g.fill(x - q, y, x - 6, y + 1, 0xE0101010); g.fill(x + 6, y, x + q, y + 1, 0xE0101010); g.fill(x, y - q, x + 1, y - 6, 0xE0101010); g.fill(x, y + 6, x + 1, y + q, 0xE0101010); for (int i = 1; i < 5; i++) { g.fill(x - 3, y + i * q / 6, x + 4, y + i * q / 6 + 1, 0xC0101010); } g.fill(x, y, x + 1, y + 1, 0xFFFF3A2A);
	}
	/** Plätze 4 bis 6: wie viele Granaten noch da sind. */
	private static void granaten(GuiGraphics g, Font f, LocalPlayer p, int b, int h) {
		if (!ClutchClient.stadt()) return;
		for (int i = 0; i < 3; i++) { ItemStack s = p.getInventory().getItem(3 + i); boolean an = p.getInventory().selected == 3 + i; int x = b - 124 + i * 40, y = h - 76; Stil.kasten(g, x, y, 36, 20, an ? 0xD0D9623A : 0xA0101418); if (!s.isEmpty()) g.renderItem(s, x + 1, y + 2); g.drawString(f, "" + s.getCount(), x + 21, y + 6, s.isEmpty() ? 0xFF606870 : Stil.TEXT); }
	}
	/** Weißes Bild nach einer Blendgranate, graues mitten im Rauch. */
	static void sicht(GuiGraphics g, Minecraft mc) {
		int b = g.guiWidth(), h = g.guiHeight(); if (mc.level == null) return; var auge = mc.gameRenderer.getMainCamera().getPosition();
		for (var e : mc.level.getEntitiesOfClass(de.clutch.Wurf.class, new net.minecraft.world.phys.AABB(auge, auge).inflate(6), de.clutch.Wurf::istWolke)) { double d = e.position().add(0, 1.4, 0).distanceTo(auge); int a = (int) (Mth.clamp(1.5 - d / 3.4, 0, 0.93) * e.dichte(0) * 255); if (a > 3) g.fill(0, 0, b, h, a << 24 | 0xB4B8BC); }
		if (ClutchClient.blende > 0) { int a = (int) (Math.min(1, ClutchClient.blende / 45) * 255); if (a > 3) g.fill(0, 0, b, h, a << 24 | 0xFFFFFF); }
	}
	private static void leben(GuiGraphics g, Font f, LocalPlayer p, int h) {
		float v = p.getHealth() / p.getMaxHealth(); int x = 8, y = h - 46; Stil.kasten(g, x, y, 116, 26, 0xA0101418); g.fill(x, y, x + 2, y + 26, v > 0.35f ? Stil.GRUEN : 0xFFE04040); int n = Math.max(1, Mth.ceil(p.getHealth() * 5));
		Stil.gross(g, f, Component.literal("" + n), x + 8, y + 6, 1.6f, v > 0.35f ? Stil.TEXT : 0xFFFF6040); for (int i = 0; i < 10; i++) g.fill(x + 44 + i * 7, y + 10, x + 49 + i * 7, y + 16, i < v * 10 ? v > 0.35f ? Stil.GRUEN : 0xFFE04040 : Stil.RAND);
	}
	private static void minimap(GuiGraphics g, Font f, LocalPlayer p, int b) {
		int k = 74, x = b - k - 8, y = 8, w = 120; g.fill(x - 2, y - 2, x + k + 2, y + k + 2, 0xC0101418); g.enableScissor(x, y, x + k, y + k); float s = (float) k / w; double u = p.getX() - w / 2.0, v = p.getZ() - w / 2.0;
		g.pose().pushPose(); g.pose().translate(x - u * s, y - v * s, 0); g.pose().scale(s, s, 1); g.blit(Stil.STADT, 0, 0, 0, 0, Stadt.SX, Stadt.SZ, Stadt.SX, Stadt.SZ); g.pose().popPose();
		for (Ziel z : ziele()) punkt(g, x + Mth.clamp((float) (z.x - u) * s, 3, k - 3), y + Mth.clamp((float) (z.z - v) * s, 3, k - 3), z.farbe);
		Stadtkarte.pfeil(g, x + k / 2f, y + k / 2f, p.getYRot(), 1); g.disableScissor(); g.fill(x - 2, y + k + 2, x + k + 2, y + k + 4, Stil.AKZENT);
	}
	static void punkt(GuiGraphics g, float x, float y, int farbe) { int a = Math.round(x), c = Math.round(y); g.fill(a - 3, c - 3, a + 3, c + 3, 0xFF101418); g.fill(a - 2, c - 2, a + 2, c + 2, farbe); }

	private record Ziel(double x, double z, Component name, int farbe) { }
	private static List<Ziel> ziele() {
		List<Ziel> l = new ArrayList<>(); var t = Stadt.A.zentrale().mission(); Netz.Stand s = ClutchClient.stand;
		if (s.phase() == 1 && s.mission() < 0) { if (ClutchClient.lage != null) for (int[] o : ClutchClient.lage.orte()) l.add(new Ziel(o[0] + 0.5, o[2] + 0.5, Stil.t("ziel.name"), Stil.GRUEN)); } else if (s.phase() == 1) l.add(new Ziel(s.x() + 0.5, s.z() + 0.5, Stil.t("wagen"), Stil.GRUEN)); else l.add(new Ziel(t[0], t[2], Stil.t("zentrale"), Stil.AKZENT));
		if (ClutchClient.wegpunkt != null) l.add(new Ziel(ClutchClient.wegpunkt[0], ClutchClient.wegpunkt[1], Stil.t("wegpunkt"), Stil.GELB)); return l;
	}
	private static void kompass(GuiGraphics g, Font f, LocalPlayer p, int b) {
		int m = b / 2, w = Math.min(90, b / 5), y = 6; g.fill(m - w, y + 9, m + w, y + 10, 0x80FFFFFF); String[] r = { "S", "SW", "W", "NW", "N", "NO", "O", "SO" };
		for (int i = 0; i < 24; i++) { float d = Mth.wrapDegrees(i * 15 - p.getYRot()); if (Math.abs(d) > 78) continue; int x = m + Math.round(d / 80 * w); if (i % 3 == 0) g.drawCenteredString(f, r[i / 3], x, y - 1, i % 6 == 0 ? Stil.TEXT : Stil.MATT); else g.fill(x, y + 6, x + 1, y + 9, 0x80FFFFFF); }
		for (Ziel z : ziele()) {
			double dx = z.x - p.getX(), dz = z.z - p.getZ(), weit = Math.hypot(dx, dz); if (weit < 6) continue; float d = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot()); int x = m + Math.round(Mth.clamp(d / 80, -1, 1) * w);
			punkt(g, x, y + 10, z.farbe); if (Math.abs(d) < 14) g.drawCenteredString(f, Component.empty().append(z.name).append(" " + Math.round(weit) + " m"), m, y + 17 + (z.farbe == Stil.GELB ? 10 : 0), z.farbe);
		}
	}
	private static void auftrag(GuiGraphics g, Font f, Netz.Stand s, int b, int h) {
		var p = Stadt.A.missionen().get(s.mission()); boolean fertig = p.art().equals("beweise") && s.fertig() >= s.gesamt(); int hh = s.frist() >= 0 ? 74 : 62;
		Component ziel = fertig ? Stil.t("ziel.zurueck") : Stil.t("ziel." + p.art(), s.fertig(), s.gesamt()); int br = Math.max(150, Math.max(f.width(ziel), f.width(Stil.t("m." + p.id()))) + 24);
		Stil.kasten(g, 8, 8, br, hh, 0xA0101418); g.fill(8, 8, 10, 8 + hh, Stil.AKZENT); g.drawString(f, String.format("BODYCAM %02d:%02d", s.zeit() / 60, s.zeit() % 60), 16, 13, Stil.MATT); if (s.zeit() % 2 == 0) g.fill(br - 4, 14, br + 2, 20, 0xFFFF3030);
		g.drawString(f, Stil.t("m." + p.id()), 16, 25, Stil.GELB); g.drawString(f, ziel, 16, 38, Stil.TEXT); Component u = Stil.t("anzeige.taeter", s.taeter()); if (s.folgen() > 0) u = Stil.t("ziel.folgen", s.folgen()); g.drawString(f, u, 16, 50, Stil.MATT);
		if (s.frist() >= 0) g.drawString(f, Stil.t("anzeige.frist", s.frist()), 16, 63, s.frist() < 30 && s.zeit() % 2 == 0 ? 0xFFFFFFFF : 0xFFFF6040);
		arbeit(g, f, s, b, h);
	}
	private static void arbeit(GuiGraphics g, Font f, Netz.Stand s, int b, int h) {
		if (s.arbeit() > 0) { int x = b / 2 - 60, y = h / 2 + 24; g.drawCenteredString(f, s.mission() < 0 ? Stil.t("bleibdran") : Stil.t("entschaerfen"), b / 2, y, Stil.GELB); g.fill(x, y + 12, x + 120, y + 17, Stil.GRUND); g.fill(x + 1, y + 13, x + 1 + 118 * s.arbeit() / 100, y + 16, Stil.GELB); }
	}
	/** Nebenauftrag oder eigene Mission: Titel und der nächste Schritt. */
	private static void werk(GuiGraphics g, Font f, Netz.Stand s, int b, int h) {
		var l = ClutchClient.lage; if (l == null) return; Component titel = Stil.roh(l.titel()), ziel = Stil.roh(l.ziel()); var z = f.split(ziel, 170); int br = 190, hh = 34 + z.size() * 10 + (s.gesamt() > 1 ? 11 : 0) + (s.frist() >= 0 ? 12 : 0), y = 38;
		Stil.kasten(g, 8, 8, br, hh, 0xA0101418); g.fill(8, 8, 10, 8 + hh, l.neben() ? Stil.GELB : Stil.AKZENT); g.drawString(f, l.neben() ? Stil.t(l.ziel().startsWith("clutch.leit") || l.ziel().startsWith("clutch.streife") ? "leit.name" : l.ziel().startsWith("clutch.anfahrt") ? "anfahrt" : "werk.neben") : Component.literal(String.format("BODYCAM %02d:%02d", s.zeit() / 60, s.zeit() % 60)), 16, 13, Stil.MATT); g.drawString(f, titel, 16, 25, Stil.GELB);
		for (var q : z) { g.drawString(f, q, 16, y, Stil.TEXT); y += 10; } if (s.gesamt() > 1) { g.drawString(f, s.fertig() + " / " + s.gesamt(), 16, y + 1, Stil.MATT); y += 11; }
		if (s.frist() >= 0) g.drawString(f, Stil.t("anzeige.frist", s.frist()), 16, y + 1, s.frist() < 15 && s.zeit() % 2 == 0 ? 0xFFFFFFFF : 0xFFFF6040); arbeit(g, f, s, b, h);
	}
	private static void geld(GuiGraphics g, Font f, int b) { Component c = Stil.t("geld", ClutchClient.profil.geld()); Stil.kasten(g, b - 84, 90, 76, 16, 0xA0101418); g.drawString(f, c, b - 14 - f.width(c), 94, Stil.GELB); g.fill(b - 79, 94, b - 72, 101, Stil.GELB); g.fill(b - 77, 96, b - 74, 99, 0xFF8A6A1A); }
	/** Funkspruch in der Mitte unten, schreibt sich von selbst. */
	private static void funk(GuiGraphics g, Font f, int b, int h) {
		var n = ClutchClient.funk; if (n == null) return; String t = Stil.roh(n.text()).getString(); int da = (90 + t.length() * 2 - ClutchClient.funkZeit) * 2; var z = f.split(Component.literal(t.substring(0, Math.min(t.length(), da))), 250); int br = 270, hh = 20 + z.size() * 10, x = (b - br) / 2, y = h - 78 - hh;
		Stil.kasten(g, x, y, br, hh, 0xD0101418); g.fill(x, y, x + 3, y + hh, Stil.GRUEN); g.drawString(f, Stil.roh(n.name()), x + 10, y + 5, Stil.GRUEN); for (int i = 0; i < 9; i++) { int k = da < t.length() ? 1 + Math.abs(Mth.floor(Mth.sin((ClutchClient.funkZeit + i * 7) * 0.9f) * 5)) : 1; g.fill(x + br - 40 + i * 3, y + 9 - k / 2, x + br - 38 + i * 3, y + 10 + k / 2, Stil.GRUEN); }
		for (int i = 0; i < z.size(); i++) g.drawString(f, z.get(i), x + 10, y + 17 + i * 10, Stil.TEXT);
	}
	static Component name(KeyMapping k) { return k == Minecraft.getInstance().options.keyAttack ? Stil.t("maus.links") : k == Minecraft.getInstance().options.keyUse ? Stil.t("maus.rechts") : k.getTranslatedKeyMessage(); }
	/** Unten im Bild: was gerade mit welcher Taste geht. */
	private static void tasten(GuiGraphics g, Font f, Minecraft mc, LocalPlayer p, int b, int h) {
		Options o = mc.options;
		if (Einrichten.laeuft()) { Component c = Einrichten.hinweis(); int l = f.width(c); Stil.kasten(g, b / 2 - l / 2 - 10, h - 64, l + 20, 20, 0xE0101418); g.drawString(f, c, b / 2 - l / 2, h - 58, Stil.GELB); }
		if (ClutchClient.hinweis != null) { Component c = Stil.t(ClutchClient.hinweis); int l = f.width(c) + 26, x = b / 2 - l / 2, y = h - 62; Stil.kasten(g, x - 6, y - 4, l + 14, 21, 0xC0101418); g.fill(x - 6, y - 4, x - 4, y + 17, Stil.AKZENT); Stil.taste(g, f, name(o.keyInventory), c, x, y); }
		if (ClutchClient.anfahrt()) { Component c = Stil.t("anfahrt.weiter"); int l = f.width(c) + 26, x = b / 2 - l / 2, y = 44; Stil.kasten(g, x - 6, y - 4, l + 14, 21, 0xC0101418); Stil.taste(g, f, name(ClutchClient.ablehnen), c, x, y); }
		if (!Einstellungen.hilfe) return; if (p.getVehicle() instanceof de.clutch.Hubschrauber u && u.getControllingPassenger() == null) return;
		if (p.getVehicle() instanceof de.clutch.Hubschrauber) { leiste(g, f, b, h, List.of(new Taste(Component.literal(taste(o.keyUp) + taste(o.keyLeft) + taste(o.keyDown) + taste(o.keyRight)), Stil.t("taste.fliegen")), new Taste(name(o.keyJump), Stil.t("taste.steigen")), new Taste(name(o.keySprint), Stil.t("taste.sinken")), new Taste(name(ClutchClient.garage), Stil.t("taste.licht")), new Taste(name(o.keyAttack), Stil.t("taste.schiessen")), new Taste(name(o.keyInventory), Stil.t("taste.aussteigen")))); return; }
		if (p.getVehicle() instanceof de.clutch.Fahrzeug) { leiste(g, f, b, h, List.of(new Taste(Component.literal(taste(o.keyUp) + taste(o.keyLeft) + taste(o.keyDown) + taste(o.keyRight)), Stil.t("taste.gas")), new Taste(name(o.keyJump), Stil.t("taste.handbremse")), new Taste(name(ClutchClient.garage), Stil.t("taste.hupe")), new Taste(name(o.keyAttack), Stil.t("taste.schiessen")), new Taste(name(o.keyInventory), Stil.t("taste.aussteigen")), new Taste(name(ClutchClient.karte), Stil.t("taste.karte")))); return; }
		List<Taste> l = new ArrayList<>(); boolean waffe = p.getMainHandItem().getItem() instanceof Waffe, einsatz = ClutchClient.stand.phase() == 1;
		l.add(new Taste(Component.literal(taste(o.keyUp) + taste(o.keyLeft) + taste(o.keyDown) + taste(o.keyRight)), Stil.t("taste.laufen"))); l.add(new Taste(name(o.keySprint), Stil.t("taste.rennen")));
		if (waffe) { l.add(new Taste(name(o.keyAttack), Stil.t("taste.schiessen"))); l.add(new Taste(name(o.keyUse), Stil.t("taste.zielen"))); l.add(new Taste(name(ClutchClient.laden), Stil.t("taste.laden"))); int v = Waffe.vorn(p.getMainHandItem()); if (v > 0) l.add(new Taste(name(ClutchClient.lampe), Stil.t(v == 1 ? "taste.lampe" : "taste.laser"))); }
		if (p.getMainHandItem().getItem() instanceof Granate) l.add(new Taste(name(o.keyAttack), Stil.t("taste.werfen")));
		if (einsatz) { l.add(new Taste(name(ClutchClient.annehmen), Stil.t("taste.luft"))); l.add(new Taste(name(ClutchClient.rufen), Stil.t("taste.rufen"))); l.add(new Taste(name(ClutchClient.messer), Stil.t("taste.messer.kurz"))); l.add(new Taste(name(o.keyShift), Stil.t("taste.schleichen"))); }
		l.add(new Taste(Component.literal("1-2"), Stil.t("taste.waffe"))); l.add(new Taste(Component.literal("4-6"), Stil.t("taste.granate"))); l.add(new Taste(name(ClutchClient.karte), Stil.t("taste.karte"))); if (!einsatz) { l.add(new Taste(name(ClutchClient.garage), Stil.t("taste.garage"))); l.add(new Taste(name(ClutchClient.menue), Stil.t("taste.missionen"))); }
		leiste(g, f, b, h, l);
	}
	private static void leiste(GuiGraphics g, Font f, int b, int h, List<Taste> l) {
		int breit = -12; for (Taste t : l) breit += Math.max(13, f.width(t.k) + 6) + 4 + f.width(t.was) + 12;
		float s = Math.min(1, (b - 12f) / breit); g.fill(0, h - 17, b, h, 0x90101418); g.pose().pushPose(); g.pose().translate((b - breit * s) / 2, h - 8.5f - 6.5f * s, 0); g.pose().scale(s, s, 1); int x = 0; for (Taste t : l) x += Stil.taste(g, f, t.k, t.was, x, 0) + 12; g.pose().popPose();
	}
	private static String taste(KeyMapping k) { return k.getTranslatedKeyMessage().getString(); }
	private Anzeige() { }
}
