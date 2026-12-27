package de.clutch;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Alles, was in der offenen Stadt außerhalb der Einsätze passiert: Ankommen, Ausrüstung, Passanten, Figuren in der Zentrale. */
final class Leben {
	private static final int LEUTE = 34; static final int CLUBPREIS = 12000, CLUBGELD = 14; private static final long[] UHR = { 9600, 12300, 18000 };
	private static final List<Passant> passanten = new ArrayList<>(); private static final Puppe[] puppen = new Puppe[Clutch.SKINS];

	/** Fester Platz in der Stadt: Verkäufer, Auftraggeber, Leute auf Bänken, Straßenmusik, Filmklappen. */
	record Fest(int rolle, String name, int haut, double x, double y, double z, float yaw, int laden, Werk werk) { }
	private static List<Fest> feste = List.of(); private static final java.util.Map<Fest, net.minecraft.world.entity.Entity> da = new java.util.HashMap<>(); private static List<Werk> stadtauftraege;
	/** Stellt alle festen Plätze zusammen; nach dem Speichern eines eigenen Nebenauftrags erneut. */
	static void neuOrdnen() {
		if (stadtauftraege == null) stadtauftraege = Werk.stadt(); List<Fest> l = new ArrayList<>(); int i = 0;
		for (Stadt.Laden a : Stadt.A.laeden()) l.add(new Fest(Passant.LADEN, "clutch.laden." + a.art(), 4 + i++ * 5 % 12, a.x(), Stadt.Y0 + 5, a.z(), a.yaw(), a.art(), null));
		for (double[] b : Stadt.A.baenke()) { i++; if (i % 3 != 0) l.add(new Fest(Passant.SITZER, "", 4 + i * 7 % 12, b[0], Stadt.Y0 + b[1], b[2], (float) b[3], 0, null)); }
		List<Werk> alle = new ArrayList<>(stadtauftraege); for (Werk w : Werk.eigene()) if (w.neben && w.geber != null) alle.add(w);
		for (Werk w : alle) if (w.geber != null) { l.add(new Fest(Passant.GEBER, w.geber.name.isBlank() ? "clutch.laden.geber" : w.geber.name, w.geber.haut, w.geber.x, w.geber.y, w.geber.z, w.geber.yaw, 0, w)); }
		for (int k = 0; k + 60 < Stadt.A.gehweg().size(); k += 97) {
			int[] o = Stadt.A.gehweg().get(k); i++; double x = o[0] + 0.5, y = o[1] + Stadt.Y0, z = o[2] + 0.5;
			if (k % 5 == 0) { l.add(new Fest(Passant.MUSIKER, "clutch.laden.musiker", 4 + i % 12, x, y, z, 0, 0, null)); l.add(new Fest(Passant.TAENZER, "", 4 + (i + 5) % 12, x + 1.6, y, z + 1.6, 150, 0, null)); l.add(new Fest(Passant.TAENZER, "", 4 + (i + 8) % 12, x - 1.4, y, z + 1.8, 210, 0, null)); }
			else { l.add(new Fest(Passant.WARTET, "", 4 + i % 12, x, y, z, 90, 0, null)); if (k % 2 == 0) l.add(new Fest(Passant.WARTET, "", 4 + (i + 3) % 12, x - 1.3, y, z, 270, 0, null)); }
		}
		Stadt.Casino c = Stadt.A.casino(); Stadt.Club d = Stadt.A.club(); i = 0;
		for (int[] o : c.personal()) { int art = i < 4 ? Passant.CROUPIER : i < 7 ? Passant.GEBERIN : Passant.CASINOBAR; l.add(new Fest(Passant.PERSONAL, art == Passant.CASINOBAR ? "clutch.club.bar" : "", 29, o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5, o[3], art, null)); i++; }
		for (int[] o : c.gaeste()) l.add(new Fest(o[4] == 1 ? Passant.SITZER : Passant.WARTET, "", 4 + i++ * 5 % 12, o[0] + 0.5, o[1] + Stadt.Y0 + (o[4] == 1 ? 0.45 : 0), o[2] + 0.5, o[3], 0, null));
		for (double[] o : d.personal()) l.add(new Fest(Passant.PERSONAL, "clutch.club.bar", 16 + i++ % 5, o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5, (float) o[3], Passant.CLUBBAR, null));
		l.add(new Fest(Passant.PERSONAL, "clutch.club.dj", 18, d.dj()[0] + 0.5, d.dj()[1] + Stadt.Y0, d.dj()[2] + 0.5, d.dj()[3], Passant.DJ, null)); l.add(new Fest(Passant.PERSONAL, "clutch.club.vip", 30, d.vip()[0] + 0.5, d.vip()[1] + Stadt.Y0, d.vip()[2] + 0.5, 0, Passant.VIP, null));
		for (int[] o : d.gaeste()) l.add(new Fest(Passant.SITZER, "", 4 + i++ * 5 % 12, o[0] + 0.5, o[1] + Stadt.Y0 + 0.45, o[2] + 0.5, o[3], 0, null));
		for (int[] o : d.tanz()) l.add(new Fest(Passant.TAENZER, "", 4 + i++ * 7 % 12, o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5, o[3], 0, null));
		for (int[] o : d.buehne()) l.add(new Fest(Passant.TRUPPE, "", 16 + o[4], o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5, o[3], 0, null));
		for (double[] o : d.pool()) l.add(new Fest(Passant.GAST, "", 21 + i++ % 8, o[0], o[1] + Stadt.Y0, o[2], (float) o[3], o[4] == 0 ? 0 : (int) o[4] + 1, null));
		for (Stadt.Halt h : Stadt.A.bahn().stationen()) if (!h.k().equals("geist")) for (int k = 0; k < 5; k++) l.add(new Fest(Passant.WARTET, "", 4 + i++ * 5 % 12, h.x0() + 6.5 + k * 11, Bahn.steig(), 664.5 + k * 7 % 4, 180, 0, null));
		for (double[] o : Stadt.A.station().leute()) { int art = (int) o[4]; l.add(new Fest(Passant.POLIZIST, art == 1 ? "clutch.leit.name" : "", art == 1 ? 29 : 1 + i++ % 2, o[0], o[1] + Stadt.Y0, o[2], (float) o[3], art, null)); }
		for (double[] o : Stadt.A.drehorte()) { int art = (int) o[4]; l.add(new Fest(art < 10 ? Passant.CREW : Passant.FAN, "", art < 10 ? 31 + i++ % 2 : 4 + i++ * 5 % 12, o[0], o[1] + Stadt.Y0, o[2], (float) o[3], art, null)); }
		feste = l; da.values().forEach(net.minecraft.world.entity.Entity::discard); da.clear();
	}
	static boolean kennt(net.minecraft.world.entity.Entity e) { return da.containsValue(e) || Ankunft.kennt(e) || klappen.contains(e); }
	/** Alle Aufträge der Stadt, für den Testmodus. */
	static List<Werk> auftraege() { if (stadtauftraege == null) stadtauftraege = Werk.stadt(); return stadtauftraege; }
	static List<Fest> geber() { return feste.stream().filter(f -> f.rolle == Passant.GEBER).toList(); }
	static Fest naechsterGeber(ServerPlayer p) { Fest n = null; var f = Sicherung.profil(p).werke; for (Fest g : geber()) if (!f.containsKey(g.werk.id) && (n == null || p.distanceToSqr(g.x, g.y, g.z) < p.distanceToSqr(n.x, n.y, n.z))) n = g; return n; }

