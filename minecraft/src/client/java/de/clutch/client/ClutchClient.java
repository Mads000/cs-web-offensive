package de.clutch.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.clutch.Clutch;
import de.clutch.Ding;
import de.clutch.Figur;
import de.clutch.Granate;
import de.clutch.Netz;
import de.clutch.Puppe;
import de.clutch.Stadt;
import de.clutch.Waffe;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClutchClient implements ClientModInitializer {
	private static final Netz.Profil LEER = new Netz.Profil(0, 0, 0, 0, 0, 0, 1, new int[Clutch.AUSWAHL.size() + Clutch.ZWEIT.size()], new int[Stadt.A.missionen().size()], new int[Clutch.AUSWAHL.size() + Clutch.ZWEIT.size()], new int[Netz.MEHR]);
	static Netz.Stand stand = Netz.Stand.KEINER; static Netz.Profil profil = LEER; private static final Map<UUID, Integer> haeute = new HashMap<>();
	static KeyMapping laden, rufen, menue, karte, messer, garage, testen, lampe, annehmen, ablehnen; /** Schalter des Testmodus, -1 außerhalb der Testwelt. */ static int test = -1; private static boolean faehrt;
	/** Auftrag aus einem Bauplan (stand.mission = -1) oder null; letzter Funkspruch mit Restzeit. */
	static Netz.Lage lage; static Netz.Funk funk; static int funkZeit, selfie;
	/** Bild, das nach dem Versetzen im Testmodus aufgeht. */ static net.minecraft.client.gui.screens.Screen spaeter; static int takt, treffer, trefferArt;
	/** Wie stark eine Blendgranate noch blendet, in Takten. */
	static float blende;
	/** Selbst gesetzter Punkt auf der Stadtkarte. */
	static double[] wegpunkt;
	/** Was die Benutzen-Taste gerade tut (Textschlüssel) oder null. */
	static String hinweis;
	/** Skin, den die Umkleide gerade am Spieler zeigt, sonst -1. */
	static int vorschau = -1;

	private static KeyMapping taste(String n, int t) { return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.clutch." + n, InputConstants.Type.KEYSYM, t, "key.categories.clutch")); }
	static void senden(int art, int a, int b) { ClientPlayNetworking.send(new Netz.Aktion(art, a, b)); }
	/** Solange die Stadt noch lädt, liegt ein Ladebild über allem. */
	public static boolean bedeckt;
	public static boolean stadt() { return Stadt.ist(Minecraft.getInstance().level); }

	public static boolean zielt() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && mc.screen == null && mc.options.keyUse.isDown() && mc.player.getMainHandItem().getItem() instanceof Waffe && !mc.player.getMainHandItem().has(Clutch.LAEDT);
	}
	public static boolean angelegt() { return Hand.ziel() > 0.6f && Minecraft.getInstance().player != null && Minecraft.getInstance().player.getMainHandItem().getItem() instanceof Waffe && Minecraft.getInstance().options.getCameraType().isFirstPerson(); }
	/** Wie nah das Bild beim Zielen heranrückt. */
	public static float zoom() { return Hand.fernrohr(Minecraft.getInstance().player.getMainHandItem()) ? Waffe.visier(Minecraft.getInstance().player.getMainHandItem()) == 3 ? 0.4f : 0.26f : 0.62f; }

	/** Skin des eigenen Minecraft-Kontos, von der ZielenMixin gemerkt. */
	public static ResourceLocation eigener;
	/** Textur zum Skin; 0 ist der eigene Minecraft-Skin. */
	static ResourceLocation haut(int skin, AbstractClientPlayer p) { return skin > 0 ? Clutch.id("textures/entity/skin/" + skin + ".png") : eigener != null ? eigener : net.minecraft.client.resources.DefaultPlayerSkin.get(p.getUUID()).texture(); }
	/** Gewählter Skin eines Spielers oder 0. */
	public static int skin(AbstractClientPlayer p) { return vorschau >= 0 && p == Minecraft.getInstance().player ? vorschau : stadt() ? haeute.getOrDefault(p.getUUID(), 0) : 0; }

	@Override
	public void onInitializeClient() {
		for (var b : de.clutch.Bloecke.ALLE) net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(b, net.minecraft.client.renderer.RenderType.cutoutMipped());
		laden = taste("laden", GLFW.GLFW_KEY_R); rufen = taste("rufen", GLFW.GLFW_KEY_G); menue = taste("menue", GLFW.GLFW_KEY_K); karte = taste("karte", GLFW.GLFW_KEY_M); messer = taste("messer", GLFW.GLFW_KEY_V); garage = taste("garage", GLFW.GLFW_KEY_H); lampe = taste("lampe", GLFW.GLFW_KEY_L); testen = taste("test", GLFW.GLFW_KEY_J); annehmen = taste("annehmen", GLFW.GLFW_KEY_B); ablehnen = taste("ablehnen", GLFW.GLFW_KEY_N); Einstellungen.laden();
		EntityRendererRegistry.register(Clutch.TAETER, k -> new FigurRenderer<>(k, "taeter")); EntityRendererRegistry.register(Clutch.KOLLEGE, k -> new FigurRenderer<>(k, "taeter")); EntityRendererRegistry.register(Clutch.GEISEL, k -> new FigurRenderer<>(k, "skin"));
		EntityRendererRegistry.register(Clutch.PASSANT, k -> new FigurRenderer<>(k, "skin")); EntityRendererRegistry.register(Clutch.PUPPE, k -> new FigurRenderer<>(k, "skin")); EntityRendererRegistry.register(Clutch.DING, DingRenderer::new); EntityRendererRegistry.register(Clutch.WURF, WurfRenderer::new); EntityRendererRegistry.register(Clutch.FAHRZEUG, FahrzeugRenderer::new); EntityRendererRegistry.register(Clutch.HUBSCHRAUBER, HubschrauberRenderer::new); EntityRendererRegistry.register(Clutch.BAHN, BahnRenderer::new); EntityRendererRegistry.register(Clutch.FILMTEAM, k -> new FigurRenderer<>(k, "skin")); EntityRendererRegistry.register(Clutch.DROHNE, DrohneRenderer::new); EntityRendererRegistry.register(Clutch.HOCHBAHN, net.minecraft.client.renderer.entity.NoopRenderer::new); EntityRendererRegistry.register(Clutch.SCHEIBE, ScheibeRenderer::new);
		for (var l : java.util.List.of(Clutch.AUSWAHL, Clutch.ZWEIT)) for (Waffe w : l) net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(w, (st, art, pose, bilder, licht, decke) -> Hand.ganz(st, pose, bilder, licht));

		ClientTickEvents.START_CLIENT_TICK.register(mc -> { if (mc.player != null && stadt() && !mc.player.isCreative() && mc.screen == null) tasten(mc); });
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (takt > 0) takt--;
			if (treffer > 0) treffer--;
			if (blende > 0) blende--;
			if (funkZeit > 0 && --funkZeit == 0) funk = null;
			if (selfie > 0) { if (selfie-- == 60) mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); else if (selfie == 25 && mc.player != null) { blende = 8; mc.player.playSound(net.minecraft.sounds.SoundEvents.SPYGLASS_USE, 1, 1.6f); } else if (selfie == 0) mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); }
			if (mc.player == null) return; BahnRenderer.takt(mc); Sendung.takt(mc); Vorspann.takt(mc); while (annehmen.consumeClick()) anruf(1); while (ablehnen.consumeClick()) anruf(0); if (spaeter != null && mc.screen == null && mc.player.tickCount % 20 == 0) { mc.setScreen(spaeter); spaeter = null; }
			Hand.takt(mc.player); if (stadt()) MotorTon.takt(mc); beben *= 0.88f; boolean sitzt = mc.player.getVehicle() instanceof de.clutch.Fahrzeug; de.clutch.Hubschrauber.hoehe = mc.screen != null ? 0 : (mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keySprint.isDown() ? 1 : 0); de.clutch.Fahrzeug.handbremse = sitzt && mc.screen == null && mc.options.keyJump.isDown();
			if (sitzt != faehrt) { faehrt = sitzt; mc.options.setCameraType(sitzt ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON); if (sitzt) { mc.player.setXRot(12); mc.player.setYRot(mc.player.getVehicle().getYRot()); mc.player.yRotO = mc.player.getYRot(); } }
			if (sitzt) nachfuehren(mc.player); if (stadt() && mc.options.tutorialStep != net.minecraft.client.tutorial.TutorialSteps.NONE) mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
			while (garage.consumeClick()) if (sitzt) senden(Netz.HUPE, 0, 0); else if (stadt() && (stand.phase() == 0 || stand.mission() < 0 && lage != null && lage.neben())) mc.setScreen(new Garage());
			while (testen.consumeClick()) if (test >= 0) mc.setScreen(new Testmenue());
			if (EditorMenue.stand != null) { while (laden.consumeClick()) Eigene.senden(de.clutch.Editor.SETZEN, EditorMenue.art); while (messer.consumeClick()) Eigene.senden(de.clutch.Editor.LOESCHEN, ""); while (menue.consumeClick()) EditorMenue.oeffnen(mc); }
			while (laden.consumeClick()) senden(Netz.LADEN, 0, 0);
			while (lampe.consumeClick()) if (mc.player.getMainHandItem().getItem() instanceof Waffe) senden(Netz.LAMPE, 0, 0);
			while (messer.consumeClick()) if (stand.phase() == 1) Hand.stechen(mc.player);
			while (rufen.consumeClick()) senden(Netz.RUFEN, 0, 0);
			while (menue.consumeClick()) menue(mc);
			while (karte.consumeClick()) if (stadt()) mc.setScreen(new Stadtkarte());
			if (wegpunkt != null && Math.hypot(wegpunkt[0] - mc.player.getX(), wegpunkt[1] - mc.player.getZ()) < 5) wegpunkt = null;
		});
		ClientPreAttackCallback.EVENT.register(ClutchClient::abzug);
		ClientPlayNetworking.registerGlobalReceiver(Netz.Stand.TYP, (n, k) -> { stand = n; if (n.phase() == 0) { lage = null; Sendung.vorbei(); } });
		ClientPlayNetworking.registerGlobalReceiver(Netz.Film.TYP, (n, k) -> Sendung.empfangen(n)); ClientPlayNetworking.registerGlobalReceiver(Netz.Anruf.TYP, (n, k) -> Sendung.anruf(n));
		ClientPlayNetworking.registerGlobalReceiver(Netz.Pruefung.TYP, (n, k) -> test = n.an());
		ClientPlayNetworking.registerGlobalReceiver(Netz.Lage.TYP, (n, k) -> lage = n);
		ClientPlayNetworking.registerGlobalReceiver(Netz.Funk.TYP, (n, k) -> { funk = n; funkZeit = 90 + Stil.roh(n.text()).getString().length() * 2; k.player().playSound(Clutch.TON_LEER, 0.3f, 1.8f); });
		ClientPlayNetworking.registerGlobalReceiver(Netz.Punkt.TYP, (n, k) -> wegpunkt = new double[] { n.x(), n.z() });
		ClientPlayNetworking.registerGlobalReceiver(Netz.Gespraech.TYP, (n, k) -> { if (n.wahl().isEmpty()) { if (k.client().screen instanceof Gespraech) k.client().setScreen(null); } else k.client().setScreen(new Gespraech(n)); });
		ClientPlayNetworking.registerGlobalReceiver(Netz.Ende.TYP, (n, k) -> k.client().setScreen(Einstellungen.sendung ? new Werbung(new Ergebnis(n)) : new Ergebnis(n)));
		ClientPlayNetworking.registerGlobalReceiver(Netz.Profil.TYP, (n, k) -> { profil = n; if (k.client().screen instanceof Ausruestung a) a.neu(); else if (k.client().screen instanceof Planung a) a.neu(); else if (k.client().screen instanceof Wohnungsmenue a) a.neu(); });
		ClientPlayNetworking.registerGlobalReceiver(Netz.Editor.TYP, (n, k) -> EditorMenue.empfangen(n.text()));
		ClientPlayNetworking.registerGlobalReceiver(Netz.Spiel.TYP, (n, k) -> { if (k.client().screen instanceof Spieltisch s) s.neu(n); });
		ClientPlayNetworking.registerGlobalReceiver(Netz.Haut.TYP, (n, k) -> haeute.put(n.wer(), n.skin()));
		ClientPlayNetworking.registerGlobalReceiver(Netz.Zeichen.TYP, (n, k) -> { if (n.art() == Netz.MENUE) menue(k.client()); else if (n.art() == Netz.SELFIE) { k.client().setScreen(null); selfie = 60; } else if (n.art() >= Netz.BEBEN && n.art() < Netz.BLEND) beben = Math.max(beben, (n.art() - Netz.BEBEN) / 10f); else if (n.art() >= Netz.BLEND) blende = Math.max(blende, n.art() - Netz.BLEND + 20); else { treffer = 5; trefferArt = n.art(); } });
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { stand = Netz.Stand.KEINER; profil = LEER; haeute.clear(); wegpunkt = null; hinweis = null; lage = null; funk = null; test = -1; EditorMenue.stand = null; Sendung.leeren(); });
		HudRenderCallback.EVENT.register((g, z) -> Anzeige.malen(g));
		WorldRenderEvents.LAST.register(Licht::welt); WorldRenderEvents.AFTER_ENTITIES.register(Einrichten::malen); WorldRenderEvents.AFTER_ENTITIES.register(BahnRenderer::schilder); WorldRenderEvents.AFTER_ENTITIES.register(BahnRenderer::hoch); WorldRenderEvents.AFTER_ENTITIES.register(Sendung::schirme);
	}
	/** Wackeln der Kamera nach Explosionen. */ static float beben;
	/** Gerade auf der Anfahrt einer Folge? */ static boolean anfahrt() { return stand.phase() == 1 && lage != null && lage.ziel().startsWith("clutch.anfahrt."); }
	private static void anruf(int ja) { if (Sendung.anruf != null) senden(Netz.ANRUF, ja, 0); else if (stand.phase() == 1) { if (anfahrt()) { if (ja == 0) senden(Netz.ANRUF, 3, 0); } else if (ja == 1) senden(Netz.ANRUF, 2, 0); } }
	private static float blick; private static int umsehen;
	/** Beim Fahren dreht sich der Blick von selbst wieder nach vorn, wenn die Maus ruht. */
	private static void nachfuehren(LocalPlayer p) {
		float ab = net.minecraft.util.Mth.wrapDegrees(p.getYRot() - p.getVehicle().getYRot()); umsehen = Math.abs(net.minecraft.util.Mth.wrapDegrees(ab - blick)) > 0.6f ? 30 : Math.max(0, umsehen - 1); float v = Math.abs(((de.clutch.Fahrzeug) p.getVehicle()).tempo);
		if (umsehen == 0 && v > 0.12f && !(p.getMainHandItem().getItem() instanceof Waffe && Minecraft.getInstance().options.keyAttack.isDown())) { float d = ab * 0.09f; p.setYRot(p.getYRot() - d); ab -= d; } blick = ab;
	}
	private static void menue(Minecraft mc) { if (stadt()) mc.setScreen(Planung.zuletzt()); else mc.player.displayClientMessage(Stil.t("willkommen"), true); }

	/** E benutzt in der Stadt, was vor einem liegt; Wegwerfen und Handwechsel sind dort aus. */
	private static void tasten(Minecraft mc) {
		LocalPlayer p = mc.player; var z = Stadt.A.zentrale(); hinweis = null; Runnable los = null; if (Einrichten.tasten(mc)) return;
		if (p.getVehicle() instanceof de.clutch.Fahrzeug) { while (mc.options.keyInventory.consumeClick()) senden(Netz.AUSSTEIGEN, 0, 0); while (mc.options.keyDrop.consumeClick()) { } while (mc.options.keySwapOffhand.consumeClick()) { } return; }
		if (p.getVehicle() instanceof de.clutch.Bahn b) { if (b.halt() >= 0) hinweis = "taste.aussteigen"; while (mc.options.keyInventory.consumeClick()) senden(Netz.AUSSTEIGEN, 0, 0); while (mc.options.keyDrop.consumeClick()) { } while (mc.options.keySwapOffhand.consumeClick()) { } return; }
		if (p.getVehicle() instanceof de.clutch.Hochbahn b) { if (b.lage().halt() >= 0) hinweis = "taste.aussteigen"; while (mc.options.keyInventory.consumeClick()) senden(Netz.AUSSTEIGEN, 0, 0); while (mc.options.keyDrop.consumeClick()) { } while (mc.options.keySwapOffhand.consumeClick()) { } return; }
		if (mc.hitResult instanceof EntityHitResult t) {
			Entity e = t.getEntity(); String h = e instanceof Figur f ? f.hinweis() : e instanceof Ding d ? d.hinweis() : e instanceof de.clutch.Fahrzeug a ? a.hinweis() : null;
			if (h == null && e instanceof de.clutch.Taeter t2 && de.clutch.Messer.dahinter(p, t2)) { hinweis = "taste.messer"; los = () -> Hand.stechen(p); }
			if (h != null) { hinweis = h.substring(7); los = e instanceof Puppe u ? () -> mc.setScreen(new Ausruestung(0, null).zeigen(u.haut())) : () -> { mc.gameMode.interact(p, e, InteractionHand.MAIN_HAND); p.swing(InteractionHand.MAIN_HAND); }; }
		}
		if (los == null && stand.phase() == 1 && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult q && mc.level.getBlockState(q.getBlockPos()).is(net.minecraft.world.level.block.Blocks.IRON_DOOR)) { var o = q.getBlockPos(); hinweis = p.isCrouching() ? "taste.tuer.leise" : "taste.tuer"; los = () -> { senden(Netz.TUER, o.getX() << 12 | o.getZ(), o.getY()); p.swing(InteractionHand.MAIN_HAND); }; }
		if (los == null && stand.phase() == 0) {
			double[] m = z.mission(); int[] k = z.kammer(); double[] s = z.skins().get(4);
			if (p.distanceToSqr(m[0], m[1] + Stadt.Y0, m[2]) < 49) { hinweis = "taste.missionen"; los = () -> mc.setScreen(Planung.zuletzt()); }
			else if (p.distanceToSqr(k[0], k[1] + Stadt.Y0, k[2]) < 120) { hinweis = "taste.waffen"; los = () -> mc.setScreen(new Ausruestung(1, null)); }
			else if (p.getX() < z.skins().get(9)[0] + 5 && p.getX() > z.skins().get(0)[0] - 4 && p.getZ() > z.skins().get(0)[2] - 3 && p.getZ() < z.skins().get(1)[2] + 3 && p.getY() < Stadt.Y0 + 12) { hinweis = "taste.umkleide"; los = () -> mc.setScreen(new Ausruestung(0, null)); }
			else if (nah(p, Stadt.A.station().tisch(), 4.5)) { hinweis = "taste.missionen"; los = () -> mc.setScreen(Planung.zuletzt()); }
			else if (nah(p, Stadt.A.station().kammer(), 5)) { hinweis = "taste.waffen"; los = () -> mc.setScreen(new Ausruestung(1, null)); }
			else if (nah(p, Stadt.A.station().spinde(), 5)) { hinweis = "taste.umkleide"; los = () -> mc.setScreen(new Ausruestung(0, null)); }
			else los = haeuser(mc, p);
		}
		if (los == null && de.clutch.Bahn.station(p.getX(), p.getY(), p.getZ()) >= 0 && p.getZ() < 667) {
			var l = mc.level.getEntitiesOfClass(de.clutch.Bahn.class, p.getBoundingBox().inflate(40, 6, 12)); boolean da = !l.isEmpty() && l.get(0).halt() >= 0 && Math.abs(l.get(0).getX() - p.getX()) < 22 && p.getZ() < 664; if (da || l.isEmpty()) { hinweis = da ? "taste.einsteigen" : "taste.zug"; los = () -> senden(Netz.BAHN, da ? de.clutch.Bahn.EINSTEIGEN : de.clutch.Bahn.RUFEN, 0); }
		}
		if (los == null && de.clutch.Hochbahn.station(p.getX(), p.getY(), p.getZ()) >= 0) { int s = de.clutch.Hochbahn.station(p.getX(), p.getY(), p.getZ()); for (int i = 0; i < de.clutch.Hochbahn.ZUEGE; i++) if (de.clutch.Hochbahn.lage(de.clutch.Hochbahn.uhr, i).halt() == s) { hinweis = "taste.einsteigen"; los = () -> senden(Netz.BAHN, 3, 0); } }
		boolean e = false; while (mc.options.keyInventory.consumeClick()) e = true; while (mc.options.keyDrop.consumeClick()) { } while (mc.options.keySwapOffhand.consumeClick()) { }
		if (e && los != null) los.run();
		if (p.getInventory().selected > 5) p.getInventory().selected = p.getInventory().selected == 8 ? 5 : 0;       // Mausrad bleibt auf den sechs Plätzen
	}

	private static boolean nah(LocalPlayer p, int[] o, double d) { return p.distanceToSqr(o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5) < d * d; }
	/** Eigene Wohnungen und Casino. */
	private static Runnable haeuser(Minecraft mc, LocalPlayer p) {
		for (int i = 0; i < Stadt.A.wohnungen().size(); i++) {
			var w = Stadt.A.wohnungen().get(i); int nr = i; boolean mein = de.clutch.Wohnung.eigen(profil.mehr(), i);
			if (!mein && nah(p, w.schild(), 3.5) || mein && nah(p, w.tisch(), 2.6)) { hinweis = mein ? "taste.wohnung" : "taste.wohnung.kaufen"; return () -> mc.setScreen(new Wohnungsmenue(nr)); }
			if (mein && (nah(p, w.wand().get(3), 2.6))) { hinweis = "taste.waffen"; return () -> mc.setScreen(new Ausruestung(1, null)); }
			if (mein && nah(p, w.bett(), 2.4)) { hinweis = "taste.schlafen"; return () -> senden(Netz.UHR, (profil.uhr() + 1) % 3, 0); }
		}
		var c = Stadt.A.casino(); if (!nah(p, c.bar(), 40)) return null;
		for (int[] o : c.automaten()) if (nah(p, o, 1.9)) { hinweis = "taste.automat"; return () -> mc.setScreen(new Spieltisch(Spieltisch.AUTOMAT)); }
		for (int[] o : c.roulette()) if (nah(p, o, 3.6)) { hinweis = "taste.roulette"; return () -> mc.setScreen(new Spieltisch(Spieltisch.ROULETTE)); }
		for (int[] o : c.karten()) if (nah(p, o, 3)) { hinweis = "taste.karten"; return () -> mc.setScreen(new Spieltisch(Spieltisch.KARTEN)); }
		return null;
	}

	/** Linke Maustaste mit Waffe: schießen statt schlagen. */
	private static boolean abzug(Minecraft mc, LocalPlayer p, int klicks) {
		ItemStack st = p.getMainHandItem(); if (Einrichten.laeuft()) { if (klicks > 0) Einrichten.klick(mc); return true; }
		if (st.getItem() instanceof de.clutch.Messer) { if (klicks > 0) Hand.stechen(p); return true; }
		if (st.getItem() instanceof Granate g) { if (klicks > 0) Hand.werfen(p, g); return true; }
		if (!(st.getItem() instanceof Waffe w)) return stadt() && !p.isCreative();
		if (takt > 0 || p.getCooldowns().isOnCooldown(w) || !(w.w.dauerfeuer() || klicks > 0)) return true;
		takt = w.w.takt(); ClientPlayNetworking.send(new Netz.Schuss(p.getYRot(), p.getXRot(), zielt()));
		if (Waffe.magazin(st) > 0) { Hand.geschossen(w); float r = w.w.rueckstoss() * Waffe.ruhe(st) * (zielt() ? 0.7f : 1); p.setXRot(Math.max(-90, p.getXRot() - r)); p.setYRot(p.getYRot() + (p.getRandom().nextFloat() - 0.5f) * r); }
		return true;
	}
}
