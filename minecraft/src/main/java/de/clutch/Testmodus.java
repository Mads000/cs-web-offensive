package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Alles zum Ausprobieren. Gilt nur in der eigenen Testwelt, der normale Spielstand bleibt unberührt. */
public final class Testmodus {
	/** So heißt die Testwelt; daran erkennt sie auch der Server. */
	public static final String WELT = "Clutch Test";
	/** Schalter, je ein Bit. */
	public static final int UNVERWUNDBAR = 1, MUNITION = 2, FLIEGEN = 4, SCHNELL = 8, STARK = 16, UNSICHTBAR = 32, STARR = 64, OHNE_ZEIT = 128, OHNE_LEUTE = 256, OHNE_AUTOS = 512;
	/** Befehle; der zweite Wert steht dahinter. */
	public static final int SCHALTER = 0, GELD = 1, AUTOS = 2, HEILEN = 3, NEU = 4, ORT = 5, WEGPUNKT = 6, EINSATZ = 7, AUFTRAG = 8, WEITER = 9, GESCHAFFT = 10, GEGNER = 11, RAEUMEN = 12, FAHRZEUG = 13, EINGANG = 14, VIERTEL = 15, ANGRIFF = 16, HAUS = 17, ANRUF = 18, STREIFE = 19, ACTION = 20;
	private static int an = UNVERWUNDBAR | MUNITION; private static boolean welt;

	static void pruefen(MinecraftServer s) { welt = s.isSingleplayer() && WELT.equals(s.getWorldData().getLevelName()); }
	static void leeren() { welt = false; an = UNVERWUNDBAR | MUNITION; }
	static boolean ist() { return welt; }
	static boolean an(int bit) { return welt && (an & bit) != 0; }
	static void melden(ServerPlayer p) { ServerPlayNetworking.send(p, new Netz.Pruefung(welt ? an : -1)); }

