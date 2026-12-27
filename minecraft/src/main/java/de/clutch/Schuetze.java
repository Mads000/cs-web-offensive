package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Schießen und Nachladen, komplett auf dem Server. */
public final class Schuetze {
	private static final class Lage { int naechster, beginn, fertig, stufe, fehlt; ItemStack laedt; }
	private static final Map<UUID, Lage> LAGE = new HashMap<>();
	private static final double WEITE = 96;

	static void leeren() { LAGE.clear(); }
	private static Lage lage(ServerPlayer p) { return LAGE.computeIfAbsent(p.getUUID(), u -> new Lage()); }

	static void abbrechen(ServerPlayer p) { Lage l = lage(p); if (l.laedt != null) { l.laedt.remove(Clutch.LAEDT); l.laedt = null; } }

	static void takt(MinecraftServer s) {
		int jetzt = s.getTickCount();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			Lage l = LAGE.get(p.getUUID());
			if (l == null || l.laedt == null) continue;
			ItemStack st = p.getMainHandItem();
			if (st != l.laedt) { l.laedt.remove(Clutch.LAEDT); l.laedt = null; continue; }                  // Waffe gewechselt: Nachladen bricht ab
			Waffe w = (Waffe) st.getItem(); int seit = jetzt - l.beginn; float f = (float) seit / (l.fertig - l.beginn);
			if (w.einzeln()) { if (l.stufe < l.fehlt && seit >= 12 + 9 * l.stufe) { l.stufe++; fuellen(st, 1); ton(p, Clutch.TON_MAGREIN, 1.35f); } }
			else if (l.stufe < 3 && f >= new float[] { 0.2f, 0.52f, 0.8f }[l.stufe]) { ton(p, l.stufe == 0 ? Clutch.TON_MAGRAUS : l.stufe == 1 ? Clutch.TON_MAGREIN : Clutch.TON_VERSCHLUSS, 1); l.stufe++; }
			if (jetzt < l.fertig) continue;
			st.remove(Clutch.LAEDT); l.laedt = null; if (w.einzeln()) ton(p, Clutch.TON_VERSCHLUSS, 1); fuellen(st, 999);
		}
	}

	private static void ton(ServerPlayer p, net.minecraft.sounds.SoundEvent t, float hoch) { p.level().playSound(null, p.getX(), p.getY() + 1, p.getZ(), t, SoundSource.PLAYERS, 0.6f, hoch); }
	private static void fuellen(ItemStack st, int n) { n = Math.min(n, Waffe.fehlt(st)); st.set(Clutch.MAGAZIN, Waffe.magazin(st) + n); st.set(Clutch.RESERVE, Waffe.reserve(st) - n); }

	static void laden(ServerPlayer p) {
		ItemStack st = p.getMainHandItem(); Lage l = lage(p);
		if (!(st.getItem() instanceof Waffe w) || l.laedt != null || Waffe.magazin(st) >= w.w.magazin() || Waffe.reserve(st) <= 0) return;
		int dauer = w.ladezeit(Waffe.fehlt(st)); l.laedt = st; l.stufe = 0; l.fehlt = Waffe.fehlt(st); l.beginn = p.server.getTickCount(); l.fertig = l.beginn + dauer;
		st.set(Clutch.LAEDT, dauer); p.getCooldowns().addCooldown(w, dauer);
	}

	static void schuss(ServerPlayer p, Netz.Schuss n) {
		if (Mission.liegt(p)) return;
		ItemStack st = p.getMainHandItem(); int jetzt = p.server.getTickCount(); Lage l = lage(p);
		if (!(st.getItem() instanceof Waffe wa) || p.isSpectator() || !p.isAlive() || l.laedt != null || jetzt < l.naechster || !Float.isFinite(n.yaw()) || !Float.isFinite(n.pitch())) return;
		Waffe.Werte w = wa.w; l.naechster = jetzt + w.takt();
		ServerLevel welt = p.serverLevel();
		if (Waffe.magazin(st) <= 0) {
			welt.playSound(null, p.getX(), p.getEyeY(), p.getZ(), Clutch.TON_LEER, SoundSource.PLAYERS, 0.5f, 1f); laden(p); return;
		}
		if (!Testmodus.an(Testmodus.MUNITION)) st.set(Clutch.MAGAZIN, Waffe.magazin(st) - 1);
		RandomSource z = p.getRandom(); Vec3 von = p.getEyePosition(), blick = Vec3.directionFromRotation(n.pitch(), n.yaw());
		float streu = w.streuung() * (n.zielt() ? w.ziel() : Waffe.laser(st) ? 0.5f : 1) * (p.isSprinting() ? 1.8f : p.isCrouching() ? 0.7f : 1);
		DamageSource quelle = welt.damageSources().source(Clutch.SCHUSS, p); int zeichen = 0;
		for (int i = 0; i < w.kugeln(); i++) {
			Treffer t = strahl(welt, p, von, streuen(blick, streu, z), e -> e != p && e != p.getVehicle());
			Fahrzeug auto = Fahrzeug.getroffen(welt, p, von, t.ort); if (auto != null) { spur(welt, von.add(blick.scale(1.2)).add(0, -0.15, 0), t.ort, new Treffer(t.ort, null, null)); auto.hurt(quelle, w.schaden()); welt.playSound(null, auto.blockPosition(), Clutch.TON_AUFPRALL, SoundSource.PLAYERS, 0.8f, 1.2f); if (auto.flucht || auto instanceof Hubschrauber h && h.feind) zeichen = Math.max(zeichen, Netz.TREFFER); continue; }
			spur(welt, von.add(blick.scale(1.2)).add(0, -0.15, 0), t.ort, t);
			if (t.block != null) Knall.getroffen(welt, t.block.getBlockPos(), p);
			if (t.wer == null) continue;
			boolean kopf = t.ort.y > t.wer.getEyeY() - 0.22 && t.wer.getBbHeight() > 1;
			if (t.wer.hurt(quelle, w.schaden() * (Waffe.gedaempft(st) ? 0.92f : 1) * (kopf ? 2.2f : 1) * (Testmodus.an(Testmodus.STARK) ? 50 : 1))) zeichen = !t.wer.isAlive() ? Netz.AUS : Math.max(zeichen, kopf ? Netz.KOPF : Netz.TREFFER); if (kopf && !t.wer.isAlive() && t.wer instanceof Taeter) Regie.ereignis(Regie.KOPF);
		}
		if (zeichen > 0) ServerPlayNetworking.send(p, new Netz.Zeichen(zeichen));
		welt.playSound(null, p.getX(), p.getEyeY(), p.getZ(), Waffe.gedaempft(st) ? Clutch.TON_LEISE : w.ton(), SoundSource.PLAYERS, Waffe.laut(st) > 20 ? 3f : 0.7f, 0.96f + z.nextFloat() * 0.08f);
		Mission.geraeusch(p, Waffe.laut(st));
	}

	public record Treffer(Vec3 ort, LivingEntity wer, BlockHitResult block) { }

	static Vec3 streuen(Vec3 r, double s, RandomSource z) { return r.add(z.nextGaussian() * s, z.nextGaussian() * s, z.nextGaussian() * s).normalize(); }

	/** Gerader Schuss: erst Blöcke, dann die nächste Figur davor. */
	static Treffer strahl(ServerLevel welt, Entity schuetze, Vec3 von, Vec3 richtung, Predicate<Entity> wen) {
		Vec3 bis = von.add(richtung.scale(WEITE));
		BlockHitResult b = welt.clip(new ClipContext(von, bis, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, schuetze));
		boolean wand = b.getType() != HitResult.Type.MISS; if (wand) bis = b.getLocation();
		LivingEntity wer = null; double nah = von.distanceToSqr(bis); Vec3 ort = bis;
		for (Entity e : welt.getEntities(schuetze, new AABB(von, bis).inflate(1), e -> e instanceof LivingEntity l && l.isAlive() && !e.isSpectator() && wen.test(e))) {
			Optional<Vec3> o = e.getBoundingBox().inflate(0.08).clip(von, bis);
			if (o.isPresent() && von.distanceToSqr(o.get()) < nah) { nah = von.distanceToSqr(o.get()); wer = (LivingEntity) e; ort = o.get(); }
		}
		return new Treffer(ort, wer, wer == null && wand ? b : null);
	}

	static void spur(ServerLevel welt, Vec3 von, Vec3 bis, Treffer t) {
		Vec3 d = bis.subtract(von); double l = d.length();
		for (double s = 2; s < Math.min(l, 40); s += 3) welt.sendParticles(ParticleTypes.CRIT, von.x + d.x * s / l, von.y + d.y * s / l, von.z + d.z * s / l, 1, 0, 0, 0, 0);
		welt.sendParticles(ParticleTypes.SMOKE, von.x, von.y, von.z, 1, 0, 0, 0, 0.01);
		if (t.block != null) welt.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, welt.getBlockState(t.block.getBlockPos())), bis.x, bis.y, bis.z, 5, 0.05, 0.05, 0.05, 0.05);
		else if (t.wer != null) welt.sendParticles(ParticleTypes.DAMAGE_INDICATOR, bis.x, bis.y, bis.z, 1, 0.05, 0.05, 0.05, 0.1);
	}
	private Schuetze() { }
}
