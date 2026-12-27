package de.clutch.client;

import com.mojang.blaze3d.systems.RenderSystem;
import de.clutch.Clutch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BooleanSupplier;

/** Gemeinsames Aussehen aller Clutch-Menüs: dunkle Flächen, harte Kanten, Orange als Akzent. */
final class Stil {
	static final int GRUND = 0xE6101418, FLAECHE = 0xF01A2028, HELL = 0xFF27303A, RAND = 0xFF36414D, AKZENT = 0xFFD9623A, GELB = 0xFFFFC94A, TEXT = 0xFFF1F3F5, MATT = 0xFF9AA6B2, GRUEN = 0xFF66C27A;
	static final ResourceLocation HIMMEL = Clutch.id("textures/gui/titel.png"), STADT = Clutch.id("textures/gui/stadt.png");
	static ResourceLocation missionsbild(String id) { return Clutch.id("textures/gui/mission/" + id + ".png"); }
	static net.minecraft.network.chat.MutableComponent t(String s, Object... a) { return Component.translatable("clutch." + s, a); }

	/** Text, der ein Schlüssel oder von einem Spieler geschrieben sein kann. */
	static net.minecraft.network.chat.MutableComponent roh(String s) { return s.startsWith("clutch.") ? Component.translatable(s) : Component.literal(s); }
	/** Kasten mit angeschnittener Ecke unten rechts. */
	static void kasten(GuiGraphics g, int x, int y, int b, int h, int farbe) { int e = Math.min(6, h / 3); g.fill(x, y, x + b, y + h - e, farbe); for (int i = 0; i < e; i++) g.fill(x, y + h - e + i, x + b - i - 1, y + h - e + i + 1, farbe); }
	static void rahmen(GuiGraphics g, int x, int y, int b, int h, int farbe) { g.fill(x, y, x + b, y + 1, farbe); g.fill(x, y + h - 1, x + b, y + h, farbe); g.fill(x, y, x + 1, y + h, farbe); g.fill(x + b - 1, y, x + b, y + h, farbe); }
	static void gross(GuiGraphics g, Font f, Component c, float x, float y, float s, int farbe) { g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(s, s, 1); g.drawString(f, c, 0, 0, farbe, false); g.pose().popPose(); }
	/** Bild füllend in ein Feld, Seitenverhältnis bleibt erhalten; dx verschiebt den Ausschnitt (-1 bis 1). */
	static void bild(GuiGraphics g, ResourceLocation r, int x, int y, int b, int h, float bildverhaeltnis, float dx, float naeher) {
		float v = (float) b / h; int tb = 1000, th = 1000; float ub = v > bildverhaeltnis ? 1 : v / bildverhaeltnis, vh = v > bildverhaeltnis ? bildverhaeltnis / v : 1; ub /= naeher; vh /= naeher;
		g.blit(r, x, y, b, h, ((1 - ub) / 2 * (1 + dx)) * tb, (1 - vh) / 2 * th, Math.max(1, Math.round(ub * tb)), Math.max(1, Math.round(vh * th)), tb, th);
	}
	static void grund(GuiGraphics g, Screen s) { g.fillGradient(0, 0, s.width, s.height, 0xD80C1014, 0xF00C1014); g.fill(0, 0, s.width, 2, AKZENT); }
	static void kopf(GuiGraphics g, Font f, Component titel, int x, int y) { g.fill(x, y + 1, x + 3, y + 15, AKZENT); gross(g, f, titel, x + 9, y, 2, TEXT); }

	/** Tastenkappe mit Beschriftung; gibt die Breite zurück. */
	static int taste(GuiGraphics g, Font f, Component k, Component was, int x, int y) {
		int b = Math.max(13, f.width(k) + 6); g.fill(x, y, x + b, y + 13, 0xFFE8ECEF); g.fill(x, y + 11, x + b, y + 13, 0xFFA7B0B8); g.drawString(f, k, x + (b - f.width(k)) / 2 + 1, y + 2, 0xFF14181C, false);
		if (was == null) return b; g.drawString(f, was, x + b + 4, y + 2, TEXT); return b + 4 + f.width(was);
	}
	static void alphaAn() { RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); }

	/** Knopf im Clutch-Stil. gross = Hauptknopf in Orange. */
	static class Knopf extends AbstractButton {
		private final Runnable los; private final boolean haupt; BooleanSupplier gewaehlt = () -> false; private float an;
		Knopf(int x, int y, int b, int h, Component c, boolean haupt, Runnable los) { super(x, y, b, h, c); this.los = los; this.haupt = haupt; }
		Knopf wenn(BooleanSupplier s) { gewaehlt = s; return this; }
		@Override public void onPress() { los.run(); }
		@Override protected void updateWidgetNarration(NarrationElementOutput n) { defaultButtonNarrationText(n); }
		@Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			an += ((isHoveredOrFocused() && active ? 1 : 0) - an) * 0.35f; boolean w = gewaehlt.getAsBoolean(); Font f = Minecraft.getInstance().font;
			kasten(g, getX(), getY(), width, height, !active ? 0xC0202830 : haupt ? misch(0xFFC4532E, 0xFFF07A4C, an) : misch(w ? 0xFF3A2A24 : 0xF0202833, 0xFF33404E, an));
			g.fill(getX(), getY(), getX() + (w || haupt ? 3 : Math.round(3 * an)), getY() + height, haupt ? 0xFFFFE0A0 : AKZENT);
			int tx = height > 24 ? getX() + 12 : getX() + (width - f.width(getMessage())) / 2; if (height <= 24 || !haupt) g.drawString(f, getMessage(), tx + Math.round(3 * an), getY() + (height - 8) / 2, active ? w ? GELB : TEXT : 0xFF66707A);
			else gross(g, f, getMessage(), tx + 3 * an, getY() + (height - 15) / 2f, 2, TEXT);
		}
		static int misch(int a, int b, float t) { int r = 0; for (int s = 0; s < 32; s += 8) r |= Math.round((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * t) << s; return r; }
	}
	private Stil() { }
}
