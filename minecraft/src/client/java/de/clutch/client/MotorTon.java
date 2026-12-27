package de.clutch.client;

import de.clutch.Clutch;
import de.clutch.Fahrzeug;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Motorgeräusch, das mit dem Tempo höher wird. */
class MotorTon extends AbstractTickableSoundInstance {
	private final Fahrzeug f;
	MotorTon(Fahrzeug f) { super(Clutch.TON_MOTOR, SoundSource.PLAYERS, SoundInstance.createUnseededRandom()); this.f = f; looping = true; delay = 0; volume = 0.01f; x = f.getX(); y = f.getY(); z = f.getZ(); }
	@Override public boolean canStartSilent() { return true; }
	@Override public void tick() {
		if (f.isRemoved() || f.getPassengers().isEmpty()) { f.ton = false; stop(); return; } x = f.getX(); y = f.getY(); z = f.getZ(); boolean ich = f.hasPassenger(Minecraft.getInstance().player); float v = Math.abs(f.tempo) / f.typ().spitze();
		volume = Mth.lerp(0.2f, volume, ich ? 0.3f + v * 0.25f : 0.22f + v * 0.2f); pitch = Mth.lerp(0.15f, pitch, (f.motorrad() ? 1.0f : f.art() == Fahrzeug.TRANSPORTER ? 0.6f : 0.75f) + (v * 4 % 1.35f) * 0.42f + v * 0.35f);
	}
	/** Startet für jedes besetzte Fahrzeug in der Nähe den Ton. */
	static void takt(Minecraft mc) { if (mc.player.tickCount % 10 == 0) for (Fahrzeug f : mc.level.getEntitiesOfClass(Fahrzeug.class, mc.player.getBoundingBox().inflate(28), f -> !f.ton && !f.getPassengers().isEmpty())) { f.ton = true; mc.getSoundManager().play(new MotorTon(f)); } }
}
