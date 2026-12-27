package de.clutch.client;

import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Fahrzeug;
import de.clutch.Netz;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** Fahrzeuge ansehen, kaufen, lackieren und herbeirufen. */
class Garage extends Screen {
	private static int art, farbe; private int x, y, b, h; private Fahrzeug modell;
	Garage() { super(Stil.t("garage")); }
	private boolean hat() { return (ClutchClient.profil.autos() >> art & 1) != 0; }
	@Override protected void init() {
		b = Math.min(width - 20, 480); h = Math.min(height - 16, 280); x = (width - b) / 2; y = (height - h) / 2; int n = Fahrzeug.TYPEN.size(), zeile = Math.min(26, (h - 36) / n);
		for (int i = 0; i < n; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x, y + 30 + i * zeile, 130, zeile - 3, Stil.t("auto." + i), false, () -> { art = k; rebuildWidgets(); }).wenn(() -> art == k)); }
		for (int i = 0; i < Fahrzeug.FARBEN.length; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x + 142 + i * 22, y + h - 62, 19, 16, net.minecraft.network.chat.Component.empty(), false, () -> farbe = k) { @Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) { g.fill(getX() - 1, getY() - 1, getX() + width + 1, getY() + height + 1, farbe == k ? Stil.GELB : isHovered() ? Stil.TEXT : Stil.RAND); g.fill(getX(), getY(), getX() + width, getY() + height, 0xFF000000 | Fahrzeug.FARBEN[k]); } }); }
		int preis = Fahrzeug.TYPEN.get(art).preis(); var los = new Stil.Knopf(x + 142, y + h - 36, b - 142, 30, hat() ? Stil.t("garage.holen") : Stil.t("garage.kaufen", preis), true, () -> { ClutchClient.senden(Netz.AUTO, art, farbe); onClose(); }); los.active = hat() || ClutchClient.profil.geld() >= preis; addRenderableWidget(los);
		modell = null;
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y + 4); var geld = Stil.t("geld", ClutchClient.profil.geld()); g.drawString(font, geld, x + b - font.width(geld), y + 8, Stil.GELB); int px = x + 142, pb = b - 142, ph = h - 100; Stil.kasten(g, px, y + 30, pb, ph, Stil.FLAECHE); g.drawString(font, Stil.t("auto." + art), px + 10, y + 38, Stil.GELB);
		if (modell == null) modell = Fahrzeug.neu(minecraft.level, art, farbe); modell.zeigen(art, farbe); boolean heli = art == Fahrzeug.HELI; float s = Math.min(pb / (heli ? 11f : 6.2f), ph / (heli ? 4.6f : 3.4f)); g.enableScissor(px, y + 30, px + pb, y + 30 + ph);
		g.pose().pushPose(); g.pose().translate(px + pb / 2f, y + 30 + ph * 0.8f, 200); g.pose().scale(s, -s, s); g.pose().mulPose(Axis.XP.rotationDegrees(14)); g.pose().mulPose(Axis.YP.rotationDegrees((net.minecraft.Util.getMillis() / 30f) % 360)); com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory(); var d = minecraft.getEntityRenderDispatcher(); d.setRenderShadow(false); d.render(modell, 0, 0, 0, 0, 1, g.pose(), g.bufferSource(), 0xF000F0); g.flush(); d.setRenderShadow(true); g.pose().popPose(); com.mojang.blaze3d.platform.Lighting.setupFor3DItems(); g.disableScissor();
		Fahrzeug.Typ y0 = Fahrzeug.TYPEN.get(art); float[] w = { y0.spitze() / 1.5f, y0.zug() / 0.05f, y0.wende() / 5.4f }; String[] n = { "tempo", "zug", "wende" }; for (int i = 0; i < 3; i++) { int yy = y + 38 + i * 12, xx = px + pb - 128; g.drawString(font, Stil.t("garage." + n[i]), xx, yy, Stil.MATT); g.fill(xx + 66, yy + 2, xx + 120, yy + 6, Stil.RAND); g.fill(xx + 66, yy + 2, xx + 66 + Math.round(54 * w[i]), yy + 6, Stil.AKZENT); }
	}
	@Override public boolean isPauseScreen() { return false; }
}
