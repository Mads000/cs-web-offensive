package de.clutch.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.clutch.Clutch;
import de.clutch.Granate;
import de.clutch.Messer;
import de.clutch.Netz;
import de.clutch.Waffe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Waffe, Granate und beide Arme aus der Ich-Sicht: Ziehen, Zielen, Rückstoß, Nachladen, Werfen. Maße der Modelle stehen in assets/clutch/waffen.json. */
public final class Hand {
	record Teil(String teil, float[] feld, float[] von, float[] bis) { }
	/** Griffpunkte in Modellpunkten: visier = Höhe der Visierlinie, linke = linke Hand vorn, magazin = Mitte des Magazins, verschluss = Hebel zum Durchladen, weg = wie weit er läuft. */
	private record Mass(float visier, Vector3f linke, Vector3f magazin, Vector3f verschluss, float weg, float muendung, float lauf) { }
	private static final Map<String, List<Teil>> TEILE = lesen();
	private static final Map<Item, Mass> MASSE = Map.of(
		Clutch.RAPTOR, new Mass(11.15f, v(8, 7, -.6f), v(8, 4.2f, 6), v(8, 9, 12.4f), 2.2f, 8.35f, -9.4f), Clutch.PHANTOM, new Mass(10.5f, v(8, 7.1f, 2), v(8, 4, 5.2f), v(6.6f, 8.6f, 2.7f), 1.6f, 8.2f, -7.6f),
		Clutch.BREACHER, new Mass(9.7f, v(8, 6.5f, -1.6f), v(8, 6.8f, 6.6f), v(8, 6.5f, -1.6f), 2.6f, 8.7f, -9.4f), Clutch.REAPER, new Mass(10.3f, v(8, 7, .4f), v(8, 4.4f, 5.4f), v(9.6f, 8.3f, 5.7f), 2.4f, 8.25f, -9.6f),
		Clutch.LONGBOW, new Mass(10.85f, v(8, 6.6f, -.6f), v(8, 5, 6.3f), v(10.3f, 8.2f, 11.4f), 2.6f, 8.6f, -15.2f), Clutch.TITAN, new Mass(11.2f, v(8, 6.6f, -2), v(8, 4.8f, 5.9f), v(10.6f, 8.4f, 12), 2.8f, 8.6f, -17),
		Clutch.WHISPER, new Mass(9.75f, v(7.4f, 4.6f, 8.2f), v(8, 3.4f, 9), v(8, 8.6f, 9), 1.9f, 8.3f, -4.6f), Clutch.STRIKER, new Mass(9.65f, v(7.4f, 4.6f, 8.2f), v(8, 3.4f, 9), v(8, 8.4f, 9), 1.9f, 8.1f, 1.6f), Clutch.GOLIATH, new Mass(10.9f, v(7.4f, 4.4f, 8.4f), v(8, 3, 9.3f), v(8, 9, 9), 2.4f, 8.7f, -1.3f));
	private static final ResourceLocation[] FARBEN = new ResourceLocation[Clutch.LACKE];
	static { for (int i = 0; i < FARBEN.length; i++) FARBEN[i] = Clutch.id("textures/item/waffen" + (i == 0 ? "" : "_" + i) + ".png"); }

	private static float zeit() { Minecraft mc = Minecraft.getInstance(); return mc.level == null ? 0 : mc.level.getGameTime() % 1000000 + mc.getTimer().getGameTimeDeltaPartialTick(false); }
	private static Vector3f v(float x, float y, float z) { return new Vector3f(x, y, z); }

	private static Item inHand; private static float gezogen, schuss = -999, ziel, rennt, vorige; private static int gefehlt; private static boolean lud;
	private static float wurfAb = -999; private static boolean geworfen, gestiftet; private static int vorher, klick;
	private record Huelse(float ab, float x, float y) { }
	private static final List<Huelse> huelsen = new ArrayList<>();

