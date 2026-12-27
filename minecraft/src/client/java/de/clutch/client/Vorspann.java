package de.clutch.client;

import de.clutch.Clutch;
import de.clutch.Netz;
import de.clutch.Regie;
import de.clutch.Stadt;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Ankunft am Filmset: Der Server gibt Ort, Kamerafahrt und Text vor, hier entstehen Bild, Blenden und Untertitel. */
public final class Vorspann extends Screen {
	private static Vorspann an; private static CameraType vorher = CameraType.FIRST_PERSON;
	private int bild, dauer, zeit, laden, ruhig, stuecke; private boolean laeuft; private double[][] weg = {}; private String[] texte = {};
	private Vorspann() { super(Component.empty()); }

	static void empfangen(Netz.Film n) {
		Minecraft mc = Minecraft.getInstance(); int b = n.art() - Regie.ANKUNFT; if (b == 99) { beenden(); return; }
		if (an == null) { an = new Vorspann(); vorher = CameraType.FIRST_PERSON; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); mc.options.hideGui = true; }
		an.bild = b; an.dauer = n.zuschauer(); an.zeit = an.laden = an.ruhig = 0; an.laeuft = false; an.texte = n.a().isEmpty() ? new String[0] : n.a().split(";"); an.weg = java.util.Arrays.stream(n.b().split(";")).map(s -> java.util.Arrays.stream(s.split(",")).mapToDouble(Double::parseDouble).toArray()).toArray(double[][]::new);
	}
	static void beenden() { if (an == null) return; Minecraft mc = Minecraft.getInstance(); Vorspann v = an; an = null; mc.options.hideGui = false; mc.options.setCameraType(vorher); if (mc.player != null) mc.player.input = new KeyboardInput(mc.options); if (mc.screen == v) mc.setScreen(null); }
	public static boolean faehrt() { return an != null; }

	static void takt(Minecraft mc) {
		if (an == null || mc.player == null) return; if (mc.screen == null) mc.setScreen(an); if (mc.screen != an) return; if (!(mc.player.input instanceof Geher)) mc.player.input = new Geher();
		if (!an.laeuft) { an.laden++; int da = mc.level.getChunkSource().getLoadedChunksCount(), n = mc.levelRenderer.countRenderedSections(); an.ruhig = da + n * 10000 == an.stuecke && n > 0 && mc.levelRenderer.hasRenderedAllSections() ? an.ruhig + 1 : 0; an.stuecke = da + n * 10000; if (an.ruhig > 12 || an.laden > 200) { an.laeuft = true; ClutchClient.senden(Netz.ANRUF, 4, an.bild); if (an.bild == 0) mc.player.playSound(Clutch.TON_JINGLE, 1, 1); if (an.bild == 6) mc.player.playSound(Clutch.TON_KLAPPE, 1, 1); } return; }
		an.zeit++;
	}
	/** Läuft auf dem Teppich von allein und hält sonst still. */
	private static final class Geher extends Input {
		@Override public void tick(boolean langsam, float f) { var p = Minecraft.getInstance().player; boolean geht = an != null && an.bild == 1 && an.laeuft && an.zeit > 12 && p.getZ() > 532.4; if (an != null && an.bild < 3) { p.setYRot(180); p.setXRot(0); } forwardImpulse = geht ? 0.9f : 0; leftImpulse = 0; up = geht; jumping = shiftKeyDown = false; }
	}
	/** Kamera als Ort und Blick {x, y, z, Drehung, Neigung}. */
	public static double[] kamera(float t) {
		double u = an.laeuft ? Mth.clamp((an.zeit + t) / an.dauer, 0, 1) : 0; u = u * u * (3 - 2 * u); double[] k = new double[6]; int n = an.weg.length - 1, i = Math.min(n - 1, (int) (u * n)); double q = u * n - i;
		for (int a = 0; a < 6; a++) k[a] = Mth.catmullrom((float) q, (float) an.weg[Math.max(0, i - 1)][a], (float) an.weg[i][a], (float) an.weg[i + 1][a], (float) an.weg[Math.min(n, i + 2)][a]);
		double x = k[3] - k[0], y = k[4] - k[1], z = k[5] - k[2]; return new double[] { k[0], k[1] + Stadt.Y0, k[2], Math.toDegrees(Math.atan2(-x, z)), -Math.toDegrees(Math.atan2(y, Math.hypot(x, z))) };
	}

	@Override public void render(GuiGraphics g, int mx, int my, float t) {
		float n = zeit + minecraft.getTimer().getGameTimeDeltaPartialTick(false); int bl = Math.round(height * 0.12f); g.fill(0, 0, width, bl, 0xFF000000); g.fill(0, height - bl, width, height, 0xFF000000); g.drawString(font, "CLUTCH TV", 14, bl / 2 - 4, 0xE0FFFFFF); Component c = Stil.t("ankunft.weiter"); g.drawString(font, c, width - 14 - font.width(c), height - bl / 2 - 4, Stil.MATT);
		if (laeuft && bild == 0) { titel(g, Stil.t("ankunft.zeigt"), null, n, 12, 62); titel(g, Stil.t("ankunft.titel"), Stil.t("ankunft.unter"), n, 74, 150); }
		if (laeuft && bild == 1) titel(g, Component.literal(minecraft.player.getGameProfile().getName()), Stil.t("ankunft.darsteller"), n, 18, 112);
		if (laeuft && bild == 6) { titel(g, Stil.t("ankunft.rolle"), Stil.t("ankunft.rolle.unter"), n, 12, 86); titel(g, Stil.t("ankunft.los"), Stil.t("ankunft.los.unter", Anzeige.name(ClutchClient.menue)), n, 92, 146); }
		if (laeuft && texte.length > 0) { int je = (dauer - 16) / texte.length, i = Math.min(texte.length - 1, (int) Math.max(0, (n - 8) / je)); float s = n - 8 - i * je; if (s > 0) sprechen(g, font, texte[i], s); }
		g.pose().pushPose(); g.pose().translate(0, 0, 300); float schwarz = !laeuft ? 1 : Math.max(1 - n / 12, 1 - (dauer - n) / 10); if (schwarz > 0.01f) g.fill(0, 0, width, height, (int) (Math.min(1, schwarz) * 255) << 24); if (!laeuft && bild > 0) g.drawCenteredString(font, Stil.t("ankunft.szene", bild + 1), width / 2, height / 2 - 4, 0xFFF1F3F5); g.pose().popPose();
	}
	private void titel(GuiGraphics g, Component gross, Component klein, float n, int von, int bis) {
		float a = Mth.clamp(Math.min((n - von) / 10, (bis - n) / 10), 0, 1); if (a < 0.04f) return; int d = (int) (a * 255) << 24; float s = Math.min(4, (width - 60f) / font.width(gross)), y = height * 0.6f; int pb = (int) Math.max(font.width(gross) * s, klein == null ? 0 : font.width(klein)) / 2 + 14; g.fill(width / 2 - pb, Math.round(y) - 8, width / 2 + pb, Math.round(y + 9 * s) + (klein == null ? 8 : 22), (int) (a * 150) << 24 | 0x101418); Stil.gross(g, font, gross, width / 2f - font.width(gross) * s / 2, y, s, d | 0xF1F3F5); g.fill(width / 2 - Math.round(50 * a), Math.round(y + 9 * s), width / 2 + Math.round(50 * a), Math.round(y + 9 * s) + 2, d | 0xD9623A);
		if (klein != null) g.drawCenteredString(font, klein, width / 2, Math.round(y + 9 * s) + 8, d | 0xFFC94A);
	}
	private void sprechen(GuiGraphics g, Font f, String k, float s) {
		Component wer = Component.literal(k.startsWith("mara") ? "Mara" : "Falko"); String ganz = Stil.t("ankunft." + k).getString(), da = ganz.substring(0, Math.min(ganz.length(), (int) (s * 1.6f))); int br = Math.min(330, width - 40), x = (width - br) / 2, hh = 22 + f.split(Component.literal(ganz), br - 28).size() * 11, y = height - Math.round(height * 0.12f) - hh - 8;
		Stil.kasten(g, x, y, br, hh, 0xD0101418); g.fill(x, y, x + 3, y + hh, Stil.AKZENT); g.drawString(f, wer, x + 12, y + 6, Stil.GELB); int z = y + 18; for (var l : f.split(Component.literal(da), br - 28)) { g.drawString(f, l, x + 12, z, Stil.TEXT); z += 11; }
	}
	@Override public boolean keyPressed(int k, int s, int m) { if (k == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE || k == org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE || k == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) ClutchClient.senden(Netz.ANRUF, 5, 0); return true; }
	@Override protected void init() { org.lwjgl.glfw.GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_HIDDEN); }
	@Override public void removed() { org.lwjgl.glfw.GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), org.lwjgl.glfw.GLFW.GLFW_CURSOR, org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL); }
	@Override public boolean shouldCloseOnEsc() { return false; }
	@Override public boolean isPauseScreen() { return false; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) { }
}
