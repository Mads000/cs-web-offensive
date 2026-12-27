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
	/** Musik im Nachtclub: leise auf der Straße, laut am Pult. */
	private static class Club extends AbstractTickableSoundInstance {
		private static Club an;
		Club() { super(Clutch.TON_CLUB, SoundSource.RECORDS, SoundInstance.createUnseededRandom()); looping = true; delay = 0; volume = 0.01f; int[] o = de.clutch.Stadt.A.club().pult(); x = o[0]; y = o[1] + de.clutch.Stadt.Y0; z = o[2]; attenuation = Attenuation.NONE; }
		static double weit(Minecraft mc) { int[] o = de.clutch.Stadt.A.club().pult(); return Math.sqrt(mc.player.distanceToSqr(o[0], o[1] + de.clutch.Stadt.Y0, o[2])); }
		@Override public boolean canStartSilent() { return true; }
		@Override public void tick() { Minecraft mc = Minecraft.getInstance(); double d = mc.player == null || !ClutchClient.stadt() ? 99 : weit(mc); if (d > 60) { an = null; stop(); return; } volume = Mth.lerp(0.1f, volume, (float) Math.max(0.01, 0.55 * Math.pow(1 - d / 60, 1.6))); }
	}
	/** Rotor: weit zu hören, im Stand leise auslaufend. */
	private static class Rotor extends AbstractTickableSoundInstance {
		private final de.clutch.Hubschrauber h;
		Rotor(de.clutch.Hubschrauber h) { super(Clutch.TON_ROTOR, SoundSource.PLAYERS, SoundInstance.createUnseededRandom()); this.h = h; looping = true; delay = 0; volume = 0.01f; attenuation = Attenuation.NONE; x = h.getX(); y = h.getY(); z = h.getZ(); relative = false; }
		@Override public boolean canStartSilent() { return true; }
		@Override public void tick() { Minecraft mc = Minecraft.getInstance(); if (h.isRemoved() || h.drehzahl < 0.03f || mc.player == null) { h.ton = false; stop(); return; } x = h.getX(); y = h.getY(); z = h.getZ(); double d = Math.sqrt(h.distanceToSqr(mc.player)); volume = (float) (h.drehzahl * 0.6 * Math.pow(Math.max(0, 1 - d / 130), 1.7)) + 0.001f; pitch = 0.45f + h.drehzahl * 0.5f + Math.abs(h.tempo) * 0.1f; }
	}
	/** Startet für jedes besetzte Fahrzeug in der Nähe den Ton. */
	static void takt(Minecraft mc) { if (Club.an == null && Club.weit(mc) < 55) mc.getSoundManager().play(Club.an = new Club()); if (mc.player.tickCount % 10 == 0) for (Fahrzeug f : mc.level.getEntitiesOfClass(Fahrzeug.class, mc.player.getBoundingBox().inflate(28), f -> !f.ton && !(f instanceof de.clutch.Hubschrauber) && !f.getPassengers().isEmpty())) { f.ton = true; mc.getSoundManager().play(new MotorTon(f)); } if (mc.player.tickCount % 10 == 0) for (de.clutch.Hubschrauber h : mc.level.getEntitiesOfClass(de.clutch.Hubschrauber.class, mc.player.getBoundingBox().inflate(130), h -> !h.ton && h.drehzahl > 0.05f)) { h.ton = true; mc.getSoundManager().play(new Rotor(h)); } }
}
