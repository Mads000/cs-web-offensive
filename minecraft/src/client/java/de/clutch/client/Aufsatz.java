package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.clutch.Clutch;
import de.clutch.Waffe;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/** Visiere, Lampe, Laser, Schalldämpfer und Mündungsbremse, gebaut aus denselben Quadern wie die Waffen. Maße in Modellpunkten. */
final class Aufsatz {
	/** oben, mitte = Schiene für das Visier; x, y, z = Platz vorn für Lampe oder Laser; lauf, hoehe = Mündung. */
	private record Sitz(float oben, float mitte, float x, float y, float z, float hoehe, float lauf) { }
	private static final Map<Item, Sitz> SITZ = Map.of(
		Clutch.RAPTOR, new Sitz(9.58f, 6.6f, 6.65f, 8.3f, -1.2f, 8.35f, -9.4f), Clutch.PHANTOM, new Sitz(9.48f, 6.6f, 6.65f, 8.1f, 2, 8.2f, -7.6f), Clutch.BREACHER, new Sitz(9.3f, 7, 7.15f, 8.1f, -5.6f, 8.7f, -9.4f),
		Clutch.REAPER, new Sitz(9.4f, 7.4f, 6.6f, 7.8f, -.6f, 8.25f, -9.6f), Clutch.LONGBOW, new Sitz(0, 0, 6.75f, 7.3f, -2.6f, 8.6f, -15.2f), Clutch.TITAN, new Sitz(0, 0, 6.6f, 7.4f, -3.2f, 8.6f, -17),
		Clutch.WHISPER, new Sitz(9.2f, 7.4f, 8, 5.95f, 3.6f, 8.3f, -4.6f), Clutch.STRIKER, new Sitz(9.1f, 7.2f, 8, 6.05f, 3.6f, 8.1f, 1.6f), Clutch.GOLIATH, new Sitz(10.3f, 7.4f, 8, 6.1f, 2.4f, 8.7f, -1.3f));
	private static final float[] S = { 0, 0 }, G = { 0.25f, 0 }, H = { 0.5f, 0 }, K = { 0.75f, 0 }, O = { 0.25f, 0.25f }, L = { 0.75f, 0.25f };

	/** Höhe der Visierlinie, wenn ein Visier angebaut ist, sonst die der Waffe. */
	static float visier(ItemStack s, float normal) { int v = Waffe.visier(s); Sitz q = SITZ.get(s.getItem()); return v == 0 || q.oben == 0 ? normal : q.oben + (Clutch.ZWEIT.contains(s.getItem()) ? 0.95f : v == 1 ? 1.25f : v == 2 ? 1.4f : 1.45f); }
	static float lauf(ItemStack s, float normal) { return Waffe.muendung(s) == 1 ? normal - 4.6f : Waffe.muendung(s) == 2 ? normal - 1 : normal; }

