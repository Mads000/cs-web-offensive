package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Ein Einsatz an einem Ort der Stadt für alle, die gerade mitspielen. Art und Plätze stehen in karten/stadt.json. */
public class Mission {
	static final int ZUENDER = 300, KURZ = 120, ENTSCHAERFEN = 100;    // Sekunden, Sekunden nach Alarm, Takte
	static Mission an;

	final ServerLevel welt; /** Wer den Einsatz gestartet hat und ihn führt. */ ServerPlayer wer; /** Alle Spieler im Einsatz. */ final List<ServerPlayer> truppe = new ArrayList<>(); /** Am Boden: wie viele Takte noch, bis sie am Start wieder einsteigen. */ private final Map<ServerPlayer, int[]> liegt = new java.util.LinkedHashMap<>(); private double[] los; private final int nr; final Stadt.Plan k;
	final List<Taeter> taeter = new ArrayList<>(); final List<Geisel> geiseln = new ArrayList<>(); final List<Ding> dinge = new ArrayList<>(); /** Kollegen, die mitkommen. */ final List<Kollege> team = new ArrayList<>(); private final List<int[]> wege = new ArrayList<>();
	private Taeter boss; Ding arbeit; private ServerPlayer arbeiter; int gearbeitet;
	int zeit, alarm = -1, ende = -1, rufPause, punkte, fest, aus, frei, sicher, gesamt, fristBis = -1;

	private Mission(ServerPlayer p, int nr) { this(p, nr, Stadt.A.missionen().get(nr)); }
	Mission(ServerPlayer p, int nr, Stadt.Plan k) { wer = p; truppe.add(p); welt = p.server.overworld(); this.nr = nr; this.k = k; }

