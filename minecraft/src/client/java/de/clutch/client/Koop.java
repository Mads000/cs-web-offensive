package de.clutch.client;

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
class Koop extends Screen {
	private static String adresse = ""; private final Screen von; private EditBox feld; private String meine = ""; private int x, y; private static final int B = 330, H = 186;
	Koop(Screen von) { super(Stil.t("koop")); this.von = von; }
	private IntegratedServer server() { return minecraft.getSingleplayerServer(); }

	@Override protected void init() {
		x = (width - B) / 2; y = (height - H) / 2; IntegratedServer s = server(); boolean offen = s != null && s.isPublished(); meine = offen ? eigene() + ":" + s.getPort() : "";
		if (s == null) {
			feld = addRenderableWidget(new EditBox(font, x + 14, y + 94, B - 28, 20, Stil.t("koop.adresse"))); feld.setMaxLength(120); feld.setHint(Component.literal("192.168.0.20:25565")); feld.setValue(adresse); feld.setResponder(t -> adresse = t.trim());
			addRenderableWidget(new Stil.Knopf(x + 14, y + H - 38, 148, 26, Stil.t("koop.beitreten"), true, this::beitreten)); addRenderableWidget(new Stil.Knopf(x + 168, y + H - 38, B - 182, 26, Stil.t("koop.suchen"), false, () -> minecraft.setScreen(new JoinMultiplayerScreen(this))));
		} else {
			addRenderableWidget(new Stil.Knopf(x + 14, y + H - 38, 188, 26, Stil.t(offen ? "koop.kopieren" : "koop.oeffnen"), true, () -> { if (offen) minecraft.keyboardHandler.setClipboard(meine); else { s.publishServer(GameType.ADVENTURE, false, HttpUtil.getAvailablePort()); rebuildWidgets(); } }));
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
		boolean da = server() != null, offen = !meine.isEmpty(); g.drawWordWrap(font, Stil.t(!da ? "koop.hilfe.bei" : offen ? "koop.hilfe.offen" : "koop.hilfe.auf"), x + 14, y + 36, B - 28, 0xFFD6DCE2);
		if (offen) Stil.gross(g, font, Component.literal(meine), x + 14, y + 112, 2, Stil.GELB);
	}
	@Override public void onClose() { minecraft.setScreen(von); }
}