	// ── Goldene Filmklappen ──
	private static final List<Ding> klappen = new ArrayList<>();
	static int[] naechsteKlappe(ServerPlayer p) { int[] n = null; long hat = Sicherung.profil(p).klappen; for (int i = 0; i < Stadt.A.klappen().size(); i++) { int[] k = Stadt.A.klappen().get(i); if ((hat >> i & 1) == 0 && (n == null || Math.hypot(k[0] - p.getX(), k[2] - p.getZ()) < Math.hypot(n[0] - p.getX(), n[2] - p.getZ()))) n = k; } return n; }
	static void klappe(ServerPlayer p, Ding d) {
		Sicherung.Profil f = Sicherung.profil(p); if (!klappen.remove(d)) return; d.discard(); f.klappen |= 1L << d.nr; int n = Long.bitCount(f.klappen), alle = Stadt.A.klappen().size(); f.geld += n == alle ? 1000 : 40; Sicherung.melden(p);
		p.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.4f); p.sendSystemMessage(net.minecraft.network.chat.Component.translatable(n == alle ? "clutch.klappe.alle" : "clutch.klappe", n, alle).withStyle(net.minecraft.ChatFormatting.GOLD));
	}
	private static void festePlaetze(ServerLevel w, ServerPlayer p) {
		int neu = 0;
		for (Fest f : feste) {
			net.minecraft.world.entity.Entity e = da.get(f); double d = p.distanceToSqr(f.x, f.y, f.z);
			if (e != null && (e.isRemoved() || d > 100 * 100)) { e.discard(); da.remove(f); e = null; }
			if (e != null || d > 72 * 72 || neu > 5 || !w.isPositionEntityTicking(BlockPos.containing(f.x, f.y, f.z))) continue; if (d < 14 * 14 && p.tickCount > 200 && f.rolle != Passant.GEBER && f.rolle != Passant.LADEN && f.rolle < Passant.PERSONAL) continue;
			Passant k = Clutch.PASSANT.create(w); k.moveTo(f.x, f.y, f.z, f.yaw, 0); k.setYHeadRot(f.yaw); k.yBodyRot = f.yaw; k.haut(f.haut); k.laden = f.rolle == Passant.WARTET ? (int) f.x % 2 : f.laden; k.werk = f.werk; k.fest(f.rolle, f.name); da.put(f, k); w.addFreshEntity(k); neu++;
		}
		klappen.removeIf(k -> { if (k.isRemoved()) return true; if (k.distanceToSqr(p) > 90 * 90) { k.discard(); return true; } return false; }); long hat = Sicherung.profil(p).klappen;
		for (int i = 0; i < Stadt.A.klappen().size(); i++) { int nr = i, o[] = Stadt.A.klappen().get(i); if ((hat >> i & 1) != 0 || Math.hypot(o[0] - p.getX(), o[2] - p.getZ()) > 60 || klappen.stream().anyMatch(k -> k.nr == nr) || !w.isPositionEntityTicking(Stadt.platz(o))) continue; Ding d = Clutch.DING.create(w); d.art(Ding.KLAPPE); d.nr = i; d.moveTo(o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5, i * 40, 0); klappen.add(d); w.addFreshEntity(d); }
	}
	static void haendeHoch(ServerPlayer p) { for (Passant k : p.level().getEntitiesOfClass(Passant.class, p.getBoundingBox().inflate(9))) if (k.hasLineOfSight(p)) k.haendeHoch(p.position()); }

	static void leeren() { Ankunft.leeren(); Bahn.an = null; Gebiet.leeren(); Leitstelle.leeren(); Verkehr.leeren(); da.clear(); klappen.clear(); feste = List.of(); passanten.clear(); java.util.Arrays.fill(puppen, null); }

	static void willkommen(ServerPlayer p) {
		ServerLevel w = p.serverLevel(); GameRules r = w.getGameRules(); MinecraftServer s = p.server;
		r.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s); r.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s); r.getRule(GameRules.RULE_DAYLIGHT).set(false, s); r.getRule(GameRules.RULE_KEEPINVENTORY).set(true, s);
		r.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, s); r.getRule(GameRules.RULE_DOFIRETICK).set(false, s); r.getRule(GameRules.RULE_FALL_DAMAGE).set(false, s); r.getRule(GameRules.RULE_RANDOMTICKING).set(0, s);
		w.setDefaultSpawnPos(BlockPos.containing(Stadt.punkt(Stadt.A.zentrale().start())), 180); w.setWeatherParameters(1000000, 0, false, false);
		heim(p); uhr(w, Sicherung.von(s).uhr); neuOrdnen(); if (Sicherung.von(s).fassung != Stadt.FASSUNG) { Sicherung.von(s).fassung = Stadt.FASSUNG; Gebiet.herstellen(p); Wohnung.herstellen(p); }
		Ankunft.erstesMal(p);
	}
	/** In die Eingangshalle der Zentrale, geheilt und mit der gewählten Ausrüstung. */
	static void heim(ServerPlayer p) {
		boolean swat = Modi.seite(p) == 0; Vec3 o = Stadt.punkt(swat ? Stadt.A.station().start() : Stadt.A.zentrale().start()); if (p.isPassenger()) p.stopRiding();
		p.teleportTo(p.server.overworld(), o.x, o.y, o.z, swat ? 90 : 180, 4); p.resetFallDistance(); p.clearFire(); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20);
		if (!p.isCreative()) p.setGameMode(GameType.ADVENTURE); ausruesten(p, 2);
	}
	static void uhr(ServerLevel w, int nr) { w.setDayTime(UHR[Math.clamp(nr, 0, 2)]); }

	/** Platz 1 und 2 Waffen, Platz 3 im Einsatz das Butterfly, sonst freie Hände, Platz 4 bis 6 Granaten. */
	static void ausruesten(ServerPlayer p, int platz) {
		Sicherung.Profil f = Sicherung.profil(p); if (p.containerMenu != p.inventoryMenu) p.closeContainer(); p.getInventory().clearContent();
		p.getInventory().setItem(0, waffe(Clutch.AUSWAHL.get(f.waffe), f.lack[f.waffe], f.aufsatz[f.waffe])); p.getInventory().setItem(1, waffe(Clutch.ZWEIT.get(f.zweit), f.lack[Clutch.AUSWAHL.size() + f.zweit], f.aufsatz[Clutch.AUSWAHL.size() + f.zweit]));
		if (Mission.im(p)) p.getInventory().setItem(2, new ItemStack(Clutch.MESSER));
		for (Granate g : Clutch.GRANATEN) p.getInventory().setItem(3 + g.art, new ItemStack(g, g.vorrat));
		p.getInventory().selected = platz; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(platz)); p.inventoryMenu.broadcastFullState();
	}
	private static ItemStack waffe(Waffe w, int lack, int aufsatz) { ItemStack s = new ItemStack(w); s.set(Clutch.AUFSATZ, aufsatz); s.set(Clutch.LACK, lack); return s; }

	static void takt(MinecraftServer s) {
		ServerLevel w = s.overworld(); if (!Stadt.ist(w)) return; Ankunft.takt(s);
		int t = s.getTickCount(); if (t % 10 == 0) Bahn.takt(w);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.level() != w || p.isSpectator() || Mission.im(p)) continue;
			if (t % 20 == 0) { Gebiet.takt(p, t / 20); Leitstelle.takt(p); if (t % 1200 == 0 && Sicherung.profil(p).mehr[Netz.CLUB] == 1) { Sicherung.profil(p).geld += CLUBGELD; Sicherung.melden(p); } p.getFoodData().setFoodLevel(20); if (p.getHealth() < p.getMaxHealth()) p.heal(2); }
			if (t % 40 == 0) for (int i = 0; i < 3; i++) if (p.getInventory().getItem(i).getItem() instanceof Waffe wa) p.getInventory().getItem(i).set(Clutch.RESERVE, wa.w.reserve());
			if (t % 40 == 0 && !p.isCreative()) for (Granate g : Clutch.GRANATEN) if (p.getInventory().getItem(3 + g.art).getCount() < g.vorrat && !p.getCooldowns().isOnCooldown(g)) p.getInventory().setItem(3 + g.art, new ItemStack(g, g.vorrat));
			if (p.getY() < Stadt.UNTEN - 2 || p.getX() < 0 || p.getZ() < 0 || p.getX() > Stadt.SX || p.getZ() > Stadt.SZ) heim(p);
		}
		if (t % 10 != 0 || s.getPlayerList().getPlayerCount() == 0) return;
		passanten.removeIf(k -> { if (k.isRemoved()) return true; ServerPlayer n = naechster(w, k.position()); if (n == null || n.distanceToSqr(k) > 90 * 90 || Mission.fern(n)) { k.discard(); return true; } return false; });
		RandomSource z = w.random; List<ServerPlayer> alle = w.players(); if (alle.isEmpty()) return;
		ServerPlayer p = alle.get(z.nextInt(alle.size()));
		if (Testmodus.an(Testmodus.OHNE_AUTOS)) Verkehr.raeumen(); else Verkehr.takt(w, p, Sicherung.von(s).uhr == 2);
		if (Testmodus.an(Testmodus.OHNE_LEUTE)) { passanten.forEach(net.minecraft.world.entity.Entity::discard); passanten.clear(); }
		if (Mission.fern(p) || Testmodus.an(Testmodus.OHNE_LEUTE)) { if (!da.isEmpty()) { da.values().forEach(net.minecraft.world.entity.Entity::discard); da.clear(); } return; }
		festePlaetze(w, p);
		if (passanten.size() < (Sicherung.von(s).uhr == 2 ? LEUTE / 2 : LEUTE)) for (int i = 0; i < 12; i++) {
			int[] o = Stadt.A.gehweg().get(z.nextInt(Stadt.A.gehweg().size())); double d = Math.hypot(o[0] - p.getX(), o[2] - p.getZ()); BlockPos b = Stadt.platz(o);
			if (d < 20 || d > 70 || !w.isPositionEntityTicking(b)) continue;
			Passant k = Clutch.PASSANT.create(w); k.moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, z.nextInt(360), 0); k.haut(4 + z.nextInt(12)); w.addFreshEntity(k); passanten.add(k); break;
		}
		if (t % 40 == 0) for (int i = 0; i < puppen.length; i++) {
			double[] o = Stadt.A.zentrale().skins().get(i); BlockPos b = BlockPos.containing(o[0], o[1] + Stadt.Y0, o[2]);
			if ((puppen[i] == null || puppen[i].isRemoved()) && w.isPositionEntityTicking(b)) { Puppe u = puppen[i] = Clutch.PUPPE.create(w); u.stellen(i, o); w.addFreshEntity(u); }
		}
	}
	private static ServerPlayer naechster(ServerLevel w, Vec3 o) { ServerPlayer n = null; for (ServerPlayer p : w.players()) if (n == null || p.distanceToSqr(o) < n.distanceToSqr(o)) n = p; return n; }
	/** Schüsse in der Stadt: alle in der Nähe rennen weg. */
	static void schreck(Vec3 o, int weit) { for (Passant k : passanten) if (k.distanceToSqr(o) < weit * weit) k.fliehen(o); da.values().forEach(e -> { if (e instanceof Passant k && k.distanceToSqr(o) < weit * weit) k.fliehen(o); }); }
	static int[] ziel(RandomSource z, Vec3 von) {
		for (int i = 0; i < 24; i++) { int[] o = Stadt.A.gehweg().get(z.nextInt(Stadt.A.gehweg().size())); double d = Math.hypot(o[0] - von.x, o[2] - von.z); if (d > 6 && d < 34) return o; }
		return null;
	}
	static int[] gehweg(RandomSource z, Vec3 von, double min, double max) {
		for (int i = 0; i < 200; i++) { int[] o = Stadt.A.gehweg().get(z.nextInt(Stadt.A.gehweg().size())); double d = Math.hypot(o[0] - von.x, o[2] - von.z); if (d >= min && d <= max) return o; } return null;
	}
	private Leben() { }
}
