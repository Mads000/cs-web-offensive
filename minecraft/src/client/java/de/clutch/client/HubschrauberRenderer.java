package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Hubschrauber;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static de.clutch.client.FahrzeugRenderer.k;
import static de.clutch.client.FahrzeugRenderer.v;
import static de.clutch.client.FahrzeugRenderer.viereck;

/** Hubschrauber aus schrägen Platten: Rumpf, offene Türen, Kufen, Rotoren, Lichter, Seile und Scheinwerfer. Vorn ist +z. */
class HubschrauberRenderer extends EntityRenderer<Hubschrauber> {
	private static final ResourceLocation LACK = Clutch.id("textures/entity/lack.png"); private static final int VOLL = 0xF000F0, SCHWARZ = 0x1C1F24, GRAU = 0x5A616A;
	/** Querschnitte des Rumpfs: z, halbe Breite, unten, Mitte, oben. */
	private static final float[][] RUMPF = { { -4.9f, .1f, 1.72f, 1.86f, 2f }, { -1.75f, .42f, 1.05f, 1.6f, 2.15f }, { -1.15f, 1.02f, .5f, 1.35f, 2.3f }, { .95f, 1.08f, .38f, 1.25f, 2.3f } }, NASE = { { .95f, 1.08f, .38f, 1.25f, 2.3f }, { 1.75f, .98f, .42f, 1.12f, 2.02f }, { 2.45f, .7f, .55f, .98f, 1.42f }, { 2.8f, .3f, .72f, .9f, 1.08f } };
	HubschrauberRenderer(EntityRendererProvider.Context k) { super(k); shadowRadius = 2f; }
	@Override public ResourceLocation getTextureLocation(Hubschrauber e) { return LACK; }
	@Override public boolean shouldRender(Hubschrauber e, Frustum f, double x, double y, double z) { return e.shouldRender(x, y, z) && f.isVisible(e.getBoundingBox().inflate(e.leuchtet() ? 45 : 6)); }
	@Override public void render(Hubschrauber e, float yaw, float t, PoseStack p, MultiBufferSource b, int l) {
		int m = e.muster(), f = switch (m) { case Hubschrauber.SWAT -> 0x232D3B; case Hubschrauber.POLIZEI -> 0xE6EAEE; case Hubschrauber.TV -> 0xD9623A; case Hubschrauber.BANDE -> 0x1B1C1F; default -> e.farbe(); }, zwei = switch (m) { case Hubschrauber.SWAT -> 0x3B4A5E; case Hubschrauber.POLIZEI -> 0x2F5FA8; case Hubschrauber.TV -> 0xF2EEE4; case Hubschrauber.BANDE -> 0xA02424; default -> misch(f, 0xFFFFFF, .3f); }; boolean an = e.laeuft(); float a = Mth.lerp(t, e.drehAlt, e.dreh);
		if (an) l = net.minecraft.client.renderer.LightTexture.pack(Math.max(9, net.minecraft.client.renderer.LightTexture.block(l)), net.minecraft.client.renderer.LightTexture.sky(l));      // in der Luft auch nachts zu erkennen
		if (e.leuchtet()) strahl(e, t, p, b);
		p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(-yaw)); if (e.seil()) seile(e, t, p, b, l); p.translate(0, 1.6, 0); p.mulPose(Axis.XP.rotationDegrees(Mth.lerp(t, e.nickAlt, e.nick))); p.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(t, e.rollAlt, e.neigung))); p.translate(0, -1.6, 0);
		VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(LACK));
		// Rumpf: hinten geschlossen, in der Mitte offene Türen, vorn die Nase
		for (int i = 0; i < 2; i++) ring(p, c, l, f, zwei, RUMPF[i], RUMPF[i + 1], true); boden(p, c, l, f, zwei);
		for (int i = 0; i < 3; i++) unten(p, c, l, i == 2 ? misch(f, 0, .2f) : f, NASE[i], NASE[i + 1]); viereck(p, c, l, 0xFF000000 | f, v(-.3f, .72f, 2.8f), v(.3f, .72f, 2.8f), v(.3f, .9f, 2.8f), v(-.3f, .9f, 2.8f));
		k(p, c, l, SCHWARZ, -.75f, .95f, 1.95f, .75f, 1.22f, 2.25f); for (int i = -1; i < 2; i += 2) { k(p, c, l, 0x343A42, i * .45f - .24f, .45f, .95f, i * .45f + .24f, .62f, 1.45f); k(p, c, l, 0x3E454E, i * .45f - .24f, .62f, .85f, i * .45f + .24f, 1.3f, .98f); k(p, c, l, 0x343A42, i * .45f - .24f, .45f, -.95f, i * .45f + .24f, .62f, -.5f); k(p, c, l, 0x3E454E, i * .45f - .24f, .62f, -1.08f, i * .45f + .24f, 1.3f, -.95f); }
		for (int i = -1; i < 2; i += 2) { k(p, c, l, f, i * 1.03f - .05f, .4f, .82f, i * 1.03f + .05f, 2.28f, .98f); k(p, c, l, SCHWARZ, i * .8f - .02f, 1.9f, 1.02f, i * .8f + .02f, 2.05f, 1.9f); k(p, c, l, zwei, i * 1.13f - .02f, .55f, -2.35f + .3f, i * 1.13f + .02f, 2.05f, -1.15f + .15f); k(p, c, l, SCHWARZ, i * 1.16f - .02f, 1.45f, -1.8f, i * 1.16f + .02f, 1.9f, -1.2f); }
		// Kufen
		for (int i = -1; i < 2; i += 2) { k(p, c, l, SCHWARZ, i * 1.12f - .07f, 0, -1.5f, i * 1.12f + .07f, .1f, 1.9f); k(p, c, l, SCHWARZ, i * 1.12f - .06f, .06f, 1.88f, i * 1.12f + .06f, .26f, 2.08f); for (float z : new float[] { -.9f, 1.1f }) viereck(p, c, l, 0xFF000000 | GRAU, v(i * 1.12f, .08f, z - .06f), v(i * 1.12f, .08f, z + .06f), v(i * .7f, .5f, z + .06f), v(i * .7f, .5f, z - .06f)); k(p, c, l, GRAU, i * 1.28f - .12f, .34f, -.75f, i * 1.28f + .12f, .39f, .75f); }
		// Triebwerk, Mast, Leitwerk
		k(p, c, l, misch(f, 0, .25f), -.55f, 2.28f, -1.5f, .55f, 2.62f, .55f); k(p, c, l, SCHWARZ, -.45f, 2.32f, .54f, .45f, 2.56f, .6f); for (int i = -1; i < 2; i += 2) k(p, c, l, GRAU, i * .42f - .13f, 2.36f, -1.85f, i * .42f + .13f, 2.58f, -1.45f); k(p, c, l, GRAU, -.09f, 2.6f, -.29f, .09f, 2.98f, -.11f);
		viereck(p, c, l, 0xFF000000 | zwei, v(0, 1.9f, -4.3f), v(0, 1.9f, -4.95f), v(0, 3.05f, -5.35f), v(0, 3.05f, -4.95f)); k(p, c, l, zwei, -.05f, 1.75f, -5f, .05f, 2.5f, -4.55f); k(p, c, l, zwei, -.95f, 1.86f, -4.35f, .95f, 1.92f, -3.95f); for (int i = -1; i < 2; i += 2) k(p, c, l, f, i * .95f - .03f, 1.66f, -4.45f, i * .95f + .03f, 2.16f, -3.9f); k(p, c, l, SCHWARZ, -.03f, 1.3f, -4.9f, .03f, 1.75f, -4.75f);
		if (m == Hubschrauber.SWAT || m == Hubschrauber.BANDE) for (int i = -1; i < 2; i += 2) { k(p, c, l, SCHWARZ, i * 1.2f - .05f, 1.02f, .3f, i * 1.2f + .05f, 1.12f, .85f); k(p, c, l, 0x2A2E34, i * 1.2f - .08f, 1f, .05f, i * 1.2f + .08f, 1.16f, .35f); }
		if (m == Hubschrauber.TV) { p.pushPose(); p.translate(0, .32f, 2.3f); p.mulPose(Axis.YP.rotationDegrees((float) Math.sin((e.tickCount + t) * .03) * 40)); k(p, c, l, SCHWARZ, -.22f, -.24f, -.22f, .22f, .16f, .22f); k(p, c, l, 0x4A90D0, -.13f, -.16f, .22f, .13f, .08f, .25f); p.popPose(); }
		else { k(p, c, l, SCHWARZ, -.17f, .22f, 1.35f, .17f, .46f, 1.65f); k(p, c, e.leuchtet() ? VOLL : l, e.leuchtet() ? 0xFFF8E0 : 0xB8C0C4, -.13f, .2f, 1.4f, .13f, .23f, 1.62f); }
		// Lichter
		boolean blink = an && (e.tickCount & 15) < 3, puls = an && (e.tickCount / 4 & 1) == 0; k(p, c, an ? VOLL : l, 0xFF3020, 1.0f, 1.45f, -1.35f, 1.2f, 1.65f, -1.15f); k(p, c, an ? VOLL : l, 0x30FF50, -1.2f, 1.45f, -1.35f, -1.0f, 1.65f, -1.15f); k(p, c, blink ? VOLL : l, blink ? 0xFFFFFF : 0x808890, -.1f, 3f, -5.35f, .1f, 3.2f, -5.12f); k(p, c, blink ? VOLL : l, blink ? 0xFF2020 : 0x601010, -.07f, .3f, -.3f, .07f, .38f, -.16f); if (m == Hubschrauber.POLIZEI || m == Hubschrauber.SWAT) for (int i = -1; i < 2; i += 2) { boolean h = an && puls == i > 0; k(p, c, h ? VOLL : l, h ? 0x4A90FF : 0x1A3A8A, i * .5f - .12f, .3f, .55f, i * .5f + .12f, .39f, .75f); }
		// Rotoren
		float dz = e.drehzahl; p.pushPose(); p.translate(0, 3f, -.2f); p.mulPose(Axis.YP.rotationDegrees(a)); k(p, c, l, GRAU, -.2f, -.07f, -.2f, .2f, .07f, .2f); for (int i = 0; i < 4; i++) { p.mulPose(Axis.YP.rotationDegrees(90)); float hang = -.16f * (1 - dz); viereck(p, c, l, 0xFF000000 | SCHWARZ, v(.15f, .02f, -.13f), v(.15f, .02f, .13f), v(4.9f, .02f + hang, .13f), v(4.9f, .02f + hang, -.13f)); viereck(p, c, l, 0xFFD8B030, v(4.55f, .025f + hang * .93f, -.13f), v(4.55f, .025f + hang * .93f, .13f), v(4.9f, .025f + hang, .13f), v(4.9f, .025f + hang, -.13f)); } p.popPose();
		p.pushPose(); p.translate(.14f, 2.45f, -5.05f); p.mulPose(Axis.XP.rotationDegrees(a * 1.7f)); for (int i = 0; i < 2; i++) { p.mulPose(Axis.XP.rotationDegrees(90 * i)); k(p, c, l, SCHWARZ, -.02f, -.75f, -.06f, .02f, .75f, .06f); } k(p, c, l, GRAU, -.12f, -.08f, -.08f, .05f, .08f, .08f); p.popPose();
		schrift(e, p, b, l, m); 
		// Scheiben und verwischte Rotorscheibe zuletzt, sie sind durchsichtig
		VertexConsumer q = b.getBuffer(RenderType.entityTranslucent(LACK)); int gl = 0x902A3A48; for (int i = 0; i < 2; i++) { float[] A = NASE[i], B = NASE[i + 1]; for (int s = -1; s < 2; s += 2) viereck(p, q, l, gl, v(s * A[1], A[3], A[0]), v(s * B[1], B[3], B[0]), v(s * B[1] * .72f, B[4], B[0]), v(s * A[1] * .8f, A[4], A[0])); viereck(p, q, l, gl, v(-A[1] * .8f, A[4], A[0]), v(A[1] * .8f, A[4], A[0]), v(B[1] * .72f, B[4], B[0]), v(-B[1] * .72f, B[4], B[0])); } { float[] A = NASE[2], B = NASE[3]; viereck(p, q, l, gl, v(-A[1] * .72f, A[4], A[0]), v(A[1] * .72f, A[4], A[0]), v(B[1], B[4], B[0]), v(-B[1], B[4], B[0])); for (int s = -1; s < 2; s += 2) viereck(p, q, l, gl, v(s * A[1], A[3], A[0]), v(s * B[1], B[3], B[0]), v(s * B[1], B[4], B[0]), v(s * A[1] * .72f, A[4], A[0])); viereck(p, q, l, gl, v(-.3f, .9f, 2.8f), v(.3f, .9f, 2.8f), v(.3f, 1.08f, 2.8f), v(-.3f, 1.08f, 2.8f)); }
		if (dz > .4f) { q = b.getBuffer(RenderType.entityNoOutline(LACK)); /* ohne Tiefe, sonst hält der Shader die Scheibe für eine Wand */ int al = (int) (42 * (dz - .4f) / .6f) << 24 | 0x30343A; for (int i = 0; i < 20; i++) { float w0 = i * Mth.TWO_PI / 20, w1 = (i + 1) * Mth.TWO_PI / 20; viereck(p, q, l, al, v(0, 3.04f, -.2f), v(Mth.cos(w0) * 4.95f, 3.04f, -.2f + Mth.sin(w0) * 4.95f), v(Mth.cos(w1) * 4.95f, 3.04f, -.2f + Mth.sin(w1) * 4.95f), v(0, 3.04f, -.2f)); } }
		p.popPose(); super.render(e, yaw, t, p, b, l);
	}
	/** Ring zwischen zwei Querschnitten: unten zweite Farbe, oben erste. */
	private static void ring(PoseStack p, VertexConsumer c, int l, int f, int zwei, float[] A, float[] B, boolean dach) {
		unten(p, c, l, f, A, B); for (int s = -1; s < 2; s += 2) viereck(p, c, l, 0xFF000000 | misch(f, zwei, .5f), v(s * A[1], A[3], A[0]), v(s * B[1], B[3], B[0]), v(s * B[1] * .8f, B[4], B[0]), v(s * A[1] * .8f, A[4], A[0])); viereck(p, c, l, 0xFF000000 | f, v(-A[1] * .8f, A[4], A[0]), v(A[1] * .8f, A[4], A[0]), v(B[1] * .8f, B[4], B[0]), v(-B[1] * .8f, B[4], B[0]));
	}
	private static void unten(PoseStack p, VertexConsumer c, int l, int f, float[] A, float[] B) { for (int s = -1; s < 2; s += 2) viereck(p, c, l, 0xFF000000 | f, v(s * A[1] * .75f, A[2], A[0]), v(s * B[1] * .75f, B[2], B[0]), v(s * B[1], B[3], B[0]), v(s * A[1], A[3], A[0])); viereck(p, c, l, 0xFF000000 | misch(f, 0, .3f), v(-A[1] * .75f, A[2], A[0]), v(A[1] * .75f, A[2], A[0]), v(B[1] * .75f, B[2], B[0]), v(-B[1] * .75f, B[2], B[0])); }
	/** Kabine zwischen den Türen: Boden, Dach und Rückwand. */
	private static void boden(PoseStack p, VertexConsumer c, int l, int f, int zwei) { k(p, c, l, 0x2A2E34, -.95f, .36f, -1.15f, .95f, .46f, 1.1f); k(p, c, l, f, -.9f, 2.16f, -1.2f, .9f, 2.32f, 1f); k(p, c, l, 0x343A42, -.85f, .46f, -1.2f, .85f, 2.2f, -1.12f); for (int i = -1; i < 2; i += 2) { k(p, c, l, zwei, i * .95f - .08f, .34f, -1.15f, i * .95f + .08f, .52f, 1.1f); k(p, c, l, f, i * .9f - .06f, 2.05f, -1.15f, i * .9f + .06f, 2.3f, 1f); } }
	private static void schrift(Hubschrauber e, PoseStack p, MultiBufferSource b, int l, int m) {
		String s = switch (m) { case Hubschrauber.SWAT -> "SWAT"; case Hubschrauber.POLIZEI -> "POLIZEI"; case Hubschrauber.TV -> "CLUTCH TV"; case Hubschrauber.BANDE -> ""; default -> "CLUTCH"; }; if (s.isEmpty()) return; Font f = net.minecraft.client.Minecraft.getInstance().font; int farbe = m == Hubschrauber.POLIZEI ? 0xFFFFFFFF : m == Hubschrauber.TV ? 0xFFD9623A : 0xFFFFFFFF;
		for (int j = -1; j < 2; j += 2) { p.pushPose(); p.translate(j * 1.16f, 1.2f, -1.58f + .06f); p.mulPose(Axis.YP.rotationDegrees(j * 90)); float g = Math.min(.034f, .92f / f.width(s)); p.scale(g, -g, g); f.drawInBatch(s, -f.width(s) / 2f, 0, farbe, false, p.last().pose(), b, Font.DisplayMode.POLYGON_OFFSET, 0, l); p.popPose(); }
	}
	private static void seile(Hubschrauber e, float t, PoseStack p, MultiBufferSource b, int l) { VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(LACK)); float h = 14; for (int i = -1; i < 2; i += 2) { float w = (float) Math.sin((e.tickCount + t) * .09 + i) * .12f; for (int j = 0; j < 2; j++) { float d = .035f; viereck(p, c, l, 0xFF3A3226, v(i * .9f - (j == 0 ? d : 0), 2f, -(j == 1 ? d : 0)), v(i * .9f + (j == 0 ? d : 0), 2f, j == 1 ? d : 0), v(i * .9f + w + (j == 0 ? d : 0), 2 - h, j == 1 ? d : 0), v(i * .9f + w - (j == 0 ? d : 0), 2 - h, -(j == 1 ? d : 0))); } } }
	/** Lichtkegel des Suchscheinwerfers, zum Boden hin breiter und blasser. */
	private static void strahl(Hubschrauber e, float t, PoseStack p, MultiBufferSource b) {
		Vec3 o = e.getPosition(t), z = e.lichtAlt.lerp(e.licht, t).subtract(o); float w = -e.getViewYRot(t) * Mth.DEG_TO_RAD; Vector3f a = v(1.5f * Mth.sin(w), .3f, 1.5f * Mth.cos(w)), d = v((float) z.x, (float) z.y, (float) z.z).sub(a); float l = d.length(); if (l < 2 || l > 140) return; d.div(l); Vec3 kam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(o); Vector3f zu = v((float) kam.x, (float) kam.y, (float) kam.z).sub(a); float tief = zu.dot(d), ab = new Vector3f(d).mul(-tief).add(zu).length(); int hell = (int) (60 * Mth.clamp((ab / Math.max(1, tief) - .08f) / .12f, .12f, 1)), rand = Math.max(1, hell / 12);      // wer angestrahlt wird, soll trotzdem noch etwas sehen
		Vector3f s = new Vector3f(d).cross(0, 1, 0); if (s.lengthSquared() < 1e-4f) s.set(1, 0, 0); s.normalize(); Vector3f u = new Vector3f(s).cross(d); VertexConsumer c = b.getBuffer(RenderType.dragonRays()); var q = p.last();
		for (int r = 0; r < 2; r++) { float breit = l * (r == 0 ? .1f : .055f); int n = 16; for (int i = 0; i < n; i++) { float x = i * Mth.TWO_PI / n, y = (i + 1) * Mth.TWO_PI / n; Vector3f e0 = punkt(a, d, s, u, l, breit, x), e1 = punkt(a, d, s, u, l, breit, y), a0 = punkt(a, d, s, u, 0, .1f, x), a1 = punkt(a, d, s, u, 0, .1f, y); c.addVertex(q, a0.x, a0.y, a0.z).setColor(255, 246, 220, hell); c.addVertex(q, a1.x, a1.y, a1.z).setColor(255, 246, 220, hell); c.addVertex(q, e1.x, e1.y, e1.z).setColor(255, 246, 220, rand); c.addVertex(q, a0.x, a0.y, a0.z).setColor(255, 246, 220, hell); c.addVertex(q, e1.x, e1.y, e1.z).setColor(255, 246, 220, rand); c.addVertex(q, e0.x, e0.y, e0.z).setColor(255, 246, 220, rand); } }
	}
	private static Vector3f punkt(Vector3f a, Vector3f d, Vector3f s, Vector3f u, float l, float r, float w) { return new Vector3f(a).add(new Vector3f(d).mul(l)).add(new Vector3f(s).mul(Mth.cos(w) * r)).add(new Vector3f(u).mul(Mth.sin(w) * r)); }
	private static int misch(int a, int b, float t) { return Stil.Knopf.misch(a, b, t) & 0xFFFFFF; }
}
