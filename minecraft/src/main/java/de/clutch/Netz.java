package de.clutch;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Nachrichten zwischen Spieler und Server. */
public final class Netz {
	public static final int LADEN = 0, RUFEN = 1, START = 2, ABBRUCH = 3;      // Aktion
	public static final int MENUE = 0, TREFFER = 1, KOPF = 2, AUS = 3;         // Zeichen

	public record Schuss(float yaw, float pitch, boolean zielt) implements CustomPacketPayload {
		public static final Type<Schuss> TYP = new Type<>(Clutch.id("schuss"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Schuss> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Schuss::yaw, ByteBufCodecs.FLOAT, Schuss::pitch, ByteBufCodecs.BOOL, Schuss::zielt, Schuss::new);
		@Override public Type<Schuss> type() { return TYP; }
	}
	public record Aktion(int art, int a, int b) implements CustomPacketPayload {
		public static final Type<Aktion> TYP = new Type<>(Clutch.id("aktion"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Aktion> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Aktion::art, ByteBufCodecs.VAR_INT, Aktion::a, ByteBufCodecs.VAR_INT, Aktion::b, Aktion::new);
		@Override public Type<Aktion> type() { return TYP; }
	}
	/** Stand der Mission fürs Bild: phase 0 = keine, 1 = läuft, 2 = vorbei; frist = Sekunden bis zum Abtransport, -1 = kein Alarm. */
	public record Stand(int phase, int frei, int sicher, int taeter, int zeit, int frist) implements CustomPacketPayload {
		public static final Type<Stand> TYP = new Type<>(Clutch.id("stand"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stand> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Stand::phase, ByteBufCodecs.VAR_INT, Stand::frei, ByteBufCodecs.VAR_INT, Stand::sicher,
			ByteBufCodecs.VAR_INT, Stand::taeter, ByteBufCodecs.VAR_INT, Stand::zeit, ByteBufCodecs.VAR_INT, Stand::frist, Stand::new);
		@Override public Type<Stand> type() { return TYP; }
	}
	public record Zeichen(int art) implements CustomPacketPayload {
		public static final Type<Zeichen> TYP = new Type<>(Clutch.id("zeichen"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Zeichen> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Zeichen::art, Zeichen::new);
		@Override public Type<Zeichen> type() { return TYP; }
	}
	private Netz() { }
}
