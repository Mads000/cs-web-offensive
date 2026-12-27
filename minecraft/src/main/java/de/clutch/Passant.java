package de.clutch;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Läuft über die Gehwege der Stadt. Nimmt keinen Schaden, rennt aber vor Schüssen weg. */
public class Passant extends Figur {
	private int warten, angst; private float tempo = 0.55f;
	public Passant(EntityType<? extends Passant> t, Level w) { super(t, w); }
	void fliehen(Vec3 o) {
		angst = 200; Vec3 weg = position().subtract(o).multiply(1, 0, 1); weg = weg.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : weg.normalize();
		getNavigation().moveTo(getX() + weg.x * 24, getY(), getZ() + weg.z * 24, 1.2);
	}
	@Override protected void customServerAiStep() {
		super.customServerAiStep(); if (angst > 0) angst--;
		if (!getNavigation().isDone() || --warten > 0) return;
		warten = angst > 0 ? 5 : 20 + random.nextInt(80); int[] z = Leben.ziel(random, position());
		if (z != null) { if (random.nextInt(4) == 0) tempo = 0.5f + random.nextFloat() * 0.2f; getNavigation().moveTo(z[0] + 0.5, z[1] + Stadt.Y0, z[2] + 0.5, angst > 0 ? 1.1 : tempo); }
	}
	@Override public boolean hurt(DamageSource q, float m) { if (!level().isClientSide && q.getSourcePosition() != null) fliehen(q.getSourcePosition()); return false; }
}
