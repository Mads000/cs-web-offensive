package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Der allererste Start: Ankunft am Filmset als neuer Darsteller. Limousine, roter Teppich, Rundgang über die Drehorte, dann die eigene Rolle. */
final class Ankunft {
	static final int BEREIT = 4, WEITER = 5, ENDE = 99;
	private static final int STADT = 0, TEPPICH = 1, FALKO = 2, DREHORT = 3, STUNT = 4, STATION = 5, ROLLE = 6;
	private static final int[] DAUER = { 170, 125, 270, 190, 200, 240, 150 };
	/** Nur einer kommt gerade an. */
	private static Ankunft an;
	private final UUID wer; private int bild = -1, zeit, warten; private boolean laeuft; private final List<Entity> leute = new ArrayList<>(); private Fahrzeug wagen; private Passant falko; private Hubschrauber heli; private Vec3 mitte = Vec3.ZERO;
	private Ankunft(ServerPlayer p) { wer = p.getUUID(); }

	static void erstesMal(ServerPlayer p) { if (Sicherung.profil(p).mehr[Netz.GESEHEN] == 0 && !Testmodus.ist() && Mission.an == null && p.server.getPlayerList().getPlayers().stream().allMatch(q -> q == p)) starten(p); }
	static void starten(ServerPlayer p) { leeren(); an = new Ankunft(p); an.naechstes(p); }
	static void leeren() { if (an != null) an.aufraeumen(); an = null; }
	static boolean kennt(Entity e) { return an != null && an.leute.contains(e); }
	static boolean dabei(ServerPlayer p) { return an != null && an.wer.equals(p.getUUID()); }
	static void antwort(ServerPlayer p, int was) { if (!dabei(p)) return; if (was == BEREIT) an.los(p); else if (was == WEITER) an.fertig(p); }
	static void takt(net.minecraft.server.MinecraftServer s) {
		if (an == null) return; ServerPlayer p = s.getPlayerList().getPlayer(an.wer); if (p == null || !Stadt.ist(p.level())) { leeren(); return; }
		if (!an.laeuft) { if (++an.warten > 300) an.los(p); return; } an.spielen(p, p.serverLevel(), an.zeit++); if (an != null && an.zeit > DAUER[an.bild]) an.naechstes(p);
	}
	private void los(ServerPlayer p) { laeuft = true; zeit = 0; }

