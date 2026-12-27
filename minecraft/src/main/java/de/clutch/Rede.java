package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Gespräche mit den Leuten der Stadt: plaudern, nach dem Weg fragen, Arbeit suchen, einkaufen, Aufträge annehmen. */
final class Rede {
	record Wahl(Component text, Consumer<ServerPlayer> dann) { }
	private record Offen(Passant wer, List<Wahl> wahl) { }
	private static final Map<UUID, Offen> OFFEN = new HashMap<>();
	private static final int GRUSS = 10, PLAUSCH = 18, VORNAMEN = 30;

	static void vergessen(ServerPlayer p) { OFFEN.remove(p.getUUID()); }
	private static Component t(String s, Object... a) { return Component.translatable("clutch.rede." + s, a); }
	static Component name(Passant k) { return k.getCustomName() != null ? k.getCustomName() : t("name." + Math.floorMod(k.getUUID().hashCode(), VORNAMEN)); }

	static void zeigen(ServerPlayer p, Passant k, Component text, List<Wahl> wahl) {
		k.redet(p); OFFEN.put(p.getUUID(), new Offen(k, wahl)); ServerPlayNetworking.send(p, new Netz.Gespraech(k.getId(), name(k), text, wahl.stream().map(Wahl::text).toList()));
	}
	private static void ende(ServerPlayer p) { OFFEN.remove(p.getUUID()); ServerPlayNetworking.send(p, new Netz.Gespraech(0, Component.empty(), Component.empty(), List.of())); }
	static void antwort(ServerPlayer p, int figur, int nr) {
		Offen o = OFFEN.remove(p.getUUID()); if (o == null || o.wer.getId() != figur) return;
		if (nr < 0 || nr >= o.wahl.size() || o.wer.isRemoved() || o.wer.distanceToSqr(p) > 100) { ende(p); return; }
		o.wahl.get(nr).dann.accept(p); if (!OFFEN.containsKey(p.getUUID())) ende(p);
	}

	static void ansprechen(ServerPlayer p, Passant k) {
		if (Auftrag.ansprechen(p, k)) return; if (Mission.fern(p)) return;
		switch (k.rolle()) {
			case Passant.LADEN -> laden(p, k, t("laden." + k.laden));
			case Passant.GEBER -> geber(p, k);
			case Passant.PERSONAL -> { if (k.laden == Passant.VIP) vip(p, k); else if (k.laden == Passant.DJ) zeigen(p, k, t("dj." + p.getRandom().nextInt(3)), List.of(tschuess())); else laden(p, k, t("laden." + k.laden)); }
			case Passant.POLIZIST -> { if (k.laden == 1) Leitstelle.ansprechen(p, k); else plaudern(p, k, t("swat." + p.getRandom().nextInt(6))); }
			case Passant.CREW -> zeigen(p, k, t("crew." + p.getRandom().nextInt(6)), List.of(new Wahl(t("selfie"), q -> { k.winken(); ServerPlayNetworking.send(q, new Netz.Zeichen(Netz.SELFIE)); ende(q); }), tschuess()));
			case Passant.FAN -> zeigen(p, k, t("fan." + p.getRandom().nextInt(6)), List.of(new Wahl(t("autogramm"), q -> { herz(k); Sicherung.profil(q).mehr[Netz.FANS]++; Sicherung.melden(q); zeigen(q, k, t("fan.danke"), List.of(tschuess())); }), new Wahl(t("selfie"), q -> { k.winken(); ServerPlayNetworking.send(q, new Netz.Zeichen(Netz.SELFIE)); ende(q); }), tschuess()));
			case Passant.MUSIKER -> zeigen(p, k, t("musiker"), List.of(new Wahl(t("spende", 5), q -> { if (zahlen(q, 5)) { zeigen(q, k, t("musiker.danke"), List.of(tschuess())); herz(k); } else arm(q, k); }), tschuess()));
			default -> plaudern(p, k, t("gruss." + p.getRandom().nextInt(GRUSS)));
		}
	}
	/** Dame in der VIP-Ecke: Tipps für Einsätze, dazu gehört ihr der Club, bis ihn jemand kauft. */
	private static void vip(ServerPlayer p, Passant k) {
		boolean mein = Sicherung.profil(p).mehr[Netz.CLUB] == 1; List<Wahl> l = new ArrayList<>(); if (!Mission.im(p)) l.add(new Wahl(t("vip.tipp"), q -> Modi.starten(q, Modi.FAHNDUNG, q.getRandom().nextInt(Modi.GESUCHTE.length))));
		if (!mein) l.add(new Wahl(t("vip.kaufen", Leben.CLUBPREIS), q -> { if (!zahlen(q, Leben.CLUBPREIS)) { arm(q, k); return; } Sicherung.profil(q).mehr[Netz.CLUB] = 1; Sicherung.melden(q); zeigen(q, k, t("vip.gekauft"), List.of(tschuess())); }));
		l.add(tschuess()); zeigen(p, k, mein ? t("vip.chef", Leben.CLUBGELD) : t("vip"), l);
	}
	private static Wahl tschuess() { return new Wahl(t("tschuess"), q -> { }); }
	private static void herz(Passant k) { ((net.minecraft.server.level.ServerLevel) k.level()).sendParticles(ParticleTypes.HEART, k.getX(), k.getY() + 2.1, k.getZ(), 4, 0.3, 0.2, 0.3, 0); }

