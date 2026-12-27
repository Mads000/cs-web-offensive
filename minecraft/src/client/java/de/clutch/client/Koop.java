package de.clutch.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;

/** Gemeinsam spielen: im Spiel die eigene Stadt für Freunde öffnen, im Hauptmenü einer Stadt beitreten. */
public class Koop extends Screen {
	/** Mit der Mod e4mc ist die Stadt auch übers Internet erreichbar. Die Adresse steht nur in deren Chatmeldung. */
	private static final boolean NETZ = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("e4mc"); private static final java.util.regex.Pattern MUSTER = java.util.regex.Pattern.compile("[a-z0-9-]+(\\.[a-z0-9-]+)*\\.e4mc\\.link"); private static String netz = ""; private static boolean fehler; private static long seit;
	/** Wertet die Meldungen von e4mc aus, nie das, was Mitspieler schreiben. */
	public static void chat(Component c) {
		var t = NETZ ? meldung(c) : null; if (t == null) return; String k = t.getKey(); var m = MUSTER.matcher(java.util.Arrays.stream(t.getArgs()).map(a -> a instanceof Component x ? x.getString() : String.valueOf(a)).collect(java.util.stream.Collectors.joining(" ")));
		if (k.endsWith("domainAssigned") && m.find()) { netz = m.group(); fehler = false; } else if (k.endsWith("error")) fehler = true; else if (k.endsWith("closeServer")) netz = ""; else return;
		Minecraft mc = Minecraft.getInstance(); if (mc.screen instanceof Koop s) mc.execute(s::rebuildWidgets);
	}
	private static net.minecraft.network.chat.contents.TranslatableContents meldung(Component c) { if (c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().startsWith("text.e4mc_minecraft.") && !t.getKey().endsWith("clickToStop")) return t; for (Component x : c.getSiblings()) { var t = meldung(x); if (t != null) return t; } return null; }
	private static String adresse = ""; private final Screen von; private EditBox feld; private String meine = ""; private int x, y; private static final int B = 330, H = 186;
	Koop(Screen von) { super(Stil.t("koop")); this.von = von; }
	private IntegratedServer server() { return minecraft.getSingleplayerServer(); }

	@Override protected void init() {
		x = (width - B) / 2; y = (height - H) / 2; IntegratedServer s = server(); boolean offen = s != null && s.isPublished(); meine = offen ? eigene() + ":" + s.getPort() : "";
		if (s == null) {
			feld = addRenderableWidget(new EditBox(font, x + 14, y + 94, B - 28, 20, Stil.t("koop.adresse"))); feld.setMaxLength(120); feld.setHint(Component.literal(NETZ ? "name.e4mc.link" : "192.168.0.20:25565")); feld.setValue(adresse); feld.setResponder(t -> adresse = t.trim());
			addRenderableWidget(new Stil.Knopf(x + 14, y + H - 38, 148, 26, Stil.t("koop.beitreten"), true, this::beitreten)); addRenderableWidget(new Stil.Knopf(x + 168, y + H - 38, B - 182, 26, Stil.t("koop.suchen"), false, () -> minecraft.setScreen(new JoinMultiplayerScreen(this))));
		} else {
			addRenderableWidget(new Stil.Knopf(x + 14, y + H - 38, 188, 26, Stil.t(offen ? "koop.kopieren" : "koop.oeffnen"), true, () -> { if (offen) minecraft.keyboardHandler.setClipboard(netz.isEmpty() ? meine : netz); else { netz = ""; fehler = false; seit = net.minecraft.Util.getMillis(); s.publishServer(GameType.ADVENTURE, false, HttpUtil.getAvailablePort()); rebuildWidgets(); } }));
			addRenderableWidget(new Stil.Knopf(x + 208, y + H - 38, B - 222, 26, Stil.t("menue.zurueck"), false, this::onClose));
		}
	}
	private void beitreten() { if (ServerAddress.isValidAddress(adresse) && !adresse.isEmpty()) { Licht.vorladen(); ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(adresse), new ServerData("Clutch", adresse, ServerData.Type.OTHER), false, null); } }
	/** Adresse dieses Rechners im eigenen Netz. */
	private static String eigene() {
		try { for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) if (n.isUp() && !n.isLoopback() && !n.isVirtual()) for (InetAddress a : Collections.list(n.getInetAddresses())) if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress(); } catch (SocketException e) { de.clutch.Clutch.LOG.warn("Adresse nicht gefunden", e); }
		return "127.0.0.1";
	}
	@Override public void renderBackground(GuiGraphics g, int mx, int my, float t) {
		Stil.grund(g, this); Stil.kasten(g, x, y, B, H, Stil.FLAECHE); g.fill(x, y, x + B, y + 3, Stil.AKZENT); Stil.gross(g, font, title, x + 14, y + 12, 2, Stil.TEXT);
		boolean da = server() != null, offen = !meine.isEmpty(); String art = !NETZ ? "" : !offen ? "" : !netz.isEmpty() ? ".netz" : fehler || net.minecraft.Util.getMillis() - seit > 25000 ? ".wlan" : ".warten"; g.drawWordWrap(font, Stil.t((!da ? "koop.hilfe.bei" : offen ? "koop.hilfe.offen" : "koop.hilfe.auf") + (NETZ && !offen ? ".netz" : art)), x + 14, y + 36, B - 28, 0xFFD6DCE2);
		if (!offen) return; if (netz.isEmpty()) { Stil.gross(g, font, Component.literal(meine), x + 14, y + 112, 2, Stil.GELB); return; }
		Stil.gross(g, font, Component.literal(netz), x + 14, y + 104, font.width(netz) * 2 > B - 28 ? 1 : 2, Stil.GELB); g.drawString(font, Stil.t("koop.wlan", meine), x + 14, y + 128, 0xFF9AA4AE);
	}
	@Override public void onClose() { minecraft.setScreen(von); }
}
