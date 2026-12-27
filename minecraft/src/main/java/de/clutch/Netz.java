package de.clutch;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;
import java.util.UUID;

/** Nachrichten zwischen Spieler und Server. */
public final class Netz {
	public static final int LADEN = 0, RUFEN = 1, START = 2, ABBRUCH = 3, WAFFE = 4, ZWEIT = 5, SKIN = 6, LACK = 7, UHR = 8, HEIM = 9, WURF = 10, MESSER = 11, ANTWORT = 12, AUTO = 13, AUSSTEIGEN = 14, HUPE = 15, TEST = 16, LAMPE = 17, AUFSATZ = 18, TUER = 19, MODUS = 20, SEITE = 21, KAUFEN = 22, SPIELEN = 23, BAHN = 24, ANRUF = 25;      // Aktion
	public static final int MENUE = 0, TREFFER = 1, KOPF = 2, AUS = 3, SELFIE = 4, BEBEN = 50, BLEND = 100;                                                                    // Zeichen

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typ(String n) { return new CustomPacketPayload.Type<>(Clutch.id(n)); }

	public record Schuss(float yaw, float pitch, boolean zielt) implements CustomPacketPayload {
		public static final Type<Schuss> TYP = typ("schuss");
		public static final StreamCodec<RegistryFriendlyByteBuf, Schuss> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Schuss::yaw, ByteBufCodecs.FLOAT, Schuss::pitch, ByteBufCodecs.BOOL, Schuss::zielt, Schuss::new);
		@Override public Type<Schuss> type() { return TYP; }
	}
	public record Aktion(int art, int a, int b) implements CustomPacketPayload {
		public static final Type<Aktion> TYP = typ("aktion");
		public static final StreamCodec<RegistryFriendlyByteBuf, Aktion> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Aktion::art, ByteBufCodecs.VAR_INT, Aktion::a, ByteBufCodecs.INT, Aktion::b, Aktion::new);
		@Override public Type<Aktion> type() { return TYP; }
	}
	/** Stand der Mission fürs Bild: phase 0 = keine, 1 = läuft, 2 = vorbei; frist = Sekunden oder -1; arbeit = Fortschritt beim Entschärfen in Prozent; x, z = Einsatzwagen. */
	public record Stand(int phase, int mission, int fertig, int gesamt, int folgen, int taeter, int zeit, int frist, int arbeit, int x, int z) implements CustomPacketPayload {
		public static final Type<Stand> TYP = typ("stand");
		public static final Stand KEINER = new Stand(0, 0, 0, 0, 0, 0, 0, -1, 0, 0, 0);
		public static final StreamCodec<RegistryFriendlyByteBuf, Stand> CODEC = CustomPacketPayload.codec((s, b) -> b.writeVarIntArray(new int[] { s.phase, s.mission, s.fertig, s.gesamt, s.folgen, s.taeter, s.zeit, s.frist, s.arbeit, s.x, s.z }),
			b -> { int[] i = b.readVarIntArray(11); return new Stand(i[0], i[1], i[2], i[3], i[4], i[5], i[6], i[7], i[8], i[9], i[10]); });
		@Override public Type<Stand> type() { return TYP; }
	}
	public record Ende(int mission, String name, boolean geschafft, String grund, int punkte, String note, int fest, int aus, int zeit, boolean leise, boolean rekord) implements CustomPacketPayload {
		public static final Type<Ende> TYP = typ("ende");
		public static final StreamCodec<RegistryFriendlyByteBuf, Ende> CODEC = CustomPacketPayload.codec(
			(e, b) -> { b.writeVarInt(e.mission); b.writeUtf(e.name); b.writeBoolean(e.geschafft); b.writeUtf(e.grund); b.writeInt(e.punkte); b.writeUtf(e.note); b.writeVarInt(e.fest); b.writeVarInt(e.aus); b.writeVarInt(e.zeit); b.writeBoolean(e.leise); b.writeBoolean(e.rekord); },
			b -> new Ende(b.readVarInt(), b.readUtf(), b.readBoolean(), b.readUtf(), b.readInt(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readBoolean()));
		@Override public Type<Ende> type() { return TYP; }
	}
	/** Plätze in Profil.mehr. */
	public static final int TEILE = 0, SEITE_NR = 1, GEFASST = 2, RUF = 3, WOHNUNG = 4, VIERTEL = 5, AUSBAU = 6, FARBEN = 17, CLUB = 20, QUOTE = 21, FANS = 22, FOLGEN = 24, GESEHEN = 31, MEHR = 32;
	public record Profil(int waffe, int zweit, int skin, int uhr, int geld, int klappen, int autos, int[] lack, int[] best, int[] aufsatz, int[] mehr) implements CustomPacketPayload {
		public static final Type<Profil> TYP = typ("profil");
		public static final StreamCodec<RegistryFriendlyByteBuf, Profil> CODEC = CustomPacketPayload.codec((p, b) -> { b.writeVarInt(p.waffe); b.writeVarInt(p.zweit); b.writeVarInt(p.skin); b.writeVarInt(p.uhr); b.writeVarInt(p.geld); b.writeVarInt(p.klappen); b.writeVarInt(p.autos); b.writeVarIntArray(p.lack); b.writeVarIntArray(p.best); b.writeVarIntArray(p.aufsatz); b.writeVarIntArray(p.mehr); },
			b -> new Profil(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarIntArray(64), b.readVarIntArray(64), b.readVarIntArray(64), b.readVarIntArray(64)));
		@Override public Type<Profil> type() { return TYP; }
	}
	public record Haut(UUID wer, int skin) implements CustomPacketPayload {
		public static final Type<Haut> TYP = typ("haut");
		public static final StreamCodec<RegistryFriendlyByteBuf, Haut> CODEC = CustomPacketPayload.codec((h, b) -> { b.writeUUID(h.wer); b.writeVarInt(h.skin); }, b -> new Haut(b.readUUID(), b.readVarInt()));
		@Override public Type<Haut> type() { return TYP; }
	}
	public record Zeichen(int art) implements CustomPacketPayload {
		public static final Type<Zeichen> TYP = typ("zeichen");
		public static final StreamCodec<RegistryFriendlyByteBuf, Zeichen> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Zeichen::art, Zeichen::new);
		@Override public Type<Zeichen> type() { return TYP; }
	}
	/** Lage eines Auftrags aus einem Bauplan: Titel, was zu tun ist und die Orte dafür. */
	public record Lage(String titel, String ziel, boolean neben, List<int[]> orte) implements CustomPacketPayload {
		public static final Type<Lage> TYP = typ("lage");
		public static final StreamCodec<RegistryFriendlyByteBuf, Lage> CODEC = CustomPacketPayload.codec((l, b) -> { b.writeUtf(l.titel); b.writeUtf(l.ziel); b.writeBoolean(l.neben); b.writeCollection(l.orte, FriendlyByteBuf::writeVarIntArray); },
			b -> new Lage(b.readUtf(), b.readUtf(), b.readBoolean(), b.readList(c -> c.readVarIntArray(3))));
		@Override public Type<Lage> type() { return TYP; }
	}
	/** Funkspruch, unten im Bild. */
	public record Funk(String name, String text) implements CustomPacketPayload {
		public static final Type<Funk> TYP = typ("funk");
		public static final StreamCodec<RegistryFriendlyByteBuf, Funk> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Funk::name, ByteBufCodecs.STRING_UTF8, Funk::text, Funk::new);
		@Override public Type<Funk> type() { return TYP; }
	}
	/** Jemand spricht mit dem Spieler; ohne Text endet das Gespräch. */
	public record Gespraech(int figur, Component name, Component text, List<Component> wahl) implements CustomPacketPayload {
		public static final Type<Gespraech> TYP = typ("gespraech");
		public static final StreamCodec<RegistryFriendlyByteBuf, Gespraech> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Gespraech::figur, ComponentSerialization.STREAM_CODEC, Gespraech::name, ComponentSerialization.STREAM_CODEC, Gespraech::text, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Gespraech::wahl, Gespraech::new);
		@Override public Type<Gespraech> type() { return TYP; }
	}
	/** Schalter des Testmodus, -1 außerhalb der Testwelt. */
	public record Pruefung(int an) implements CustomPacketPayload {
		public static final Type<Pruefung> TYP = typ("pruefung");
		public static final StreamCodec<RegistryFriendlyByteBuf, Pruefung> CODEC = StreamCodec.composite(ByteBufCodecs.INT, Pruefung::an, Pruefung::new);
		@Override public Type<Pruefung> type() { return TYP; }
	}
	/** Ergebnis eines Spiels im Casino. */
	public record Spiel(int art, int[] werte) implements CustomPacketPayload {
		public static final Type<Spiel> TYP = typ("spiel");
		public static final StreamCodec<RegistryFriendlyByteBuf, Spiel> CODEC = CustomPacketPayload.codec((s, b) -> { b.writeVarInt(s.art); b.writeVarIntArray(s.werte); }, b -> new Spiel(b.readVarInt(), b.readVarIntArray(64)));
		@Override public Type<Spiel> type() { return TYP; }
	}
	/** Missionseditor: Befehl an den Server oder Stand zurück als Text. */
	public record Editor(int was, String text) implements CustomPacketPayload {
		public static final Type<Editor> TYP = typ("editor");
		public static final StreamCodec<RegistryFriendlyByteBuf, Editor> CODEC = CustomPacketPayload.codec((s, b) -> { b.writeVarInt(s.was); b.writeUtf(s.text, 262144); }, b -> new Editor(b.readVarInt(), b.readUtf(262144)));
		@Override public Type<Editor> type() { return TYP; }
	}
	/** Aus der Regie: Zuschauerzahl, Klappe, Schnitt und Ereignisse der Sendung (Arten in Regie). */
	public record Film(int art, int zuschauer, String a, String b) implements CustomPacketPayload {
		public static final Type<Film> TYP = typ("film");
		public static final StreamCodec<RegistryFriendlyByteBuf, Film> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Film::art, ByteBufCodecs.VAR_INT, Film::zuschauer, ByteBufCodecs.STRING_UTF8, Film::a, ByteBufCodecs.STRING_UTF8, Film::b, Film::new);
		@Override public Type<Film> type() { return TYP; }
	}
	/** Anruf der Leitstelle; zeit = Sekunden zum Abnehmen, 0 legt auf. */
	public record Anruf(String name, String text, int zeit, int x, int z) implements CustomPacketPayload {
		public static final Type<Anruf> TYP = typ("anruf");
		public static final StreamCodec<RegistryFriendlyByteBuf, Anruf> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Anruf::name, ByteBufCodecs.STRING_UTF8, Anruf::text, ByteBufCodecs.VAR_INT, Anruf::zeit, ByteBufCodecs.VAR_INT, Anruf::x, ByteBufCodecs.VAR_INT, Anruf::z, Anruf::new);
		@Override public Type<Anruf> type() { return TYP; }
	}
	/** Setzt dem Spieler einen Wegpunkt. */
	public record Punkt(int x, int z) implements CustomPacketPayload {
		public static final Type<Punkt> TYP = typ("punkt");
		public static final StreamCodec<RegistryFriendlyByteBuf, Punkt> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Punkt::x, ByteBufCodecs.VAR_INT, Punkt::z, Punkt::new);
		@Override public Type<Punkt> type() { return TYP; }
	}
	/** Zuletzt gespielter eigener Auftrag, für „Nochmal“. */
	static Werk zuletzt;
	private Netz() { }
}
