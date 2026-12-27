package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Fliegende Granate: prallt ab, zündet und bleibt beim Rauch als Wolke stehen. */
public class Wurf extends Entity {
	private static final EntityDataAccessor<Integer> ART = SynchedEntityData.defineId(Wurf.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> WOLKE = SynchedEntityData.defineId(Wurf.class, EntityDataSerializers.BOOLEAN);
	public static final int RAUCHDAUER = 340; public static final float RADIUS = 4.2f;
	private static final int ZUENDER = 34;
	private static final List<Wurf> WOLKEN = new ArrayList<>();
	private ServerPlayer werfer;
	/** Alter der Wolke in Takten. */
	public int wolke;

	public Wurf(EntityType<? extends Wurf> t, Level w) { super(t, w); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(ART, 0); b.define(WOLKE, false); }
	public int art() { return entityData.get(ART); }
	public boolean istWolke() { return entityData.get(WOLKE); }
	/** Wie groß die Wolke gerade ist, 0 bis 1. */
	public float dichte(float t) { float a = wolke + t; return Math.clamp(Math.min(a / 16, (RAUCHDAUER - a) / 60), 0, 1); }
	static void leeren() { WOLKEN.clear(); }

	static void werfen(ServerPlayer p) {
		if (Mission.liegt(p)) return;
		ItemStack st = p.getMainHandItem(); if (!(st.getItem() instanceof Granate g) || p.isSpectator() || !p.isAlive() || p.getCooldowns().isOnCooldown(g)) return;
		Wurf w = Clutch.WURF.create(p.serverLevel()); w.entityData.set(ART, g.art); w.werfer = p; Vec3 r = p.getLookAngle();
		w.setPos(p.getEyePosition().add(r.scale(0.35)).add(0, -0.15, 0)); w.setDeltaMovement(r.scale(p.isCrouching() ? 0.55 : 1.05).add(0, 0.16, 0).add(p.getDeltaMovement().multiply(1, 0, 1)));
		p.serverLevel().addFreshEntity(w); if (!p.isCreative()) st.shrink(1);
		if (Stadt.ist(p.level()) && !Mission.im(p)) p.getCooldowns().addCooldown(g, 40);
	}

	@Override public void tick() {
		super.tick();
		if (istWolke()) {
			wolke++; setDeltaMovement(Vec3.ZERO);
			if (!level().isClientSide && wolke > RAUCHDAUER) { WOLKEN.remove(this); discard(); } return;
		}
		Vec3 v = getDeltaMovement().add(0, -0.05, 0); setDeltaMovement(v); move(MoverType.SELF, v); Vec3 n = getDeltaMovement();
		boolean x = Math.abs(n.x - v.x) > 1e-4, y = Math.abs(n.y - v.y) > 1e-4, z = Math.abs(n.z - v.z) > 1e-4;
		if (x || y || z) {
			if (!level().isClientSide && v.length() > 0.22) level().playSound(null, getX(), getY(), getZ(), Clutch.TON_AUFPRALL, SoundSource.PLAYERS, 0.6f, 0.9f + random.nextFloat() * 0.2f);
			n = new Vec3(x ? -v.x * 0.45 : v.x * 0.72, y ? Math.abs(v.y) < 0.12 ? 0 : -v.y * 0.38 : v.y, z ? -v.z * 0.45 : v.z * 0.72);
		}
		setDeltaMovement(n.scale(0.985));
		if (!level().isClientSide && tickCount >= ZUENDER) zuenden((ServerLevel) level());
	}
	private void zuenden(ServerLevel w) {
		Vec3 o = position().add(0, 0.4, 0); if (werfer != null) Mission.geraeusch(werfer, art() == Granate.RAUCH ? 12 : 60);
		switch (art()) {
			case Granate.RAUCH -> { entityData.set(WOLKE, true); WOLKEN.add(this); ton(w, Clutch.TON_RAUCH, 1.2f); return; }
			case Granate.BLITZ -> {
				ton(w, Clutch.TON_BLITZ, 3); w.sendParticles(ParticleTypes.FLASH, o.x, o.y, o.z, 1, 0, 0, 0, 0); w.sendParticles(ParticleTypes.FIREWORK, o.x, o.y, o.z, 30, 0.1, 0.1, 0.1, 0.2);
				for (LivingEntity e : nah(w, 18)) {
					Vec3 zu = o.subtract(e.getEyePosition()); double weit = zu.length(), dort = e.getViewVector(1).dot(zu.normalize()); if (!frei(e.getEyePosition(), o)) continue;
					double kraft = Math.min(1, 1.35 - weit / 18) * (dort > 0.2 || weit < 3 ? 1 : dort > -0.4 ? 0.55 : 0.2); if (kraft <= 0.05) continue;
					if (e instanceof Taeter t) t.blenden((int) (30 + 110 * kraft)); else if (e instanceof ServerPlayer p) ServerPlayNetworking.send(p, new Netz.Zeichen(Netz.BLEND + (int) (100 * kraft)));
				}
			}
			default -> {
				ton(w, Clutch.TON_SPLITTER, 4); w.sendParticles(ParticleTypes.EXPLOSION, o.x, o.y + 0.4, o.z, 5, 0.8, 0.5, 0.8, 0); w.sendParticles(ParticleTypes.LARGE_SMOKE, o.x, o.y, o.z, 40, 0.9, 0.7, 0.9, 0.03); w.sendParticles(ParticleTypes.LAVA, o.x, o.y, o.z, 10, 0.3, 0.2, 0.3, 0);
				for (LivingEntity e : nah(w, 7)) { double weit = e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(o); if (weit < 7 && (frei(e.getEyePosition(), o) || frei(e.position().add(0, 0.4, 0), o))) { float m = (float) (28 * (1 - weit / 7.5)); e.hurt(werfer == null ? w.damageSources().generic() : w.damageSources().source(Clutch.SCHUSS, werfer), e instanceof ServerPlayer ? m * 0.6f : m); } }
			}
		}
		discard();
	}
	private void ton(ServerLevel w, net.minecraft.sounds.SoundEvent t, float laut) { w.playSound(null, getX(), getY(), getZ(), t, SoundSource.PLAYERS, laut, 1); }
	private List<LivingEntity> nah(ServerLevel w, double r) { return w.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(r), e -> e.isAlive() && !e.isSpectator()); }
	private boolean frei(Vec3 a, Vec3 b) { return level().clip(new ClipContext(a, b, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS; }

	/** Liegt zwischen a und b dichter Rauch? */
	static boolean verdeckt(Vec3 a, Vec3 b) {
		for (Wurf w : WOLKEN) {
			if (w.isRemoved() || w.dichte(0) < 0.5f) continue;
			Vec3 m = w.position().add(0, 1.4, 0), d = b.subtract(a); double t = Math.clamp(m.subtract(a).dot(d) / Math.max(1e-6, d.lengthSqr()), 0, 1);
			if (a.add(d.scale(t)).distanceToSqr(m) < RADIUS * RADIUS * 0.55) return true;
		}
		return false;
	}
	@Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
	@Override protected void readAdditionalSaveData(CompoundTag t) { }
	@Override protected void addAdditionalSaveData(CompoundTag t) { }
}