	private static void plaudern(ServerPlayer p, Passant k, Component text) {
		RandomSource z = p.getRandom(); List<Wahl> l = new ArrayList<>();
		l.add(new Wahl(t("plaudern"), q -> plaudern(q, k, t("plausch." + q.getRandom().nextInt(PLAUSCH)))));
		l.add(new Wahl(t("weg"), q -> weg(q, k)));
		if (!Mission.im(p)) l.add(new Wahl(t("arbeit"), q -> arbeit(q, k)));
		if (k.rolle() != Passant.SITZER) l.add(new Wahl(t("selfie"), q -> { k.winken(); ServerPlayNetworking.send(q, new Netz.Zeichen(Netz.SELFIE)); ende(q); }));
		l.add(tschuess()); zeigen(p, k, text, l);
	}
	private static void weg(ServerPlayer p, Passant k) {
		List<Wahl> l = new ArrayList<>(); RandomSource z = p.getRandom();
		l.add(new Wahl(t("weg.laden"), q -> { Stadt.Laden n = null; for (Stadt.Laden a : Stadt.A.laeden()) if (n == null || q.distanceToSqr(a.x(), q.getY(), a.z()) < q.distanceToSqr(n.x(), q.getY(), n.z())) n = a; if (n != null) hin(q, k, (int) n.x(), (int) n.z(), t("weg.klar")); }));
		l.add(new Wahl(t("weg.arbeit"), q -> { Leben.Fest n = Leben.naechsterGeber(q); if (n == null) zeigen(q, k, t("weg.keiner"), List.of(tschuess())); else hin(q, k, (int) n.x(), (int) n.z(), t("weg.geber", Component.translatable(n.name()))); }));
		int a = z.nextInt(Stadt.A.orte().size()); for (int i = 0; i < 2; i++) { int nr = (a + i * 5) % Stadt.A.orte().size(); Stadt.Ort o = Stadt.A.orte().get(nr); l.add(new Wahl(Component.translatable("clutch.ort." + nr), q -> hin(q, k, o.x(), o.z(), t("weg.klar")))); }
		l.add(tschuess()); zeigen(p, k, t("weg.wohin"), l);
	}
	private static void hin(ServerPlayer p, Passant k, int x, int z, Component text) { ServerPlayNetworking.send(p, new Netz.Punkt(x, z)); zeigen(p, k, text, List.of(tschuess())); }

