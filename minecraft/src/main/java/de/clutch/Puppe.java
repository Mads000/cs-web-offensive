package de.clutch;

import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Steht in der Umkleide der Zentrale auf einem Podest und zeigt einen Skin. */
public class Puppe extends Figur {
	public Puppe(EntityType<? extends Puppe> t, Level w) { super(t, w); setNoAi(true); setNoGravity(true); setSilent(true); }
	void stellen(int skin, double[] o) {
		haut(skin); moveTo(o[0], o[1] + Stadt.Y0, o[2], (float) o[3], 0); setYHeadRot((float) o[3]); yBodyRot = yBodyRotO = (float) o[3];
		setCustomName(Component.translatable("clutch.skin." + skin)); setCustomNameVisible(true);
	}
	@Override public String hinweis() { return "clutch.taste.anziehen"; }
	@Override public boolean hurt(DamageSource q, float m) { return false; }
	@Override public boolean isPushable() { return false; }
	@Override protected void doPush(Entity e) { }
}