	static void takt(MinecraftServer s) {
		if (!welt) return; int t = s.getTickCount();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			boolean f = an(FLIEGEN), sonst = p.gameMode.getGameModeForPlayer() == GameType.CREATIVE || p.isSpectator();
			if (!sonst && p.getAbilities().mayfly != f) { p.getAbilities().mayfly = f; if (!f) p.getAbilities().flying = false; p.onUpdateAbilities(); }
			double v = an(SCHNELL) ? 0.22 : 0.1; var a = p.getAttribute(Attributes.MOVEMENT_SPEED); if (a.getBaseValue() != v) { a.setBaseValue(v); p.getAbilities().setFlyingSpeed(an(SCHNELL) ? 0.14f : 0.05f); p.onUpdateAbilities(); }
			if (an(UNVERWUNDBAR) && p.getHealth() < p.getMaxHealth()) p.setHealth(p.getMaxHealth());
			if (an(MUNITION) && t % 10 == 0) for (Granate g : Clutch.GRANATEN) if (p.getInventory().getItem(3 + g.art).getCount() < g.vorrat) p.getInventory().setItem(3 + g.art, new ItemStack(g, g.vorrat));
		}
	}

	static void befehl(ServerPlayer p, int was, int b) {
		if (!welt || !Stadt.ist(p.level())) return; Sicherung.Profil f = Sicherung.profil(p);
		switch (was) {
			case SCHALTER -> { an ^= b & 1023; melden(p); }
			case GELD -> { f.geld = b < 0 ? 0 : Math.min(9_999_999, f.geld + b); Sicherung.melden(p); }
			case AUTOS -> { f.autos = (1 << Fahrzeug.TYPEN.size()) - 1; Sicherung.melden(p); }
			case HEILEN -> { p.setHealth(p.getMaxHealth()); p.clearFire(); for (int i = 0; i < 2; i++) if (p.getInventory().getItem(i).getItem() instanceof Waffe w) { p.getInventory().getItem(i).set(Clutch.MAGAZIN, w.w.magazin()); p.getInventory().getItem(i).set(Clutch.RESERVE, w.w.reserve()); } }
			case NEU -> { Sicherung.neu(p); Leben.ausruesten(p, 2); Sicherung.melden(p); }
			case ORT -> { Stadt.Ort o = Stadt.A.orte().get(Sicherung.grenze(b, Stadt.A.orte().size())); hin(p, o.x(), o.z()); }
			case WEGPUNKT -> hin(p, b >> 12 & 4095, b & 4095);
			case EINGANG -> { Stadt.Eingang e = Stadt.A.missionen().get(Sicherung.grenze(b, Stadt.A.missionen().size())).eingaenge().get(0); weg(p); BlockPos o = Stadt.platz(e.ort()); p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY(), o.getZ() + 0.5, e.yaw(), 0); }
			case EINSATZ -> { beenden(p); Mission.starten(p, b & 255, b >> 8); }
			case AUFTRAG -> { List<Werk> l = Leben.auftraege(); if (b >= 0 && b < l.size()) { beenden(p); Werk w = l.get(b); double[] o = w.start; if (o == null && w.geber != null) p.teleportTo(p.serverLevel(), w.geber.x, w.geber.y, w.geber.z + 1, 180, 0); Auftrag.starten(p, w); } }
			case WEITER -> { if (Mission.im(p) && Mission.an.ende < 0) Mission.an.ueberspringen(); else Mission.sagen(p, "clutch.test.keine", net.minecraft.ChatFormatting.GRAY); }
			case GESCHAFFT -> { if (Mission.im(p) && Mission.an.ende < 0) Mission.an.gewonnen(); else Mission.sagen(p, "clutch.test.keine", net.minecraft.ChatFormatting.GRAY); }
			case VIERTEL -> { for (int i = 0; i < Stadt.A.viertel().size(); i++) f.mehr[Netz.VIERTEL] |= 1 << i; Gebiet.herstellen(p); Sicherung.melden(p); }
			case HAUS -> { weg(p); int[] o; if (b >= 7) { Stadt.Station a = Stadt.A.station(); if (b < 10) { double[] v = b == 7 ? a.start() : b == 8 ? new double[] { Stadt.A.hochbahn().halte().get(1).x(), Stadt.A.hochbahn().y(), Stadt.A.hochbahn().halte().get(1).z() } : new double[] { Stadt.A.drehorte().get(0)[0] + 5, 5, Stadt.A.drehorte().get(0)[2] + 5 }; p.teleportTo(p.serverLevel(), v[0], v[1] + Stadt.Y0, v[2], b == 7 ? 90 : 135, 0); } return; } if (b < 3) { Stadt.Wohnung h = Stadt.A.wohnungen().get(Math.max(0, b)); if (!Wohnung.eigen(f.mehr, b)) { f.geld += h.preis(); Wohnung.tun(p, b, Wohnung.KAUFEN); } o = h.tisch(); } else { Stadt.Casino c = Stadt.A.casino(); Stadt.Club u = Stadt.A.club(); o = b == 3 ? c.tuer() : b == 6 ? new int[] { Stadt.A.bahn().stationen().get(0).mitte(), Stadt.A.bahn().steig(), 666 } : b == 4 ? new int[] { u.tuer()[0] + 6, u.tuer()[1], u.tuer()[2] } : new int[] { 652, 5, 700 }; } BlockPos z = Stadt.platz(o); p.teleportTo(p.serverLevel(), z.getX() + 0.5, z.getY(), z.getZ() + 0.5, b < 3 ? p.getYRot() : b == 3 ? 0 : 270, 0); }
			case ANRUF -> Leitstelle.anrufen(p);
			case STREIFE -> { beenden(p); Modi.starten(p, Modi.STREIFE, b); }
			case ACTION -> aktion(p, b);
			case ANGRIFF -> Gebiet.bedrohen(p, -1);
			case GEGNER -> gegner(p, Math.clamp(b, 1, 20));
			case RAEUMEN -> { if (Mission.im(p)) for (Taeter t : List.copyOf(Mission.an.taeter)) if (t.frei() && !t.boss) t.hurt(p.damageSources().source(Clutch.SCHUSS, p), 999); }
			case FAHRZEUG -> { f.autos |= 1 << Math.clamp(b, 0, Fahrzeug.TYPEN.size() - 1); Sicherung.melden(p); Verkehr.kaufen(p, b, b); }
			default -> { }
		}
	}
	/** Alles aus der Action-Seite einzeln auslösen. */
	private static void aktion(ServerPlayer p, int b) {
		ServerLevel w = p.serverLevel(); Vec3 v = p.position().add(p.getViewVector(1).multiply(1, 0, 1).normalize().scale(12)); int[] o = Modi.draussen(new java.util.Random(), v.x, v.z, 0, 14);
		switch (b) {
			case 0, 1, 2 -> Hubschrauber.zeigen(p, b == 0 ? Hubschrauber.POLIZEI : b == 1 ? Hubschrauber.TV : Hubschrauber.SWAT);
			case 3 -> { double[] a = Stadt.A.station().landeplatz(); weg(p); p.teleportTo(w, a[0] + 5, a[1] + Stadt.Y0, a[2] + 5, 135, 0); }
			case 4, 5, 6 -> { if (!Mission.im(p)) { Werk k = new Werk(); k.name = "clutch.test.uebung"; k.neben = true; k.team = 1; Modi.teil(k, 1, Werk.ZIEL, p.getX() + 300, 5, p.getZ()); if (b == 6) Modi.teil(k, 1, Werk.HELI, p.getX(), p.getY(), p.getZ()); if (Auftrag.starten(p, k) == null || b == 6) return; } if (b == 4) Mission.luft(p); else if (b == 5) Mission.an.verstaerken(p.position(), 3); else Mission.an.luftangriff(); }
			case 7 -> { if (o != null) for (int i = 0; i < 3; i++) Knall.aufstellen(w, Stadt.platz(o).offset(i % 2, 0, i / 2)); }
			case 8 -> Knall.zuenden(w, (o == null ? v : Vec3.atBottomCenterOf(Stadt.platz(o))).add(0, 1, 0), p, 1.2f);
			case 12 -> { beenden(p); Ankunft.starten(p); }
			case 9, 10, 11 -> { beenden(p); Anfahrt.vergessen(); Anfahrt.mission(p, b == 9 ? 3 : b == 10 ? 5 : 4, 0); }
			default -> { }
		}
	}
	private static void weg(ServerPlayer p) { if (p.isPassenger()) p.stopRiding(); }
	private static void beenden(ServerPlayer p) { if (Mission.im(p)) Mission.an.schliessen(false); }
	/** Auf den nächsten Gehweg zu dieser Stelle. */
	private static void hin(ServerPlayer p, int x, int z) {
		int[] n = null; for (int[] o : Stadt.A.gehweg()) if (n == null || Math.hypot(o[0] - x, o[2] - z) < Math.hypot(n[0] - x, n[2] - z)) n = o;
		weg(p); BlockPos b = Stadt.platz(n); p.teleportTo(p.serverLevel(), b.getX() + 0.5, b.getY(), b.getZ() + 0.5, p.getYRot(), 0);
	}
	/** Gegner vor dem Spieler: im laufenden Einsatz dazu, sonst als kleine Übung. */
	private static void gegner(ServerPlayer p, int n) {
		ServerLevel w = p.serverLevel(); List<Vec3> l = new ArrayList<>(); var r = p.getRandom();
		for (int i = 0; i < 300 && l.size() < n; i++) {
			double a = p.getYRot() * Mth.DEG_TO_RAD + (r.nextDouble() - 0.5) * (i < 150 ? 1.4 : 6), d = 7 + r.nextDouble() * 12; BlockPos b = BlockPos.containing(p.getX() - Math.sin(a) * d, p.getY() + 2, p.getZ() + Math.cos(a) * d);
			for (int k = 0; k < 6 && w.isEmptyBlock(b.below()); k++) b = b.below(); Vec3 v = Vec3.atBottomCenterOf(b);
			if (!w.isEmptyBlock(b.below()) && w.noCollision(Clutch.TAETER.getDimensions().makeBoundingBox(v)) && l.stream().noneMatch(o -> o.distanceToSqr(v) < 2)) l.add(v);
		}
		if (l.isEmpty()) { Mission.sagen(p, "clutch.test.platz", net.minecraft.ChatFormatting.RED); return; }
		if (Mission.im(p)) { for (Vec3 v : l) { Taeter t = Clutch.TAETER.create(w); t.haut(r.nextInt(3)); t.bewaffnen(Mission.W[r.nextInt(Mission.W.length)]); t.wache = true; t.moveTo(v.x, v.y, v.z, p.getYRot() + 180, 0); t.setYHeadRot(p.getYRot() + 180); Mission.an.taeter.add(t); w.addFreshEntity(t); } return; }
		Werk k = new Werk(); k.name = "clutch.test.uebung"; k.neben = true; int[] waffen = { 7, 1, 2, 3, 8, 7 };
		for (int i = 0; i < l.size(); i++) { Vec3 v = l.get(i); Werk.Teil t = new Werk.Teil(); t.ab = 1; t.art = Werk.TAETER; t.x = v.x; t.y = v.y; t.z = v.z; t.yaw = p.getYRot() + 180; t.haut = i % 3; t.waffe = waffen[i % 6]; t.wache = i % 2 == 0; k.teile.add(t); }
		Auftrag.starten(p, k);
	}
	private Testmodus() { }
}
