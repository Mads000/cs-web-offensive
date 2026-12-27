package de.clutch;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Eigene Missionen und Nebenaufträge direkt in der Stadt bauen: Personen und Dinge setzen, Blöcke umbauen, testen, als Datei speichern. */
public final class Editor {
	/** Befehle vom Bild; bei WERT und TEIL steht im Text Feld und Wert, getrennt durch einen Tabulator. */
	public static final int OEFFNEN = 0, SETZEN = 1, LOESCHEN = 2, SCHRITT = 3, WERT = 4, TEIL = 5, WAHL = 6, SPEICHERN = 7, TESTEN = 8, BEENDEN = 9, DATEIWEG = 10, SPIELEN = 11;
	public static final String START = "start", WAGEN = "wagen", GEBER = "geber";
	/** Was das Bild wissen muss. */
	public static final class Stand { public Werk werk; public int ab = 1, wahl = -1, bloecke; public boolean gespeichert = true; }
	private static Editor an; private static final Gson G = new Gson();

	private final ServerPlayer p; private final Werk w; private final Stand stand = new Stand(); private final List<Entity> figuren = new ArrayList<>(); private final Set<BlockPos> beruehrt = new HashSet<>(); private boolean testet; private Vec3 ort; private float yaw;
	private Editor(ServerPlayer p, Werk w) { this.p = p; this.w = w; ort = p.position(); }
	static boolean im(ServerPlayer p) { return an != null && an.p == p && !an.testet; }

	static void befehl(ServerPlayer p, int was, String text) {
		if (!Stadt.ist(p.level())) return;
		if (was == OEFFNEN) { if (Mission.im(p)) { Mission.sagen(p, "clutch.laeuft", ChatFormatting.RED); return; } if (an != null) an.beenden(); Werk w = finden(text); boolean neu = w == null; if (neu) { w = new Werk(); w.name = "Neue Mission"; w.autor = p.getGameProfile().getName(); w.lohn = 100; w.eigen = true; } an = new Editor(p, w); an.auf(!neu); return; }
		if (was == SPIELEN) { Werk w = finden(text); if (w != null && an == null) Auftrag.starten(p, w); return; }
		if (was == DATEIWEG) { Werk w = finden(text); if (w != null && (an == null || !an.w.id.equals(w.id))) try { w.loeschen(); Leben.neuOrdnen(); } catch (IOException e) { Clutch.LOG.error("Mission lässt sich nicht löschen", e); } return; }
		if (im(p)) an.tun(was, text);
	}
	static boolean kennt(Entity e) { return an != null && an.figuren.contains(e); }
	private static Werk finden(String id) { return id.isEmpty() ? null : Werk.eigene().stream().filter(w -> w.id.equals(id)).findFirst().orElse(null); }

