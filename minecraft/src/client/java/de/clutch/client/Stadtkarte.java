package de.clutch.client;

import com.mojang.math.Axis;
import de.clutch.Stadt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Karte der ganzen Stadt mit allen Orten, eigener Position und Wegpunkt. */
class Stadtkarte extends Screen {
	private int x, y, k;
	Stadtkarte() { super(Stil.t("menue.karte")); }
	@Override protected void init() { k = Math.min(height - 34, width - 20); x = (width - k) / 2; y = 26; }
	private float px(double w) { return (float) (w / Stadt.SX * k); }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y - 20); g.drawString(font, Stil.t("karte.hilfe"), x + k - font.width(Stil.t("karte.hilfe")), y - 12, Stil.MATT);
		g.blit(Stil.STADT, x, y, k, k, 0, 0, Stadt.SX, Stadt.SZ, Stadt.SX, Stadt.SZ); Stil.rahmen(g, x - 1, y - 1, k + 2, k + 2, Stil.AKZENT);
		for (int i = 0; i < Stadt.A.orte().size(); i++) {
			var o = Stadt.A.orte().get(i); int ox = x + Math.round(px(o.x())), oy = y + Math.round(px(o.z())), l = font.width(Stil.t("ort." + i)); boolean z = o.name().startsWith("CLUTCH");
			float s = Math.min(1, k / 420f); g.pose().pushPose(); g.pose().translate(ox, oy, 0); g.pose().scale(s, s, 1);
			g.fill(-l / 2 - 3, -6, l / 2 + 3, 6, z ? Stil.AKZENT : 0xC0101418); g.drawString(font, Stil.t("ort." + i), -l / 2, -4, Stil.TEXT, false); g.pose().popPose();
		}
		for (var h : Stadt.A.bahn().stationen()) for (int[] o : h.aus()) { int ox = x + Math.round(px(o[0])), oy = y + Math.round(px(o[1])); g.fill(ox - 5, oy - 5, ox + 5, oy + 5, 0xFF1F5FA8); g.drawString(font, "U", ox - 2, oy - 4, Stil.TEXT, false); }
		var pr = Stil.t("klappen", ClutchClient.profil.klappen(), Stadt.A.klappen().size()); g.drawString(font, pr, x + 6, y + k - 14, Stil.GELB);
		if (ClutchClient.wegpunkt != null) Anzeige.punkt(g, x + px(ClutchClient.wegpunkt[0]), y + px(ClutchClient.wegpunkt[1]), Stil.GELB);
		if (ClutchClient.lage != null) for (int[] o : ClutchClient.lage.orte()) Anzeige.punkt(g, x + px(o[0]), y + px(o[2]), Stil.GRUEN);
		if (ClutchClient.stand.phase() == 1 && ClutchClient.stand.mission() >= 0) Anzeige.punkt(g, x + px(ClutchClient.stand.x()), y + px(ClutchClient.stand.z()), Stil.GRUEN);
		pfeil(g, x + px(minecraft.player.getX()), y + px(minecraft.player.getZ()), minecraft.player.getYRot(), 1.3f);
	}
	static void pfeil(GuiGraphics g, float x, float y, float yaw, float s) {
		g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().mulPose(Axis.ZP.rotationDegrees(yaw + 180)); g.pose().scale(s, s, 1);
		for (int i = 0; i < 6; i++) g.fill(-i / 2 - 2, i - 5, i / 2 + 2, i - 4, 0xFF101418); for (int i = 0; i < 5; i++) g.fill(-i / 2 - 1, i - 4, i / 2 + 1, i - 3, 0xFFFFFFFF); g.pose().popPose();
	}
	@Override public boolean mouseClicked(double mx, double my, int t) {
		if (t == 1) { ClutchClient.wegpunkt = null; return true; }
		if (mx >= x && my >= y && mx < x + k && my < y + k) { ClutchClient.wegpunkt = new double[] { (mx - x) / k * Stadt.SX, (my - y) / k * Stadt.SZ }; return true; }
		return super.mouseClicked(mx, my, t);
	}
	@Override public boolean keyPressed(int c, int s, int m) { if (ClutchClient.karte.matches(c, s)) { onClose(); return true; } return super.keyPressed(c, s, m); }
	@Override public boolean isPauseScreen() { return false; }
}
