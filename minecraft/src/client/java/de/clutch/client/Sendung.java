package de.clutch.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Drohne;
import de.clutch.Netz;
import de.clutch.Regie;
import de.clutch.Stadt;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Die Filmshow im Bild: Klappe und Kamerafahrt, LIVE mit Zuschauerzahl und Zuschauer-Chat, die schönsten Szenen und das Programm auf allen Bildschirmen der Stadt. */
public final class Sendung {
	static final int B = 320, H = 180, KANAELE = 2, SZENEN = 6; private static final int FAHRT = 76, SCHNITT = 66;

	// ── Bilder, die auf der Grafikkarte entstehen ──
	private static final class Bild extends AbstractTexture {
		final RenderTarget ziel; final ResourceLocation id;
		Bild(String n, boolean tiefe) { ziel = new TextureTarget(B * 2, H * 2, tiefe, Minecraft.ON_OSX); ziel.setFilterMode(org.lwjgl.opengl.GL11.GL_LINEAR); id = Clutch.id("sendung/" + n); Minecraft.getInstance().getTextureManager().register(id, this); }
		@Override public void load(ResourceManager r) { }
		@Override public int getId() { return ziel.getColorTextureId(); }
		@Override public void setFilter(boolean weich, boolean stufen) { }
		@Override public void releaseId() { }
		/** Kopiert das fertige Weltbild hierher. */
		void aufnehmen() {
			RenderTarget m = Minecraft.getInstance().getMainRenderTarget(); int w = Math.min(m.viewWidth, m.viewHeight * B / H), h = Math.min(m.viewHeight, m.viewWidth * H / B), x = (m.viewWidth - w) / 2, y = (m.viewHeight - h) / 2;
			GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER, m.frameBufferId); GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER, ziel.frameBufferId); GlStateManager._glBlitFrameBuffer(x, y, x + w, y + h, 0, 0, ziel.width, ziel.height, org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT, org.lwjgl.opengl.GL11.GL_LINEAR); m.bindWrite(true);
		}
	}
	private static Bild live; private static final Bild[] kanal = new Bild[KANAELE], plakat = new Bild[Werbung.SPOTS], szene = new Bild[SZENEN]; private static final String[] titel = new String[SZENEN]; private static final int[] was = new int[SZENEN]; private static int szenen, bildNr, fertigePlakate; private static int wunsch = -1;
	private static void malen(Bild b, java.util.function.Consumer<GuiGraphics> f) {
		Minecraft mc = Minecraft.getInstance(); RenderSystem.backupProjectionMatrix(); RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, B, H, 0, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z); var s = RenderSystem.getModelViewStack(); s.pushMatrix(); s.identity(); s.translate(0, 0, -11000); RenderSystem.applyModelViewMatrix();
		b.ziel.setClearColor(0.05f, 0.06f, 0.08f, 1); b.ziel.clear(Minecraft.ON_OSX); b.ziel.bindWrite(true); GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource()); Stil.alphaAn(); f.accept(g); g.flush();
		s.popMatrix(); RenderSystem.applyModelViewMatrix(); RenderSystem.restoreProjectionMatrix(); mc.getMainRenderTarget().bindWrite(true);
	}
	/** Nach dem Weltbild, vor den Anzeigen. */
	public static void bild() {
		Minecraft mc = Minecraft.getInstance(); if (mc.level == null || !ClutchClient.stadt() || ClutchClient.bedeckt || mc.player == null) return; bildNr++;
		if (live == null) { live = new Bild("live", false); for (int i = 0; i < KANAELE; i++) kanal[i] = new Bild("kanal" + i, true); for (int i = 0; i < plakat.length; i++) plakat[i] = new Bild("plakat" + i, true); for (int i = 0; i < SZENEN; i++) szene[i] = new Bild("szene" + i, false); }
		if (ClutchClient.stand.phase() == 1 && bildNr % 3 == 0 || bildNr % 30 == 0) live.aufnehmen();
		if (wunsch >= 0) { szene[wunsch].aufnehmen(); wunsch = -1; }
		if (fertigePlakate < plakat.length) { int n = fertigePlakate++; malen(plakat[n], g -> Werbung.plakat(g, n)); } int k = bildNr % (KANAELE * 2); if (k < KANAELE && nahe) malen(kanal[k], g -> programm(g, k));
	}
	/** Hält die nächste Szene fest. */
	private static void festhalten(int art) { int n = szenen++ % SZENEN; titel[n] = folge; was[n] = art; wunsch = n; }
	static int szenen() { return Math.min(szenen, SZENEN); }
	/** Szene in ein Feld malen; steht auf der Grafikkarte auf dem Kopf. */
	static void szene(GuiGraphics g, int n, int x, int y, int b, int h) { if (szene[n] != null) hin(g, szene[n].id, x, y, b, h); }
	private static void hin(GuiGraphics g, ResourceLocation r, int x, int y, int b, int h) { g.blit(r, x, y, b, h, 0, H, B, -H, B, H); }

	// ── Programm auf den Bildschirmen ──
	private static void programm(GuiGraphics g, int k) {
		Font f = Minecraft.getInstance().font; long ms = Util.getMillis() + k * 17500L; int n = (int) (ms / 7000 % 5040); float s = ms % 7000 / 1000f; boolean an = ClutchClient.stand.phase() == 1;
		if (an && n % 3 != 2) { hin(g, live.id, 0, 0, B, H); marke(g, f, 8, 8, zuschauer, true); if (folge != null) band(g, f, Stil.roh(folge), Stil.t("tv.jetzt"), s); }
		else if (n % 2 == 0) Werbung.spot(g, n / 2 % Werbung.SPOTS, s);
		else if (n % 4 == 1 && szenen() > 0) { int i = n / 4 % szenen(); g.pose().pushPose(); float z = 1 + s * 0.02f; g.pose().translate(B / 2f, H / 2f, 0); g.pose().scale(z, z, 1); g.pose().translate(-B / 2f, -H / 2f, 0); hin(g, szene[i].id, 0, 0, B, H); g.pose().popPose(); band(g, f, Stil.roh(titel[i] == null ? "clutch.tv.name" : titel[i]), Stil.t("tv.szene." + was[i]), s); }
		else { var m = Stadt.A.missionen().get(n / 4 % Stadt.A.missionen().size()); Stil.bild(g, Stil.missionsbild(m.id()), 0, 0, B, H, 16f / 9, 0, 1 + s * 0.02f); band(g, f, Stil.t("m." + m.id()), Stil.t("tv.morgen"), s); }
		g.fill(B - 58, H - 18, B - 6, H - 6, 0xC0101418); g.drawString(f, "CLUTCH TV", B - 56, H - 16, 0xFFFFFFFF, false); if (s < 0.25f) g.fill(0, 0, B, H, (int) ((0.25f - s) * 4 * 255) << 24 | 0xFFFFFF);
	}
	/** Bauchbinde, fährt von links herein. */
	private static void band(GuiGraphics g, Font f, Component gross, Component klein, float s) { int x = Math.round(-220 * (float) Math.pow(Math.max(0, 1 - s * 2.5f), 2)), b = Math.max(f.width(gross) * 2, f.width(klein)) + 22; b = Math.min(b, 300); float gr = Math.min(2, 278f / Math.max(1, f.width(gross))); g.fill(x, H - 62, x + b, H - 26, 0xE0101418); g.fill(x, H - 62, x + 5, H - 26, Stil.AKZENT); g.drawString(f, klein, x + 13, H - 58, Stil.GELB, false); Stil.gross(g, f, gross, x + 13, H - 46, gr, Stil.TEXT); }
	static String zahl(int n) { return String.format(java.util.Locale.GERMANY, "%,d", n); }
	/** Rotes LIVE mit Zuschauerzahl; gibt die Breite zurück. */
	private static int marke(GuiGraphics g, Font f, int x, int y, int n, boolean augen) {
		String z = zahl(n); int b = 34 + (augen ? f.width(z) + 18 : 0); Stil.kasten(g, x, y, b, 15, 0xC0101418); g.fill(x, y, x + 32, y + 15, 0xFFD32020); if (Util.getMillis() / 500 % 2 == 0) g.fill(x + 3, y + 5, x + 7, y + 10, 0xFFFFFFFF); g.drawString(f, "LIVE", x + 9, y + 4, 0xFFFFFFFF, false);
		if (augen) { int e = x + 38; g.fill(e, y + 6, e + 8, y + 9, 0xFFFFFFFF); g.fill(e + 1, y + 5, e + 7, y + 10, 0xFFFFFFFF); g.fill(e + 3, y + 6, e + 5, y + 9, 0xFF101418); g.drawString(f, z, e + 11, y + 4, Stil.TEXT, false); } return b;
	}

	// ── Bildschirme und Plakate in der Welt ──
	private static boolean nahe;
	static void schirme(WorldRenderContext c) {
		Minecraft mc = Minecraft.getInstance(); if (live == null || mc.player == null || c.consumers() == null || !ClutchClient.stadt()) return; Vec3 k = c.camera().getPosition(); PoseStack p = c.matrixStack(); nahe = mc.screen instanceof Werbung;
		for (Stadt.Schirm s : Stadt.A.schirme()) {
			double x = s.x() - k.x, y = s.y() + Stadt.Y0 - k.y, z = s.z() - k.z; double weit = x * x + y * y + z * z; if (weit > 130 * 130) continue; if (s.art() < KANAELE && weit < 50 * 50) nahe = true; float d = switch (s.f()) { case "south" -> 0; case "east" -> 90; case "north" -> 180; default -> 270; }; double nx = Math.sin(Math.toRadians(d)), nz = Math.cos(Math.toRadians(d)); if (-x * nx - z * nz < 0.05) continue;
			if (!c.frustum().isVisible(new net.minecraft.world.phys.AABB(s.x() - s.b() / 2, s.y() + Stadt.Y0 - s.h() / 2, s.z() - s.b() / 2, s.x() + s.b() / 2, s.y() + Stadt.Y0 + s.h() / 2, s.z() + s.b() / 2))) continue;
			ResourceLocation r; if (s.art() < KANAELE) { nahe = true; r = kanal[s.art()].id; } else if (s.art() >= 10 && s.art() < 10 + plakat.length) r = plakat[s.art() - 10].id; else r = Stil.missionsbild(Stadt.A.missionen().get((s.art() - 40) % Stadt.A.missionen().size()).id()); boolean echt = s.art() >= 40;
			p.pushPose(); p.translate(x, y, z); p.mulPose(Axis.YP.rotationDegrees(d)); float b = s.b() / 2, h = s.h() / 2; int l = s.art() < KANAELE || mc.level.getSkyDarken() > 3 ? 0xF000F0 : net.minecraft.client.renderer.LightTexture.pack(8, 15); VertexConsumer v = c.consumers().getBuffer(RenderType.text(r)); var q = p.last(); float o = echt ? 0 : 1, u = 1 - o, a0 = 0, a1 = 1; if (echt) { float vh = s.b() / s.h() / (16f / 9); a0 = 0.5f - vh / 2; a1 = 0.5f + vh / 2; }
			v.addVertex(q, -b, -h, 0.02f).setColor(-1).setUv(a0, 1 - o).setLight(l); v.addVertex(q, b, -h, 0.02f).setColor(-1).setUv(a1, 1 - o).setLight(l); v.addVertex(q, b, h, 0.02f).setColor(-1).setUv(a1, 1 - u).setLight(l); v.addVertex(q, -b, h, 0.02f).setColor(-1).setUv(a0, 1 - u).setLight(l);
			if (echt) { var m = Stadt.A.missionen().get((s.art() - 40) % Stadt.A.missionen().size()); Font f = mc.font; text(p, c, f, Component.literal("CLUTCH TV"), 0, h - 0.35f, 0.04f, 0.03f, 0xFFFFFFFF, 0xA0D32020); Component t = Stil.t("m." + m.id()); float g = Math.min(0.05f, s.b() * 0.9f / f.width(t)); text(p, c, f, t, 0, -h + 0.75f, 0.04f, g, 0xFFFFC94A, 0xB0101418); text(p, c, f, Stil.t("tv.plakat"), 0, -h + 0.3f, 0.04f, g * 0.6f, 0xFFFFFFFF, 0xB0101418); }
			p.popPose();
		}
	}
	private static void text(PoseStack p, WorldRenderContext c, Font f, Component t, float x, float y, float z, float g, int farbe, int grund) { p.pushPose(); p.translate(x, y, z); p.scale(g, -g, g); f.drawInBatch(t, -f.width(t) / 2f, -4, farbe, false, p.last().pose(), c.consumers(), Font.DisplayMode.POLYGON_OFFSET, grund, 0xF000F0); p.popPose(); }

	// ── Ablauf einer Folge ──
	static int zuschauer, spitze, praemie; private static int gezeigt, plus, plusZeit, fahrt, dauer, nummer; private static boolean laeuft, schnitt, geschafft; static String folge; private static String ziel; private static final java.util.Map<String, Integer> TAKE = new java.util.HashMap<>(); private static CameraType vorher = CameraType.FIRST_PERSON;
	private record Zeile(String wer, Component was, long ab, int farbe) { }
	private static final Deque<Zeile> chat = new ArrayDeque<>(); private static final Random Z = new Random(); private static final int[] FARBEN = { 0xFF7FD6FF, 0xFFFF9A7A, 0xFF9AE88A, 0xFFFFD45A, 0xFFE8A0FF, 0xFFA0B8FF };

	static void empfangen(Netz.Film n) {
		if (n.art() >= Regie.ANKUNFT) { Vorspann.empfangen(n); return; } Minecraft mc = Minecraft.getInstance(); int alt = zuschauer; zuschauer = n.zuschauer(); spitze = Math.max(spitze, zuschauer);
		switch (n.art()) {
			case Regie.START, Regie.NEBENBEI -> { folge = n.a(); ziel = n.b(); laeuft = true; spitze = gezeigt = zuschauer; praemie = 0; szenen = 0; chat.clear(); nummer = TAKE.merge(folge, 1, Integer::sum); schreiben(Regie.START); if (n.art() == Regie.START) fahren(FAHRT, false); }
			case Regie.SCHNITT, Regie.NEBENBEI + 1 -> { praemie = Integer.parseInt(n.b()); geschafft = n.a().equals("1"); laeuft = false; if (n.art() == Regie.SCHNITT) { fahren(SCHNITT, true); mc.player.playSound(Clutch.TON_KLAPPE, 0.8f, 0.9f); } }
			case Regie.STAND -> { if (Z.nextInt(3) == 0) schreiben(0); }
			default -> { plus = zuschauer - alt; plusZeit = 50; schreiben(n.art()); if (Z.nextBoolean()) schreiben(n.art()); if (n.art() != Regie.GETROFFEN && n.art() != Regie.LANGWEILIG && n.art() != Regie.SCHRITT) festhalten(n.art()); }
		}
	}
	/** Endet ein Einsatz ohne Schnitt, ist auch die Sendung vorbei. */
	static void vorbei() { laeuft = false; fahrt = Math.min(fahrt, schnitt ? fahrt : 0); }
	public static float beben() { return ClutchClient.beben; }
	static void leeren() { laeuft = false; szenen = 0; folge = null; chat.clear(); ende(); Vorspann.beenden(); }
	private static void schreiben(int art) { if (!Einstellungen.sendung) return; String t = "clutch.chat." + art + "." + Z.nextInt(art == 0 ? 14 : 5); chat.addLast(new Zeile(Stil.t("chat.name." + Z.nextInt(24)).getString(), Component.translatable(t), Util.getMillis() + Z.nextInt(900), FARBEN[Z.nextInt(FARBEN.length)])); while (chat.size() > 5) chat.removeFirst(); }

	// ── Kamerafahrt ──
	private static double weit; private static int laden; private static float winkel;
	private static void fahren(int takte, boolean ende) { Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return; if (mc.screen != null) mc.setScreen(null); fahrt = dauer = takte; schnitt = ende; weit = 6; laden = 0; winkel = mc.player.getYRot(); vorher = mc.player.isPassenger() ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON; mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
	private static void ende() { if (fahrt == 0) return; fahrt = 0; Minecraft.getInstance().options.setCameraType(vorher); if (schnitt) chat.clear(); }
	public static boolean faehrt() { return fahrt > 0 || Vorspann.faehrt(); }
	/** Kamera der Regie: Ort und Blick {x, y, z, Drehung, Neigung}. */
	public static double[] kamera(net.minecraft.world.entity.Entity e, float t) {
		if (Vorspann.faehrt()) return Vorspann.kamera(t); float u = Mth.clamp((dauer - fahrt + t) / dauer, 0, 1), w = u * u * (3 - 2 * u); Vec3 a = e.getEyePosition(t).add(0, -0.25, 0); double r = Math.toRadians(winkel + (schnitt ? 150 + w * 70 : 40 + w * 150)), l = schnitt ? 4.2 + w * 1.6 : 9 - w * 5.2, h = schnitt ? 0.4 + w * 1.4 : 5 - w * 4.6; Vec3 soll = a.add(-Math.sin(r) * l, h, Math.cos(r) * l), da = Drohne.frei(e.level(), e, a, soll, 0.4); double d = da.distanceTo(a); weit = d < weit ? d : weit + (d - weit) * 0.08; Vec3 k = a.add(soll.subtract(a).normalize().scale(weit)), b = a.subtract(k);
		return new double[] { k.x, k.y, k.z, Math.toDegrees(Math.atan2(-b.x, b.z)), -Math.toDegrees(Math.atan2(b.y, b.horizontalDistance())) };
	}
	static void takt(Minecraft mc) {
		gezeigt += Math.round((zuschauer - gezeigt) * 0.12f); if (plusZeit > 0) plusZeit--; LocalPlayer p = mc.player;
		if (fahrt > 0) {
			var o = mc.options; int n = dauer - fahrt; if (!schnitt && n == 10 && laden++ < 50 && (mc.levelRenderer.countRenderedSections() == 0 || !mc.levelRenderer.hasRenderedAllSections())) return; if (!schnitt && n == 22) p.playSound(Clutch.TON_KLAPPE, 1, 1); if (n == (schnitt ? 30 : 58)) { szenen = schnitt ? szenen : 0; festhalten(schnitt ? Regie.SCHNITT : Regie.START); }
			if (--fahrt == 0) { fahrt = 1; ende(); } else if (n > 14 && mc.screen == null && (o.keyAttack.isDown() || o.keyJump.isDown() || o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown()) && !schnitt) ende();
		}
		if (anruf != null) { if (--anrufZeit <= 0) anruf = null; else if (anrufZeit % 50 == 0) p.playSound(Clutch.TON_ANRUF, 0.7f, 1); }
		if (p.getVehicle() instanceof de.clutch.Fahrzeug && ClutchClient.stand.phase() == 0 && Einstellungen.sendung && ++radio % 1500 == 300 && ClutchClient.funk == null) { ClutchClient.funk = new Netz.Funk("clutch.radio", "clutch.radio." + Z.nextInt(12)); ClutchClient.funkZeit = 90 + Stil.roh(ClutchClient.funk.text()).getString().length() * 2; }
	}
	private static int radio;

	// ── Anruf der Leitstelle ──
	static Netz.Anruf anruf; private static int anrufZeit;
	static void anruf(Netz.Anruf n) { anruf = n.zeit() == 0 ? null : n; anrufZeit = n.zeit() * 20; }
	private static void anruf(GuiGraphics g, Font f, int b) {
		Netz.Anruf n = anruf; Component t = Stil.roh(n.text()); int br = 236, x = (b - br) / 2, y = 36; var z = f.split(t, br - 50); int hh = 46 + z.size() * 10; Stil.kasten(g, x, y, br, hh, 0xE8101418); g.fill(x, y, x + br, y + 2, Stil.GRUEN); g.fill(x, y + 2, x + Math.round((br - 6) * anrufZeit / (n.zeit() * 20f)), y + 3, 0xFFFFFFFF);
		float w = anrufZeit % 50 > 28 ? Mth.sin(anrufZeit * 1.9f) * 14 : 0; g.pose().pushPose(); g.pose().translate(x + 19, y + 22, 0); g.pose().mulPose(Axis.ZP.rotationDegrees(w - 40)); g.fill(-10, -4, 10, 0, Stil.GRUEN); g.fill(-11, -3, -5, 5, Stil.GRUEN); g.fill(5, -3, 11, 5, Stil.GRUEN); g.pose().popPose();
		g.drawString(f, Stil.t("leit.anruf"), x + 38, y + 7, Stil.GRUEN); LocalPlayer p = Minecraft.getInstance().player; String m = Math.round(Math.hypot(n.x() - p.getX(), n.z() - p.getZ())) + " m"; g.drawString(f, m, x + br - 10 - f.width(m), y + 7, Stil.MATT); g.drawString(f, Stil.roh(n.name()), x + 38, y + 18, Stil.TEXT); for (int i = 0; i < z.size(); i++) g.drawString(f, z.get(i), x + 38, y + 29 + i * 10, Stil.MATT);
		int q = x + 38 + Stil.taste(g, f, Anzeige.name(ClutchClient.annehmen), Stil.t("leit.ja"), x + 38, y + hh - 16); Stil.taste(g, f, Anzeige.name(ClutchClient.ablehnen), Stil.t("leit.ablehnen"), q + 12, y + hh - 16);
	}

	// ── Im Bild ──
	/** Alles von der Regie; true, wenn die übrigen Anzeigen gerade weichen. */
	static boolean anzeigen(GuiGraphics g, Font f, int b, int h, float t) {
		if (anruf != null && fahrt == 0) anruf(g, f, b); if (fahrt > 0) { kino(g, f, b, h, t); return true; } if (!laeuft || ClutchClient.stand.phase() != 1) return false;
		int m = 0xB0FFFFFF; for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) { int x = i == 0 ? 3 : b - 4, y = j == 0 ? 3 : h - 21; g.fill(i == 0 ? x : x - 12, y, i == 0 ? x + 13 : x + 1, y + 1, m); g.fill(x, j == 0 ? y : y - 9, x + 1, j == 0 ? y + 10 : y + 1, m); }     // Sucher der Bodycam
		int br = 34 + f.width(zahl(gezeigt)) + 18, x = b - 90 - br; marke(g, f, x, 8, gezeigt, true); if (plusZeit > 0 && plus != 0) { String s = (plus > 0 ? "+" : "") + zahl(plus); g.drawString(f, s, x + br - f.width(s) - 2, 26 - (50 - plusZeit) / 10, plus > 0 ? Stil.GRUEN : 0xFFFF6040); }
		if (Einstellungen.sendung) { long jetzt = Util.getMillis(); int y = h - 84; for (var i = chat.descendingIterator(); i.hasNext(); ) { Zeile z = i.next(); long alt = jetzt - z.ab; if (alt < 0 || alt > 9000) continue; int a = (int) (255 * Mth.clamp((9000 - alt) / 1500f, 0.02f, 1)); Component c = Component.literal(z.wer + ": ").withColor(z.farbe & 0xFFFFFF).append(z.was.copy().withColor(0xF1F3F5)); var l = f.split(c, 150); y -= l.size() * 10 + 2; if (y < 130) break; int w = 0; for (var q : l) w = Math.max(w, f.width(q)); g.fill(b - 14 - w, y - 1, b - 8, y + l.size() * 10 - 1, a / 2 << 24 | 0x101418); for (int k = 0; k < l.size(); k++) g.drawString(f, l.get(k), b - 11 - w, y + 1 + k * 10, a << 24 | 0xFFFFFF, false); } }
		return false;
	}
	/** Name der Folge am unteren Bildrand. */
	private static void unten(GuiGraphics g, Font f, int b, int h, float a) {
		if (a <= 0.03f) return; Component n = Stil.roh(folge), z = Stil.roh(ziel); int br = Math.max(f.width(n) * 2, f.width(z)) + 26, x = (b - br) / 2, y = h - 116; int d = (int) (a * 255) << 24, e = (int) (a * 225) << 24; g.fill(x, y, x + Math.round(br * a), y + 44, e | 0x101418); g.fill(x, y, x + 5, y + 44, d | 0xD9623A); g.drawString(f, Stil.t("tv.folge", nummer), x + 14, y + 5, d | 0xFFC94A, false); Stil.gross(g, f, n, x + 14, y + 15, 2, d | 0xF1F3F5); g.drawString(f, z, x + 14, y + 33, d | 0x9AA6B2, false);
	}
	private static void kino(GuiGraphics g, Font f, int b, int h, float t) {
		float n = dauer - fahrt + t; int bl = Math.round(h * 0.11f * Mth.clamp(Math.min(n / 6, (fahrt - t) / 6), 0, 1)); g.fill(0, 0, b, bl, 0xFF000000); g.fill(0, h - bl, b, h, 0xFF000000); marke(g, f, b - 100, bl + 8, zuschauer, true); g.drawString(f, "CLUTCH TV", 12, bl + 12, 0xE0FFFFFF);
		if (schnitt) { float a = Mth.clamp(n / 5, 0, 1), s = 5 - 2 * a; Component c = Stil.t("tv.schnitt"); Stil.gross(g, f, c, b / 2f - f.width(c) * s / 2, h * 0.36f - s * 4, s, (int) (a * 255) << 24 | 0xF1F3F5); if (n > 14) { Component e = Stil.t(geschafft ? "gewonnen" : "verloren"); Stil.gross(g, f, e, b / 2f - f.width(e), h * 0.36f + 20, 2, geschafft ? Stil.GRUEN : 0xFFFF6040); g.drawCenteredString(f, Stil.t("tv.spitze", zahl(spitze)), b / 2, Math.round(h * 0.36f) + 44, Stil.GELB); } return; }
		float raus = Mth.clamp((n - 36) / 10, 0, 1); if (raus < 1) klappe(g, f, b / 2f, h * 0.5f + raus * raus * h, n); else unten(g, f, b, h + 40, Mth.clamp((n - 46) / 6, 0, 1));
	}
	/** Filmklappe: Der obere Balken fällt bei Takt 22 zu. */
	private static void klappe(GuiGraphics g, Font f, float mx, float my, float n) {
		float w = n < 14 ? 26 : n < 22 ? 26 * (1 - (n - 14) / 8 * ((n - 14) / 8)) : n < 25 ? 3 * (1 - (n - 22) / 3) : 0; g.pose().pushPose(); g.pose().translate(mx - 95, my - 45, 0); g.fill(0, 0, 190, 108, 0xFF16181C); g.fill(0, 0, 190, 16, 0xFF24272C); streifen(g, 0, false); g.pose().pushPose(); g.pose().translate(4, -1, 1); g.pose().mulPose(Axis.ZP.rotationDegrees(-w)); g.pose().translate(-4, -15, 0); g.fill(0, 0, 190, 15, 0xFF24272C); streifen(g, 0, true); g.pose().popPose();
		Stil.rahmen(g, 5, 21, 180, 82, 0xFF6A7078); g.fill(5, 48, 185, 49, 0xFF6A7078); g.fill(5, 74, 185, 75, 0xFF6A7078); g.fill(65, 74, 66, 103, 0xFF6A7078); g.fill(125, 74, 126, 103, 0xFF6A7078); g.drawString(f, "CLUTCH TV", 11, 25, 0xFFFFFFFF, false); g.drawString(f, Stil.t("tv.regie"), 11, 37, 0xFF9AA6B2, false); Component c = Stil.roh(folge); float s = Math.min(2, 168f / Math.max(1, f.width(c))); Stil.gross(g, f, c, 11, 54, s, 0xFFFFFFFF);
		String[] k = { "tv.szene", "tv.take", "tv.kamera" }; String[] z = { "" + (1 + Math.floorMod(folge.hashCode(), 14)), "" + nummer, "A" }; for (int i = 0; i < 3; i++) { g.drawString(f, Stil.t(k[i]), 11 + i * 60, 78, 0xFF9AA6B2, false); g.drawString(f, z[i], 11 + i * 60, 90, 0xFFFFFFFF, false); } g.pose().popPose();
	}
	private static void streifen(GuiGraphics g, int y, boolean links) { for (int i = 0; i < 7; i++) for (int k = 0; k < 13; k++) { int x = 8 + i * 27 + (links ? k : 12 - k); g.fill(x, y + 1 + k, Math.min(188, x + 13), y + 2 + k, 0xFFF1F3F5); } }
	private Sendung() { }
}
