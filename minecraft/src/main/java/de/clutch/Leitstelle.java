package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Die Leitstelle weiß, was in der Stadt ansteht, und ruft an. Wer annimmt, rückt mit Team und Einsatzwagen aus; am Ort beginnt der Einsatz. */
final class Leitstelle {
	/** Arten neben denen aus Modi: eine Mission der Geschichte. */
	private static final int MISSION = 100;
	record Ruf(int modus, int nr, String name, String text, int x, int z) { }
	private static final class Stand { final List<Ruf> liste = new ArrayList<>(); Ruf offen; int bis, naechster = 45; }
	private static final Map<UUID, Stand> STAND = new HashMap<>(); private static final int KLINGELT = 28, LISTE = 3;

	static void leeren() { STAND.clear(); }
	static void vergessen(ServerPlayer p) { STAND.remove(p.getUUID()); }
	private static Stand von(ServerPlayer p) { return STAND.computeIfAbsent(p.getUUID(), k -> new Stand()); }

	/** Einmal je Sekunde für jeden, der gerade nicht im Einsatz ist. */
	static void takt(ServerPlayer p) {
		Stand s = von(p); while (s.liste.size() < LISTE) { Ruf r = neu(p, s); if (r == null) break; s.liste.add(r); }
		if (s.offen != null) { if (--s.bis <= 0) { s.offen = null; s.naechster = 120 + p.getRandom().nextInt(90); weg(p); Auftrag.funk(p, "clutch.funk.zentrale", "clutch.leit.verpasst"); } return; }
		if (Testmodus.ist() || --s.naechster > 0 || p.containerMenu != p.inventoryMenu || Bahn.unten(p)) return; anrufen(p);
	}
	static void anrufen(ServerPlayer p) {
		Stand s = von(p); while (s.liste.size() < LISTE) { Ruf r = neu(p, s); if (r == null) return; s.liste.add(r); } s.offen = s.liste.get(p.getRandom().nextInt(s.liste.size())); s.bis = KLINGELT; Ruf r = s.offen;
		ServerPlayNetworking.send(p, new Netz.Anruf(r.name, r.text, KLINGELT, r.x, r.z)); p.playNotifySound(Clutch.TON_ANRUF, SoundSource.PLAYERS, 0.7f, 1);
	}
	private static void weg(ServerPlayer p) { ServerPlayNetworking.send(p, new Netz.Anruf("", "", 0, 0, 0)); }
	/** a: 0 ablehnen, 1 annehmen. */
	static void antwort(ServerPlayer p, int a) { Stand s = von(p); Ruf r = s.offen; if (r == null) return; s.offen = null; s.naechster = 200 + p.getRandom().nextInt(120); weg(p); if (a == 1) ausruecken(p, r); else { s.liste.remove(r); Auftrag.funk(p, "clutch.funk.zentrale", "clutch.leit.nein"); } }
	/** Gespräch mit der Einsatzleitung: was gerade ansteht. */
	static void ansprechen(ServerPlayer p, Passant k) {
		Stand s = von(p); List<Rede.Wahl> l = new ArrayList<>(); if (!Mission.im(p)) for (Ruf r : s.liste) l.add(new Rede.Wahl(Component.translatable("clutch.leit.wahl", Component.translatable(r.name), (int) Math.hypot(r.x - p.getX(), r.z - p.getZ())), q -> ausruecken(q, r)));
		l.add(new Rede.Wahl(Component.translatable("clutch.rede.tschuess"), q -> { })); Rede.zeigen(p, k, Component.translatable(l.size() > 1 ? "clutch.leit.liste" : "clutch.leit.nichts"), l);
	}

