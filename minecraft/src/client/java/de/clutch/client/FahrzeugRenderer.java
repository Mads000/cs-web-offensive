package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Fahrzeug;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Autos und Motorräder aus Kästen mit schrägen Scheiben, drehenden Rädern und Licht. Maße in Metern, vorn ist +z. */
class FahrzeugRenderer extends EntityRenderer<Fahrzeug> {
	private static final ResourceLocation LACK = Clutch.id("textures/entity/lack.png"); private static final int VOLL = 0xF000F0, SCHWARZ = 0x1C1F24, GRAU = 0x5A616A, CHROM = 0xC8CED4, SCHEIBE = 0x2A3A48;
	FahrzeugRenderer(EntityRendererProvider.Context k) { super(k); shadowRadius = 1.5f; }
	@Override public ResourceLocation getTextureLocation(Fahrzeug e) { return LACK; }
	@Override public void render(Fahrzeug e, float yaw, float t, PoseStack p, MultiBufferSource b, int licht) {
		p.pushPose(); p.mulPose(Axis.YP.rotationDegrees(-yaw)); float r = Mth.lerp(t, e.radAlt, e.rad), l = e.lenkung * 26; VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(LACK)); boolean an = !e.getPassengers().isEmpty();
		if (e.motorrad()) { p.mulPose(Axis.ZP.rotationDegrees(e.neigung * 24)); motorrad(e, p, c, licht, r, l, an); }
		else { raeder(e, p, c, licht, r, l); p.pushPose(); p.translate(0, 0.02, 0); p.mulPose(Axis.ZP.rotationDegrees(-e.neigung * 2.5f)); auto(e, p, c, b, licht, an, t); p.popPose(); }   // Scheiben zuletzt, sie beginnen einen neuen Puffer
		p.popPose(); super.render(e, yaw, t, p, b, licht);
	}
	private static float[] masse(int art) { return switch (art) { case Fahrzeug.JEEP -> new float[] { 1.05f, 2.2f, 0.46f }; case Fahrzeug.SPORT -> new float[] { 1.05f, 2.25f, 0.4f }; case Fahrzeug.TRANSPORTER -> new float[] { 1.08f, 2.5f, 0.42f }; case Fahrzeug.EINSATZ -> new float[] { 1.18f, 2.75f, 0.5f }; default -> new float[] { 1f, 2.3f, 0.38f }; }; }
	private void auto(Fahrzeug e, PoseStack p, VertexConsumer c, MultiBufferSource b, int l, boolean an, float t) {
		int art = e.art(), f = e.farbe(), dunkel = misch(f, 0x000000, 0.35f), hell = misch(f, 0xFFFFFF, 0.14f); float[] m = masse(art); float x = m[0], z = m[1]; boolean jeep = art == Fahrzeug.JEEP, swat = art == Fahrzeug.EINSATZ, bus = art == Fahrzeug.TRANSPORTER || swat, sport = art == Fahrzeug.SPORT;
		float u = jeep ? 0.42f : sport ? 0.2f : 0.28f, g = jeep ? 1.08f : sport ? 0.78f : swat ? 1.25f : bus ? 1f : 0.92f, d = swat ? 2.5f : jeep ? 1.92f : sport ? 1.42f : bus ? 2.25f : 1.62f;             // Unterkante, Gürtellinie, Dach
		k(p, c, l, SCHWARZ, -x + .06f, u - .08f, -z + .1f, x - .06f, u + .04f, z - .1f);
		k(p, c, l, dunkel, -x, u, -z, x, u + .16f, z); float vorn = bus ? z - .35f : z * .42f, hinten = sport || bus ? -z + .1f : jeep ? -z + .12f : -z * .62f;
		k(p, c, l, f, -x, u + .16f, -z, x, g, bus ? z : vorn + .1f); if (!bus) s(p, c, l, hell, -x, u + .16f, vorn + .1f, x, g, z, 0.03f, 0, sport ? .55f : .1f, sport ? .2f : .04f, f);
		k(p, c, l, SCHWARZ, -x - .02f, u + .02f, z - .06f, x + .02f, u + .2f, z + .08f); k(p, c, l, SCHWARZ, -x - .02f, u + .02f, -z - .08f, x + .02f, u + .2f, -z + .06f);
		k(p, c, l, GRAU, -.45f, u + .24f, z - .02f, .45f, g - .16f, z + .02f); for (int i = 0; i < 4; i++) k(p, c, l, CHROM, -.42f, u + .27f + i * .07f, z + .015f, .42f, u + .29f + i * .07f, z + .03f);
		for (int i = -1; i < 2; i += 2) {
			float lx = i * (x - .24f); k(p, c, an ? VOLL : l, an ? 0xFFF4D0 : 0xD8DCDC, lx - .17f, g - .3f, z - .02f, lx + .17f, g - .12f, z + .035f); k(p, c, an ? VOLL : l, an && e.tempo < 0.02f ? 0xFF3020 : 0xA02018, lx - .17f, g - .28f, -z - .03f, lx + .17f, g - .12f, -z + .02f); k(p, c, l, 0xE08A20, lx + i * .17f - .03f, g - .3f, z - .02f, lx + i * .17f + .03f, g - .12f, z + .03f);
			k(p, c, l, misch(f, 0, .15f), i * x + (i < 0 ? -.16f : 0), g + .02f, vorn - .28f, i * x + (i < 0 ? 0 : .16f), g + .16f, vorn - .14f); for (int q = 0; q < (bus || sport ? 1 : 2); q++) k(p, c, l, CHROM, i * x - .02f, g - .15f, vorn - .75f - q * 1f, i * x + .02f, g - .1f, vorn - .57f - q * 1f);
			k(p, c, l, dunkel, i * x - .012f, u + .16f, vorn - .02f, i * x + .012f, g, vorn); if (!bus && !sport) k(p, c, l, dunkel, i * x - .012f, u + .16f, vorn - 1.02f, i * x + .012f, g, vorn - 1f);
		}
		k(p, c, l, 0xE8E8E8, -.26f, u + .06f, z + .08f, .26f, u + .17f, z + .09f); k(p, c, l, 0xE8E8E8, -.26f, u + .3f, -z - .015f, .26f, u + .41f, -z);
		// Kabine: Säulen und Dach in Wagenfarbe, Scheiben durchsichtig
		float sv = bus ? .3f : jeep ? .22f : sport ? .75f : .62f, sh = jeep || bus ? .06f : sport ? .8f : .5f, ss = .12f; int dach = art == Fahrzeug.POLIZEI ? 0x20242A : f;
		k(p, c, l, dach, -x + ss, d - .07f, hinten + sh, x - ss, d, vorn - sv); if (bus) { k(p, c, l, f, -x, g, -z, x, d - .07f, .55f); k(p, c, l, dunkel, -x - .01f, g + .1f, -z + .1f, x + .01f, g + .16f, .5f); }
		for (int i = -1; i < 2; i += 2) { balken(p, c, l, dach, i * (x - .05f), g, vorn, i * (x - ss - .03f), d - .03f, vorn - sv, .05f); balken(p, c, l, dach, i * (x - .05f), g, hinten, i * (x - ss - .03f), d - .03f, hinten + sh, .06f); if (!sport) balken(p, c, l, dach, i * (x - .05f), g, vorn - 1.05f, i * (x - ss - .03f), d - .03f, vorn - 1.05f, .05f); }
		k(p, c, l, 0x24282E, -x + .1f, u + .1f, vorn - .28f, x - .1f, g + .1f, vorn - .05f); for (int i = 0; i < (bus || sport ? 1 : 2); i++) { float q = vorn - (bus ? .95f : 1.05f) - i * .9f; for (int j = -1; j < 2; j += 2) { k(p, c, l, 0x343A42, j * .42f - .24f, u + .1f, q - .1f, j * .42f + .24f, u + .3f, q + .4f); k(p, c, l, 0x3E454E, j * .42f - .23f, u + .3f, q - .22f, j * .42f + .23f, u + .95f, q - .08f); } } ring(p, c, l, .42f, g + .1f, vorn - .36f, .17f);
		if (jeep) { k(p, c, l, SCHWARZ, -x + .2f, d + .06f, hinten + .3f, x - .2f, d + .1f, vorn - .5f); for (int i = 0; i < 4; i++) k(p, c, an ? VOLL : l, an ? 0xFFF4D0 : 0xD8DCDC, -.7f + i * .4f, d + .02f, vorn - .34f, -.5f + i * .4f, d + .16f, vorn - .24f); p.pushPose(); p.translate(0, .85f, -z - .16f); p.mulPose(Axis.YP.rotationDegrees(90)); rad(p, c, l, .4f, .24f); p.popPose(); }
		if (sport) { k(p, c, l, SCHWARZ, -x + .05f, g + .26f, -z + .02f, x - .05f, g + .31f, -z + .4f); for (int i = -1; i < 2; i += 2) { k(p, c, l, SCHWARZ, i * .7f - .03f, g, -z + .12f, i * .7f + .03f, g + .27f, -z + .3f); k(p, c, l, 0xF0F0EC, i * .24f - .1f, g + .003f, -z, i * .24f + .1f, g + .006f, vorn); } }
		if (art == Fahrzeug.TAXI) { k(p, c, VOLL, 0xFFE070, -.32f, d, -.35f, .32f, d + .2f, -.13f); k(p, c, l, SCHWARZ, -.22f, d + .06f, -.13f, .22f, d + .14f, -.12f); for (int i = 0; i < 9; i++) for (int j = -1; j < 2; j += 2) k(p, c, l, i % 2 == 0 ? SCHWARZ : 0xF0F0F0, j * x - .015f, g - .1f, -1.3f + i * .28f, j * x + .015f, g + .001f, -1.02f + i * .28f); }
		if (art == Fahrzeug.POLIZEI) { boolean s = ((int) (e.tickCount + t) / 4 & 1) == 0 && an; k(p, c, l, SCHWARZ, -.6f, d, -.35f, .6f, d + .05f, -.05f); k(p, c, an && s ? VOLL : l, s ? 0x4A90FF : 0x1A3A8A, -.58f, d + .05f, -.33f, -.1f, d + .18f, -.07f); k(p, c, an && !s ? VOLL : l, !s && an ? 0x4A90FF : 0x1A3A8A, .1f, d + .05f, -.33f, .58f, d + .18f, -.07f); for (int j = -1; j < 2; j += 2) k(p, c, l, 0x2F5FA8, j * x - .014f, u + .34f, -z + .1f, j * x + .014f, u + .48f, z - .3f); }
		if (swat) {                                                              // Einsatzwagen: Gitter, Blaulicht, Streifen und Schriftzug
			boolean s = ((int) (e.tickCount + t) / 4 & 1) == 0 && an; k(p, c, l, SCHWARZ, -.8f, d, .75f, .8f, d + .05f, 1.1f); for (int j = -1; j < 2; j += 2) { boolean h = an && s == j > 0; k(p, c, h ? VOLL : l, h ? 0x4A90FF : 0x1A3A8A, j < 0 ? -.78f : .3f, d + .05f, .78f, j < 0 ? -.3f : .78f, d + .2f, 1.07f); k(p, c, h ? VOLL : l, h ? 0x4A90FF : 0x1A3A8A, j * .75f - .12f, .72f, z + .02f, j * .75f + .12f, .8f, z + .06f); k(p, c, l, 0xE8ECEF, j * x - .016f, u + .4f, -z + .1f, j * x + .016f, u + .47f, z - .5f); k(p, c, l, SCHWARZ, j * x - (j < 0 ? .22f : 0), u - .06f, -1.2f, j * x + (j < 0 ? 0 : .22f), u + .02f, 1.2f); for (int i = 0; i < 2; i++) k(p, c, l, 0x14171B, j * x - .02f, 1.75f, -1.9f + i * 1.2f, j * x + .02f, 2.05f, -1.2f + i * 1.2f); }
			k(p, c, l, 0x14171B, -.95f, .5f, z + .08f, .95f, .62f, z + .2f); for (int j = -1; j < 2; j++) k(p, c, l, 0x14171B, j * .7f - .04f, .5f, z + .1f, j * .7f + .04f, 1.15f, z + .17f); k(p, c, l, 0x3A4048, -.7f, d, -1.9f, .7f, d + .08f, .3f);
			net.minecraft.client.gui.Font f_ = net.minecraft.client.Minecraft.getInstance().font; for (int j = 0; j < 3; j++) { p.pushPose(); if (j < 2) { p.translate((j == 0 ? 1 : -1) * (x + .03f), 1.62f, -.95f); p.mulPose(Axis.YP.rotationDegrees(j == 0 ? 90 : -90)); } else { p.translate(0, 1.85f, -z - .03f); p.mulPose(Axis.YP.rotationDegrees(180)); } float gr = j < 2 ? .058f : .045f; p.scale(gr, -gr, gr); f_.drawInBatch("SWAT", -f_.width("SWAT") / 2f, -4, 0xFFFFFFFF, false, p.last().pose(), b, net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, 0, l); p.popPose(); } c = b.getBuffer(RenderType.entityCutoutNoCull(LACK));
		}
		VertexConsumer q = b.getBuffer(RenderType.entityTranslucent(LACK)); int gl = 0x9A000000 | SCHEIBE; float o = d - .06f;
		viereck(p, q, l, gl, v(-x + .08f, g, vorn - .01f), v(x - .08f, g, vorn - .01f), v(x - ss - .04f, o, vorn - sv), v(-x + ss + .04f, o, vorn - sv)); if (!bus) viereck(p, q, l, gl, v(x - .08f, g, hinten + .01f), v(-x + .08f, g, hinten + .01f), v(-x + ss + .04f, o, hinten + sh), v(x - ss - .04f, o, hinten + sh));
		for (int i = -1; i < 2; i += 2) viereck(p, q, l, gl, v(i * (x - .02f), g, bus ? .55f : hinten + .05f), v(i * (x - .02f), g, vorn - .04f), v(i * (x - ss), o, vorn - sv), v(i * (x - ss), o, bus ? .55f : hinten + sh));
	}
	private void raeder(Fahrzeug e, PoseStack p, VertexConsumer c, int l, float dreh, float lenk) {
		float[] m = masse(e.art()); for (int i = -1; i < 2; i += 2) for (int j = -1; j < 2; j += 2) { p.pushPose(); p.translate(i * (m[0] - .1f), m[2], j * m[1] * .62f); if (j > 0) p.mulPose(Axis.YP.rotationDegrees(-lenk)); p.mulPose(Axis.XP.rotation(dreh)); rad(p, c, l, m[2], .26f); p.popPose(); }
	}
	private void motorrad(Fahrzeug e, PoseStack p, VertexConsumer c, int l, float dreh, float lenk, boolean an) {
		int f = e.farbe(), dunkel = misch(f, 0, .3f);
		p.pushPose(); p.translate(0, .36f, -.78f); p.mulPose(Axis.XP.rotation(dreh)); rad(p, c, l, .36f, .2f); p.popPose();
		k(p, c, l, GRAU, -.18f, .28f, -.4f, .18f, .62f, .3f); k(p, c, l, 0x3A4048, -.22f, .34f, -.2f, .22f, .5f, .12f); k(p, c, l, f, -.17f, .62f, -.15f, .17f, .9f, .42f); k(p, c, l, dunkel, -.19f, .6f, -.12f, .19f, .7f, .36f); k(p, c, l, SCHWARZ, -.16f, .72f, -.85f, .16f, .84f, -.15f); s(p, c, l, f, -.12f, .7f, -1.15f, .12f, .92f, -.8f, 0, 0, 0, .1f, f); k(p, c, an ? VOLL : l, 0xD02818, -.1f, .76f, -1.18f, .1f, .84f, -1.14f);
		for (int i = -1; i < 2; i += 2) { balken(p, c, l, GRAU, i * .13f, .36f, -.78f, i * .13f, .55f, -.1f, .04f); k(p, c, l, CHROM, i * .22f - .05f, .3f, -1.05f, i * .22f + .05f, .4f, -.1f); }
		p.pushPose(); p.translate(0, 0, .55f); p.mulPose(Axis.YP.rotationDegrees(-lenk)); p.translate(0, 0, -.55f); for (int i = -1; i < 2; i += 2) balken(p, c, l, CHROM, i * .13f, .36f, .82f, i * .13f, 1.02f, .45f, .035f);
		k(p, c, l, SCHWARZ, -.42f, 1.02f, .36f, .42f, 1.07f, .42f); k(p, c, l, dunkel, -.14f, .7f, .55f, .14f, 1f, .72f); k(p, c, an ? VOLL : l, an ? 0xFFF4D0 : 0xD8DCDC, -.1f, .76f, .71f, .1f, .94f, .75f); s(p, c, l, SCHEIBE, -.13f, 1f, .5f, .13f, 1.28f, .66f, .02f, 0, .12f, 0, SCHEIBE); k(p, c, l, f, -.12f, .72f, .6f, .12f, .77f, 1.1f);
		p.translate(0, .36f, .82f); p.mulPose(Axis.XP.rotation(dreh)); rad(p, c, l, .36f, .16f); p.popPose();
	}
	/** Rad um die Querachse. */
	private static void rad(PoseStack p, VertexConsumer c, int l, float r, float b) {
		int n = 12; for (int i = 0; i < n; i++) {
			float a = i * Mth.TWO_PI / n, e = (i + 1) * Mth.TWO_PI / n, y = Mth.cos(a) * r, z = Mth.sin(a) * r, y2 = Mth.cos(e) * r, z2 = Mth.sin(e) * r, h = b / 2; viereck(p, c, l, 0xFF000000 | (i % 2 == 0 ? 0x1A1C1F : 0x24272B), v(-h, y, z), v(h, y, z), v(h, y2, z2), v(-h, y2, z2));
			for (int s = -1; s < 2; s += 2) { viereck(p, c, l, 0xFF17191C, v(s * h, y, z), v(s * h, y2, z2), v(s * h, y2 * .66f, z2 * .66f), v(s * h, y * .66f, z * .66f)); viereck(p, c, l, 0xFF000000 | (i % 3 == 0 ? 0x4A5058 : CHROM), v(s * (h - .02f), y * .66f, z * .66f), v(s * (h - .02f), y2 * .66f, z2 * .66f), v(s * (h + .01f), y2 * .12f, z2 * .12f), v(s * (h + .01f), y * .12f, z * .12f)); }
		}
	}
	private static void ring(PoseStack p, VertexConsumer c, int l, float x, float y, float z, float r) { for (int i = 0; i < 10; i++) { float a = i * .628f, e = a + .628f; viereck(p, c, l, 0xFF101215, v(x + Mth.cos(a) * r, y + Mth.sin(a) * r, z + Mth.sin(a) * .08f), v(x + Mth.cos(e) * r, y + Mth.sin(e) * r, z + Mth.sin(e) * .08f), v(x + Mth.cos(e) * r * .78f, y + Mth.sin(e) * r * .78f, z + Mth.sin(e) * .06f), v(x + Mth.cos(a) * r * .78f, y + Mth.sin(a) * r * .78f, z + Mth.sin(a) * .06f)); } }
	private static void balken(PoseStack p, VertexConsumer c, int l, int f, float x0, float y0, float z0, float x1, float y1, float z1, float d) {
		Vector3f[] a = { v(x0 - d, y0, z0 - d), v(x0 + d, y0, z0 - d), v(x0 + d, y0, z0 + d), v(x0 - d, y0, z0 + d) }, b = { v(x1 - d, y1, z1 - d), v(x1 + d, y1, z1 - d), v(x1 + d, y1, z1 + d), v(x1 - d, y1, z1 + d) }; for (int i = 0; i < 4; i++) viereck(p, c, l, 0xFF000000 | f, a[i], a[(i + 1) % 4], b[(i + 1) % 4], b[i]);
	}
	static void k(PoseStack p, VertexConsumer c, int l, int f, float x0, float y0, float z0, float x1, float y1, float z1) { s(p, c, l, f, x0, y0, z0, x1, y1, z1, 0, 0, 0, 0, f); }
	/** Kasten, dessen Oberseite seitlich (sx) und vorn abfällt (vorn um vy tiefer, um vz kürzer); oben = Farbe der Oberseite. */
	private static void s(PoseStack p, VertexConsumer c, int l, int f, float x0, float y0, float z0, float x1, float y1, float z1, float sx, float hy, float vz, float vy, int oben) {
		Vector3f a = v(x0, y0, z0), b = v(x1, y0, z0), d = v(x1, y0, z1), e = v(x0, y0, z1), A = v(x0 + sx, y1 - hy, z0), B = v(x1 - sx, y1 - hy, z0), D = v(x1 - sx, y1 - vy, z1 - vz * .2f), E = v(x0 + sx, y1 - vy, z1 - vz * .2f); int F = 0xFF000000 | f, O = 0xFF000000 | oben;
		viereck(p, c, l, F, b, a, A, B); viereck(p, c, l, F, e, d, D, E); viereck(p, c, l, F, a, e, E, A); viereck(p, c, l, F, d, b, B, D); viereck(p, c, l, O, A, E, D, B); viereck(p, c, l, F, a, b, d, e);
	}
	static Vector3f v(float x, float y, float z) { return new Vector3f(x, y, z); }
	static void viereck(PoseStack p, VertexConsumer c, int l, int f, Vector3f a, Vector3f b, Vector3f d, Vector3f e) {
		Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a)); if (n.lengthSquared() < 1e-9f) n = new Vector3f(e).sub(a).cross(new Vector3f(d).sub(a)); n.normalize(); var q = p.last(); Vector3f[] w = { a, b, d, e };
		for (int i = 0; i < 4; i++) c.addVertex(q, w[i].x, w[i].y, w[i].z).setColor(f).setUv(i == 0 || i == 3 ? 0.02f : 0.98f, i < 2 ? 0.98f : 0.02f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(q, n.x, n.y, n.z);
	}
	private static int misch(int a, int b, float t) { return Stil.Knopf.misch(a, b, t); }
}
