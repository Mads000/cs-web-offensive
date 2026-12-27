package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Explosionen: rote Fässer, Autos, Hubschrauber. Die Stadt selbst bleibt dabei heil. */
final class Knall {
	private record Spaeter(BlockPos ort, ServerPlayer wer, int[] rest) { }
	private record Fass(BlockPos ort, BlockState vorher, int[] rest) { }
	private static final List<Spaeter> ZUENDER = new ArrayList<>(); private static final List<Fass> WEG = new ArrayList<>(); private static final int ZURUECK = 20 * 90;
	private static Block rot;

	static boolean istFass(BlockState s) { if (rot == null) rot = BuiltInRegistries.BLOCK.get(Clutch.id("fass_rot")); return s.is(rot); }
	/** Rotes Fass für einen Einsatz aufstellen, wenn dort Platz ist. */
	static void aufstellen(ServerLevel w, BlockPos b) { istFass(w.getBlockState(b)); if (w.isEmptyBlock(b) && !w.isEmptyBlock(b.below())) { WEG.add(new Fass(b.immutable(), w.getBlockState(b), new int[] { 20 * 60 * 15 })); w.setBlock(b, rot.defaultBlockState(), 2 | 16); } }
	/** Treffer auf einen Block: Rote Fässer gehen hoch. */
	static void getroffen(ServerLevel w, BlockPos b, ServerPlayer wer) { if (istFass(w.getBlockState(b)) && ZUENDER.stream().noneMatch(z -> z.ort.equals(b))) ZUENDER.add(new Spaeter(b.immutable(), wer, new int[] { 3 })); }

