package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Jeder Einsatz ist eine Folge von CLUTCH TV: Kamerateam und Drohne laufen mit, die Zuschauerzahl steigt und fällt, der Moderator kommentiert. */
public final class Regie {
	/** Arten von Netz.Film: Zwischenstand, Beginn mit Klappe, Schnitt am Ende; ab AUS ein Ereignis. */
	public static final int STAND = 0, START = 1, SCHNITT = 2, NEBENBEI = 3, AUS = 10, KOPF = 11, FEST = 12, GERETTET = 13, LEISE = 14, ALARM = 15, FUND = 16, GETROFFEN = 17, BOSS = 18, TUER = 19, LANGWEILIG = 20, SCHRITT = 21, KNALL = 22, LUFT = 23, ANKUNFT = 60;
	private static final int[] PLUS = { 7000, 10000, 15000, 32000, 19000, 24000, 13000, 9000, 42000, 9000, 0, 12000, 21000, 48000 };
	private static Regie an; private static int gesprochen;

	private final Mission m; private final List<net.minecraft.world.entity.Entity> team = new ArrayList<>(); private final boolean still; private double zuschauer; private int spitze, ruhe, warten = 160;

	private Regie(Mission m, boolean still) { this.m = m; this.still = still; zuschauer = 70000 + Math.min(300, Sicherung.profil(m.wer).mehr[Netz.FANS]) * 300 + m.welt.random.nextInt(12000); spitze = (int) zuschauer; }
	/** Klappe: Der Einsatz geht auf Sendung. titel und ziel sind Textschlüssel oder Text. */
	static void start(Mission m, String titel, String ziel) {
		leeren(); an = new Regie(m, m.nebenbei()); an.senden(an.still ? NEBENBEI : START, titel, ziel); ServerPlayer p = m.wer; double r = Math.toRadians(p.getYRot());
		for (int i = 0; i < 2; i++) { Filmteam f = Clutch.FILMTEAM.create(m.welt); f.rolle(i); double s = i == 0 ? 1.7 : -1.7; f.moveTo(p.getX() + Math.sin(r) * 3.4 + Math.cos(r) * s, p.getY(), p.getZ() - Math.cos(r) * 3.4 + Math.sin(r) * s, p.getYRot(), 0); if (!m.welt.noCollision(f, f.getBoundingBox())) f.setPos(p.position()); an.team.add(f); m.welt.addFreshEntity(f); }
		Drohne d = Clutch.DROHNE.create(m.welt); d.setPos(p.getX() + Math.sin(r) * 4, p.getY() + 5, p.getZ() - Math.cos(r) * 4); an.team.add(d); m.welt.addFreshEntity(d);
	}
	static boolean kennt(net.minecraft.world.entity.Entity e) { return an != null && Mission.an == an.m && an.team.contains(e); }
	/** Wem Kamera und Drohne gerade folgen. */
	static ServerPlayer held() { return an == null || Mission.an == null ? null : Mission.an.wer; }
	private void senden(int art, String a, String b) { m.jeder(p -> ServerPlayNetworking.send(p, new Netz.Film(art, (int) zuschauer, a, b))); }
	/** Zusatzgeld für die höchste Zuschauerzahl. */
	public static int praemie(int spitze) { return Math.max(0, spitze - 60000) / 1600; }

	static void ereignis(int art) {
		if (an == null || Mission.an != an.m) return; Regie r = an; if (art == GETROFFEN && r.ruhe < 60) return; r.zuschauer += PLUS[art - AUS] * (0.8 + r.m.welt.random.nextDouble() * 0.4) * Math.max(0.35, 1.25 - r.zuschauer / 700000); r.spitze = Math.max(r.spitze, (int) r.zuschauer); r.ruhe = 0; r.senden(art, "", ""); r.kommentar(art);
	}
	/** Merkt sich, dass gerade jemand spricht, damit der Moderator nicht dazwischenredet. */
	static void gesprochen(int takte) { gesprochen = takte; }
	private void kommentar(int art) {
		if (gesprochen > 0 || warten > 0 || m.k.id().equals("villa") || m.welt.random.nextInt(5) == 0) return; warten = 20 * 20;
		m.jeder(p -> Auftrag.funk(p, moderator(p), "clutch.mod." + art + "." + p.getRandom().nextInt(3)));
	}
	/** Nach dem Finale führt jemand anderes durch die Sendung. */
	static String moderator(ServerPlayer p) { List<Stadt.Plan> l = Stadt.A.missionen(); for (int i = 0; i < l.size(); i++) if (l.get(i).id().equals("villa") && Sicherung.profil(p).best[i] > 0) return "clutch.mod.neu"; return "clutch.mod.name"; }

	static void takt(net.minecraft.server.MinecraftServer s) {
		if (gesprochen > 0) gesprochen--; if (an == null) return; if (Mission.an != an.m) { leeren(); return; } Regie r = an; if (r.warten > 0) r.warten--; if (r.m.ende >= 0) return;
		r.ruhe++; if (s.getTickCount() % 20 != 0) return; double basis = 60000 + r.m.welt.random.nextInt(9000); r.zuschauer += (basis - r.zuschauer) * (r.ruhe > 20 * 40 ? 0.012 : 0.0035) + (r.m.welt.random.nextDouble() - 0.45) * 1400;
		if (r.ruhe / 20 % 55 == 54) { r.senden(LANGWEILIG, "", ""); r.kommentar(LANGWEILIG); } else r.senden(STAND, "", "");
	}
	/** Schnitt! Rechnet die Folge ab. */
	static void schluss(boolean geschafft) {
		if (an == null || Mission.an != an.m) return; Regie r = an; int geld = geschafft ? praemie(r.spitze) : 0; r.zuschauer = r.spitze; r.senden(r.still ? NEBENBEI + 1 : SCHNITT, geschafft ? "1" : "0", "" + geld);
		r.m.jeder(p -> { Sicherung.Profil f = Sicherung.profil(p); f.mehr[Netz.QUOTE] = Math.max(f.mehr[Netz.QUOTE], r.spitze / 1000); if (geschafft) f.mehr[Netz.FANS] += r.spitze / 20000; f.geld += geld; Sicherung.melden(p); });
	}
	static void leeren() { if (an != null) an.team.forEach(net.minecraft.world.entity.Entity::discard); an = null; }

	/** Freier Platz hinter dem Helden, für Leute, die den Anschluss verloren haben. */
	static Vec3 hinten(ServerPlayer p, double seite) { double r = Math.toRadians(p.getYRot()); Vec3 v = p.position().add(Math.sin(r) * 2.6 + Math.cos(r) * seite, 0, -Math.cos(r) * 2.6 + Math.sin(r) * seite); return p.level().noCollision(Clutch.FILMTEAM.getDimensions().makeBoundingBox(v)) && !p.level().isEmptyBlock(BlockPos.containing(v).below()) ? v : p.position(); }
}