	// ── Ablauf ──
	static void starten(ServerPlayer p, int nr, int eingang) {
		if (an != null || Editor.im(p)) { sagen(p, "clutch.laeuft", ChatFormatting.RED); return; }
		if (!Stadt.ist(p.level())) { sagen(p, "clutch.keinewelt", ChatFormatting.RED); return; }
		if (p.isPassenger()) p.stopRiding();
		if (p.isSleeping() || !p.isAlive()) return;
		Mission m = an = new Mission(p, Sicherung.grenze(nr, Stadt.A.missionen().size())); m.halten(true);
		Stadt.Eingang e = m.k.eingaenge().get(Sicherung.grenze(eingang, m.k.eingaenge().size())); BlockPos o = Stadt.platz(e.ort());
		m.sammeln(o.getX() + 0.5, o.getY(), o.getZ() + 0.5, e.yaw());
		m.welt.setDayTime(m.k.nacht() ? 18000 : 9000);
		m.besetzen(o);
		m.stand(1); m.funk("funk"); m.team(2, Modi.seite(p) == 1); Regie.start(m, "clutch.m." + m.k.id(), "clutch.auftrag." + m.k.art());
	}
	private Kollege kollege(int i, boolean bande) {
		Kollege k = Clutch.KOLLEGE.create(welt); k.haut(bande ? i % 3 : 4 + i % 3); k.nr = i; k.setCustomName(Component.translatable("clutch.team." + (bande ? "b" : "s") + i % 4)); k.setCustomNameVisible(true); k.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(bande ? Clutch.REAPER : i == 0 ? Clutch.RAPTOR : i == 1 ? Clutch.PHANTOM : Clutch.BREACHER)); return k;
	}

	// ── Aus der Luft und auf Rädern ──
	private boolean luft; private int nachschub = -1; private final List<Fahrzeug> bringer = new ArrayList<>();
	/** Einmal je Einsatz: Ein Hubschrauber setzt zwei Leute am Seil ab und gibt danach eine gute Minute Feuerschutz. */
	static void luft(ServerPlayer p) {
		if (!im(p) || an.ende >= 0 || Bahn.unten(p)) return; if (an.luft) { sagen(p, "clutch.luft.weg", ChatFormatting.GRAY); return; }
		int[] o = Modi.draussen(new Random(), p.getX(), p.getZ(), 0, 12); if (o == null) o = Modi.draussen(new Random(), p.getX(), p.getZ(), 6, 45); if (o == null) { sagen(p, "clutch.luft.platz", ChatFormatting.RED); return; } an.luft = true; Mission m = an; boolean bande = Modi.seite(p) == 1; List<Kollege> l = new ArrayList<>(); for (int i = 0; i < 2; i++) l.add(m.kollege(m.team.size() + i, bande)); m.team.addAll(l);
		Hubschrauber.bringen(m, bande ? Hubschrauber.BANDE : Hubschrauber.SWAT, Vec3.atBottomCenterOf(Stadt.platz(o)), l, 20 * 75, () -> m.jeder(q -> Auftrag.funk(q, "clutch.funk.pilot", "clutch.luft.da"))); m.jeder(q -> Auftrag.funk(q, "clutch.funk.pilot", "clutch.luft.kommt"));
	}
	/** Ein Transporter rast heran und lädt Gegner aus. */
	void verstaerken(Vec3 zu, int n) {
		Fahrzeug[] f = new Fahrzeug[1]; f[0] = Verkehr.bringen(welt, zu, () -> { Random z = new Random(); for (int i = 0; i < n && an == this && ende < 0; i++) {
			Taeter t = Clutch.TAETER.create(welt); t.haut((seite() == 1 ? 4 : 0) + z.nextInt(3)); t.bewaffnen(W[1 + z.nextInt(3)]); float y = f[0].getYRot() * net.minecraft.util.Mth.DEG_TO_RAD; double s = i % 2 == 0 ? 2 : -2, v = -1 + i; t.moveTo(f[0].getX() + Math.cos(y) * s - Math.sin(y) * v, f[0].getY(), f[0].getZ() + Math.sin(y) * s + Math.cos(y) * v, f[0].getYRot(), 0); if (!welt.noCollision(t)) t.setPos(f[0].position().add(0, 0.1, 0));
			taeter.add(t); if (nr >= 0 && k.art().equals("razzia")) gesamt++; welt.addFreshEntity(t); t.alarm(nah(t) == null ? wer.position() : nah(t).position()); } welt.playSound(null, f[0].blockPosition(), Clutch.TON_BLECH, SoundSource.HOSTILE, 2, 1.1f); });
		bringer.add(f[0]); jeder(p -> Auftrag.funk(p, "clutch.funk.zentrale", "clutch.verstaerkung." + p.getRandom().nextInt(2)));
	}
	/** Ein Hubschrauber der Gegner greift ein. */
	Hubschrauber luftangriff() { jeder(p -> Auftrag.funk(p, "clutch.funk.zentrale", "clutch.luft.feind")); return Hubschrauber.angreifen(this); }
	/** In den Folgen legt der Gegner nach dem Alarm nach: erst ein Wagen, in den großen auch ein Hubschrauber. */
	private void nachlegen() { if (nr >= 2 && !k.id().equals("wohn")) nachlegen(List.of("lager", "villa", "bank").contains(k.id()), new Vec3(k.sammeln()[0], Stadt.Y0 + 5, k.sammeln()[2])); }
	void nachlegen(boolean gross, Vec3 zu) {
		if (alarm < 0 || nachschub == 2) return; if (nachschub < 0) nachschub = 0;
		if (nachschub == 0 && zeit > alarm + 20 * 14) { nachschub = 1; if (!Bahn.unten(wer)) verstaerken(zu, 3); } else if (nachschub == 1 && zeit > alarm + 20 * 40) { nachschub = 2; if (gross && !Bahn.unten(wer)) luftangriff(); }
	}
	/** 1 = Bande, 0 = SWAT. */
	int seite() { return Modi.seite(wer); }
	private boolean moment;
	/** Zur Hälfte jeder Folge passiert einmal etwas Großes, passend zum Ort. */
	private void wendung() {
		int fertig = k.art().equals("geiseln") ? frei : k.art().equals("razzia") ? gesamt - uebrig() : frei; if (moment || !(k.id().equals("villa") ? alarm >= 0 && zeit > alarm + 160 : fertig > 0 && fertig * 2 >= gesamt)) return; moment = true; if (k.id().equals("wohn")) return;
		jeder(p -> Auftrag.funk(p, k.id().equals("villa") ? "Falko" : k.id().equals("klinik") ? "clutch.funk.pilot" : "Mara", "clutch.wendung." + k.id())); switch (k.id()) {
			case "geisel", "bad" -> verstaerken(new Vec3(k.sammeln()[0], Stadt.Y0 + 5, k.sammeln()[2]), 3);
			case "klinik" -> { if (!luft) luft(wer); }
			default -> { Random z = new Random(); for (int i = 0; i < 4; i++) { int[] o = Modi.draussen(z, k.mitte()[0], k.mitte()[1], 16, 46); if (o != null) Knall.zeigen(Vec3.atBottomCenterOf(Stadt.platz(o)).add(0, 1, 0), 30 + i * 13); } }
		}
	}
	/** Kollegen stellen sich hinter den Anführer. */
	void team(int n, boolean bande) {
		ServerPlayer p = wer;
		for (int i = 0; i < n; i++) {
			Kollege k = kollege(i, bande);
			k.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0); double h = Math.toRadians(p.getYRot()) - Math.PI / 2;                                  // hinten links, hinten rechts, sonst wo Platz ist
			for (int v = 0; v < 24; v++) { double r = h + (i % 2 == 0 ? 1 : -1) * (0.5 + v % 12 * 0.45), l = 2 + i / 2 * 1.2 + v / 12 * 0.8; Vec3 o = new Vec3(Math.cos(r) * l, 0, Math.sin(r) * l); if (!welt.noCollision(k, k.getBoundingBox().move(o)) || welt.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), p.getEyePosition().add(o), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue; k.setPos(p.position().add(o)); break; }
			team.add(k); welt.addFreshEntity(k);
		}
	}
	/** Mara und Falko reden bei den Folgen der Geschichte mit; im Finale begrüßt dich Falko selbst. */
	private void funk(String was) { if (nr >= 0 && !k.id().equals("wohn")) jeder(p -> Auftrag.funk(p, was.equals("alarm") || k.id().equals("villa") ? "Falko" : "Mara", "clutch.m." + k.id() + "." + was)); }

	// ── Truppe ──
	/** Alle aus der Stadt an den Start holen und ausrüsten. */
	void sammeln(double x, double y, double z, float yaw) {
		los = new double[] { x, y, z, yaw }; for (ServerPlayer p : welt.players()) if (!truppe.contains(p) && p.isAlive() && !p.isSpectator() && !Editor.im(p)) truppe.add(p); truppe.forEach(this::antreten);
	}
	private void antreten(ServerPlayer p) {
		if (p.isPassenger()) p.stopRiding(); p.teleportTo(welt, los[0], los[1], los[2], (float) los[3], 0); p.setGameMode(GameType.ADVENTURE); p.setHealth(p.getMaxHealth()); p.clearFire(); p.resetFallDistance(); Leben.ausruesten(p, 0);
	}
	/** Neu in der Stadt oder in der Nähe eines Auftrags: macht mit. */
	static void dazu(ServerPlayer p) {
		if (an == null || an.ende >= 0 || an.truppe.contains(p) || Editor.im(p) || p.isSpectator()) return; Mission m = an; m.truppe.add(p); if (m.los != null) m.antreten(p); else p.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(Clutch.MESSER));
		m.jeder(q -> q.sendSystemMessage(Component.translatable("clutch.koop.dazu", p.getDisplayName()).withStyle(ChatFormatting.AQUA))); m.stand(1);
	}
	void jeder(java.util.function.Consumer<ServerPlayer> f) { List.copyOf(truppe).forEach(f); }
	void alle(String s, ChatFormatting f) { jeder(p -> sagen(p, s, f)); }
	private void raus(ServerPlayer p) { truppe.remove(p); auf(p, 0); if (wer == p && !truppe.isEmpty()) wer = truppe.get(0); }
	void aufrichten(ServerPlayer p) { auf(p, 0); }
	static boolean liegt(ServerPlayer p) { return an != null && an.liegt.containsKey(p); }
	/** Nächster Spieler, der noch steht. */
	ServerPlayer nah(Entity e) { ServerPlayer n = null; for (ServerPlayer p : truppe) if (!liegt.containsKey(p) && (n == null || p.distanceToSqr(e) < n.distanceToSqr(e))) n = p; return n; }
	private void hinlegen(ServerPlayer p) {
		if (p.isPassenger()) p.stopRiding(); if (arbeiter == p) { arbeit = null; gearbeitet = 0; } p.setHealth(4); liegt.put(p, new int[] { 40 * 20, 0 }); punkte -= 200;
		for (var w : List.of(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, net.minecraft.world.effect.MobEffects.GLOWING)) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(w, 41 * 20, 9, false, false));
		jeder(q -> q.sendSystemMessage(Component.translatable("clutch.koop.liegt", p.getDisplayName()).withStyle(ChatFormatting.RED)));
	}
	private void auf(ServerPlayer p, float herz) { if (liegt.remove(p) == null) return; p.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN); p.removeEffect(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN); p.removeEffect(net.minecraft.world.effect.MobEffects.GLOWING); if (herz > 0) p.setHealth(herz); }
	/** Wer drei Sekunden dicht bei einem Verletzten bleibt, hilft ihm auf. Sonst steigt er nach 40 Sekunden am Start wieder ein. */
	private void helfen() {
		for (var e : List.copyOf(liegt.entrySet())) {
			ServerPlayer p = e.getKey(); int[] z = e.getValue(); ServerPlayer h = nah(p); boolean da = h != null && h.distanceToSqr(p) < 9; z[1] = da ? z[1] + 1 : 0; z[0]--;
			if (zeit % 5 == 0) { p.displayClientMessage(da ? Component.translatable("clutch.koop.hilft", z[1] * 100 / 60) : Component.translatable("clutch.koop.warten", z[0] / 20 + 1), true); if (da) h.displayClientMessage(Component.translatable("clutch.koop.hilft", z[1] * 100 / 60), true); }
			if (z[1] >= 60) { auf(p, p.getMaxHealth() * 0.6f); h.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.5f, 1.6f); }
			else if (z[0] <= 0) { auf(p, p.getMaxHealth()); double[] o = los != null ? los : new double[] { wer.getX(), wer.getY(), wer.getZ(), 0 }; p.teleportTo(welt, o[0], o[1], o[2], (float) o[3], 0); }
		}
	}

	/** Hält den Einsatzort geladen, damit alle Figuren auch weit weg weiterlaufen. */
	void halten(boolean ja) {
		int cx = k.mitte()[0] >> 4, cz = k.mitte()[1] >> 4;
		for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) welt.setChunkForced(cx + x, cz + z, ja);
	}

	private void besetzen(BlockPos start) {
		Random z = new Random(); List<String> h = new ArrayList<>(k.raeume()); Collections.shuffle(h, z);
		k.plaetze().forEach((n, l) -> { if (!k.ruhig().contains(n)) wege.addAll(l); });
		int n = switch (k.art()) { case "geiseln" -> k.id().equals("bank") ? 4 : 3; case "beweise", "bombe" -> 4; case "zugriff" -> 1; default -> 0; }; gesamt = n;
		int echt = z.nextInt(4), stark = k.taeter() + 3 * (truppe.size() - 1);      // je Mitspieler drei Täter mehr
		for (int i = 0; i < n; i++) {
			List<int[]> l = new ArrayList<>(k.plaetze().get(h.get(i % h.size()))); Collections.shuffle(l, z); int[] g = l.get(0);
			switch (k.art()) {
				case "geiseln" -> { Geisel a = setzen(Clutch.GEISEL.create(welt), g, z); a.haut(4 + z.nextInt(12)); geiseln.add(a); }
				case "zugriff" -> chef(g, z);
				default -> { Ding d = Clutch.DING.create(welt); BlockPos p = Stadt.platz(g); d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, z.nextInt(360), 0); if (k.art().equals("bombe")) { d.art(Ding.KOFFER); d.echt = i == echt; } dinge.add(d); }
			}
			int wachen = i == 0 ? 2 : 1;
			for (int[] o : l) {
				if (wachen == 0 || taeter.size() >= stark) break;
				double d = Math.hypot(o[0] - g[0], o[2] - g[2]); if (o[1] != g[1] || d < 2 || d > 9) continue;
				Taeter t = neu(o, z); t.wache = true; wachen--;
			}
		}
		if (k.id().equals("lager")) { List<int[]> l = k.plaetze().getOrDefault("Versand", wege); chef(l.get(z.nextInt(l.size())), z); }
		List<int[]> l = new ArrayList<>(wege); Collections.shuffle(l, z);
		for (int[] o : l) { if (taeter.size() >= stark) break; if (Stadt.platz(o).distSqr(start) >= 22 * 22) neu(o, z); }
		if (k.art().equals("razzia")) gesamt = taeter.size();
		if (k.art().equals("bombe")) fristBis = ZUENDER * 20;
		for (int i = 0; i < 5; i++) { int[] o = Modi.draussen(z, k.mitte()[0], k.mitte()[1], 10, 42); if (o != null && Stadt.platz(o).distSqr(start) > 64) for (int q = 0; q <= z.nextInt(3); q++) Knall.aufstellen(welt, Stadt.platz(o).offset(q % 2, 0, q / 2)); }      // rote Fässer rund ums Haus
		taeter.forEach(welt::addFreshEntity); geiseln.forEach(welt::addFreshEntity); dinge.forEach(welt::addFreshEntity);
	}
	static final Waffe[] W = { Clutch.STRIKER, Clutch.STRIKER, Clutch.PHANTOM, Clutch.BREACHER, Clutch.REAPER, Clutch.GOLIATH };
	private Taeter neu(int[] o, Random z) { Taeter t = setzen(Clutch.TAETER.create(welt), o, z); t.haut(z.nextInt(3)); t.bewaffnen(W[taeter.size() % W.length]); taeter.add(t); return t; }
	private void chef(int[] o, Random z) { boss = neu(o, z); boss.boss = boss.wache = true; boss.haut(3); boss.bewaffnen(Clutch.REAPER); boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50); boss.setHealth(50); }
	private static <T extends Mob> T setzen(T m, int[] o, Random z) {
		BlockPos p = Stadt.platz(o); float r = z.nextInt(360); m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r, 0); m.setYHeadRot(r); m.yBodyRot = r; return m;
	}

	static void takt() { if (an != null) an.schritt(); }
	/** Was in jedem Auftrag je Takt gleich ist; false, wenn gerade nichts weiter zu prüfen ist. */
	boolean laeuft() {
		truppe.removeIf(p -> p.hasDisconnected() && p != wer); if (wer.hasDisconnected()) { raus(wer); if (truppe.isEmpty()) { schliessen(false); return false; } }
		if (ende >= 0) { if (--ende < 0) schliessen(true); return false; }
		zeit++; if (rufPause > 0) rufPause--;
		truppe.forEach(p -> p.getFoodData().setFoodLevel(17)); helfen(); entschaerfen(); return true;       // rennen geht, von selbst heilen nicht
	}
	void schritt() {
		if (!laeuft()) return;
		for (ServerPlayer p : truppe) if (p.getY() < Stadt.Y0 - 6) { Vec3 w = wagen(); p.teleportTo(w.x, w.y, w.z); p.resetFallDistance(); }
		if (truppe.stream().allMatch(p -> Math.hypot(p.getX() - k.mitte()[0], p.getZ() - k.mitte()[1]) > 130) && !Testmodus.ist()) { verloren("clutch.verloren.weg"); return; }
		if (fristBis >= 0 && zeit > fristBis && !Testmodus.an(Testmodus.OHNE_ZEIT) && !abgelaufen()) return;
		boolean durch = switch (k.art()) {
			case "geiseln" -> sicher >= gesamt; case "razzia" -> uebrig() == 0; case "beweise" -> frei >= gesamt && truppe.stream().anyMatch(p -> p.position().distanceToSqr(wagen()) < 64); default -> sicher >= 1;
		};
		if (durch) { gewonnen(); return; } nachlegen(); wendung();
		if (zeit % 5 == 0) stand(1);
	}
	/** Testmodus: das nächste Ziel gilt als erledigt. */
	void ueberspringen() {
		switch (k.art()) {
			case "geiseln" -> { for (Geisel g : List.copyOf(geiseln)) if (g.lage() != Geisel.SICHER) { if (g.lage() == Geisel.GEFESSELT) frei++; sicher++; geiseln.remove(g); g.discard(); return; } }
			case "razzia" -> { for (Taeter t : taeter) if (t.frei()) { t.discard(); taeter.remove(t); return; } }
			case "beweise" -> { for (Ding d : dinge) if (d.art() == Ding.BEWEIS) { nehmen(d); return; } Vec3 w = wagen(); wer.teleportTo(w.x, w.y, w.z); }
			default -> sicher = 1;
		}
	}
	/** Die Zeit ist um. Gibt false zurück, wenn der Einsatz damit verloren ist. */
	private boolean abgelaufen() {
		switch (k.art()) {
			case "geiseln" -> { for (Geisel g : geiseln) if (g.lage() == Geisel.GEFESSELT && taeter.stream().anyMatch(t -> t.frei() && t.distanceToSqr(g) < 100)) { verloren("clutch.verloren.zeit"); return false; } return true; }
			case "beweise" -> { if (frei >= gesamt) return true; verloren("clutch.verloren.beweise"); return false; }
			case "bombe" -> { Vec3 o = dinge.stream().filter(d -> d.echt).findFirst().map(Entity::position).orElse(wer.position()); welt.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, o.x, o.y + 1, o.z, 3, 1, 1, 1, 0); verloren("clutch.verloren.bombe"); return false; }
			case "zugriff" -> { if (boss.lage() >= Taeter.ERGEBEN) return true; verloren("clutch.verloren.boss"); return false; }
			default -> { return true; }
		}
	}
	private void entschaerfen() {
		if (arbeit == null) return;
		if (arbeiter == null || arbeiter.hasDisconnected() || arbeiter.distanceToSqr(arbeit) > 9) { arbeit = null; gearbeitet = 0; alle("clutch.bombe.weg", ChatFormatting.RED); return; }
		if (++gearbeitet % 12 == 0) welt.playSound(null, arbeit.blockPosition(), Clutch.TON_LEER, SoundSource.PLAYERS, 0.5f, 1.6f);
		if (gearbeitet >= ENTSCHAERFEN) { arbeit.art(Ding.LEER); arbeit = null; gearbeitet = 0; sicher = 1; punkte += 800; }
	}
	void stand(int phase) {
		int f = fristBis < 0 ? -1 : Math.max(0, (fristBis - zeit) / 20); boolean geisel = k.art().equals("geiseln");
		int fertig = switch (k.art()) { case "geiseln", "zugriff" -> sicher; case "razzia" -> gesamt - uebrig(); default -> frei; };
		Netz.Stand s = new Netz.Stand(phase, nr, fertig, gesamt, geisel ? frei - sicher : 0, uebrig(), zeit / 20, f, gearbeitet * 100 / ENTSCHAERFEN, k.sammeln()[0], k.sammeln()[2]); jeder(p -> ServerPlayNetworking.send(p, s));
	}
	void gewonnen() {
		punkte += Math.max(0, k.sollzeit() - zeit / 20) * 2 + 400; if (alarm < 0) punkte += 500;
		String note = punkte >= 2900 ? "S" : punkte >= 2300 ? "A" : punkte >= 1700 ? "B" : "C"; boolean rekord = punkte > Sicherung.profil(wer).best[nr];
		jeder(p -> { Sicherung.Profil f = Sicherung.profil(p); f.best[nr] = Math.max(f.best[nr], punkte); f.geld += punkte / 10; Sicherung.melden(p); }); fertig(true, "clutch.gewonnen.info", note, rekord);
	}
	void verloren(String grund) { if (ende < 0) fertig(false, grund, "-", false); }
	private void fertig(boolean ja, String grund, String note, boolean rekord) {
		if (nebenbei()) titel(Component.translatable(ja ? "clutch.gewonnen" : "clutch.verloren"), Component.translatable(grund), ja ? ChatFormatting.GREEN : ChatFormatting.RED); stand(2); ende = 70; Regie.schluss(ja);
		letztes = new Netz.Ende(nr, "", ja, grund, Math.max(0, punkte), note, fest, aus, zeit / 20, alarm < 0, rekord);
	}
	Netz.Ende letztes;
	void schliessen(boolean heim) {
		Regie.leeren(); Knall.aufraeumen(welt); bringer.forEach(Verkehr::weg); team.forEach(Entity::discard); taeter.forEach(Entity::discard); geiseln.forEach(Entity::discard); dinge.forEach(Entity::discard); halten(false); an = null; Leben.uhr(welt, Sicherung.von(welt.getServer()).uhr);
		zuletzt(heim);
	}
	void zuletzt(boolean heim) {
		if (!heim) return;
		jeder(p -> { auf(p, 0); ServerPlayNetworking.send(p, Netz.Stand.KEINER); Leben.heim(p); if (letztes != null) ServerPlayNetworking.send(p, letztes); });
	}

	// ── Ereignisse ──
	static void abbrechen(ServerPlayer p) {
		if (!im(p)) return; if (an.wer == p) { an.schliessen(true); return; }     // nur wer führt, beendet den Einsatz für alle
		an.raus(p); ServerPlayNetworking.send(p, Netz.Stand.KEINER); Leben.heim(p);
	}
	static void verlassen(ServerPlayer p) { if (!im(p)) return; if (an.truppe.size() == 1) an.schliessen(false); else an.raus(p); }
	static void vergessen() { an = null; }
	/** Spieler hätte sterben müssen: Einsatz verloren statt Tod. */
	static boolean umgefallen(ServerPlayer p) {
		if (!im(p)) { if (!Stadt.ist(p.level())) return false; Leben.heim(p); return true; }
		if (liegt(p)) { p.setHealth(1); return true; } if (an.ende < 0 && an.truppe.size() - an.liegt.size() > 1) { an.hinlegen(p); return true; }
		for (ServerPlayer q : List.copyOf(an.liegt.keySet())) an.auf(q, 0); an.truppe.forEach(q -> q.setHealth(q.getMaxHealth())); an.verloren("clutch.verloren.spieler"); return true;
	}
	static void gestorben(LivingEntity e) {
		if (an == null || an.ende >= 0) return;
		if (e instanceof Geisel g && an.geiseln.contains(g)) an.verloren("clutch.verloren.geisel");
		else if (e instanceof Taeter t && an.taeter.contains(t)) {
			if (t.lage() >= Taeter.ERGEBEN) { an.punkte -= 300; an.alle("clutch.unbewaffnet", ChatFormatting.RED); } else { an.aus++; an.punkte += 100; Regie.ereignis(t.boss ? Regie.BOSS : Regie.AUS); an.spruch("aus", 5); }
		}
	}
	static void festgenommen(Taeter t) {
		if (an == null) return;
		an.fest++; an.punkte += 200; an.alle(t.boss ? "clutch.boss.fest" : "clutch.festgenommen", ChatFormatting.AQUA); Regie.ereignis(t.boss ? Regie.BOSS : Regie.FEST); an.spruch("fest", 3);
		if (t.gesucht && an.treffpunkt().y > 0) t.mitkommen();
		if (t.boss) { an.punkte += 700; if (an.k.art().equals("zugriff")) an.sicher = 1; }
		if (an.k.art().equals("bombe")) an.dinge.stream().filter(d -> d.art() == Ding.KOFFER && !d.echt).findFirst().ifPresent(d -> { d.art(Ding.LEER); an.frei++; an.alle("clutch.bombe.verrat", ChatFormatting.AQUA); });
	}
	/** Ein Flüchtender hat sein Ziel erreicht. */
	static void entkommen(Taeter t) { if (an != null && an.ende < 0) an.verloren("clutch.verloren.entkommen"); }
	static void leise(ServerPlayer p) { if (im(p)) { an.punkte += 60; sagen(p, "clutch.messer.leise", ChatFormatting.AQUA); Regie.ereignis(Regie.LEISE); } }
	static void bossGibtAuf() { if (an != null) an.alle("clutch.boss.gibtauf", ChatFormatting.AQUA); }
	static void befreit() { if (an != null) { an.frei++; an.alle("clutch.befreit", ChatFormatting.GREEN); } }
	static void gerettet() { if (an != null) { an.sicher++; an.punkte += 400; an.alle("clutch.gerettet", ChatFormatting.GREEN); Regie.ereignis(Regie.GERETTET); } }
	static void ding(Ding d, ServerPlayer p) { if (d.art() == Ding.KLAPPE) return; if (an != null && an.ende < 0 && an.dinge.contains(d)) an.fund(d, p); }
	void fund(Ding d, ServerPlayer p) {
		if (d.art() == Ding.BEWEIS) { nehmen(d); alle(frei >= gesamt ? "clutch.beweise.alle" : "clutch.beweis", ChatFormatting.GREEN); } else koffer(d, p);
	}
	void nehmen(Ding d) { Regie.ereignis(Regie.FUND); dinge.remove(d); d.discard(); frei++; punkte += 300; welt.playSound(null, d.blockPosition(), Clutch.TON_LADEN, SoundSource.PLAYERS, 0.5f, 1.4f); }
	void koffer(Ding d, ServerPlayer p) {
		if (d.echt) { if (arbeit == null) { arbeit = d; arbeiter = p; gearbeitet = 0; alle("clutch.bombe.echt", ChatFormatting.GOLD); } }
		else { d.art(Ding.LEER); frei++; punkte += 50; alle("clutch.bombe.falsch", ChatFormatting.GRAY); }
	}
	static void rufen(ServerPlayer p) {
		if (!im(p)) { if (Stadt.ist(p.level()) && !p.getCooldowns().isOnCooldown(Clutch.MESSER)) { p.getCooldowns().addCooldown(Clutch.MESSER, 40); sagen(p, "clutch.ruf", ChatFormatting.WHITE); Leben.haendeHoch(p); } return; }
		if (an.ende >= 0 || an.rufPause > 0) return;
		an.rufPause = 40; sagen(p, "clutch.ruf", ChatFormatting.WHITE);
		p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.PILLAGER_CELEBRATE, SoundSource.PLAYERS, 0.8f, 1.1f);
		boolean ja = false;
		for (Taeter t : an.taeter) if (t.frei() && t.distanceToSqr(p) < 144) { if (t.hasLineOfSight(p)) ja |= t.rufen(p); else t.alarm(p.position()); }
		if (ja) sagen(p, "clutch.ergibt", ChatFormatting.AQUA);
	}
	static void geraeusch(ServerPlayer p, int weit) {
		if (Bahn.laut(p)) weit /= 3;                                             // der Zug übertönt fast alles
		if (!im(p)) { Leben.schreck(p.position(), weit); return; } if (Testmodus.an(Testmodus.UNSICHTBAR)) return;
		Taeter wer = null;
		for (Taeter t : an.taeter) if (t.frei() && t.distanceToSqr(p) < weit * weit) { t.alarm(p.position()); wer = t; }
		if (wer != null && weit > 20) alarm(wer);
	}
	static void alarm(Taeter t) {
		if (an == null || an.alarm >= 0) return;
		an.alarm = an.zeit; an.jeder(p -> p.playNotifySound(Clutch.TON_ALARM, SoundSource.AMBIENT, 0.8f, 1)); an.alle("clutch.alarm", ChatFormatting.RED);
		an.funk("alarm"); an.alarmiert(); Regie.ereignis(Regie.ALARM); an.spruch("alarm", 1);
	}
	void alarmiert() { if (k.art().equals("bombe")) fristBis = Math.min(fristBis, zeit + KURZ * 20); else if (!k.art().equals("razzia")) fristBis = zeit + k.geduld() * 20; }

	// ── Auskunft für die Figuren ──
	static boolean im(ServerPlayer p) { return an != null && an.truppe.contains(p); }
	/** Nicht in der lebendigen Stadt, sondern in einem Einsatz, für den Passanten und Zentrale ruhen. */
	static boolean fern(ServerPlayer p) { return im(p) && !an.nebenbei(); }
	/** Läuft gerade ein Einsatz, zu dem alle hingebracht werden? */
	static boolean fern() { return an != null && !an.nebenbei(); }
	boolean nebenbei() { return false; }
	/** Spielt der Auftrag auf den Straßen, sodass der Verkehr weiterläuft? */
	boolean unterwegs() { return false; }
	private int stumm;
	/** Ein Kollege ruft etwas durch; selten sagt, wie oft er lieber schweigt. */
	void spruch(String was, int selten) {
		if (team.isEmpty() || zeit < stumm || welt.random.nextInt(selten) != 0) return; stumm = zeit + 20 * 9; Kollege k = team.get(welt.random.nextInt(team.size())); if (k.isRemoved()) return; String t = "clutch.team." + was + "." + welt.random.nextInt(3); jeder(p -> Auftrag.funk(p, "clutch.team." + (k.haut() < 4 ? "b" : "s") + k.nr % 4, t));
	}
	boolean hat(Entity e) { return team.contains(e) || taeter.contains(e) || geiseln.contains(e) || dinge.contains(e); }
	static boolean gehoert(Entity e) { return an != null && an.hat(e) || Editor.kennt(e); }
	static ServerPlayer spieler() { return an == null || an.ende >= 0 ? null : an.wer; }
	/** Wer dieser Figur am nächsten ist und noch steht. */
	static ServerPlayer spieler(Entity e) { return an == null || an.ende >= 0 ? null : an.nah(e); }
	static List<ServerPlayer> alleSpieler() { return an == null || an.ende >= 0 ? List.of() : an.truppe; }
	static int uebrig() { return an == null ? 0 : (int) an.taeter.stream().filter(Taeter::frei).count(); }
	static boolean mutlos() { return an != null && uebrig() <= 3; }
	static BlockPos streife(Taeter t) { return an.weg(t); }
	BlockPos weg(Taeter t) { return Stadt.platz(wege.get(t.getRandom().nextInt(wege.size()))); }
	static Vec3 wagen() { return an.treffpunkt(); }
	Vec3 treffpunkt() { return Vec3.atBottomCenterOf(Stadt.platz(k.sammeln())); }

	void titel(Component oben, Component unten, ChatFormatting f) {
		jeder(p -> { p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 60, 16)); p.connection.send(new ClientboundSetSubtitleTextPacket(unten)); p.connection.send(new ClientboundSetTitleTextPacket(oben.copy().withStyle(f))); });
	}
	static void sagen(ServerPlayer p, String s, ChatFormatting f) { p.sendSystemMessage(Component.translatable(s).withStyle(f)); }
}
