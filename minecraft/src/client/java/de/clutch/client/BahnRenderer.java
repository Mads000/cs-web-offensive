package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.clutch.Bahn;
import de.clutch.Clutch;
import de.clutch.Stadt;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** U-Bahn-Wagen mit Türen, Bänken, Haltestangen und Anzeige, dazu die Schilder der Haltestellen. Der Zug liegt entlang x, der Bahnsteig bei +z. */
class BahnRenderer extends EntityRenderer<Bahn> {
	private static final ResourceLocation LACK = Clutch.id("textures/entity/lack.png"); private static final int VOLL = 0xF000F0, WEISS = 0xE9ECEE, ORANGE = 0xD9623A, DUNKEL = 0x20262D, BODEN = 0x59616A, GLAS = 0x702A3A48; private static final float B = 1.72f, H = 2.42f;
	BahnRenderer(EntityRendererProvider.Context k) { super(k); }
	@Override public ResourceLocation getTextureLocation(Bahn e) { return LACK; }
	@Override public boolean shouldRender(Bahn e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) { return true; }
	private static void k(PoseStack p, VertexConsumer c, int l, int f, float x, float y, float z, float x2, float y2, float z2) { FahrzeugRenderer.k(p, c, l, f, x, y, z, x2, y2, z2); }
	@Override public void render(Bahn e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		int l = net.minecraft.client.renderer.LightTexture.pack(Math.max(9, net.minecraft.client.renderer.LightTexture.block(licht)), 0); float auf = Mth.lerp(t, e.tuerAlt, e.tuer) * 0.72f, w = Bahn.LANG / 2 - 0.12f; VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(LACK));
		for (int n = 0; n < Bahn.WAGEN; n++) {
			p.pushPose(); p.translate((n - 1) * Bahn.LANG, Math.sin((e.tickCount + t) * 0.5 + n) * 0.012 * Math.min(1, Math.abs(e.tempo)), 0); wagen(p, c, l, auf, w, n, e.richtung(), n == 0 ? -1 : n == Bahn.WAGEN - 1 ? 1 : 0); p.popPose();
		}
		VertexConsumer q = b.getBuffer(RenderType.entityTranslucent(LACK));
		for (int n = 0; n < Bahn.WAGEN; n++) { p.pushPose(); p.translate((n - 1) * Bahn.LANG, 0, 0); for (int s = -1; s < 2; s += 2) for (int i = 0; i < 4; i++) { float a = -w + 0.5f + i * 3.5f, z = s * (B - 0.03f); FahrzeugRenderer.viereck(p, q, l, GLAS, FahrzeugRenderer.v(a, 0.95f, z), FahrzeugRenderer.v(a + 2f, 0.95f, z), FahrzeugRenderer.v(a + 2f, 1.95f, z), FahrzeugRenderer.v(a, 1.95f, z)); } p.popPose(); }
		String ziel = Bahn.linie().stationen().get(e.richtung() > 0 ? Bahn.linie().stationen().size() - 1 : 0).name(); Font f = Minecraft.getInstance().font; for (int n = 0; n < Bahn.WAGEN; n++) text(p, b, f, "U1  " + ziel, (n - 1) * Bahn.LANG, 2.18f, B + 0.05f, 0, 0.018f, 0xFFFFC040);
	}
	/** kopf: -1 = Führerstand am Ende mit kleinem x, 1 = am anderen Ende. */
	static void wagen(PoseStack p, VertexConsumer c, int l, float auf, float w, int n, int richtung, int kopf) {
		k(p, c, l, DUNKEL, -w + .3f, -1.1f, -1.1f, w - .3f, -.25f, 1.1f); for (int i = -1; i < 2; i += 2) for (int j = 0; j < 2; j++) for (int s = -1; s < 2; s += 2) k(p, c, l, 0x3A4048, i * (w - 2.2f) - .45f + j * 1.3f * i, -1.75f, s * .72f - .08f, i * (w - 2.2f) + .45f + j * 1.3f * i, -.9f, s * .72f + .08f);
		k(p, c, l, BODEN, -w, -.25f, -B, w, 0, B); k(p, c, l, WEISS, -w, H - .12f, -B, w, H, B); k(p, c, l, 0xB8C0C6, -w + .2f, H, -B + .35f, w - .2f, H + .22f, B - .35f); k(p, c, VOLL, 0xFFF6DC, -w + .4f, H - .15f, -.16f, w - .4f, H - .12f, .16f);
		for (int s = -1; s < 2; s += 2) {
			float a = s < 0 ? -B : B - .1f, z = a + .1f, vor = s < 0 ? -B - .012f : B, hin = s < 0 ? -B : B + .012f;
			for (int i = 0; i < 4; i++) {                                         // Feld: Fenster 2 m, dahinter Tür 1,5 m
				float x = -w + .5f + i * 3.5f; k(p, c, l, WEISS, x - (i == 0 ? .5f : 0), 0, a, x + 2, .95f, z); k(p, c, l, ORANGE, x - (i == 0 ? .5f : 0), .55f, vor, x + 2, .8f, hin); k(p, c, l, WEISS, x - (i == 0 ? .5f : 0), 1.95f, a, x + 2, H, z); if (i == 0) k(p, c, l, WEISS, x - .5f, .95f, a, x, 1.95f, z); k(p, c, l, DUNKEL, x - .05f, .95f, a, x + .05f, 1.95f, z); k(p, c, l, DUNKEL, x + 1.95f, .95f, a, x + 2.05f, 1.95f, z);
				if (i == 3) { k(p, c, l, WEISS, x + 2, 0, a, w, H, z); continue; }
				float d = s > 0 ? auf : 0; k(p, c, l, ORANGE, x + 2 - d, 0, a + .02f, x + 2.75f - d, H - .3f, z - .02f); k(p, c, l, ORANGE, x + 2.75f + d, 0, a + .02f, x + 3.5f + d, H - .3f, z - .02f); k(p, c, l, 0x2A3A48, x + 2.15f - d, 1, vor, x + 2.62f - d, 1.8f, hin); k(p, c, l, 0x2A3A48, x + 2.9f + d, 1, vor, x + 3.35f + d, 1.8f, hin); k(p, c, l, WEISS, x + 2, H - .3f, a, x + 3.5f, H, z);
			}
			for (int i = 0; i < 4; i++) { float x = -w + .7f + i * 3.5f, u = s < 0 ? -B + .1f : B - .6f; k(p, c, l, 0x2F5E8C, x, .32f, u, x + 1.7f, .48f, u + .5f); k(p, c, l, 0x3A6EA0, x, .48f, s < 0 ? u : u + .4f, x + 1.7f, .95f, s < 0 ? u + .1f : u + .5f); k(p, c, l, DUNKEL, x + .1f, 0, u + .1f, x + 1.6f, .32f, u + .4f); }
			k(p, c, l, 0xC9A23A, -w + .5f, 1.98f, s * .7f - .02f, w - .5f, 2.02f, s * .7f + .02f);
		}
		for (int i = 0; i < 3; i++) k(p, c, l, 0xC9A23A, -w + 3.2f + i * 3.5f, 0, -.025f, -w + 3.25f + i * 3.5f, H - .1f, .025f);
		for (int s = -1; s < 2; s += 2) {
			float x = s * w, a = s < 0 ? x : x - .1f, d = s < 0 ? x + .1f : x;
			if (kopf == s) { boolean vorn = richtung == s; k(p, c, l, WEISS, a, 0, -B, d, .95f, B); k(p, c, l, ORANGE, s < 0 ? x - .012f : x, .3f, -B, s < 0 ? x : x + .012f, .8f, B); k(p, c, l, WEISS, a, 2.05f, -B, d, H, B); k(p, c, l, DUNKEL, a, .95f, -B, d, 2.05f, -B + .15f); k(p, c, l, DUNKEL, a, .95f, B - .15f, d, 2.05f, B); k(p, c, l, DUNKEL, a, .95f, -.05f, d, 2.05f, .05f); for (int j = -1; j < 2; j += 2) k(p, c, VOLL, vorn ? 0xFFF4D0 : 0xE02A20, s < 0 ? x - .03f : x, .4f, j * 1.25f - .2f, s < 0 ? x : x + .03f, .62f, j * 1.25f + .2f); }
			else { k(p, c, l, WEISS, a, 0, -B, d, H, -.55f); k(p, c, l, WEISS, a, 0, .55f, d, H, B); k(p, c, l, WEISS, a, 2.1f, -.55f, d, H, .55f); k(p, c, l, DUNKEL, s < 0 ? x - .12f : x, -.1f, -.7f, s < 0 ? x : x + .12f, 2.2f, -.55f); k(p, c, l, DUNKEL, s < 0 ? x - .12f : x, -.1f, .55f, s < 0 ? x : x + .12f, 2.2f, .7f); k(p, c, l, DUNKEL, s < 0 ? x - .12f : x, -.2f, -.6f, s < 0 ? x : x + .12f, 0, .6f); }
		}
	}
	private static void text(PoseStack p, MultiBufferSource b, Font f, String s, float x, float y, float z, float dreh, float gr, int farbe) { p.pushPose(); p.translate(x, y, z); p.mulPose(Axis.YP.rotationDegrees(dreh)); p.scale(gr, -gr, gr); f.drawInBatch(s, -f.width(s) / 2f, -4, farbe, false, p.last().pose(), b, Font.DisplayMode.POLYGON_OFFSET, 0, VOLL); p.popPose(); }

	// ── Hochbahn ──
	private static double rumpelt;
	/** Uhr der Hochbahn weiterstellen; vorbeifahrende Züge rumpeln. */
	static void takt(Minecraft mc) {
		if (!ClutchClient.stadt()) return; double soll = mc.level.getGameTime(); de.clutch.Hochbahn.uhr = Math.abs(soll - de.clutch.Hochbahn.uhr) > 30 ? soll : de.clutch.Hochbahn.uhr + 1 + (soll - de.clutch.Hochbahn.uhr - 1) * 0.03; if (rumpelt > 0) { rumpelt--; return; }
		for (int i = 0; i < de.clutch.Hochbahn.ZUEGE; i++) { var l = de.clutch.Hochbahn.lage(de.clutch.Hochbahn.uhr, i); double[] o = de.clutch.Hochbahn.wagen(l.s(), 1); if (l.v() > 0.15 && mc.player.distanceToSqr(o[0], de.clutch.Hochbahn.boden(), o[1]) < 45 * 45 && !(mc.player.getVehicle() instanceof de.clutch.Hochbahn)) { mc.level.playLocalSound(o[0], de.clutch.Hochbahn.boden(), o[1], Clutch.TON_BAHN, net.minecraft.sounds.SoundSource.AMBIENT, 1.4f * (float) l.v(), 0.8f + (float) l.v() * 0.3f, false); rumpelt = 28; } }
	}
	/** Züge auf der Hochbahn und die Schilder der Haltestellen. Türen und Bahnsteige liegen immer zur Stadt hin. */
	static void hoch(WorldRenderContext c) {
		Minecraft mc = Minecraft.getInstance(); if (mc.player == null || c.consumers() == null || !ClutchClient.stadt()) return; var k = c.camera().getPosition(); PoseStack p = c.matrixStack(); float t = c.tickCounter().getGameTimeDeltaPartialTick(false); double y = de.clutch.Hochbahn.boden(); Font f = mc.font; float w = Bahn.LANG / 2 - 0.12f; double jetzt = de.clutch.Hochbahn.uhr + t; int weit = Math.max(80, mc.options.getEffectiveRenderDistance() * 16);
		for (int z = 0; z < de.clutch.Hochbahn.ZUEGE; z++) {
			var l = de.clutch.Hochbahn.lage(jetzt, z); float auf = 0; if (l.halt() >= 0) { double rest = Math.min(jetztSeit(jetzt, z), jetztBis(jetzt, z)); auf = (float) Mth.clamp((rest - 6) / 14, 0, 1) * 0.72f; }
			for (int n = 0; n < Bahn.WAGEN; n++) {
				double[] o = de.clutch.Hochbahn.wagen(l.s(), n); if (Math.hypot(o[0] - k.x, o[1] - k.z) > weit) continue; if (!c.frustum().isVisible(new net.minecraft.world.phys.AABB(o[0] - 9, y - 2, o[1] - 9, o[0] + 9, y + 4, o[1] + 9))) continue;
				int hell = net.minecraft.client.renderer.LightTexture.pack(10, Math.max(4, 15)), kopf = n == 0 ? 1 : n == Bahn.WAGEN - 1 ? -1 : 0; p.pushPose(); p.translate(o[0] - k.x, y - k.y + Math.sin(jetzt * 0.5 + n) * 0.012 * Math.min(1, l.v()), o[1] - k.z); p.mulPose(Axis.YP.rotationDegrees((float) -o[2] + 180)); wagen(p, c.consumers().getBuffer(RenderType.entityCutoutNoCull(LACK)), hell, auf, w, n, -l.richtung(), kopf);
				VertexConsumer q = c.consumers().getBuffer(RenderType.entityTranslucent(LACK)); for (int s = -1; s < 2; s += 2) for (int i = 0; i < 4; i++) { float a = -w + 0.5f + i * 3.5f, x = s * (B - 0.03f); FahrzeugRenderer.viereck(p, q, hell, GLAS, FahrzeugRenderer.v(a, 0.95f, x), FahrzeugRenderer.v(a + 2f, 0.95f, x), FahrzeugRenderer.v(a + 2f, 1.95f, x), FahrzeugRenderer.v(a, 1.95f, x)); }
				var hs = Stadt.A.hochbahn().halte(); String ziel = "S2  " + hs.get(l.richtung() > 0 ? hs.size() - 1 : 0).name(); text(p, c.consumers(), f, ziel, 0, 2.18f, B + 0.05f, 0, 0.018f, 0xFFFFC040); text(p, c.consumers(), f, ziel, 0, 2.18f, -B - 0.05f, 180, 0.018f, 0xFFFFC040); p.popPose();
			}
		}
		for (Stadt.Steig h : Stadt.A.hochbahn().halte()) {
			if (Math.hypot(h.x() - k.x, h.z() - k.z) > 110) continue; double[] a = de.clutch.Hochbahn.ort(h.s() - 2), b = de.clutch.Hochbahn.ort(h.s() + 2); float d = (float) Math.toDegrees(Math.atan2(b[1] - a[1], b[0] - a[0]));
			for (int i = -1; i < 2; i++) { double[] o = de.clutch.Hochbahn.ort(h.s() + i * 11); double r = Math.toRadians(d); p.pushPose(); p.translate(o[0] + Math.sin(r) * 5.2 - k.x, y + 2.75 - k.y, o[1] - Math.cos(r) * 5.2 - k.z); p.mulPose(Axis.YP.rotationDegrees(-d)); int br = f.width(h.name()); float q = br * 0.02f + 0.25f; VertexConsumer v = c.consumers().getBuffer(RenderType.entityCutoutNoCull(LACK)); k(p, v, VOLL, 0x16324F, -q, -.28f, -.05f, q, .28f, .05f); k(p, v, VOLL, 0x3FA05A, -q, -.28f, -.06f, q, -.22f, .06f); text(p, c.consumers(), f, h.name(), 0, 0.02f, .08f, 0, 0.038f, 0xFFFFFFFF); text(p, c.consumers(), f, h.name(), 0, 0.02f, -.08f, 180, 0.038f, 0xFFFFFFFF); p.popPose(); }
		}
	}
	/** Wie lange der Zug schon steht und wie lange er noch steht. */
	private static double jetztSeit(double t, int z) { int n = 0; while (n < 24 && de.clutch.Hochbahn.lage(t - n, z).halt() >= 0) n += 2; return n; }
	private static double jetztBis(double t, int z) { int n = 0; while (n < 24 && de.clutch.Hochbahn.lage(t + n, z).halt() >= 0) n += 2; return n; }

	/** Namen an den Wänden der Haltestellen und ein U an jeder Treppe. */
	static void schilder(WorldRenderContext c) {
		Minecraft mc = Minecraft.getInstance(); if (mc.player == null || c.consumers() == null || !ClutchClient.stadt()) return; var k = c.camera().getPosition(); PoseStack p = c.matrixStack(); Font f = mc.font; var l = Bahn.linie(); double y = Stadt.Y0 + l.steig();
		for (Stadt.Halt h : l.stationen()) {
			if (Math.abs(k.x - h.mitte()) < 90 && Bahn.unten(mc.player)) for (int x = h.x0() + 10; x < h.x1(); x += 16) for (int s = 0; s < 2; s++) {
				double z = s == 0 ? 656.03 : 679.97; int b = f.width(h.name()); p.pushPose(); p.translate(x - k.x, y + 2.55 - k.y, z - k.z); p.mulPose(Axis.YP.rotationDegrees(s == 0 ? 0 : 180)); VertexConsumer v = c.consumers().getBuffer(RenderType.entityCutoutNoCull(LACK)); float w = b * 0.03f + 0.3f; k(p, v, VOLL, 0x16324F, -w, -.42f, 0, w, .42f, .02f); k(p, v, VOLL, h.farbe(), -w, -.42f, .02f, w, -.34f, .025f); text(p, c.consumers(), f, h.name(), 0, 0.02f, .05f, 0, 0.055f, 0xFFFFFFFF); p.popPose();
			}
			for (int[] o : h.aus()) if (mc.player.distanceToSqr(o[0], mc.player.getY(), o[1]) < 80 * 80) for (int s = 0; s < 2; s++) {
				p.pushPose(); p.translate(o[0] + 0.5 - k.x, Stadt.Y0 + 11.2 - k.y, o[1] + 1 - k.z); p.mulPose(Axis.YP.rotationDegrees((mc.player.tickCount + c.tickCounter().getGameTimeDeltaPartialTick(false)) * 1.5f + s * 180)); VertexConsumer v = c.consumers().getBuffer(RenderType.entityCutoutNoCull(LACK)); k(p, v, VOLL, 0x1F5FA8, -.8f, -.8f, -.08f, .8f, .8f, .08f); text(p, c.consumers(), f, "U", 0.08f, 0.06f, .11f, 0, 0.17f, 0xFFFFFFFF); p.popPose();
			}
		}
	}
}
