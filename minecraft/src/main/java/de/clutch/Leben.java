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
	private static final int LEUTE = 14; private static final long[] UHR = { 9600, 12300, 18000 };
	private static final List<Passant> passanten = new ArrayList<>(); private static final Puppe[] puppen = new Puppe[Clutch.SKINS];

	static void leeren() { passanten.clear(); java.util.Arrays.fill(puppen, null); }

	static void willkommen(ServerPlayer p) {
		ServerLevel w = p.serverLevel(); GameRules r = w.getGameRules(); MinecraftServer s = p.server;
		r.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, s); r.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, s); r.getRule(GameRules.RULE_DAYLIGHT).set(false, s); r.getRule(GameRules.RULE_KEEPINVENTORY).set(true, s);
		r.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, s); r.getRule(GameRules.RULE_DOFIRETICK).set(false, s); r.getRule(GameRules.RULE_FALL_DAMAGE).set(false, s); r.getRule(GameRules.RULE_RANDOMTICKING).set(0, s);
		w.setDefaultSpawnPos(BlockPos.containing(Stadt.punkt(Stadt.A.zentrale().start())), 180); w.setWeatherParameters(1000000, 0, false, false);
		heim(p); uhr(w, Sicherung.von(s).uhr);
	}
	/** In die Eingangshalle der Zentrale, geheilt und mit der gewählten Ausrüstung. */
	static void heim(ServerPlayer p) {
		Vec3 o = Stadt.punkt(Stadt.A.zentrale().start()); if (p.isPassenger()) p.stopRiding();
		p.teleportTo(p.server.overworld(), o.x, o.y, o.z, 180, 4); p.resetFallDistance(); p.clearFire(); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20);
		if (!p.isCreative()) p.setGameMode(GameType.ADVENTURE); ausruesten(p, 2);
	}
	static void uhr(ServerLevel w, int nr) { w.setDayTime(UHR[Math.clamp(nr, 0, 2)]); }

	/** Platz 1 und 2 Waffen, Platz 3 im Einsatz das Butterfly, sonst freie Hände, Platz 4 bis 6 Granaten. */
	static void ausruesten(ServerPlayer p, int platz) {
		Sicherung.Profil f = Sicherung.profil(p); p.closeContainer(); p.getInventory().clearContent();
		p.getInventory().setItem(0, waffe(Clutch.AUSWAHL.get(f.waffe), f.lack[f.waffe])); p.getInventory().setItem(1, waffe(Clutch.ZWEIT.get(f.zweit), f.lack[Clutch.AUSWAHL.size() + f.zweit]));
		if (Mission.im(p)) p.getInventory().setItem(2, new ItemStack(Clutch.MESSER));
		for (Granate g : Clutch.GRANATEN) p.getInventory().setItem(3 + g.art, new ItemStack(g, g.vorrat));
		p.getInventory().selected = platz; p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(platz)); p.inventoryMenu.broadcastFullState();
	}
	private static ItemStack waffe(Waffe w, int lack) { ItemStack s = new ItemStack(w); s.set(Clutch.LACK, lack); return s; }

	static void takt(MinecraftServer s) {
		ServerLevel w = s.overworld(); if (!Stadt.ist(w)) return;
		int t = s.getTickCount();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.level() != w || p.isSpectator() || Mission.im(p)) continue;
			if (t % 20 == 0) { p.getFoodData().setFoodLevel(20); if (p.getHealth() < p.getMaxHealth()) p.heal(2); }
			if (t % 40 == 0) for (int i = 0; i < 3; i++) if (p.getInventory().getItem(i).getItem() instanceof Waffe wa) p.getInventory().getItem(i).set(Clutch.RESERVE, wa.w.reserve());
			if (t % 40 == 0 && !p.isCreative()) for (Granate g : Clutch.GRANATEN) if (p.getInventory().getItem(3 + g.art).getCount() < g.vorrat && !p.getCooldowns().isOnCooldown(g)) p.getInventory().setItem(3 + g.art, new ItemStack(g, g.vorrat));
			if (p.getY() < Stadt.Y0 - 6 || p.getX() < 0 || p.getZ() < 0 || p.getX() > Stadt.SX || p.getZ() > Stadt.SZ) heim(p);
		}
		if (t % 10 != 0 || s.getPlayerList().getPlayerCount() == 0) return;
		passanten.removeIf(k -> { if (k.isRemoved()) return true; ServerPlayer n = naechster(w, k.position()); if (n == null || n.distanceToSqr(k) > 90 * 90 || Mission.im(n)) { k.discard(); return true; } return false; });
		RandomSource z = w.random; List<ServerPlayer> alle = w.players(); if (alle.isEmpty()) return;
		ServerPlayer p = alle.get(z.nextInt(alle.size()));
		if (passanten.size() < LEUTE && !Mission.im(p)) for (int i = 0; i < 12; i++) {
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
	static void schreck(Vec3 o, int weit) { for (Passant k : passanten) if (k.distanceToSqr(o) < weit * weit) k.fliehen(o); }
	static int[] ziel(RandomSource z, Vec3 von) {
		for (int i = 0; i < 24; i++) { int[] o = Stadt.A.gehweg().get(z.nextInt(Stadt.A.gehweg().size())); double d = Math.hypot(o[0] - von.x, o[2] - von.z); if (d > 6 && d < 34) return o; }
		return null;
	}
	private Leben() { }
}
