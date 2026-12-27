package de.clutch.client;

import de.clutch.Netz;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** Gespräch unten im Bild: wer spricht, was er sagt und was man antworten kann (Klick oder Zifferntaste). */
class Gespraech extends Screen {
	private final Netz.Gespraech g; private int alter, x, y, b, h; private boolean fertig;
	Gespraech(Netz.Gespraech g) { super(g.name()); this.g = g; }
	@Override protected void init() {
		b = Math.min(width - 24, 430); int z = font.split(g.text(), b - 28).size(), n = g.wahl().size(); h = 34 + z * 10 + n * 20; x = (width - b) / 2; y = height - h - 24;
		for (int i = 0; i < n; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x + 12, y + 28 + z * 10 + i * 20, b - 24, 18, Component.literal((i + 1) + "   ").append(g.wahl().get(i)), false, () -> antwort(k)) { @Override protected void renderWidget(GuiGraphics q, int mx, int my, float t) { Component c = getMessage(); setMessage(Component.empty()); super.renderWidget(q, mx, my, t); setMessage(c); q.drawString(font, c, getX() + (isHoveredOrFocused() ? 13 : 10), getY() + 5, isHoveredOrFocused() ? Stil.GELB : Stil.TEXT); } }); }
	}
	private void antwort(int nr) { if (fertig) return; fertig = true; ClutchClient.senden(Netz.ANTWORT, g.figur(), nr); }
	@Override public void tick() { alter++; Entity e = minecraft.level.getEntity(g.figur()); if (e != null && alter < 30) { var p = minecraft.player; double dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ(), dy = e.getEyeY() - p.getEyeY(); p.setYRot(net.minecraft.util.Mth.rotLerp(0.3f, p.getYRot(), (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90))); p.setXRot(net.minecraft.util.Mth.lerp(0.3f, p.getXRot(), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))))); } if (e == null || e.distanceToSqr(minecraft.player) > 120) onClose(); }
	@Override public void renderBackground(GuiGraphics q, int mx, int my, float t) {
		q.fillGradient(0, height - 170, width, height, 0x000C1014, 0xC00C1014); Stil.kasten(q, x, y, b, h, Stil.FLAECHE); q.fill(x, y, x + 3, y + h, Stil.AKZENT); q.drawString(font, title, x + 14, y + 9, Stil.GELB);
		int rest = (int) ((alter + t) * 2.4f), yy = y + 23; for (var zeile : font.split(g.text(), b - 28)) { StringBuilder s = new StringBuilder(); zeile.accept((i, st, c) -> { s.appendCodePoint(c); return true; }); if (rest <= 0) break; q.drawString(font, s.length() > rest ? s.substring(0, rest) : s.toString(), x + 14, yy, Stil.TEXT); rest -= s.length(); yy += 10; }
	}
	@Override public boolean keyPressed(int c, int s, int m) { if (c >= 49 && c < 49 + g.wahl().size()) { antwort(c - 49); return true; } if (minecraft.options.keyInventory.matches(c, s) && g.wahl().size() == 1) { antwort(0); return true; } return super.keyPressed(c, s, m); }
	@Override public void onClose() { if (!fertig) { fertig = true; ClutchClient.senden(Netz.ANTWORT, g.figur(), g.wahl().size()); } super.onClose(); }
	@Override public boolean isPauseScreen() { return false; }
}
