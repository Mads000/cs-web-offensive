package de.clutch.client;

import de.clutch.Clutch;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Werbung in der Stadt und die kurze Werbepause nach einem Einsatz. Alle Marken sind erfunden. */
class Werbung extends Screen {
	static final int SPOTS = 8, B = Sendung.B, H = Sendung.H; private static final int[] FARBE = { 0xFFE8452E, 0xFFB5262A, 0xFF2B3A78, 0xFF2F7A6A, 0xFF1F8FC4, 0xFFE0A020, 0xFF6A3C22, 0xFF5A3A9C };
	private static ResourceLocation bild(int n) { return Clutch.id("textures/gui/werbung/" + n + ".png"); }
	/** Ein Spot von sieben Sekunden: Bild fährt heran, Name springt hinein, Spruch läuft ein. */
	static void spot(GuiGraphics g, int n, float s) {
		Font f = Minecraft.getInstance().font; float z = 1.02f + s * 0.025f; g.pose().pushPose(); g.pose().translate(B / 2f, H / 2f, 0); g.pose().scale(z, z, 1); g.pose().translate(-B / 2f, -H / 2f + Mth.sin(s * 2.2f) * 1.5f, 0); g.blit(bild(n), 0, 0, B, H, 0, 0, B, H, B, H); g.pose().popPose();
		Component c = Stil.t("werbung." + n); float u = Mth.clamp((s - 0.5f) * 2.6f, 0, 1), gr = Math.min(4, 270f / f.width(c)) * (u + Mth.sin(u * (float) Math.PI) * 0.18f); if (u > 0) { float w = f.width(c) * gr; g.fill(Math.round(B / 2f - w / 2 - 9), Math.round(26 - 6), Math.round(B / 2f + w / 2 + 9), Math.round(26 + 8 * gr + 4), FARBE[n]); Stil.gross(g, f, c, B / 2f - w / 2, 26, gr, 0xFFFFFFFF); }
		Component t = Stil.t("werbung." + n + ".spruch"); float v = Mth.clamp((s - 1.5f) * 2, 0, 1), k = Math.min(1.6f, 290f / f.width(t)); if (v > 0) { int y = H - 40; float x = B / 2f - f.width(t) * k / 2 + (1 - v) * (1 - v) * B; g.fill(0, y - 6, Math.round(B * v), y + 18, 0xD0101418); Stil.gross(g, f, t, x, y, k, 0xFFFFE9B0); }
		if (s > 3.2f) { Component p = Stil.t("werbung." + n + ".preis"); float q = 1 + Mth.sin(s * 7) * 0.06f; g.pose().pushPose(); g.pose().translate(B - 46, 84, 0); g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(12)); g.pose().scale(q, q, 1); int w = f.width(p) + 12; g.fill(-w / 2, -11, w / 2, 11, 0xFFFFD02E); g.fill(-w / 2 + 2, -9, w / 2 - 2, 9, 0xFFD32020); g.drawString(f, p, -w / 2 + 6, -4, 0xFFFFFFFF, false); g.pose().popPose(); }
	}
	static void plakat(GuiGraphics g, int n) { spot(g, n, 6); }

	private final Screen danach; private final int nr; private final long ab = Util.getMillis(); private static int zuletzt = (int) (Util.getMillis() / 7000 % SPOTS); private static final long DAUER = 6000;
	Werbung(Screen danach) { super(Stil.t("werbung.pause")); this.danach = danach; nr = zuletzt = (zuletzt + 3) % SPOTS; Minecraft.getInstance().player.playSound(Clutch.TON_JINGLE, 0.5f, 1); }
	@Override public void render(GuiGraphics g, int mx, int my, float t) {
		long ms = Util.getMillis() - ab; g.fill(0, 0, width, height, 0xFF000000); float s = Math.min((float) width / B, (float) height / H); g.pose().pushPose(); g.pose().translate((width - B * s) / 2, (height - H * s) / 2, 0); g.pose().scale(s, s, 1); spot(g, nr, ms / 1000f); g.pose().popPose(); int q = Math.round((height - H * s) / 2);
		if (q > 0) { g.fill(0, 0, width, q, 0xFF000000); g.fill(0, height - q, width, height, 0xFF000000); } int e = Math.round((width - B * s) / 2); if (e > 0) { g.fill(0, 0, e, height, 0xFF000000); g.fill(width - e, 0, width, height, 0xFF000000); }
		Component c = Stil.t("werbung.info", Math.max(0, (DAUER - ms + 999) / 1000)); int w = font.width(c) + 14; Stil.kasten(g, width - w - 10, 10, w, 16, 0xC0101418); g.drawString(font, c, width - w - 3, 14, Stil.TEXT); Component d = Stil.t("werbung.weiter"); g.drawString(font, d, 12, height - 16, 0xFFFFFFFF); if (ms > DAUER) onClose();
	}
	private boolean raus() { if (Util.getMillis() - ab > 500) onClose(); return true; }
	@Override public boolean keyPressed(int a, int b, int c) { return raus(); }
	@Override public boolean mouseClicked(double x, double y, int k) { return raus(); }
	@Override public void onClose() { minecraft.setScreen(danach); }
	@Override public boolean isPauseScreen() { return false; }
}