	private static void k(PoseStack p, VertexConsumer c, float[] f, double x0, double y0, double z0, double x1, double y1, double z1, int licht) { Hand.kasten(p, c, f, (float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1, licht); }
	/** schlitten = wie weit das Visier einer Pistole mit dem Schlitten zurückläuft. */
	static void malen(ItemStack s, PoseStack p, VertexConsumer c, int licht, float schlitten) {
		Sitz q = SITZ.get(s.getItem()); if (q == null) return; int v = Waffe.visier(s), n = Waffe.vorn(s), m = Waffe.muendung(s); boolean kurz = Clutch.ZWEIT.contains(s.getItem());
		if (v > 0 && q.oben > 0) {
			double y = q.oben, z = q.mitte;
			if (kurz) { z += schlitten; k(p, c, K, 7.35, y, z - .9, 8.65, y + .35, z + 1.1, licht); k(p, c, K, 7.35, y + .35, z - .8, 7.55, y + 1.6, z - .2, licht); k(p, c, K, 8.45, y + .35, z - .8, 8.65, y + 1.6, z - .2, licht); k(p, c, K, 7.35, y + 1.55, z - .8, 8.65, y + 1.75, z - .2, licht); }
			else if (v == 1) {
				k(p, c, G, 7.3, y, z - 1.1, 8.7, y + .3, z + 1.1, licht); k(p, c, K, 7.6, y + .3, z - .8, 8.4, y + .6, z + .8, licht);
				k(p, c, K, 7.05, y + .5, z - 1.3, 8.95, y + .7, z + 1.3, licht); k(p, c, K, 7.05, y + 1.85, z - 1.3, 8.95, y + 2.05, z + 1.3, licht); k(p, c, K, 7.05, y + .7, z - 1.3, 7.27, y + 1.85, z + 1.3, licht); k(p, c, K, 8.73, y + .7, z - 1.3, 8.95, y + 1.85, z + 1.3, licht); k(p, c, H, 8.95, y + 1, z - .4, 9.25, y + 1.5, z + .3, licht);
			} else if (v == 2) {
				k(p, c, G, 7, y, z - 1.6, 9, y + .55, z + 1.7, licht); k(p, c, O, 6.95, y + .15, z + .4, 7, y + .4, z + 1.2, licht);
				k(p, c, K, 6.85, y + .55, z - 1.5, 7.1, y + 2.3, z - .1, licht); k(p, c, K, 8.9, y + .55, z - 1.5, 9.15, y + 2.3, z - .1, licht); k(p, c, K, 6.85, y + 2.3, z - 1.5, 9.15, y + 2.52, z - .1, licht);
			} else {
				k(p, c, G, 7.5, y, z - 1.4, 8.5, y + .6, z - .8, licht); k(p, c, G, 7.5, y, z + .8, 8.5, y + .6, z + 1.4, licht); k(p, c, K, 7.3, y + .55, z - 2.2, 8.7, y + 2.1, z + 2.2, licht); k(p, c, K, 7.1, y + .4, z - 4, 8.9, y + 2.3, z - 2.2, licht); k(p, c, K, 7.15, y + .45, z + 2.2, 8.85, y + 2.25, z + 3.2, licht);
				k(p, c, L, 7.3, y + .6, z - 4.08, 8.7, y + 2.1, z - 4, licht); k(p, c, L, 7.35, y + .65, z + 3.2, 8.65, y + 2.05, z + 3.26, licht); k(p, c, H, 7.65, y + 2.1, z - .4, 8.35, y + 2.6, z + .4, licht); k(p, c, H, 8.7, y + 1, z - .4, 9.2, y + 1.6, z + .4, licht);
			}
		}
		if (n > 0) {
			double x = q.x, y = q.y, z = q.z; if (!kurz) k(p, c, G, x + .3, y - .3, z - .6, x + .9, y + .3, z + .6, licht);
			if (n == 1) { boolean an = Waffe.lampe(s); k(p, c, K, x - .42, y - .42, z - 1.2, x + .42, y + .42, z + 1.6, licht); k(p, c, S, x - .58, y - .58, z - 2.3, x + .58, y + .58, z - 1.2, licht); k(p, c, H, x - .6, y - .6, z - 1.5, x + .6, y + .6, z - 1.35, licht); k(p, c, an ? H : L, x - .46, y - .46, z - 2.36, x + .46, y + .46, z - 2.3, an ? LightTexture.FULL_BRIGHT : licht); }
			else { boolean an = Waffe.laser(s); k(p, c, K, x - .5, y - .42, z - 1.4, x + .5, y + .42, z + 1.2, licht); k(p, c, G, x - .52, y + .1, z - .8, x + .52, y + .25, z + .6, licht); k(p, c, O, x - .2, y - .2, z - 1.46, x + .2, y + .2, z - 1.4, an ? LightTexture.FULL_BRIGHT : licht); }
		}
		if (m == 1) { double y = q.hoehe, z = q.lauf; k(p, c, K, 7.2, y - .8, z - 4.4, 8.8, y + .8, z + .9, licht); k(p, c, S, 7.12, y - .88, z - 4.7, 8.88, y + .88, z - 4.2, licht); k(p, c, S, 7.12, y - .88, z + .3, 8.88, y + .88, z + .9, licht); k(p, c, G, 7.12, y - .1, z - 3.6, 8.88, y + .1, z - .4, licht); }
		else if (m == 2) { double y = q.hoehe, z = q.lauf; k(p, c, H, 7.3, y - .7, z - 1.3, 8.7, y + .7, z + .8, licht); k(p, c, K, 7.25, y - .4, z - .9, 8.75, y + .4, z - .55, licht); k(p, c, K, 7.25, y - .4, z - .15, 8.75, y + .4, z + .2, licht); }
	}
	/** Strahl des Lasers, vorn auslaufend. */
	static void strahl(ItemStack s, PoseStack p, MultiBufferSource b) {
		if (!Waffe.laser(s)) return; Sitz q = SITZ.get(s.getItem()); VertexConsumer c = b.getBuffer(RenderType.lightning()); var e = p.last(); float z0 = q.z - 1.5f, z1 = z0 - 60, d = 0.07f;
		for (int i = 0; i < 2; i++) { float dx = i == 0 ? d : 0, dy = i == 0 ? 0 : d; for (int k = 0; k < 2; k++) { float v = k == 0 ? 1 : -1; c.addVertex(e, q.x - dx * v, q.y - dy * v, z0).setColor(1, .1f, .1f, .55f); c.addVertex(e, q.x + dx * v, q.y + dy * v, z0).setColor(1, .1f, .1f, .55f); c.addVertex(e, q.x + dx * v, q.y + dy * v, z1).setColor(1, .1f, .1f, 0); c.addVertex(e, q.x - dx * v, q.y - dy * v, z1).setColor(1, .1f, .1f, 0); } }
	}
	private Aufsatz() { }
}