	/** Große Explosion mit Feuerball, Druckwelle und Wackeln. */
	static void zuenden(ServerLevel w, Vec3 o, ServerPlayer wer, float kraft) { zuenden(w, o, wer, kraft, true); }
	/** Explosion nur fürs Bild. */ static void schau(ServerLevel w, Vec3 o) { zuenden(w, o, null, 1.3f, false); }
	private static void zuenden(ServerLevel w, Vec3 o, ServerPlayer wer, float kraft, boolean echt) {
		w.playSound(null, o.x, o.y, o.z, Clutch.TON_KNALL, SoundSource.PLAYERS, 5 * kraft, 0.92f + w.random.nextFloat() * 0.14f); w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, o.x, o.y + 0.6, o.z, 1, 0, 0, 0, 0); w.sendParticles(ParticleTypes.FLAME, o.x, o.y + 0.5, o.z, 90, 0.5, 0.4, 0.5, 0.2 * kraft); for (int i = 0; i < 3; i++) w.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1, 0.75f - i * 0.25f, 0.25f - i * 0.1f), 4), o.x, o.y + 1 + i * 0.5, o.z, 40, 1.1 * kraft, 0.8 * kraft, 1.1 * kraft, 0); w.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, o.x, o.y + 0.5, o.z, 14, 0.8, 0.4, 0.8, 0.02);
		druck(w, o, wer, 7.5 * kraft, echt ? 30 * kraft : 0, null); if (wer != null) Mission.geraeusch(wer, 70); else Leben.schreck(o, 50); Regie.ereignis(Regie.KNALL); if (!echt) return;
		BlockPos m = BlockPos.containing(o); for (BlockPos b : BlockPos.betweenClosed(m.offset(-4, -2, -4), m.offset(4, 2, 4))) if (istFass(w.getBlockState(b)) && ZUENDER.stream().noneMatch(z -> z.ort.equals(b))) ZUENDER.add(new Spaeter(b.immutable(), wer, new int[] { 5 + w.random.nextInt(9) }));
		for (Fahrzeug f : w.getEntitiesOfClass(Fahrzeug.class, new AABB(o, o).inflate(5 * kraft))) if (f.brennt == 0) f.hurt(wer == null ? w.damageSources().generic() : w.damageSources().source(Clutch.SCHUSS, wer), 90);
	}
	/** Splitter und Druck auf alle, die nicht hinter einer Wand stehen; Spieler in der Nähe sehen das Bild wackeln. */
	static void druck(ServerLevel w, Vec3 o, ServerPlayer wer, double weite, double schaden, Entity ohne) {
		w.sendParticles(ParticleTypes.EXPLOSION, o.x, o.y + 0.4, o.z, 5, 0.8, 0.5, 0.8, 0); w.sendParticles(ParticleTypes.LARGE_SMOKE, o.x, o.y, o.z, 40, 0.9, 0.7, 0.9, 0.03); w.sendParticles(ParticleTypes.LAVA, o.x, o.y, o.z, 10, 0.3, 0.2, 0.3, 0);
		for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new AABB(o, o).inflate(weite), e -> e.isAlive() && !e.isSpectator())) {
			Vec3 mitte = e.position().add(0, e.getBbHeight() / 2, 0); double weit = mitte.distanceTo(o); if (schaden <= 0 || weit >= weite || !frei(w, e.getEyePosition(), o, ohne) && !frei(w, e.position().add(0, 0.4, 0), o, ohne)) continue; float m = (float) (schaden * (1 - weit / (weite + 0.5)));
			e.hurt(wer == null ? w.damageSources().generic() : w.damageSources().source(Clutch.SCHUSS, wer), e instanceof ServerPlayer ? m * 0.5f : m); if (!(e instanceof ServerPlayer) && !e.isPassenger()) { Vec3 s = mitte.subtract(o).normalize().scale(0.9 * (1 - weit / weite)); e.setDeltaMovement(e.getDeltaMovement().add(s.x, 0.25 + Math.abs(s.y) * 0.4, s.z)); e.hurtMarked = true; }
		}
		for (ServerPlayer p : w.players()) { double d = p.position().distanceTo(o), r = weite * 5; if (d < r) ServerPlayNetworking.send(p, new Netz.Zeichen(Netz.BEBEN + (int) Math.clamp(38 * (1 - d / r), 4, 38))); }
	}
	private static boolean frei(ServerLevel w, Vec3 a, Vec3 b, Entity e) { return w.clip(new ClipContext(a, b, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e == null ? net.minecraft.world.phys.shapes.CollisionContext.empty() : net.minecraft.world.phys.shapes.CollisionContext.of(e))).getType() == HitResult.Type.MISS; }

	private record Fern(Vec3 ort, int[] rest) { } private static final List<Fern> FERN = new ArrayList<>();
	/** Explosion für das Bild: Sie wartet, bis niemand in der Nähe ist, und verletzt keinen. */
	static void zeigen(Vec3 o, int in) { FERN.add(new Fern(o, new int[] { in })); }

	static void takt(ServerLevel w) {
		FERN.removeIf(f -> { if (--f.rest[0] > 0) return false; if (!w.getEntitiesOfClass(LivingEntity.class, new AABB(f.ort, f.ort).inflate(9)).isEmpty() && f.rest[0] > -100) return false; zuenden(w, f.ort, null, 1.3f, false); return true; });
		for (Spaeter z : List.copyOf(ZUENDER)) if (--z.rest[0] <= 0) { ZUENDER.remove(z); BlockState s = w.getBlockState(z.ort); if (!istFass(s)) continue; if (WEG.stream().noneMatch(f -> f.ort.equals(z.ort))) WEG.add(new Fass(z.ort, s, new int[] { ZURUECK })); w.setBlock(z.ort, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16); zuenden(w, Vec3.atCenterOf(z.ort), z.wer, 1); }
		WEG.removeIf(f -> { if (--f.rest[0] > 0) return false; if (w.getNearestPlayer(f.ort.getX() + 0.5, f.ort.getY(), f.ort.getZ() + 0.5, 2, false) != null) { f.rest[0] = 60; return false; } if (w.isLoaded(f.ort)) w.setBlock(f.ort, f.vorher, 2 | 16); else { f.rest[0] = 100; return false; } return true; });
	}
	/** Alles zurückstellen: aufgestellte Fässer weg, gesprengte wieder her. */
	static void aufraeumen(ServerLevel w) { ZUENDER.clear(); FERN.clear(); WEG.forEach(f -> w.setBlock(f.ort, f.vorher, 2 | 16)); WEG.clear(); }
	private Knall() { }
}