	/** Wie weit angelegt ist, 0 bis 1. */
	static float ziel() { return ziel; }
	static boolean fernrohr(ItemStack s) { return s.is(Clutch.LONGBOW) || s.is(Clutch.TITAN) || Waffe.visier(s) == 3 && s.getItem() instanceof Waffe; }
	static void geschossen(Waffe w) { schuss = zeit(); if (!hebel(w)) huelsen.add(new Huelse(schuss, (float) Math.random(), (float) Math.random())); if (huelsen.size() > 12) huelsen.remove(0); }
	private static boolean hebel(Waffe w) { return w == Clutch.LONGBOW || w == Clutch.TITAN || w == Clutch.BREACHER; }
	/** Klick mit einer Granate in der Hand: ausholen; losgelassen wird in {@link #takt}. */
	static void werfen(LocalPlayer p, Granate g) { if (wirft() || p.getCooldowns().isOnCooldown(g) || zeit() - gezogen < 5) return; wurfAb = zeit(); geworfen = gestiftet = false; }
	static boolean wirft() { float t = zeit() - wurfAb; return t >= 0 && t < Granate.DAUER; }
	static void takt(LocalPlayer p) {
		int s = p.getInventory().selected; if (p.getMainHandItem().getItem() instanceof Messer && inHand instanceof Messer) { int a = (int) (zeit() - gezogen); if (a != klick && (a == 5 || a == 10 || a == 15)) p.playSound(Clutch.TON_KLAPPE, 0.35f, 0.9f + a * 0.02f); klick = a; } if (s < 3 && !wirft()) vorher = s;
		float t = zeit() - wurfAb; if (t < 0 || t > 200) { wurfAb = -999; return; }
		if (!(p.getMainHandItem().getItem() instanceof Granate) && !geworfen) { wurfAb = -999; return; }
		if (!gestiftet && t >= 3) { gestiftet = true; p.playSound(Clutch.TON_STIFT, 0.5f, 1); }
		if (!geworfen && t >= Granate.AUSHOLEN) { geworfen = true; ClutchClient.senden(Netz.WURF, 0, 0); p.playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 0.4f, 0.8f); }
		if (t >= Granate.DAUER) { wurfAb = -999; if (s >= 3) p.getInventory().selected = vorher; }
	}

	private static Map<String, List<Teil>> lesen() {
		try (InputStreamReader r = new InputStreamReader(Hand.class.getResourceAsStream("/assets/clutch/waffen.json"), StandardCharsets.UTF_8)) { return new Gson().fromJson(r, new TypeToken<Map<String, List<Teil>>>() { }.getType()); }
		catch (IOException e) { throw new IllegalStateException("Waffenmodelle fehlen", e); }
	}
	/** Weicher Verlauf durch Stützpunkte t0, w0, t1, w1 ... */
	private static float kurve(float t, float... p) {
		if (t <= p[0]) return p[1];
		for (int i = 2; i < p.length; i += 2) if (t < p[i]) { float a = (t - p[i - 2]) / (p[i] - p[i - 2]); return Mth.lerp(a * a * (3 - 2 * a), p[i - 1], p[i + 1]); }
		return p[p.length - 1];
	}

	/** Zeichnet die Hand. Gibt false zurück, wenn Minecraft das selbst machen soll. */
	public static boolean malen(AbstractClientPlayer p, float t, ItemStack st, boolean rechts, PoseStack pose, MultiBufferSource b, int licht) {
		Item it = p.getMainHandItem().getItem(); boolean waffe = it instanceof Waffe, granate = it instanceof Granate, messer = it instanceof Messer || sticht(); if (!waffe && !granate && !messer) { inHand = null; return false; } if (!rechts) return true;
		float jetzt = zeit(), dt = Mth.clamp(jetzt - vorige, 0, 3); vorige = jetzt;
		if (it != inHand) { inHand = it; gezogen = jetzt; ziel = rennt = 0; schuss = -999; huelsen.clear(); }
		boolean laedt = st.has(Clutch.LAEDT); ziel = Mth.clamp(ziel + (ClutchClient.zielt() && !laedt ? dt : -dt) / 4.5f, 0, 1); rennt = Mth.clamp(rennt + (p.isSprinting() && !laedt && !ClutchClient.zielt() && jetzt - schuss > 8 && p.getDeltaMovement().horizontalDistance() > 0.05 ? dt : -dt) / 5, 0, 1);
		pose.pushPose(); if (messer) messer(p, pose, b, licht, jetzt); else if (waffe) waffe(p, t, st, (Waffe) it, pose, b, licht, jetzt, laedt); else granate(p, st, (Granate) it, pose, b, licht, jetzt); pose.popPose(); return true;
	}

	private static void waffe(AbstractClientPlayer p, float t, ItemStack st, Waffe w, PoseStack pose, MultiBufferSource b, int licht, float jetzt, boolean laedt) {
		Mass m = MASSE.get(w); boolean kurz = Clutch.ZWEIT.contains(w), einzeln = w.einzeln(); float g = kurz ? 0.075f : 0.066f, a = ziel * ziel * (3 - 2 * ziel), r = rennt * rennt * (3 - 2 * rennt);
		float seit = jetzt - schuss, stoss = seit < 0 || seit > 12 ? 0 : seit < 1 ? seit : (float) Math.exp(-(seit - 1) * 0.55f), zug = kurve(jetzt - gezogen, 0, 1, 8, 0);
		if (laedt && !lud) gefehlt = Math.max(1, Waffe.fehlt(st)); lud = laedt; float f = laedt ? 1 - p.getCooldowns().getCooldownPercent(w, t) : -1;
		float atem = Mth.sin(jetzt * 0.07f) * 0.004f * (1 - a * 0.8f), kick = w.w.rueckstoss() * Waffe.ruhe(st) * (1 - a * 0.45f);

		// Lage der ganzen Waffe: aus der Hüfte, angelegt, beim Rennen, beim Nachladen
		float x = Mth.lerp(a, kurz ? 0.3f : 0.34f, 0), y = Mth.lerp(a, kurz ? -0.34f : -0.4f, -(Aufsatz.visier(st, m.visier) - 6.5f) * g), z = Mth.lerp(a, kurz ? -0.72f : -0.6f, kurz ? -0.66f : -0.5f), neig = 0, dreh = Mth.lerp(a, 3, 0), roll = 0;
		x -= r * 0.1f; y -= r * 0.06f; dreh += r * 42; neig -= r * 16; roll += r * 8;
		y -= zug * 0.55f; neig -= zug * 45; roll += zug * 18; dreh += zug * 20;
		if (f >= 0 && !einzeln) { float k = kurve(f, 0, 0, .13f, 1, .86f, 1, 1, 0), s = kurve(f, .5f, 0, .56f, 1, .66f, 0); x -= k * (kurz ? 0.14f : 0.2f); y += k * (kurz ? 0.2f : 0.24f) + s * 0.03f; z -= k * 0.12f; neig += k * (kurz ? 24 : 17) + s * 6; roll -= k * (kurz ? 14 : 26); dreh += k * 9; float h = kurve(f, .74f, 0, .8f, 1, .88f, 0); neig += h * 4; z += h * 0.03f; roll += h * 9; }
		if (f >= 0 && einzeln) { float k = kurve(f, 0, 0, .1f, 1, .93f, 1, 1, 0); x -= k * 0.2f; y += k * 0.2f; z -= k * 0.1f; neig += k * 16; roll -= k * 34; dreh += k * 12; }
		float he = hebel(w) && seit >= 0 && Waffe.magazin(st) > 0 ? seit / w.w.takt() : -1;       // Repetieren nach dem Schuss
		if (he >= 0 && he < 1) { float k = kurve(he, .2f, 0, .35f, 1, .8f, 1, 1, 0) * (1 - a * 0.7f); roll -= k * (w == Clutch.BREACHER ? 5 : 11); y -= k * 0.02f; neig += k * 4; }
		y += atem; pose.translate(x, y, z + stoss * 0.045f * Math.min(kick, 3)); pose.mulPose(new Quaternionf().rotationYXZ(dreh * Mth.DEG_TO_RAD, (neig + stoss * kick * (kurz ? 3.4f : 1.5f)) * Mth.DEG_TO_RAD, (roll + stoss * (w.w.rueckstoss() * ((int) schuss % 2 == 0 ? 0.6f : -0.6f))) * Mth.DEG_TO_RAD));
		pose.scale(g, g, g); pose.translate(-8, -6.5f, -9.5f);

		// Bewegliche Teile
		float mag = 0, magZ = 0, schlitten = 0; boolean magDa = true; Vector3f links = new Vector3f(m.linke), rechtsH = v(8, kurz ? 5 : 5.4f, kurz ? 9.2f : 11.2f);
		if (kurz) schlitten = seit >= 0 && seit < 3 ? kurve(seit, 0, 0, .7f, 1, 2.6f, 0) : 0; else if (!hebel(w)) schlitten = seit >= 0 && seit < 2 ? kurve(seit, 0, 0, .6f, .8f, 1.8f, 0) : 0;
		if (kurz && Waffe.magazin(st) == 0) schlitten = 1;
		if (f >= 0 && !einzeln) {
			mag = kurve(f, .17f, 0, .32f, -9, .36f, -9, .52f, 0); magDa = f < .31f || f > .37f; magZ = mag * 0.12f; Vector3f griff = new Vector3f(m.magazin).add(0, mag - 0.6f, magZ), unten = v(3, -7, 9);
			links = bahn(f, 0, m.linke, .13f, m.magazin, .17f, griff, .31f, griff, .345f, unten, .37f, griff, .53f, griff, .58f, kurz ? m.verschluss : v(8, 2, 6), .62f, kurz ? m.verschluss : griff, .74f, m.verschluss, .8f, new Vector3f(m.verschluss).add(0, 0, m.weg), .86f, new Vector3f(m.verschluss).add(0, 0, m.weg * .5f), 1, m.linke);
			if (kurz) schlitten = Waffe.magazin(st) == 0 ? kurve(f, .8f, 1, .84f, 0) : kurve(f, .74f, 0, .8f, 1, .84f, 0); else schlitten = kurve(f, .74f, 0, .8f, 1, .84f, 0);
		}
		Vector3f patrone = null;
		if (f >= 0 && einzeln) {
			float takte = f * w.ladezeit(gefehlt), i = (takte - 3) / 9; Vector3f holen = v(3, 0, 10), rein = v(8, 6.4f, 5.4f), an = v(8, 5.6f, 7.4f);
			if (i < 0) links = bahn(takte / 3, 0, m.linke, 1, holen); else if (i < gefehlt) { float q = i % 1; links = bahn(q, 0, holen, .45f, an, .75f, rein, 1, holen); if (q < .75f) patrone = links; }
			else { float q = Mth.clamp((i - gefehlt) * 9 / 11, 0, 1); schlitten = kurve(q, .3f, 0, .5f, 1, .75f, 0); links = bahn(q, 0, holen, .3f, m.linke, 1, m.linke).add(0, 0, schlitten * m.weg); }
		}
		if (he >= 0 && he < 1 && f < 0) {
			schlitten = kurve(he, .32f, 0, .5f, 1, .6f, 1, .76f, 0);
			if (w == Clutch.BREACHER) links.add(0, 0, schlitten * m.weg); else rechtsH = bahn(he, .08f, rechtsH, .3f, m.verschluss, .34f, m.verschluss, .5f, new Vector3f(m.verschluss).add(0, 1, m.weg), .6f, new Vector3f(m.verschluss).add(0, 1, m.weg), .76f, m.verschluss, .95f, rechtsH);
			if (schlitten > 0.9f && (huelsen.isEmpty() || huelsen.getLast().ab < schuss)) huelsen.add(new Huelse(jetzt, (float) Math.random(), (float) Math.random()));
		}

		boolean weg = fernrohr(st) && a > 0.85f;
		if (!weg) {
			VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(FARBEN[Mth.clamp(st.getOrDefault(Clutch.LACK, 0), 0, FARBEN.length - 1)]));
			for (Teil q : TEILE.get(BuiltInRegistries.ITEM.getKey(w).getPath())) {
				if (q.teil.equals("a") && Waffe.visier(st) > 0) continue; float dy = 0, dz = 0; if (q.teil.equals("m") && !einzeln) { if (!magDa) continue; dy = mag; dz = magZ; } else if (q.teil.equals("v") || q.teil.equals("p")) dz = schlitten * m.weg;
				kasten(pose, c, q.feld, q.von[0], q.von[1] + dy, q.von[2] + dz, q.bis[0], q.bis[1] + dy, q.bis[2] + dz, licht);
			}
			Aufsatz.malen(st, pose, c, licht, schlitten * m.weg); float[] gold = { 0, 0.5f };
			if (patrone != null) kasten(pose, c, gold, patrone.x - .3f, patrone.y + .6f, patrone.z - 1.4f, patrone.x + .5f, patrone.y + 1.4f, patrone.z + 1, licht);
			huelsen.removeIf(h -> jetzt - h.ab > 14 || jetzt < h.ab);
			for (Huelse h : huelsen) { float q = jetzt - h.ab, hx = 9 + q * (1.1f + h.x * .5f), hy = m.muendung + .4f + q * (1 + h.y * .5f) - q * q * .16f, hz = 7 + q * (.25f + h.x * .3f); pose.pushPose(); pose.translate(hx, hy, hz); pose.mulPose(new Quaternionf().rotationXYZ(q * .9f, q * 1.3f, 0)); kasten(pose, c, gold, -.2f, -.2f, -.6f, .2f, .2f, .6f, licht); pose.popPose(); }
			arm(p, pose, b, licht, true, rechtsH, kurz ? v(11.5f, -4, 19) : v(14, -3, 21), kurz ? 0.8f : 0.92f); arm(p, pose, b, licht, false, links, f < 0 ? kurz ? v(.5f, -5, 18) : v(-2, -7, 13) : new Vector3f(links).add(-8, -12, kurz ? 7 : 5), kurz ? 0.8f : 0.92f);
		}
		if (!weg && f < 0 && r < 0.3f) Aufsatz.strahl(st, pose, b);
		if (seit >= 0 && seit < 1.6f && Waffe.magazin(st) >= 0 && !weg) feuer(pose, b, m, Aufsatz.lauf(st, m.lauf), Waffe.laut(st) > 20 ? kurz ? 3.4f : 4.6f : 1.4f, 1 - seit / 1.6f);
	}

	private static float stich = -999;
	private static boolean sticht() { float t = zeit() - stich; return t >= 0 && t < 13; }
	/** Messerstich, auch als schneller Griff mit einer anderen Waffe in der Hand. */
	static void stechen(LocalPlayer p) { if (p.getCooldowns().isOnCooldown(Clutch.MESSER) || sticht()) return; stich = zeit(); ClutchClient.senden(Netz.MESSER, 0, 0); }
	/** Butterfly: klappt beim Ziehen wirbelnd auf; der bewegliche Griff dreht sich um den Zapfen. */
	private static void messer(AbstractClientPlayer p, PoseStack pose, MultiBufferSource b, int licht, float jetzt) {
		boolean nur = !(p.getMainHandItem().getItem() instanceof Messer); float auf = nur ? 99 : jetzt - gezogen, t = sticht() ? jetzt - stich : -1; float[] stahl = { 0.5f, 0 }, griff = { 0.25f, 0 }, gold = { 0.5f, 0.25f };
		for (Teil q : TEILE.get("messer")) { if (q.teil.equals("klinge")) stahl = q.feld; else if (q.teil.equals("griff")) griff = q.feld; else gold = q.feld; }
		float g = 0.075f, vor = t < 0 ? 0 : kurve(t, 0, 0, 2, -.35f, 4.5f, 1, 7, .85f, 13, 0), hoch = kurve(auf, 0, .5f, 5, 0) + (nur ? kurve(t, 0, .4f, 2, 0, 10, 0, 13, .5f) : 0), wirbel = kurve(auf, 2, 0, 16, 1), klappe = 180 * (1 - kurve(auf, 2, 0, 5, 1)) + 360 * kurve(auf, 5, 0, 10, 1) + 360 * kurve(auf, 10, 0, 15, 1);
		pose.translate(0.33f - vor * 0.3f, -0.27f - hoch + vor * 0.12f + Mth.sin(jetzt * 0.07f) * 0.004f, -0.62f - vor * 0.42f); pose.mulPose(new Quaternionf().rotationYXZ((18 + vor * 22) * Mth.DEG_TO_RAD, (28 - vor * 22) * Mth.DEG_TO_RAD, (-14 + vor * 50 + (wirbel < 1 ? Mth.sin(wirbel * 9.42f) * 38 : 0)) * Mth.DEG_TO_RAD)); pose.scale(g, g, g);
		VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(FARBEN[0]));
		kasten(pose, c, stahl, -.16f, -.55f, -6.4f, .16f, .75f, -.2f, licht); kasten(pose, c, stahl, -.1f, -.85f, -5.8f, .1f, -.55f, -.8f, licht); kasten(pose, c, stahl, -.14f, -.3f, -7.3f, .14f, .6f, -6.4f, licht); kasten(pose, c, gold, -.34f, -.3f, -.4f, .34f, .3f, .2f, licht);
		kasten(pose, c, griff, -.32f, -.85f, 0, .32f, -.05f, 6.2f, licht); kasten(pose, c, stahl, -.36f, -.7f, 1, .36f, -.2f, 1.5f, licht); kasten(pose, c, stahl, -.36f, -.7f, 4.6f, .36f, -.2f, 5.1f, licht);
		pose.pushPose(); pose.mulPose(Axis.XP.rotationDegrees(-klappe)); kasten(pose, c, griff, -.32f, .05f, 0, .32f, .85f, 6.2f, licht); kasten(pose, c, stahl, -.36f, .2f, 1, .36f, .7f, 1.5f, licht); kasten(pose, c, stahl, -.36f, .2f, 4.6f, .36f, .7f, 5.1f, licht); pose.popPose();
		arm(p, pose, b, licht, true, v(0, -.9f, 3.6f), v(5, -9, 14), 0.8f);
	}

	private static void granate(AbstractClientPlayer p, ItemStack st, Granate gr, PoseStack pose, MultiBufferSource b, int licht, float jetzt) {
		float zug = kurve(jetzt - gezogen, 0, 1, 7, 0), t = jetzt - wurfAb; if (t < 0 || t > Granate.DAUER) t = -1; float g = 0.07f;
		float hol = t < 0 ? 0 : kurve(t, 4, 0, 8.5f, 1, 10, 1, 13, -1.2f, 22, -1.4f), stift = t < 0 ? 0 : kurve(t, 0, 0, 2.5f, .15f, 5, 1), ab = t < 0 ? 0 : kurve(t, 13, 0, 21, 1);
		pose.translate(0.34f + hol * 0.12f, -0.36f - zug * 0.5f + Math.abs(hol) * 0.1f + (hol < 0 ? 0.12f : 0) - ab * 0.7f + Mth.sin(jetzt * 0.07f) * 0.004f, -0.72f + hol * 0.3f); pose.mulPose(new Quaternionf().rotationYXZ(0.25f, hol * 0.9f + 0.1f, -0.1f)); pose.scale(g, g, g); pose.translate(-8, -7, -8);
		if (t < Granate.AUSHOLEN && !st.isEmpty()) {
			VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(FARBEN[0]));
			for (Teil q : TEILE.get(BuiltInRegistries.ITEM.getKey(gr).getPath())) { boolean ring = q.teil.equals("r"); if (ring && stift > 0.95f) continue; float d = ring ? -stift * 7 : 0, e = ring ? stift * 2 : 0; kasten(pose, c, q.feld, q.von[0] + d, q.von[1] + e, q.von[2], q.bis[0] + d, q.bis[1] + e, q.bis[2], licht); }
		}
		arm(p, pose, b, licht, true, v(8.6f, 6.4f, 8.6f), v(13, -7, 18), 0.86f); if (t >= 0 && t < 8) { float s = kurve(t, 0, 0, 2, 1, 5, .8f, 8, 0); arm(p, pose, b, licht, false, v(6 - stift * 7 - (1 - s) * 6, 10 + stift * 2 - (1 - s) * 14, 8.4f), v(-9, -6, 11), 0.8f); }
	}

	private static Vector3f bahn(float t, Object... p) {
		if (t <= (float) ((Number) p[0]).floatValue()) return new Vector3f((Vector3f) p[1]);
		for (int i = 2; i < p.length; i += 2) { float b = ((Number) p[i]).floatValue(), a = ((Number) p[i - 2]).floatValue(); if (t < b) { float k = (t - a) / (b - a); k = k * k * (3 - 2 * k); return new Vector3f((Vector3f) p[i - 1]).lerp((Vector3f) p[i + 1], k); } }
		return new Vector3f((Vector3f) p[p.length - 1]);
	}

	/** Arm im Spielerskin: die Hand sitzt an ort, der Ellbogen zeigt nach zu (beides in Modellpunkten). */
	private static void arm(AbstractClientPlayer p, PoseStack pose, MultiBufferSource b, int licht, boolean rechts, Vector3f ort, Vector3f zu, float gross) {
		if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r)) return;
		ModelPart arm = rechts ? r.getModel().rightArm : r.getModel().leftArm, aermel = rechts ? r.getModel().rightSleeve : r.getModel().leftSleeve; float ax = arm.x, ay = arm.y, az = arm.z, rx = arm.xRot, ry = arm.yRot, rz = arm.zRot; boolean sa = arm.visible, sb = aermel.visible;
		pose.pushPose(); pose.translate(ort.x, ort.y, ort.z); pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), new Vector3f(zu).sub(ort).normalize())); pose.scale(16 * gross, 16 * gross, 16 * gross); pose.translate(rechts ? 1 / 16f : -1 / 16f, -8.2f / 16, 0);
		var c = b.getBuffer(RenderType.entityTranslucent(p.getSkin().texture()));
		for (ModelPart q : new ModelPart[] { arm, aermel }) { q.visible = true; q.setPos(0, 0, 0); q.setRotation(0, 0, 0); q.render(pose, c, licht, OverlayTexture.NO_OVERLAY); }
		pose.popPose(); arm.setPos(ax, ay, az); arm.setRotation(rx, ry, rz); aermel.copyFrom(arm); arm.visible = sa; aermel.visible = sb;
	}

	/** Mündungsfeuer: gekreuzte helle Flächen. */
	private static void feuer(PoseStack pose, MultiBufferSource b, Mass m, float lauf, float gross, float hell) {
		VertexConsumer c = b.getBuffer(RenderType.lightning()); pose.pushPose(); pose.translate(8, m.muendung, lauf); pose.mulPose(Axis.ZP.rotationDegrees(schuss * 77 % 360)); var e = pose.last();
		for (int i = 0; i < 6; i++) { double w = i * Math.PI / 3; float s = gross * (i % 2 == 0 ? 1 : 0.6f), cx = (float) Math.cos(w), cy = (float) Math.sin(w), q = gross * 0.18f;
			c.addVertex(e, 0, 0, 0).setColor(1, .95f, .7f, hell); c.addVertex(e, -cy * q + cx * s * .4f, cx * q + cy * s * .4f, -s * .2f).setColor(1, .7f, .25f, hell * .8f); c.addVertex(e, cx * s, cy * s, -s * .3f).setColor(1, .4f, .1f, 0); c.addVertex(e, cy * q + cx * s * .4f, -cx * q + cy * s * .4f, -s * .2f).setColor(1, .7f, .25f, hell * .8f);
			c.addVertex(e, cx * q, cy * q, 0).setColor(1, .95f, .7f, hell); c.addVertex(e, cx * q * 1.6f, cy * q * 1.6f, -gross * .8f).setColor(1, .75f, .3f, hell); c.addVertex(e, 0, 0, -gross * 2.1f).setColor(1, .4f, .1f, 0); c.addVertex(e, -cx * q, -cy * q, 0).setColor(1, .95f, .7f, hell); }
		pose.popPose();
	}

	/** Zeichnet ein ganzes Modell ohne Bewegung, etwa eine fliegende Granate. */
	static void modell(Item it, PoseStack pose, MultiBufferSource b, int licht) { VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(FARBEN[0])); for (Teil q : TEILE.get(BuiltInRegistries.ITEM.getKey(it).getPath())) if (!q.teil.equals("r")) kasten(pose, c, q.feld, q.von[0], q.von[1], q.von[2], q.bis[0], q.bis[1], q.bis[2], licht); }

	/** Zeichnet die ganze Waffe samt Aufsätzen in Menüs, am Boden und in den Händen anderer. */
	static void ganz(ItemStack st, PoseStack pose, MultiBufferSource b, int licht) {
		pose.pushPose(); pose.scale(1 / 16f, 1 / 16f, 1 / 16f); VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(FARBEN[Mth.clamp(st.getOrDefault(Clutch.LACK, 0), 0, FARBEN.length - 1)]));
		for (Teil q : TEILE.get(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath())) if (!q.teil.equals("a") || Waffe.visier(st) == 0) kasten(pose, c, q.feld, q.von[0], q.von[1], q.von[2], q.bis[0], q.bis[1], q.bis[2], licht); Aufsatz.malen(st, pose, c, licht, 0); pose.popPose();
	}
	static void kasten(PoseStack pose, VertexConsumer c, float[] uv, float x0, float y0, float z0, float x1, float y1, float z1, int licht) {
		var e = pose.last(); float u = uv[0], w = uv[1], u1 = u + 0.25f, w1 = w + 0.25f;
		flaeche(c, e, licht, 0, 0, -1, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, u, w, u1, w1); flaeche(c, e, licht, 0, 0, 1, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, u, w, u1, w1);
		flaeche(c, e, licht, -1, 0, 0, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, u, w, u1, w1); flaeche(c, e, licht, 1, 0, 0, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, u, w, u1, w1);
		flaeche(c, e, licht, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, u, w, u1, w1); flaeche(c, e, licht, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, u, w, u1, w1);
	}
	private static void flaeche(VertexConsumer c, PoseStack.Pose e, int licht, float nx, float ny, float nz, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u, float w, float u1, float w1) {
		c.addVertex(e, ax, ay, az).setColor(-1).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(e, nx, ny, nz); c.addVertex(e, bx, by, bz).setColor(-1).setUv(u1, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(e, nx, ny, nz);
		c.addVertex(e, cx, cy, cz).setColor(-1).setUv(u1, w1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(e, nx, ny, nz); c.addVertex(e, dx, dy, dz).setColor(-1).setUv(u, w1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(licht).setNormal(e, nx, ny, nz);
	}

	/** Haltung von außen: Waffe im Anschlag, beim Nachladen greift die linke Hand ans Magazin. */
	public static void haltung(net.minecraft.client.model.HumanoidModel<?> k, net.minecraft.world.entity.player.Player p, float alter) {
		ItemStack st = p.getMainHandItem(); if (!(st.getItem() instanceof Waffe w)) { if (st.getItem() instanceof Granate && p == Minecraft.getInstance().player && wirft()) { float t = zeit() - wurfAb; k.rightArm.xRot = kurve(t, 0, -.6f, 9, -2.9f, 13, -.5f, 22, 0); } return; }
		if (p.isPassenger()) return;
		float x = -Mth.HALF_PI + k.head.xRot; boolean kurz = Clutch.ZWEIT.contains(w), ruhig = p.isSprinting();
		k.rightArm.xRot = ruhig ? -0.75f : x + 0.04f; k.rightArm.yRot = ruhig ? -0.45f : k.head.yRot - (kurz ? 0.12f : 0.25f); k.rightArm.zRot = 0; k.leftArm.zRot = 0; k.leftArm.xRot = ruhig ? -0.95f : x - (kurz ? 0 : 0.06f); k.leftArm.yRot = ruhig ? 0.6f : k.head.yRot + (kurz ? 0.5f : 0.72f);
		if (st.has(Clutch.LAEDT)) { float s = Mth.sin(alter * 0.32f); k.rightArm.xRot = -0.95f; k.rightArm.yRot = -0.35f; k.leftArm.xRot = -0.9f + s * 0.4f; k.leftArm.yRot = 0.55f + s * 0.18f; }
	}
	private Hand() { }
}
