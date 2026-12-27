package de.clutch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Autos der Stadt: fahrender Verkehr, geparkte Wagen und das eigene Fahrzeug des Spielers. */
final class Verkehr {
	private static final int AUTOS = 12; private static final double SPUR = 2.5;
	private static final Map<String, List<Kante>> NETZ = new HashMap<>(); private static final List<Kante> KANTEN = new ArrayList<>();
	private static final List<Fahrzeug> fahrend = new ArrayList<>(); private static final Map<Integer, Fahrzeug> geparkt = new HashMap<>(); private static final Set<Integer> weg = new HashSet<>();

	/** Eine Straße in einer Richtung; punkte liegen schon auf der rechten Spur. */
	record Kante(String von, String nach, List<Vec3> punkte) { }
	static {
		for (Stadt.Strasse s : Stadt.A.strassen()) for (int r = 0; r < 2; r++) {
			List<int[]> p = new ArrayList<>(s.p()); if (r == 1) java.util.Collections.reverse(p); List<Vec3> l = new ArrayList<>();
			for (int i = 0; i < p.size(); i++) { int[] a = p.get(Math.max(0, i - 1)), b = p.get(Math.min(p.size() - 1, i + 1)), m = p.get(i); double dx = b[0] - a[0], dz = b[1] - a[1], d = Math.max(0.01, Math.hypot(dx, dz)); l.add(new Vec3(m[0] / 10.0 - dz / d * SPUR, Stadt.Y0 + 5, m[1] / 10.0 + dx / d * SPUR)); }
			Kante k = new Kante(r == 0 ? s.a() : s.b(), r == 0 ? s.b() : s.a(), l); KANTEN.add(k); NETZ.computeIfAbsent(k.von, x -> new ArrayList<>()).add(k);
		}
	}