	/** Anfangen oder nach einem Testlauf weitermachen. */
	private void auf(boolean hin) {
		testet = false; if (p.isPassenger()) p.stopRiding(); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); p.getInventory().clearContent(); new Bauen(p.serverLevel(), w.steine).setzen(true); w.steine.forEach(s -> beruehrt.add(new BlockPos(s.x(), s.y(), s.z())));
		double[] o = w.start != null ? w.start : !w.teile.isEmpty() ? new double[] { w.teile.get(0).x, w.teile.get(0).y, w.teile.get(0).z } : null; if (hin && o != null) p.teleportTo(p.serverLevel(), o[0], o[1] + 1, o[2], p.getYRot(), 20); zeigen(); melden();
	}
	private void melden() { stand.werk = kopie(w); stand.werk.steine = List.of(); stand.bloecke = steine().size(); ServerPlayNetworking.send(p, new Netz.Editor(0, G.toJson(stand))); }
	private static Werk kopie(Werk w) { Werk k = G.fromJson(G.toJson(w), Werk.class); k.eigen = true; return k; }
	/** Umgebaute Blöcke: überall, wo Hand angelegt wurde und es anders aussieht als in der Stadt. */
	private List<Werk.Stein> steine() {
		List<Werk.Stein> l = new ArrayList<>(); for (BlockPos b : beruehrt) { if (l.size() >= Werk.STEINE || !Werk.drin(b.getX(), b.getY(), b.getZ())) continue; BlockState s = p.serverLevel().getBlockState(b); if (s != Stadt.urzustand(b)) l.add(new Werk.Stein(b.getX(), b.getY(), b.getZ(), BlockStateParser.serialize(s))); }
		l.sort(java.util.Comparator.comparingInt(Werk.Stein::y).thenComparingInt(Werk.Stein::x).thenComparingInt(Werk.Stein::z)); return l;
	}
	/** Der Spieler hat hier gebaut oder etwas entfernt; Türen und Betten reichen in die Nachbarblöcke. */
	static void gebaut(net.minecraft.world.entity.player.Player p, BlockPos b) { if (an != null && an.p == p && !an.testet) for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, -2, -2), b.offset(2, 2, 2))) if (q.distManhattan(b) <= 2) an.beruehrt.add(q.immutable()); }

	private void tun(int was, String text) {
		String[] f = text.split("\t", 2); String wert = f.length > 1 ? f[1] : "";
		try {
			switch (was) {
				case SETZEN -> setzen(text);
				case WAHL -> { stand.wahl = blick(); melden(); return; }
				case LOESCHEN -> { int i = text.isEmpty() ? blick() : stand.wahl; if (i < 0) { Mission.sagen(p, "clutch.editor.nichts", ChatFormatting.GRAY); return; } if (i < w.teile.size()) w.teile.remove(i); else if (i == w.teile.size()) w.start = null; else if (i == w.teile.size() + 1) w.wagen = null; else { w.geber = null; w.neben = false; } stand.wahl = -1; p.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.5f, 1); }
				case SCHRITT -> stand.ab = Math.clamp(zahl(text), 1, Werk.SCHRITTE);
				case WERT -> { wert(f[0], wert); stand.gespeichert = false; if (f[0].equals("name") || f[0].equals("text") || f[0].startsWith("schritt")) return; }
				case TEIL -> { Werk.Teil t = teil(stand.wahl); if (t == null) return; teil(t, f[0], wert); stand.gespeichert = false; if (f[0].equals("text") || f[0].equals("name")) return; }
				case SPEICHERN -> { speichern(); }
				case TESTEN -> { testen(); return; }
				case BEENDEN -> { beenden(); return; }
				default -> { return; }
			}
		} catch (NumberFormatException e) { return; }
		w.pruefen(); if (was != SPEICHERN && was != SCHRITT) stand.gespeichert = false; zeigen(); melden();
	}
	private static int zahl(String s) { return Integer.parseInt(s.trim()); }
	private Werk.Teil teil(int i) { return i < 0 ? null : i < w.teile.size() ? w.teile.get(i) : i == w.teile.size() + 2 ? w.geber : null; }
	private void wert(String feld, String v) {
		switch (feld) {
			case "name" -> w.name = v; case "text" -> w.text = v; case "uhr" -> w.uhr = zahl(v); case "frist" -> w.frist = zahl(v); case "lohn" -> w.lohn = zahl(v); case "team" -> w.team = zahl(v); case "seite" -> w.seite = zahl(v);
			default -> { if (!feld.startsWith("schritt")) return; int i = Math.clamp(zahl(feld.substring(7)), 0, Werk.SCHRITTE - 1); while (w.schritte.size() <= i) w.schritte.add(""); w.schritte.set(i, v); }
		}
		w.pruefen();
	}
	private void teil(Werk.Teil t, String feld, String v) {
		switch (feld) { case "name" -> t.name = v; case "text" -> t.text = v; case "haut" -> t.haut = Math.floorMod(zahl(v), 16); case "waffe" -> t.waffe = Math.floorMod(zahl(v), 9); case "zeit" -> t.zeit = zahl(v); case "ab" -> t.ab = zahl(v); case "yaw" -> t.yaw = zahl(v); case "wache" -> t.wache = v.equals("1"); case "alarm" -> t.alarm = v.equals("1"); default -> { } }
		w.pruefen();
	}
	/** Punkt am Boden, auf den der Spieler schaut. */
	private void setzen(String art) {
		Vec3 a = p.getEyePosition(), b = a.add(p.getLookAngle().scale(60)); BlockHitResult h = p.serverLevel().clip(new ClipContext(a, b, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)); if (h.getType() != HitResult.Type.BLOCK) { Mission.sagen(p, "clutch.editor.weit", ChatFormatting.RED); return; }
		Vec3 o = h.getDirection() == Direction.UP ? h.getLocation() : Vec3.atBottomCenterOf(h.getBlockPos().relative(h.getDirection())); BlockPos u = BlockPos.containing(o); for (int i = 0; i < 6 && h.getDirection() != Direction.UP && p.serverLevel().isEmptyBlock(u.below()); i++) { u = u.below(); o = o.subtract(0, 1, 0); }
		float y = Math.round((p.getYRot() + 180) / 15f) * 15f; double x = Math.round(o.x * 4) / 4.0, z = Math.round(o.z * 4) / 4.0;
		switch (art) {
			case START -> w.start = new double[] { x, o.y, z, p.getYRot() }; case WAGEN -> w.wagen = new double[] { x, o.y, z };
			case GEBER -> { w.geber = new Werk.Teil(Werk.PERSON, x, o.y, z, y); w.geber.haut = 5; w.neben = true; }
			default -> {
				if (!Werk.ARTEN.contains(art) || w.teile.size() >= Werk.HOECHSTENS) return; Werk.Teil t = new Werk.Teil(art, x, o.y, z, y); t.ab = stand.ab; var r = p.getRandom();
				switch (art) {
					case Werk.TAETER, Werk.BOSS, Werk.GESUCHTER -> { t.haut = r.nextInt(3); t.waffe = new int[] { 7, 1, 8, 0, 2 }[r.nextInt(5)]; } case Werk.GEISEL, Werk.PERSON -> t.haut = 4 + r.nextInt(12); case Werk.HALTEN -> t.zeit = 10; case Werk.BEUTE -> t.zeit = 6; case Werk.FAHRZEUG -> { t.yaw = p.getYRot(); t.waffe = 0; } case Werk.FLUCHT -> t.waffe = 1;
					case Werk.TUER -> { Direction d = p.getDirection(); t.x = u.getX() + 0.5; t.z = u.getZ() + 0.5; t.waffe = d.getAxis() == Direction.Axis.Z ? 1 : 0; t.yaw = d.toYRot(); } default -> { }
				}
				w.teile.add(t); stand.wahl = w.teile.size() - 1;
			}
		}
		p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.6f, 1.4f);
	}
	/** Nummer dessen, worauf der Spieler schaut: Teile, danach Start, Wagen, Auftraggeber. */
	private int blick() {
		Vec3 a = p.getEyePosition(), r = p.getLookAngle(); int n = -1; double best = 0.12; for (int i = 0; i < figuren.size(); i++) { Entity e = figuren.get(i); if (e == null) continue; Vec3 v = e.position().add(0, Math.min(1, e.getBbHeight() / 2), 0).subtract(a); double d = v.length(); if (d > 50) continue; double w0 = v.normalize().subtract(r).length() - 0.5 / Math.max(1, d); if (w0 < best) { best = w0; n = i; } } return n;
	}

	// ── Anzeige in der Welt ──
	private void zeigen() {
		raeumen(); for (Werk.Teil t : w.teile) figuren.add(figur(t, t.ab + "  ", t.ab == stand.ab)); figuren.add(w.start == null ? null : figur(new Werk.Teil(START, w.start[0], w.start[1], w.start[2], (float) w.start[3]), "", true)); figuren.add(w.wagen == null ? null : figur(new Werk.Teil(WAGEN, w.wagen[0], w.wagen[1], w.wagen[2], 0), "", true)); Werk.Teil g = w.geber; figuren.add(g == null ? null : figur(g, "geber", true));
	}
	private void raeumen() { figuren.forEach(e -> { if (e != null) e.discard(); }); figuren.clear(); }
	private Entity figur(Werk.Teil t, String vor, boolean hell) {
		var welt = p.serverLevel(); boolean geber = vor.equals("geber"); Entity e = switch (t.art) {
			case Werk.TAETER, Werk.BOSS, Werk.GESUCHTER -> { Taeter a = Clutch.TAETER.create(welt); a.haut(t.art.equals(Werk.BOSS) ? 3 : t.haut); a.bewaffnen(Auftrag.waffe(t.waffe)); yield a; }
			case Werk.GEISEL -> { Geisel a = Clutch.GEISEL.create(welt); a.haut(t.haut); yield a; } case Werk.PERSON -> { Passant a = Clutch.PASSANT.create(welt); a.haut(t.haut); yield a; }
			case Werk.SCHEIBE -> Clutch.SCHEIBE.create(welt); case Werk.FAHRZEUG, Werk.FLUCHT -> Fahrzeug.neu(welt, t.waffe % Fahrzeug.TYPEN.size(), t.haut % Fahrzeug.FARBEN.length); case Werk.HELI -> Fahrzeug.neu(welt, Fahrzeug.HELI, 1); case Werk.VERSTAERKUNG -> Fahrzeug.neu(welt, Fahrzeug.TRANSPORTER, 1);
			default -> { Ding d = Clutch.DING.create(welt); d.art(switch (t.art) { case Werk.BEWEIS -> Ding.BEWEIS; case Werk.KOFFER, Werk.ATTRAPPE -> Ding.KOFFER; case Werk.BEUTE -> Ding.BEUTE; case Werk.HALTEN, Werk.TUER, Werk.FUNK -> Ding.HALTEN; default -> Ding.ZIEL; }); yield d; }
		};
		e.moveTo(t.x, t.y, t.z, t.yaw, 0); e.setInvulnerable(true); e.setNoGravity(true); if (e instanceof Mob m) { m.setNoAi(true); m.setYHeadRot(t.yaw); m.yBodyRot = t.yaw; }
		Component c = Component.literal(geber ? "" : vor).append(Component.translatable("clutch.editor.art." + (geber ? GEBER : t.art))); if (!t.name.isBlank()) c = c.copy().append(": ").append(Component.translatable(t.name)); e.setCustomName(c.copy().withStyle(hell ? ChatFormatting.GOLD : ChatFormatting.GRAY)); e.setCustomNameVisible(true); welt.addFreshEntity(e); return e;
	}

	private void speichern() {
		w.steine = steine(); w.fassung = 1; w.pruefen(); if (w.name.isBlank()) w.name = "Neue Mission";
		try { w.speichern(); stand.gespeichert = true; Leben.neuOrdnen(); p.sendSystemMessage(Component.translatable("clutch.editor.gespeichert", w.id + ".json").withStyle(ChatFormatting.GREEN)); } catch (IOException e) { Clutch.LOG.error("Mission lässt sich nicht speichern", e); Mission.sagen(p, "clutch.editor.fehler", ChatFormatting.RED); }
	}
	private void testen() {
		w.steine = steine(); w.pruefen(); Werk k = kopie(w); ort = p.position(); yaw = p.getYRot(); raeumen(); testet = true; p.getAbilities().flying = false; p.setGameMode(GameType.ADVENTURE); if (k.start == null) k.start = new double[] { p.getX(), boden(), p.getZ(), p.getYRot() }; k.neben = false; k.id = ""; k.eigen = true; ServerPlayNetworking.send(p, new Netz.Editor(0, "")); if (Auftrag.starten(p, k) == null) auf(false);
	}
	private double boden() { BlockPos b = p.blockPosition(); while (b.getY() > Stadt.Y0 - 5 && p.serverLevel().isEmptyBlock(b.below())) b = b.below(); return b.getY(); }
	private void beenden() {
		w.steine = steine(); new Bauen(p.serverLevel(), w.steine).setzen(false); raeumen(); an = null; ServerPlayNetworking.send(p, new Netz.Editor(0, "")); p.getAbilities().flying = false; p.setGameMode(GameType.ADVENTURE); Leben.heim(p);
	}
	/** Nach einem Testlauf geht es dort weiter, wo man war. */
	static void takt() { if (an != null && an.testet && Mission.an == null) { an.p.teleportTo(an.p.serverLevel(), an.ort.x, an.ort.y, an.ort.z, an.yaw, 20); an.auf(false); } }
	static void verlassen(ServerPlayer p) { if (an != null && an.p == p) { an.raeumen(); if (!an.testet) new Bauen(p.serverLevel(), an.steine()).setzen(false); an = null; p.setGameMode(GameType.ADVENTURE); } }
}