	private void naechstes(ServerPlayer p) {
		if (++bild >= DAUER.length) { fertig(p); return; } laeuft = false; warten = 0; ServerLevel w = p.serverLevel(); Stadt.Station st = Stadt.A.station(); boolean da = bild == TEPPICH || bild == FALKO || bild == ROLLE; if (p.isPassenger()) p.stopRiding(); if (bild == DREHORT || bild == STATION || bild == ROLLE) aufraeumen();
		String fahrt = switch (bild) {
			case STADT -> { hin(p, 670.5, 5, 541, 180); wagen = Fahrzeug.neu(w, Fahrzeug.LIMO, 1); wagen.moveTo(638, Stadt.Y0 + 5, 553.5, -90, 0); w.addFreshEntity(wagen); leute.add(wagen); yield "748,72,618,662,18,512;704,52,590,667,16,518;671.5,22,570,669,9,535;671.5,8.4,561,668,6.4,550"; }
			case TEPPICH -> { hin(p, 670, 5, 551.5, 180); falko = darsteller(w, 670.5, 529.3, 0, 33, "Falko"); yield "669.2,6.7,544.6,670,6.2,551.5;668.6,6.9,537,670,6.2,543.5;667.8,6.9,529.2,670,6.2,533.6"; }
			case FALKO -> { hin(p, 670, 5, 532.3, 180); if (wagen != null) wagen.discard(); yield "667.8,6.9,535.2,670.6,6.4,529.4;668.7,6.8,533.6,670.6,6.5,529.4"; }
			case DREHORT -> { hin(p, 436, 5, 536, 180); yield "438.5,8.6,535,435.5,6.2,524;435,7.6,532,435.8,6.4,523.5"; }
			case STUNT -> {
				int[] b = Stadt.A.missionen().stream().filter(m -> m.id().equals("bank")).findFirst().get().sammeln(); Vec3 o = Vec3.atBottomCenterOf(Stadt.platz(b)); int[] f = Modi.draussen(new Random(4), o.x, o.z, 3, 12); mitte = f == null ? o : Vec3.atBottomCenterOf(Stadt.platz(f)); hin(p, mitte.x, 5, mitte.z, 0); heli = Hubschrauber.kreisen(w, Hubschrauber.TV, () -> mitte, 17, 13, 400);
				for (int i = 0; i < 2; i++) { Passant k = darsteller(w, mitte.x + 6 + i * 1.5, mitte.z + 3 + i, 120, 1 + i, ""); k.haltung(Figur.WACHE); } yield weg(w, mitte);
			}
			case STATION -> { hin(p, st.start()[0], 5, st.start()[2], 90); yield "707.8,7.7,679.2,704.5,6.3,681.9;707,7,680.4,704.5,6.5,681.9"; }
			default -> { hin(p, st.start()[0], 5, st.start()[2], 90); for (int i = 0; i < 2; i++) darsteller(w, st.start()[0] + 1.6, st.start()[2] + (i == 0 ? 1.5 : -1.5), 90, 1 + i, "").haltung(Figur.WACHE); yield "703.8,6.6,667.8,708.5,6.4,664.5;704.6,6.5,663.4,708.5,6.4,664.5"; }
		};
		p.setInvisible(!da); String[] t = { "", "", "falko.0;falko.1;falko.2", "drehort.0;drehort.1", "stunt.0;stunt.1", "mara.0;mara.1", "" };
		ServerPlayNetworking.send(p, new Netz.Film(Regie.ANKUNFT + bild, DAUER[bild], t[bild], fahrt));
	}
	/** Bogen um die Mitte, auf dem die Kamera alles frei sieht. */
	private static String weg(ServerLevel w, Vec3 m) {
		Vec3 z = m.add(0, 1.5, 0); double best = -1, wo = 0; for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12, n = 0; for (int k = -2; k < 3; k++) { Vec3 o = punkt(m, a + k * 0.16, 15, 4); HitResult h = w.clip(new ClipContext(z, o, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())); n += h.getType() == HitResult.Type.MISS ? 20 : h.getLocation().distanceTo(z); } if (n > best) { best = n; wo = a; } }
		StringBuilder s = new StringBuilder(); for (int k = -1; k < 2; k++) { Vec3 o = punkt(m, wo + k * 0.26, 15 - k, 4); s.append(k < 0 ? "" : ";").append(o.x).append(',').append(o.y - Stadt.Y0).append(',').append(o.z).append(',').append(m.x).append(',').append(m.y + 3.5 - Stadt.Y0).append(',').append(m.z); } return s.toString();
	}
	private static Vec3 punkt(Vec3 m, double a, double weit, double hoch) { return m.add(Math.cos(a) * weit, hoch, Math.sin(a) * weit); }
	private static void hin(ServerPlayer p, double x, double y, double z, float yaw) { p.teleportTo(p.serverLevel(), x, y + Stadt.Y0, z, yaw, 0); p.resetFallDistance(); }
	private Passant darsteller(ServerLevel w, double x, double z, float yaw, int haut, String name) { Passant k = Clutch.PASSANT.create(w); leute.add(k); k.moveTo(x, Stadt.Y0 + 5, z, yaw, 0); k.setYHeadRot(yaw); k.yBodyRot = yaw; k.haut(haut); k.fest(Passant.WARTET, name); k.setNoAi(true); w.addFreshEntity(k); return k; }

	private void spielen(ServerPlayer p, ServerLevel w, int t) {
		if (bild <= FALKO && t % 9 == 0) { boolean links = w.random.nextBoolean(); w.sendParticles(ParticleTypes.FLASH, links ? 663.4 : 676.6, Stadt.Y0 + 6.7, 536.5 + w.random.nextInt(5) * 2, 1, 0, 0, 0, 0); if (t % 27 == 0) for (Passant k : w.getEntitiesOfClass(Passant.class, new net.minecraft.world.phys.AABB(655, 60, 530, 685, 75, 550), k -> k.rolle() == Passant.FAN)) k.winken(); }
		switch (bild) {
			case STADT -> { double u = Mth.clamp((t - 50) / 95.0, 0, 1), e = 1 - (1 - u) * (1 - u); wagen.setPos(638 + e * 28.5, Stadt.Y0 + 5, 553.5); wagen.setYRot(-90); if (t == 158) p.setInvisible(false); }
			case FALKO -> falko.haltung(t < 24 ? Figur.WINKT : Figur.REDET);
			case STUNT -> { for (int i = 0; i < 3; i++) if (t == 45 + i * 28) Knall.schau(w, mitte.add(i * 2.5 - 2.5, 0.6, i % 2 * 2 - 4)); }
			default -> { }
		}
	}
	private void aufraeumen() { leute.forEach(Entity::discard); leute.clear(); if (heli != null) { heli.discard(); heli = null; } }
	private void fertig(ServerPlayer p) {
		aufraeumen(); an = null; p.setInvisible(false); if (!Testmodus.ist()) Sicherung.profil(p).mehr[Netz.GESEHEN] = 1; Sicherung.melden(p); Leben.heim(p); ServerPlayNetworking.send(p, new Netz.Film(Regie.ANKUNFT + ENDE, 0, "", ""));
	}
}