	/** Fahrt eines Stadtbewohners oder Flüchtenden durch das Straßennetz. */
	static final class Fahrt {
		private Kante kante; private int i; private final float reise; private int eile; Runnable halt;
		Fahrt(Kante k, int ab, float reise) { kante = k; i = ab; this.reise = reise; }
		void eilig() { eile = 200; }
		void takt(Fahrzeug f) {
			if (eile > 0) eile--; Vec3 z = kante.punkte.get(i), d = z.subtract(f.position()).multiply(1, 0, 1); double weit = d.length();
			if (weit < 1.2 + f.tempo) { if (++i >= kante.punkte.size()) { if (halt != null) { f.fahrt = null; f.tempo = 0; halt.run(); return; } naechste(f); } z = kante.punkte.get(i); d = z.subtract(f.position()).multiply(1, 0, 1); weit = d.length(); }
			float will = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), dreh = Mth.wrapDegrees(will - f.getYRot()), soll = (eile > 0 ? reise * 1.8f : reise) * (Math.abs(dreh) > 25 ? 0.45f : 1);
			if (halt != null) { double rest = weit; for (int n = i + 1; n < kante.punkte.size(); n++) rest += kante.punkte.get(n).distanceTo(kante.punkte.get(n - 1)); soll = (float) Math.min(soll, 0.06 + rest * 0.05); } else if (!f.flucht && f.versperrt(2 + f.tempo * 9)) soll = 0; else if (f.flucht) soll *= f.leben() < 40 ? 0.75f : 1;
			f.tempo += Mth.clamp(soll - f.tempo, -0.07f, 0.018f); if (weit < 0.01) return; double s = Math.min(f.tempo, weit); f.setYRot(f.getYRot() + Mth.clamp(dreh, -9, 9) * Math.min(1, f.tempo * 4)); f.setPos(f.getX() + d.x / weit * s, z.y, f.getZ() + d.z / weit * s);
		}
		private void naechste(Fahrzeug f) {
			i = 0; List<Kante> l = NETZ.getOrDefault(kante.nach, List.of()), a = l.stream().filter(k -> !k.nach.equals(kante.von) || k.punkte.size() != kante.punkte.size()).toList(); RandomSource r = f.getRandom();
			if (a.isEmpty()) a = l; if (a.isEmpty()) { f.discard(); f.getPassengers().forEach(net.minecraft.world.entity.Entity::discard); return; } kante = a.get(r.nextInt(a.size()));
		}
	}
	private static Object[] naechstePunkt(Vec3 o, double min, double max, RandomSource z) {
		for (int n = 0; n < 40; n++) { Kante k = KANTEN.get(z.nextInt(KANTEN.size())); int i = z.nextInt(k.punkte.size()); double d = k.punkte.get(i).distanceTo(o); if (d > min && d < max) return new Object[] { k, i }; } return null;
	}
	private static Object[] amNaechsten(Vec3 o) { Object[] r = null; double n = 1e9; for (Kante k : KANTEN) for (int i = 0; i < k.punkte.size() - 1; i++) { double d = k.punkte.get(i).distanceToSqr(o); if (d < n) { n = d; r = new Object[] { k, i }; } } return r; }
	private static void stellen(Fahrzeug f, Kante k, int i) { Vec3 p = k.punkte.get(i), q = k.punkte.get(Math.min(i + 1, k.punkte.size() - 1)), v = k.punkte.get(Math.max(0, i - 1)); f.moveTo(p.x, p.y, p.z, (float) Math.toDegrees(Math.atan2(-(q.x - v.x), q.z - v.z)), 0); }

	static void takt(ServerLevel w, ServerPlayer p, boolean nacht) {
		RandomSource z = w.random; boolean fern = Mission.fern(p) && !Mission.an.unterwegs();
		fahrend.removeIf(f -> { if (f.isRemoved()) return true; if (f.fahrt != null && (fern || f.distanceToSqr(p) > 150 * 150)) { weg(f); return true; } return f.fahrt == null; });
		geparkt.values().removeIf(f -> { if (f.isRemoved()) return true; if (fern || f.distanceToSqr(p) > 120 * 120) { f.discard(); return true; } return false; }); if (fern) return;
		if (fahrend.size() < (nacht ? AUTOS / 2 : AUTOS)) { Object[] o = naechstePunkt(p.position(), p.tickCount < 200 ? 24 : 55, 125, z); if (o != null) {
			Kante k = (Kante) o[0]; int i = (int) o[1]; Vec3 v = k.punkte.get(i); if (w.isPositionEntityTicking(BlockPos.containing(v)) && w.getEntitiesOfClass(Fahrzeug.class, new net.minecraft.world.phys.AABB(v, v).inflate(9)).isEmpty()) {
				int[] art = { 1, 1, 0, 4, 4, 6, 3, 2, 5, 1 }; int a = art[z.nextInt(art.length)]; Fahrzeug f = Clutch.FAHRZEUG.create(w).machen(a, a == Fahrzeug.TAXI ? 6 : a == Fahrzeug.POLIZEI ? 2 : z.nextInt(Fahrzeug.FARBEN.length)); stellen(f, k, i); f.fahrt = new Fahrt(k, Math.min(i + 1, k.punkte.size() - 1), 0.34f + z.nextFloat() * 0.12f); w.addFreshEntity(f); fahrer(w, f, 4 + z.nextInt(12)); fahrend.add(f); } } }
		int neu = 0; for (int i = 0; i < Stadt.A.autos().size() && neu < 2; i++) { double[] a = Stadt.A.autos().get(i); if (geparkt.containsKey(i) || weg.contains(i) || Math.hypot(a[0] - p.getX(), a[1] - p.getZ()) > 90 || !w.isPositionEntityTicking(BlockPos.containing(a[0], Stadt.Y0 + 5, a[1]))) continue; Fahrzeug f = Clutch.FAHRZEUG.create(w).machen(a.length > 3 ? (int) a[3] : new int[] { 1, 0, 1, 6, 2, 1, 3 }[i % 7], a.length > 3 ? 1 : i * 3 % Fahrzeug.FARBEN.length); f.moveTo(a[0], Stadt.Y0 + 5, a[1], (float) a[2] + (a.length > 3 ? 0 : i % 2 * 180), 0); f.parkplatz = i; w.addFreshEntity(f); geparkt.put(i, f); neu++; }
	}
	static void fahrer(ServerLevel w, Fahrzeug f, int haut) { Passant k = Clutch.PASSANT.create(w); k.moveTo(f.getX(), f.getY(), f.getZ(), f.getYRot(), 0); k.haut(haut); k.fest(Passant.FAHRER, ""); w.addFreshEntity(k); k.startRiding(f, true); }
	static void weg(Fahrzeug f) { List.copyOf(f.getPassengers()).forEach(e -> { if (e instanceof Passant) e.discard(); }); f.discard(); }
	/** Der Spieler hat sich diesen Wagen genommen. */
	static void genommen(Fahrzeug f) { fahrend.remove(f); if (f.parkplatz >= 0) { weg.add(f.parkplatz); geparkt.remove(f.parkplatz); f.parkplatz = -1; } }
	static void raeumen() { fahrend.forEach(Verkehr::weg); fahrend.clear(); geparkt.values().forEach(Fahrzeug::discard); geparkt.clear(); }
	static void leeren() { fahrend.clear(); geparkt.clear(); weg.clear(); }

	/** Fluchtwagen, der von hier aus durch die Stadt rast. */
	static Fahrzeug fliehen(ServerLevel w, Vec3 ab, int art, int farbe) {
		Object[] o = amNaechsten(ab); Kante k = (Kante) o[0]; int i = (int) o[1]; Fahrzeug f = Fahrzeug.neu(w, art, farbe); stellen(f, k, i); f.flucht = true; f.fahrt = new Fahrt(k, i + 1, 0.72f); w.addFreshEntity(f); fahrer(w, f, 5); return f;
	}
	/** Wagen, der Verstärkung bringt: kommt aus bis zu 90 Metern heran und hält an der Stelle, die zu am nächsten liegt. */
	static Fahrzeug bringen(ServerLevel w, Vec3 zu, Runnable angekommen) {
		Object[] o = amNaechsten(zu); Kante k = (Kante) o[0]; List<Vec3> l = new ArrayList<>(k.punkte.subList(0, (int) o[1] + 1)); String von = k.von;
		for (int i = 0; i < 4 && laenge(l) < 90; i++) { String v = von; Kante d = KANTEN.stream().filter(e -> e.nach.equals(v) && !e.von.equals(k.nach)).findFirst().orElse(null); if (d == null) break; l.addAll(0, d.punkte); von = d.von; }
		while (l.size() > 3 && w.players().stream().anyMatch(p -> p.position().distanceToSqr(l.getLast()) < 18 * 18)) l.removeLast();      // nicht direkt vor den Füßen halten
		while (l.size() > 3 && !w.isPositionEntityTicking(BlockPos.containing(l.getFirst()))) l.removeFirst();
		while (l.size() > 2 && laenge(l.subList(1, l.size())) > 90) l.remove(0); if (l.size() < 2) l.add(0, l.get(0).add(0.1, 0, 0));
		Kante q = new Kante("", "", l); Fahrzeug f = Fahrzeug.neu(w, Fahrzeug.TRANSPORTER, 1); stellen(f, q, 0); f.fahrt = new Fahrt(q, 1, 0.8f); f.fahrt.halt = angekommen; w.addFreshEntity(f); fahrer(w, f, 5); return f;
	}
	private static double laenge(List<Vec3> l) { double n = 0; for (int i = 1; i < l.size(); i++) n += l.get(i).distanceTo(l.get(i - 1)); return n; }
	/** Stellt ein Fahrzeug für den Spieler auf freien Platz in seiner Nähe. */
	static Fahrzeug holen(ServerPlayer p, int art, int farbe) {
		ServerLevel w = p.serverLevel(); for (Fahrzeug f : w.getEntitiesOfClass(Fahrzeug.class, p.getBoundingBox().inflate(200), f -> f.besitzer == p && f.getPassengers().isEmpty())) f.discard();
		Fahrzeug f = Fahrzeug.neu(w, art, farbe); f.besitzer = p; float y = p.getYRot() * Mth.DEG_TO_RAD;
		for (double d = 4; d < 9; d += 1.5) for (int s = 0; s < 8; s++) { double a = y + (s % 2 == 0 ? 1 : -1) * (s + 1) / 2 * 0.7, x = p.getX() - Math.sin(a) * d, z = p.getZ() + Math.cos(a) * d; f.moveTo(x, p.getY(), z, p.getYRot() + 90, 0); if (w.noCollision(f, f.getBoundingBox().inflate(0.6, 0, 0.6).move(0, 0.05, 0)) && !w.noCollision(f, f.getBoundingBox().move(0, -0.6, 0)) && w.canSeeSky(f.blockPosition().above())) { w.addFreshEntity(f); return f; } }
		Object[] o = amNaechsten(p.position()); stellen(f, (Kante) o[0], (int) o[1]); if (f.distanceToSqr(p) > 60 * 60) return null; w.addFreshEntity(f); return f;
	}
	static void kaufen(ServerPlayer p, int art, int farbe) {
		if (art < 0 || art >= Fahrzeug.TYPEN.size() || farbe < 0 || farbe >= Fahrzeug.FARBEN.length || Mission.fern(p) || p.isPassenger()) return; Sicherung.Profil f = Sicherung.profil(p); int preis = Fahrzeug.TYPEN.get(art).preis();
		if ((f.autos >> art & 1) == 0) { if (f.geld < preis) { Mission.sagen(p, "clutch.garage.arm", net.minecraft.ChatFormatting.RED); return; } f.geld -= preis; f.autos |= 1 << art; Sicherung.melden(p); }
		Fahrzeug a = holen(p, art, farbe); if (a == null) Mission.sagen(p, "clutch.garage.platz", net.minecraft.ChatFormatting.RED); else net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Netz.Punkt(a.getBlockX(), a.getBlockZ()));
	}
	private Verkehr() { }
}
