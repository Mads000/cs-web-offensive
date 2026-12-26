package de.clutch.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.clutch.Clutch;
import de.clutch.Geisel;
import de.clutch.Netz;
import de.clutch.Taeter;
import de.clutch.Waffe;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class ClutchClient implements ClientModInitializer {
	private static final Netz.Stand KEINER = new Netz.Stand(0, 0, 0, 0, 0, -1);
	static Netz.Stand stand = KEINER;
	private static KeyMapping laden, rufen, menue;
	private static int takt, treffer, trefferArt;

	private static KeyMapping taste(String n, int t) { return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.clutch." + n, InputConstants.Type.KEYSYM, t, "key.categories.clutch")); }
	static void senden(int art, int a, int b) { ClientPlayNetworking.send(new Netz.Aktion(art, a, b)); }

	public static boolean zielt() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && mc.screen == null && mc.options.keyUse.isDown() && mc.player.getMainHandItem().getItem() instanceof Waffe;
	}

	@Override
	public void onInitializeClient() {
		laden = taste("laden", GLFW.GLFW_KEY_R); rufen = taste("rufen", GLFW.GLFW_KEY_G); menue = taste("menue", GLFW.GLFW_KEY_K);
		EntityRendererRegistry.register(Clutch.TAETER, k -> new FigurRenderer<Taeter>(k, "taeter", Taeter::lage, Taeter.ERGEBEN, Taeter.GEFESSELT));
		EntityRendererRegistry.register(Clutch.GEISEL, k -> new FigurRenderer<Geisel>(k, "geisel", Geisel::lage, -1, Geisel.GEFESSELT));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (takt > 0) takt--;
			if (treffer > 0) treffer--;
			if (mc.player == null) return;
			while (laden.consumeClick()) senden(Netz.LADEN, 0, 0);
			while (rufen.consumeClick()) senden(Netz.RUFEN, 0, 0);
			while (menue.consumeClick()) mc.setScreen(new Einsatzmenue());
		});
		ClientPreAttackCallback.EVENT.register(ClutchClient::abzug);
		ClientPlayNetworking.registerGlobalReceiver(Netz.Stand.TYP, (n, k) -> stand = n);
		ClientPlayNetworking.registerGlobalReceiver(Netz.Zeichen.TYP, (n, k) -> { if (n.art() == Netz.MENUE) k.client().setScreen(new Einsatzmenue()); else { treffer = 5; trefferArt = n.art(); } });
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> stand = KEINER);
		HudRenderCallback.EVENT.register((g, z) -> anzeige(g));
	}

	/** Linke Maustaste mit Waffe: schießen statt schlagen. */
	private static boolean abzug(Minecraft mc, LocalPlayer p, int klicks) {
		ItemStack st = p.getMainHandItem();
		if (!(st.getItem() instanceof Waffe w)) return false;
		if (takt > 0 || p.getCooldowns().isOnCooldown(w) || !(w.w.dauerfeuer() || klicks > 0)) return true;
		takt = w.w.takt(); ClientPlayNetworking.send(new Netz.Schuss(p.getYRot(), p.getXRot(), zielt()));
		if (Waffe.magazin(st) > 0) { float r = w.w.rueckstoss() * (zielt() ? 0.7f : 1); p.setXRot(Math.max(-90, p.getXRot() - r)); p.setYRot(p.getYRot() + (p.getRandom().nextFloat() - 0.5f) * r); }
		return true;
	}

	private static void anzeige(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
		if (p == null || mc.options.hideGui) return;
		Font f = mc.font; int b = g.guiWidth(), h = g.guiHeight(); ItemStack st = p.getMainHandItem();
		if (st.getItem() instanceof Waffe w) {
			String n = Waffe.magazin(st) + " / " + Waffe.reserve(st);
			boolean laedt = p.getCooldowns().isOnCooldown(w);
			g.drawString(f, st.getHoverName(), b - 10 - f.width(st.getHoverName()), h - 34, 0xFFFFFFFF);
			Component c = laedt ? Component.translatable("clutch.laedt") : Component.literal(n);
			g.drawString(f, c, b - 10 - f.width(c), h - 22, Waffe.magazin(st) == 0 || laedt ? 0xFFFF6040 : 0xFFFFC94A);
		}
		if (treffer > 0) {
			int x = b / 2, y = h / 2, c = trefferArt == Netz.AUS ? 0xFFFF4040 : trefferArt == Netz.KOPF ? 0xFFFFC94A : 0xFFFFFFFF;
			for (int i = 3; i < 7; i++) { g.fill(x - i - 1, y - i - 1, x - i, y - i, c); g.fill(x + i - 1, y - i - 1, x + i, y - i, c); g.fill(x - i - 1, y + i - 1, x - i, y + i, c); g.fill(x + i - 1, y + i - 1, x + i, y + i, c); }
		}
		if (stand.phase() != 1) return;
		Component[] z = { Component.translatable("clutch.anzeige.geiseln", stand.sicher(), 3, stand.frei() - stand.sicher()), Component.translatable("clutch.anzeige.taeter", stand.taeter()) };
		g.fill(6, 6, 158, stand.frist() >= 0 ? 58 : 46, 0x90101418); g.fill(6, 6, 8, stand.frist() >= 0 ? 58 : 46, 0xFFD9623A);
		g.drawString(f, String.format("BODYCAM %02d:%02d", stand.zeit() / 60, stand.zeit() % 60), 14, 11, 0xFFFFFFFF);
		if (stand.zeit() % 2 == 0) g.fill(146, 11, 152, 17, 0xFFFF3030);
		for (int i = 0; i < z.length; i++) g.drawString(f, z[i], 14, 23 + i * 11, 0xFFD8DEE4);
		if (stand.frist() >= 0) g.drawString(f, Component.translatable("clutch.anzeige.frist", stand.frist()), 14, 46, 0xFFFF6040);
	}
}
