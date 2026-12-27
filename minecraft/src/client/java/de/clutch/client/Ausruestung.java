package de.clutch.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Netz;
import de.clutch.Waffe;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Umkleide und Waffenkammer: Reiter 0 Skins, Reiter 1 Waffen samt Lackierung. */
class Ausruestung extends Screen {
	private final int reiter; private final Screen von; private int x, y, b, h, xr, br; private static int waffe; private static boolean teile; private int skin = ClutchClient.profil.skin();
	private static final List<Waffe> ALLE = java.util.stream.Stream.concat(Clutch.AUSWAHL.stream(), Clutch.ZWEIT.stream()).toList();
	Ausruestung(int reiter, Screen von) { super(Stil.t("menue.ausruesten")); this.reiter = reiter; this.von = von; }
	void neu() { rebuildWidgets(); }
	Ausruestung zeigen(int s) { skin = s; return this; }

	@Override protected void init() {
		b = Math.min(width - 20, 560); h = Math.min(height - 16, 320); x = (width - b) / 2; y = (height - h) / 2; br = Math.min(230, b * 45 / 100); xr = x + b - br; int bl = b - br - 12;
		for (int i = 0; i < 2; i++) { int k = i; addRenderableWidget(new Stil.Knopf(xr + br - 150 + i * 76, y, 74, 18, Stil.t(i == 0 ? "menue.skins" : "menue.waffen"), false, () -> minecraft.setScreen(new Ausruestung(k, von))).wenn(() -> reiter == k)); }
		if (reiter == 0) {
			int zb = (bl - 6) / 2, zh = Math.min(44, (h - 34) / 5);
			for (int i = 0; i < Clutch.SKINS; i++) { int k = i; addRenderableWidget(new Haut(i, x + i % 2 * (zb + 6), y + 30 + i / 2 * zh, zb, zh - 5, () -> { skin = k; ClutchClient.senden(Netz.SKIN, k, 0); })); }
		} else {
			int zh = Math.min(30, (h - 58) / ALLE.size());
			for (int i = 0; i < ALLE.size(); i++) { int k = i, yy = y + 40 + i * zh + (i >= Clutch.AUSWAHL.size() ? 14 : 0); addRenderableWidget(new Regal(i, x, yy, bl, zh - 4, () -> { waffe = k; rebuildWidgets(); boolean zweit = k >= Clutch.AUSWAHL.size(); ClutchClient.senden(zweit ? Netz.ZWEIT : Netz.WAFFE, zweit ? k - Clutch.AUSWAHL.size() : k, 0); })); }
			for (int i = 0; i < 2; i++) { boolean k = i == 1; addRenderableWidget(new Stil.Knopf(xr + i * (br / 2 + 2), y + h - 92, br / 2 - 2, 16, Stil.t(k ? "teil.teile" : "teil.lack"), false, () -> { teile = k; rebuildWidgets(); }).wenn(() -> teile == k)); }
			if (teile) for (int pl = 0; pl < 3; pl++) { int[] pr = Waffe.PREISE[pl]; int n = pr.length + 1, tb = (br - 48 - n * 3) / n, q = pl; for (int i = 0; i < n; i++) { int k = i; boolean hat = i == 0 || (ClutchClient.profil.mehr()[Netz.TEILE] & Waffe.bit(pl, i)) != 0;
				var kn = addRenderableWidget(new Stil.Knopf(xr + 48 + i * (tb + 3), y + h - 73 + pl * 16, tb, 14, Stil.t("teil." + pl + "." + i), false, () -> ClutchClient.senden(Netz.AUFSATZ, waffe, q << 4 | k)).wenn(() -> (ClutchClient.profil.aufsatz()[waffe] >> q * 2 & 3) == k)); kn.active = ALLE.get(waffe).passt(pl, i) && (hat || ClutchClient.profil.geld() >= pr[i - 1]);
				if (i > 0) { Component info = Stil.t("teil." + pl + "." + i + ".info"); kn.setTooltip(net.minecraft.client.gui.components.Tooltip.create(!ALLE.get(waffe).passt(pl, i) ? Stil.t("teil.nein") : hat ? info : Stil.t("teil.preis", info, pr[i - 1]))); } } }
			else { int lb = (br - 10) / 3; for (int i = 0; i < Clutch.LACKE; i++) { int k = i; addRenderableWidget(new Stil.Knopf(xr + i % 3 * (lb + 5), y + h - 73 + i / 3 * 16, lb, 14, Stil.t("lack." + i), false, () -> ClutchClient.senden(Netz.LACK, waffe, k)).wenn(() -> ClutchClient.profil.lack()[waffe] == k)); } }
		}
		addRenderableWidget(new Stil.Knopf(xr, y + h - 26, br, 24, Stil.t("menue.zurueck"), false, this::onClose));
	}
	private static ItemStack stapel(int i) { ItemStack s = new ItemStack(ALLE.get(i)); s.set(Clutch.LACK, ClutchClient.profil.lack()[i]); s.set(Clutch.AUFSATZ, ClutchClient.profil.aufsatz()[i]); return s; }
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y + 2); int hh = h - (reiter == 0 ? 54 : 122); Stil.kasten(g, xr, y + 24, br, hh, Stil.FLAECHE); g.fillGradient(xr, y + 24, xr + br, y + 24 + hh / 2, 0x40D9623A, 0x00D9623A);
		if (reiter == 1) { g.drawString(font, Stil.t("menue.haupt"), x + 1, y + 29, Stil.MATT); g.drawString(font, Stil.t("menue.zweit"), x + 1, y + 43 + Clutch.AUSWAHL.size() * Math.min(30, (h - 58) / ALLE.size()), Stil.MATT); }
	}
	@Override public void render(GuiGraphics g, int mx, int my, float t) {
		super.render(g, mx, my, t); int mitte = xr + br / 2;
		if (reiter == 0) {
			int boden = y + h - 48; g.fill(mitte - 34, boden, mitte + 34, boden + 2, Stil.AKZENT); g.drawCenteredString(font, Stil.t("skin." + skin), mitte, y + 34, Stil.GELB); ClutchClient.vorschau = skin;
			InventoryScreen.renderEntityInInventoryFollowsMouse(g, xr + 6, y + 46, xr + br - 6, boden, Math.min(110, (boden - y - 50) * 45 / 100), 0.0625f, mx, my, minecraft.player); g.flush(); ClutchClient.vorschau = -1; return;
		}
		Waffe w = ALLE.get(waffe); g.drawString(font, w.getDescription(), xr + 10, y + 32, Stil.GELB); var ge = Stil.t("geld", ClutchClient.profil.geld()); g.drawString(font, ge, xr + br - 8 - font.width(ge), y + 32, Stil.MATT); if (teile) for (int i = 0; i < 3; i++) g.drawString(font, Stil.t("teil." + i), xr, y + h - 70 + i * 16, Stil.MATT); int yy = y + h - 154;
		modell(g, stapel(waffe), mitte, y + 24 + (h - 212) / 2f + 12, Math.min(120, br * 0.5f), (Util.getMillis() % 12000) / 12000f * 360); g.drawWordWrap(font, Component.translatable(w.getDescriptionId() + ".info"), xr + 10, yy, br - 20, 0xFFD6DCE2);
		balken(g, xr + 10, yy + 21, w.w.schaden() * w.w.kugeln() / 26f); balken(g, xr + 10 + (br - 14) / 3, yy + 21, 2f / w.w.takt()); balken(g, xr + 10 + (br - 14) * 2 / 3, yy + 21, w.w.laut() / 75f);
	}
	private void balken(GuiGraphics g, int x, int y, float v) { int l = (br - 14) / 3 - 8; g.fill(x, y, x + l, y + 3, Stil.RAND); g.fill(x, y, x + Math.round(l * Math.min(1, v)), y + 3, Stil.AKZENT); }
	/** Waffe groß und drehend. */
	private void modell(GuiGraphics g, ItemStack s, float x, float y, float gross, float dreh) {
		var p = g.pose(); p.pushPose(); p.translate(x, y, 200); p.scale(gross, -gross, gross); p.mulPose(Axis.XP.rotationDegrees(14)); p.mulPose(Axis.YP.rotationDegrees(dreh)); Lighting.setupFor3DItems();
		minecraft.getItemRenderer().renderStatic(s, ItemDisplayContext.NONE, 0xF000F0, OverlayTexture.NO_OVERLAY, p, g.bufferSource(), minecraft.level, 0); g.flush(); p.popPose();
	}
	private class Haut extends Stil.Knopf {
		private final int nr;
		Haut(int nr, int x, int y, int b, int h, Runnable los) { super(x, y, b, h, Stil.t("skin." + nr), false, los); this.nr = nr; wenn(() -> skin == nr); }
		@Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			Component c = getMessage(); setMessage(Component.empty()); super.renderWidget(g, mx, my, t); setMessage(c); int k = height - 8; var r = ClutchClient.haut(nr, minecraft.player);
			g.blit(r, getX() + 8, getY() + 4, k, k, 8, 8, 8, 8, 64, 64); Stil.alphaAn(); g.blit(r, getX() + 8, getY() + 4, k, k, 40, 8, 8, 8, 64, 64); g.drawString(font, c, getX() + k + 15, getY() + (height - 8) / 2, skin == nr ? Stil.GELB : Stil.TEXT);
		}
	}
	private class Regal extends Stil.Knopf {
		private final int nr;
		Regal(int nr, int x, int y, int b, int h, Runnable los) { super(x, y, b, h, ALLE.get(nr).getDescription(), false, los); this.nr = nr; wenn(() -> nr < Clutch.AUSWAHL.size() ? ClutchClient.profil.waffe() == nr : ClutchClient.profil.zweit() == nr - Clutch.AUSWAHL.size()); }
		@Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			Component c = getMessage(); setMessage(Component.empty()); super.renderWidget(g, mx, my, t); setMessage(c); g.drawString(font, c, getX() + 12, getY() + (height - 8) / 2, gewaehlt.getAsBoolean() ? Stil.GELB : Stil.TEXT);
			g.pose().pushPose(); g.pose().translate(getX() + width - 56, getY() + height / 2f - 20, 0); g.pose().scale(2.5f, 2.5f, 1); g.enableScissor(getX(), getY(), getX() + width, getY() + height); g.renderItem(stapel(nr), 0, 0); g.disableScissor(); g.pose().popPose();
		}
	}
	@Override public void onClose() { minecraft.setScreen(von); }
	@Override public boolean isPauseScreen() { return false; }
}