	// ── Läden ──
	private static boolean zahlen(ServerPlayer p, int preis) { Sicherung.Profil f = Sicherung.profil(p); if (f.geld < preis) return false; f.geld -= preis; Sicherung.melden(p); p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f); return true; }
	private static void arm(ServerPlayer p, Passant k) { zeigen(p, k, t("arm"), List.of(tschuess())); }
	private static void laden(ServerPlayer p, Passant k, Component text) {
		List<Wahl> l = new ArrayList<>();
		switch (k.laden) {
			case 0 -> { ware(l, k, "kaffee", 8, q -> q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 150, 0, false, false))); ware(l, k, "kuchen", 6, q -> q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 12, 1, false, false))); }
			case 1 -> { ware(l, k, "doener", 12, q -> { q.setHealth(q.getMaxHealth()); q.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 400, 0, false, false)); }); ware(l, k, "pommes", 5, q -> q.heal(8)); }
			case 2 -> { ware(l, k, "zeitung", 4, Rede::klappentipp); ware(l, k, "feuerwerk", 15, Rede::feuerwerk); }
			case Passant.CASINOBAR, Passant.CLUBBAR -> { ware(l, k, "limo", 4, q -> q.heal(6)); ware(l, k, "cocktail", 9, q -> { q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 180, 0, false, false)); q.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 180, 0, false, false)); }); if (k.laden == Passant.CLUBBAR) ware(l, k, "konfetti", 15, Rede::feuerwerk); }
			default -> { ware(l, k, "weste", 60, q -> q.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 900, 2, false, false))); ware(l, k, "springschuhe", 35, q -> q.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 240, 2, false, false))); }
		}
		l.add(tschuess()); zeigen(p, k, text, l);
	}
	private static void ware(List<Wahl> l, Passant k, String n, int preis, Consumer<ServerPlayer> wirkung) { l.add(new Wahl(t("ware." + n, preis), q -> { if (!zahlen(q, preis)) { arm(q, k); return; } wirkung.accept(q); laden(q, k, t("ware." + n + ".danke")); })); }
	private static void klappentipp(ServerPlayer p) { int[] n = Leben.naechsteKlappe(p); if (n != null) ServerPlayNetworking.send(p, new Netz.Punkt(n[0], n[2])); }
	private static void feuerwerk(ServerPlayer p) {
		RandomSource z = p.getRandom(); for (int i = 0; i < 5; i++) {
			ItemStack s = new ItemStack(Items.FIREWORK_ROCKET); int f = DyeColor.values()[z.nextInt(16)].getFireworkColor(), h = DyeColor.values()[z.nextInt(16)].getFireworkColor();
			s.set(net.minecraft.core.component.DataComponents.FIREWORKS, new Fireworks(2 + i % 2, List.of(new FireworkExplosion(FireworkExplosion.Shape.values()[z.nextInt(5)], it.unimi.dsi.fastutil.ints.IntList.of(f, h), it.unimi.dsi.fastutil.ints.IntList.of(0xFFFFFF), true, true))));
			p.serverLevel().addFreshEntity(new FireworkRocketEntity(p.level(), p.getX() + z.nextInt(9) - 4, p.getY() + 6, p.getZ() + z.nextInt(9) - 4, s));
		}
	}

	// ── Aufträge ──
	private static void geber(ServerPlayer p, Passant k) {
		Werk w = k.werk; if (w == null) return; boolean schon = Sicherung.profil(p).werke.containsKey(w.id); List<Wahl> l = new ArrayList<>();
		if (Mission.im(p)) { zeigen(p, k, t("beschaeftigt"), List.of(tschuess())); return; }
		l.add(new Wahl(t(schon ? "nochmal" : "annehmen", w.lohn), q -> Auftrag.starten(q, w))); l.add(new Wahl(t("spaeter"), q -> { }));
		zeigen(p, k, Component.translatable(w.geber.text.isBlank() ? w.text : w.geber.text), l);
	}
	/** Jeder Dritte hat eine kleine Arbeit, die gerade eben erst entsteht. */
	private static void arbeit(ServerPlayer p, Passant k) {
		RandomSource z = p.getRandom(); if (z.nextInt(5) == 0) { zeigen(p, k, t("arbeit.keine." + z.nextInt(3)), List.of(new Wahl(t("weg.arbeit"), q -> { Leben.Fest n = Leben.naechsterGeber(q); if (n != null) hin(q, k, (int) n.x(), (int) n.z(), t("weg.geber", Component.translatable(n.name()))); }), tschuess())); return; }
		int art = z.nextInt(4); Werk w = new Werk(); w.neben = true; w.name = "clutch.klein." + art; w.text = w.name + ".text"; Werk.Teil hier = new Werk.Teil(Werk.PERSON, k.getX(), k.getY(), k.getZ(), k.getYRot()).sagt("clutch.rede.name." + Math.floorMod(k.getUUID().hashCode(), VORNAMEN), "clutch.klein." + art + ".danke"); hier.haut = k.haut();
		switch (art) {
			case 0 -> { int[] o = Leben.gehweg(z, p.position(), 90, 190); if (o == null) return; Werk.Teil e = teil(Werk.PERSON, o); e.haut = 4 + z.nextInt(12); e.sagt("clutch.rede.name." + z.nextInt(VORNAMEN), "clutch.klein.0.danke"); w.teile.add(e); w.frist = (int) (Math.sqrt(p.distanceToSqr(e.x, e.y, e.z)) / 3.4) + 25; w.lohn = 30 + w.frist / 3; }
			case 1 -> { int[] o = Leben.gehweg(z, p.position(), 18, 45); if (o == null) return; w.teile.add(teil(Werk.BEWEIS, o).sagt("clutch.du", "clutch.klein.1.fund")); w.teile.add(hier.in(2)); w.lohn = 25; w.schritte = List.of("clutch.klein.1.a", "clutch.klein.1.b"); }
			case 2 -> { for (int i = 0; i < 3; i++) { int[] o = Leben.gehweg(z, p.position(), 30, 60); if (o == null) return; Werk.Teil e = teil(Werk.TAETER, o); e.haut = i; e.waffe = 6 + i % 2; w.teile.add(e); } w.teile.add(hier.in(2)); w.lohn = 70; w.schritte = List.of("clutch.klein.2.a", "clutch.klein.2.b"); }
			default -> { for (int i = 0; i < 4; i++) { int[] o = Leben.gehweg(z, p.position(), 25, 90); if (o != null) w.teile.add(teil(Werk.ZIEL, o)); } w.lohn = 35; w.frist = 120; }
		}
		zeigen(p, k, Component.translatable("clutch.klein." + art + ".frage"), List.of(new Wahl(t("annehmen", w.lohn), q -> { if (hier.ab == 2) k.discard(); Auftrag.starten(q, w); }), new Wahl(t("spaeter"), q -> { })));
	}
	private static Werk.Teil teil(String art, int[] o) { return new Werk.Teil(art, o[0] + 0.5, o[1] + Stadt.Y0, o[2] + 0.5, 0); }
	private Rede() { }
}
