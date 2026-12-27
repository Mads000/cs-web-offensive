package de.clutch.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import de.clutch.Netz;
import de.clutch.Stadt;
import de.clutch.Wohnung;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** Eigene Wohnung: vor dem Kauf das Angebot, danach Möbelkatalog, Farben, Planung, Garage und Schlafen. */
class Wohnungsmenue extends Screen {
	/** Blatt: 0 bis 6 Möbelgruppen, 7 Wände und Böden. */
	private static int blatt; private static final int FARBEN = Wohnung.GRUPPEN;
	private final int nr; private int x, y, b, h;
	Wohnungsmenue(int nr) { super(Stil.t("wohnung." + Stadt.A.wohnungen().get(nr).name())); this.nr = nr; }
	private boolean eigen() { return Wohnung.eigen(ClutchClient.profil.mehr(), nr); }
	void neu() { rebuildWidgets(); }

	@Override protected void init() {
		b = Math.min(width - 20, 580); h = Math.min(height - 16, 320); x = (width - b) / 2; y = (height - h) / 2;
		if (!eigen()) { int preis = Stadt.A.wohnungen().get(nr).preis(); var k = addRenderableWidget(new Stil.Knopf(x, y + h - 34, 230, 30, Stil.t("wohnung.kaufen", preis), true, () -> ClutchClient.senden(Netz.KAUFEN, nr, Wohnung.KAUFEN))); k.active = ClutchClient.profil.geld() >= preis; return; }
		int zeile = Math.min(24, (h - 64) / (Wohnung.GRUPPEN + 1)); for (int i = 0; i <= FARBEN; i++) { int k = i; addRenderableWidget(new Stil.Knopf(x, y + 26 + i * zeile, 104, zeile - 3, Stil.t("moebel." + i), false, () -> { blatt = k; rebuildWidgets(); }).wenn(() -> blatt == k)); }
		String[] n = { "abbauen", "planung", "garage", "schlafen.0", "schlafen.1", "schlafen.2" }; Runnable[] los = { () -> { Einrichten.an(-2); onClose(); }, () -> minecraft.setScreen(Planung.zuletzt()), () -> minecraft.setScreen(new Garage()), () -> schlafen(0), () -> schlafen(1), () -> schlafen(2) };
		int w = b / n.length; for (int i = 0; i < n.length; i++) addRenderableWidget(new Stil.Knopf(x + i * w, y + h - 24, w - 3, 22, Stil.t("wohnung." + n[i]), false, los[i]));
		int links = x + 112, breit = b - 112, k = 0;
		if (blatt == FARBEN) for (int art = 0; art < 2; art++) { String[] l = art == 0 ? Wohnung.WAENDE : Wohnung.BOEDEN; int was = art == 0 ? Wohnung.WAND : Wohnung.BODEN; for (int i = 0; i < l.length; i++) { int j = i; BlockState z = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(l[i])).defaultBlockState(); addRenderableWidget(new Ware(links + i % 8 * (breit / 8), y + 44 + art * 106 + i / 8 * 44, breit / 8 - 3, 41, z.getBlock().getName(), () -> ClutchClient.senden(Netz.KAUFEN, 0, j << 3 | was), null, z, Wohnung.MALEN).wenn(() -> (ClutchClient.profil.mehr()[Netz.FARBEN + nr] >> (was == Wohnung.WAND ? 0 : 8) & 255) == j + 1)); } }
		else { int anzahl = (int) Wohnung.KATALOG.stream().filter(s -> s.gruppe() == blatt).count(), spalten = 6, hoch = Math.min(68, (h - 58) / ((anzahl + spalten - 1) / spalten)); for (int i = 0; i < Wohnung.KATALOG.size(); i++) { var s = Wohnung.KATALOG.get(i); if (s.gruppe() != blatt) continue; int j = i; addRenderableWidget(new Ware(links + k % spalten * (breit / spalten), y + 26 + k / spalten * hoch, breit / spalten - 3, hoch - 3, Component.empty(), () -> { Einrichten.an(j); onClose(); }, s, null, s.preis())); k++; } }
	}
	private void schlafen(int uhr) { ClutchClient.senden(Netz.UHR, uhr, 0); onClose(); }
	/** Feld mit Bild und Preis. */
	private static class Ware extends Stil.Knopf {
		private final Wohnung.Stueck s; private final BlockState z; private final int preis;
		Ware(int x, int y, int b, int h, Component c, Runnable los, Wohnung.Stueck s, BlockState z, int preis) { super(x, y, b, h, c, false, los); this.s = s; this.z = z; this.preis = preis; active = ClutchClient.profil.geld() >= preis; }
		@Override protected void renderWidget(GuiGraphics g, int mx, int my, float t) {
			boolean da = gewaehlt.getAsBoolean(); Stil.kasten(g, getX(), getY(), width, height, isHovered() && active ? 0xFF33404E : Stil.FLAECHE); if (da) Stil.rahmen(g, getX(), getY(), width, height, Stil.GELB);
			int breit = s == null ? 1 : s.zellen().stream().mapToInt(Wohnung.Zelle::rechts).max().orElse(0) * 2 + 1, hoch = s == null ? 1 : s.zellen().stream().mapToInt(Wohnung.Zelle::hoch).max().orElse(0) + 1, tief = s == null ? 0 : s.zellen().stream().mapToInt(Wohnung.Zelle::hinten).max().orElse(0); float gr = Math.min((width - 8) / (breit + tief + 0.6f), (height - 14) / (hoch + 0.5f + (breit + tief) * 0.12f));
			g.enableScissor(getX(), getY(), getX() + width, getY() + height); g.pose().pushPose(); g.pose().translate(getX() + width / 2f, getY() + (height - 9) / 2f + hoch * gr / 2 + 1, 150); g.pose().scale(gr, -gr, gr); g.pose().mulPose(Axis.XP.rotationDegrees(22)); g.pose().mulPose(Axis.YP.rotationDegrees(isHovered() ? (net.minecraft.Util.getMillis() / 20f) % 360 : -28)); g.pose().translate(-0.5, 0, -0.5 + tief * 0.5); Lighting.setupForFlatItems();
			if (s == null) block(g, z, BlockPos.ZERO); else for (Wohnung.Zelle c : s.zellen()) block(g, Wohnung.zustand(c.block(), Direction.SOUTH), Wohnung.zelle(BlockPos.ZERO, c, Direction.SOUTH)); g.flush(); g.pose().popPose(); Lighting.setupFor3DItems(); g.disableScissor();
			var f = net.minecraft.client.Minecraft.getInstance().font; Component p = Stil.t("geld", preis); g.pose().pushPose(); g.pose().translate(0, 0, 300); g.drawString(f, p, getX() + width - f.width(p) - 7, getY() + height - 10, active ? Stil.GELB : 0xFF66707A); g.pose().popPose();
		}
		private static void block(GuiGraphics g, BlockState z, BlockPos o) { g.pose().pushPose(); g.pose().translate(o.getX(), o.getY(), o.getZ()); net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(z, g.pose(), g.bufferSource(), 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY); g.pose().popPose(); }
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kopf(g, font, title, x, y); var geld = Stil.t("geld", ClutchClient.profil.geld()); g.drawString(font, geld, x + b - font.width(geld), y + 6, Stil.GELB);
		if (eigen()) { if (blatt == FARBEN) { g.drawString(font, Stil.t("wohnung.waende"), x + 112, y + 31, Stil.MATT); g.drawString(font, Stil.t("wohnung.boeden"), x + 112, y + 137, Stil.MATT); } return; }
		Stil.kasten(g, x, y + 26, b, h - 66, Stil.FLAECHE); g.drawWordWrap(font, Stil.t("wohnung." + Stadt.A.wohnungen().get(nr).name() + ".text"), x + 14, y + 42, b - 28, Stil.TEXT); g.drawWordWrap(font, Stil.t("wohnung.was"), x + 14, y + 96, b - 28, Stil.MATT);
	}
	@Override public boolean isPauseScreen() { return false; }
}