	private static Ruf neu(ServerPlayer p, Stand s) {
		for (int i = 0; i < 30; i++) { Ruf r = wuerfeln(p, new Random()); if (r != null && s.liste.stream().noneMatch(o -> o.name.equals(r.name))) return r; } return null;
	}
	private static Ruf wuerfeln(ServerPlayer p, Random z) {
		Sicherung.Profil f = Sicherung.profil(p); int w = z.nextInt(100); boolean bande = Modi.seite(p) == 1;
		if (w < 24 && !bande) {                                                   // die nächste Folge der Geschichte
			List<Stadt.Plan> l = Stadt.A.missionen(); for (int i = 0; i < l.size(); i++) if (f.best[i] == 0 && !l.get(i).id().equals("villa") && !l.get(i).id().equals("wohn")) { Stadt.Plan k = l.get(i); return new Ruf(MISSION, i, "clutch.m." + k.id(), "clutch.leit.folge", k.sammeln()[0], k.sammeln()[2]); }
		}
		if (w < 62 && !bande) { int nr = z.nextInt(Modi.STREIFEN); int[] o = nr == 3 || nr == 5 ? Modi.gehweg(z, p.getX(), p.getZ(), 90, 240) : ort(z, p); if (o == null) return null; return new Ruf(Modi.STREIFE, nr, "clutch.streife." + nr, "clutch.streife." + nr + ".ruf", o[0], o[2]); }
		if (w < 82) { int nr = z.nextInt(Modi.LOHN.length); int[] o; if (nr == 1) { int[] v = Stadt.A.juwelier().vor(); o = v; } else o = Stadt.A.missionen().stream().filter(m -> m.id().equals(nr == 0 ? "bank" : "villa")).findFirst().get().sammeln(); return new Ruf(Modi.UEBERFALL, nr, (bande ? "clutch.coup." : "clutch.ueberfall.") + nr, bande ? "clutch.leit.coup" : "clutch.leit.raub", o[0], o[2]); }
		int nr = z.nextInt(Modi.GESUCHTE.length); int[] o = ort(z, p); return o == null ? null : new Ruf(Modi.FAHNDUNG, nr, (bande ? "clutch.befreiung." : "clutch.fahndung.") + nr, bande ? "clutch.leit.befreiung" : "clutch.leit.fahndung", o[0], o[2]);
	}
	/** Gehweg vor einem Haus, in dem etwas los sein kann, nicht gleich nebenan. */
	private static int[] ort(Random z, ServerPlayer p) { List<Stadt.Versteck> l = Stadt.A.verstecke(); for (int i = 0; i < 20; i++) { int[] k = l.get(z.nextInt(l.size())).kasten(); double x = (k[0] + k[2]) / 2.0, y = (k[1] + k[3]) / 2.0; if (Math.hypot(x - p.getX(), y - p.getZ()) > 90) return Modi.gehweg(z, x, y, 0, 70); } return null; }

	/** Einsatzwagen vor die Tür, Team an Bord, Blaulicht an. */
	private static void ausruecken(ServerPlayer p, Ruf r) {
		if (Mission.im(p) || Mission.an != null) { Mission.sagen(p, "clutch.laeuft", ChatFormatting.RED); return; } Stand s = von(p); s.liste.remove(r); s.naechster = 240; if (r.modus == MISSION) { Anfahrt.mission(p, r.nr, 0); return; } Runnable los = () -> beginnen(p, r); double weit = Math.hypot(r.x - p.getX(), r.z - p.getZ()); if (weit < 60) { los.run(); return; }
		Werk w = Modi.neu("anfahrt", p); w.name = r.name; w.team = 3; w.schritte.add(p.isPassenger() ? "clutch.leit.anfahrt.auto" : "clutch.leit.anfahrt"); int[] z = Modi.strasse(r.x, r.z, 0); Modi.teil(w, 1, Werk.ZIEL, z[0], Stadt.Y0 + 5, z[1]); Modi.teil(w, 1, Werk.FUNK, new int[] { r.x, 5, r.z }).sagt("clutch.funk.zentrale", r.text);
		if (!p.isPassenger()) { double[] h = halle(p); Werk.Teil f = Modi.teil(w, 1, Werk.FAHRZEUG, h[0], Stadt.Y0 + 5, h[1]); f.yaw = (float) h[2]; f.waffe = Fahrzeug.EINSATZ; f.haut = 1; }
		Auftrag a = Auftrag.starten(p, w); if (a == null) return; a.nachher = los; ServerPlayNetworking.send(p, new Netz.Punkt(z[0], z[1])); p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8f, 1.2f);
	}
	/** In der Station steht der Wagen in der Halle, sonst auf der nächsten Straße. */
	static double[] halle(ServerPlayer p) { Stadt.Station h = Stadt.A.station(); if (Math.hypot(p.getX() - h.wagen().get(0)[0], p.getZ() - h.wagen().get(0)[1]) < 75) return h.wagen().get(0); int[] o = Modi.strasse(p.getX(), p.getZ(), 0); return new double[] { o[0], o[1], o[2] }; }
	private static void beginnen(ServerPlayer p, Ruf r) { if (r.modus == MISSION) Mission.starten(p, r.nr, 0); else if (r.modus == Modi.STREIFE) Modi.streife(p, r.nr, r.x, r.z); else Modi.starten(p, r.modus, r.nr); }
	private Leitstelle() { }
}
