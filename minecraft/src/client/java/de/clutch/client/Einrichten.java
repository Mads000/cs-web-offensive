package de.clutch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Netz;
import de.clutch.Stadt;
import de.clutch.Waffe;
import de.clutch.Wohnung;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Möbel in der eigenen Wohnung stellen: Vorschau an der Stelle, auf die man schaut. Dazu Waffenwand und Pokale. */
final class Einrichten {
	/** Nummer im Katalog, -2 = abbauen, -1 = aus. */
	private static int was = -1, dreh; static void an(int nr) { was = nr; dreh = 0; }
	static boolean laeuft() { return was != -1; }
	static int wohnung() { var p = Minecraft.getInstance().player; return p == null ? -1 : Wohnung.in(p.getX(), p.getY(), p.getZ()); }

	private static BlockPos ort(Minecraft mc) { return mc.hitResult instanceof BlockHitResult q && q.getType() == HitResult.Type.BLOCK ? was == -2 ? q.getBlockPos() : q.getBlockPos().relative(q.getDirection()) : null; }
	private static Direction richtung(Minecraft mc) { Direction d = mc.hitResult instanceof BlockHitResult q && q.getDirection().getAxis().isHorizontal() ? q.getDirection() : mc.player.getDirection().getOpposite(); for (int i = 0; i < dreh; i++) d = d.getClockWise(); return d; }
	/** Tasten beim Einrichten; true, solange dieser Modus läuft. */
	static boolean tasten(Minecraft mc) {
		if (!laeuft()) return false; int nr = wohnung(); if (!Wohnung.eigen(ClutchClient.profil.mehr(), nr)) { was = -1; return false; }
		while (mc.options.keyUse.consumeClick()) dreh = dreh + 1 & 3; boolean e = false; while (mc.options.keyInventory.consumeClick()) e = true; while (mc.options.keyDrop.consumeClick()) was = -1; while (mc.options.keySwapOffhand.consumeClick()) { }
		if (e) { was = -1; mc.setScreen(new Wohnungsmenue(nr)); } return true;
	}
	static void klick(Minecraft mc) { BlockPos o = ort(mc); if (o == null) return; ClutchClient.senden(Netz.KAUFEN, Wohnung.packen(o), was == -2 ? Wohnung.ABBAUEN : (was << 2 | richtung(mc).get2DDataValue()) << 3 | Wohnung.STELLEN); }
	static net.minecraft.network.chat.Component hinweis() { return was == -2 ? Stil.t("wohnung.hilfe.weg") : Stil.t("wohnung.hilfe", Wohnung.KATALOG.get(was).preis()); }

	static void malen(WorldRenderContext c) {
		Minecraft mc = Minecraft.getInstance(); if (mc.player == null || c.consumers() == null || !ClutchClient.stadt()) return; Vec3 k = c.camera().getPosition(); PoseStack p = c.matrixStack(); var b = c.consumers();
		if (laeuft() && mc.screen == null && ort(mc) != null) {
			BlockPos o = ort(mc); int nr = wohnung();
			if (was == -2) kasten(p, b, k, o, 1, 0.45f, 0.2f);
			else { Direction d = richtung(mc); for (Wohnung.Zelle z : Wohnung.KATALOG.get(was).zellen()) {
				BlockPos q = Wohnung.zelle(o, z, d); boolean frei = mc.level.isEmptyBlock(q) && Wohnung.in(q.getX() + 0.5, q.getY() + 0.1, q.getZ() + 0.5) == nr; p.pushPose(); p.translate(q.getX() - k.x, q.getY() - k.y, q.getZ() - k.z); mc.getBlockRenderer().renderSingleBlock(Wohnung.zustand(z.block(), d), p, b, 0xF000F0, OverlayTexture.NO_OVERLAY); p.popPose();
				kasten(p, b, k, q, frei ? 0.3f : 1, frei ? 1 : 0.25f, 0.3f);
			} }
		}
		int[] h = Stadt.A.station().kammer(); if (mc.player.distanceToSqr(h[0], h[1] + Stadt.Y0, h[2]) < 40 * 40) { java.util.List<int[]> l = new java.util.ArrayList<>(); for (int n = 0; n < 9; n++) l.add(new int[] { h[0] - 2 + n % 3 * 3, h[1] + 3 - n / 3, h[2] - 3, 0 }); waffen(mc, p, b, k, l); }
		for (int i = 0; i < Stadt.A.wohnungen().size(); i++) {
			var w = Stadt.A.wohnungen().get(i); if (!Wohnung.eigen(ClutchClient.profil.mehr(), i) || mc.player.distanceToSqr(w.tisch()[0], w.tisch()[1] + Stadt.Y0, w.tisch()[2]) > 40 * 40) continue;
			waffen(mc, p, b, k, w.wand());
			int[] m = ClutchClient.profil.mehr(); boolean[] hat = { m[Netz.GEFASST] >= 10, java.util.Arrays.stream(ClutchClient.profil.best()).allMatch(x -> x > 0), Integer.bitCount(m[Netz.VIERTEL]) == Stadt.A.viertel().size() };
			for (int n = 0; n < 3 && n < w.pokale().size(); n++) if (hat[n]) { int[] o = w.pokale().get(n); p.pushPose(); p.translate(o[0] - k.x, o[1] + Stadt.Y0 - k.y, o[2] - k.z); mc.getBlockRenderer().renderSingleBlock(Wohnung.zustand("pokal", Direction.SOUTH), p, b, licht(mc, o), OverlayTexture.NO_OVERLAY); p.popPose(); }
		}
	}
	/** Eigene Waffen an einer Wand. */
	private static void waffen(Minecraft mc, PoseStack p, net.minecraft.client.renderer.MultiBufferSource b, Vec3 k, java.util.List<int[]> wand) {
		for (int n = 0; n < wand.size() && n < Clutch.AUSWAHL.size() + Clutch.ZWEIT.size(); n++) {
			int[] o = wand.get(n); int a = Clutch.AUSWAHL.size(); Waffe wa = n < a ? Clutch.AUSWAHL.get(n) : Clutch.ZWEIT.get(n - a); ItemStack s = new ItemStack(wa); s.set(Clutch.LACK, ClutchClient.profil.lack()[n]); s.set(Clutch.AUFSATZ, ClutchClient.profil.aufsatz()[n] & ~64);
			p.pushPose(); p.translate(o[0] + 0.5 - k.x, o[1] + Stadt.Y0 + 0.5 - k.y, o[2] + 0.5 - k.z); p.mulPose(Axis.YP.rotationDegrees(-o[3])); p.translate(0, 0, -0.38); p.mulPose(Axis.YP.rotationDegrees(90)); float gr = n < a ? 0.68f : 0.8f; p.scale(gr, gr, gr); p.translate(-0.5, -0.5, -0.5); Hand.ganz(s, p, b, licht(mc, o)); p.popPose();
		}
	}
	private static int licht(Minecraft mc, int[] o) { return LevelRenderer.getLightColor(mc.level, new BlockPos(o[0], o[1] + Stadt.Y0, o[2])); }
	private static void kasten(PoseStack p, net.minecraft.client.renderer.MultiBufferSource b, Vec3 k, BlockPos o, float r, float g, float bl) { LevelRenderer.renderLineBox(p, b.getBuffer(RenderType.lines()), new AABB(o).inflate(0.01).move(-k.x, -k.y, -k.z), r, g, bl, 1); }
	private Einrichten() { }
}
