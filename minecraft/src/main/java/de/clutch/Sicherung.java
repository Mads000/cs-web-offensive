package de.clutch;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Gespeicherter Stand in der Welt: je Spieler Skin, Waffen, Lackierungen und Bestwerte, dazu die Tageszeit. */
public class Sicherung extends SavedData {
	static final class Profil { int waffe, zweit, skin, geld = 50, autos = 1; long klappen; final Map<String, Integer> werke = new HashMap<>(); final int[] lack = new int[Clutch.AUSWAHL.size() + Clutch.ZWEIT.size()], best = new int[Stadt.A.missionen().size()], aufsatz = new int[lack.length], mehr = new int[Netz.MEHR]; /** Gestellte Möbel, immer Platz und Art mit Richtung. */ final it.unimi.dsi.fastutil.ints.IntArrayList moebel = new it.unimi.dsi.fastutil.ints.IntArrayList(); { mehr[Netz.TEILE] = Waffe.FREI; } }
	int uhr, fassung;
	private final Map<UUID, Profil> profile = new HashMap<>();

	static Sicherung von(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Sicherung::new, Sicherung::laden, DataFixTypes.LEVEL), "clutch_stand"); }
	static Profil profil(ServerPlayer p) { return von(p.server).profile.computeIfAbsent(p.getUUID(), u -> new Profil()); }

	static void neu(ServerPlayer p) { von(p.server).profile.put(p.getUUID(), new Profil()); }
	private static Sicherung laden(CompoundTag t, HolderLookup.Provider r) {
		Sicherung s = new Sicherung(); s.uhr = t.getInt("uhr"); s.fassung = t.getInt("fassung"); CompoundTag alle = t.getCompound("spieler");
		for (String u : alle.getAllKeys()) if (alle.contains(u, Tag.TAG_COMPOUND)) {
			CompoundTag c = alle.getCompound(u); Profil p = new Profil(); p.waffe = grenze(c.getInt("waffe"), Clutch.AUSWAHL.size()); p.zweit = grenze(c.getInt("zweit"), Clutch.ZWEIT.size()); p.skin = grenze(c.getInt("skin"), Clutch.SKINS); if (c.contains("geld")) p.geld = Math.max(0, c.getInt("geld")); p.klappen = c.getLong("klappen"); p.autos = c.getInt("autos") | 1; CompoundTag w = c.getCompound("werke"); for (String k : w.getAllKeys()) p.werke.put(k, w.getInt(k));
			int[] lack = c.getIntArray("lack"); if (lack.length == 7) lack = new int[] { lack[0], lack[1], lack[2], lack[3], lack[4], 0, lack[5], lack[6], 0 };      // Stände vor 0.3 ohne Titan und Goliath
			fuellen(lack, p.lack); fuellen(c.getIntArray("best"), p.best); fuellen(c.getIntArray("aufsatz"), p.aufsatz); fuellen(c.getIntArray("mehr"), p.mehr); p.moebel.addElements(0, c.getIntArray("moebel")); p.mehr[Netz.TEILE] |= Waffe.FREI; for (int i = 0; i < p.lack.length; i++) p.lack[i] = grenze(p.lack[i], Clutch.LACKE); s.profile.put(UUID.fromString(u), p);
		}
		return s;
	}
	static int grenze(int v, int n) { return Math.clamp(v, 0, n - 1); }
	private static void fuellen(int[] a, int[] b) { System.arraycopy(a, 0, b, 0, Math.min(a.length, b.length)); }
	@Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
		t.putInt("uhr", uhr); t.putInt("fassung", fassung); CompoundTag alle = new CompoundTag();
		profile.forEach((u, p) -> { CompoundTag c = new CompoundTag(); c.putInt("waffe", p.waffe); c.putInt("zweit", p.zweit); c.putInt("skin", p.skin); c.putInt("geld", p.geld); c.putLong("klappen", p.klappen); c.putInt("autos", p.autos); CompoundTag w = new CompoundTag(); p.werke.forEach(w::putInt); c.put("werke", w); c.putIntArray("lack", p.lack.clone()); c.putIntArray("best", p.best.clone()); c.putIntArray("aufsatz", p.aufsatz.clone()); c.putIntArray("mehr", p.mehr.clone()); c.putIntArray("moebel", p.moebel.toIntArray()); alle.put(u.toString(), c); });
		t.put("spieler", alle); return t;
	}
	/** Nach einer Änderung: speichern und dem Spieler (und den anderen den Skin) mitteilen. */
	static void melden(ServerPlayer p) {
		Sicherung s = von(p.server); s.setDirty(); Profil f = profil(p);
		ServerPlayNetworking.send(p, new Netz.Profil(f.waffe, f.zweit, f.skin, s.uhr, f.geld, Long.bitCount(f.klappen), f.autos, Arrays.copyOf(f.lack, f.lack.length), Arrays.copyOf(f.best, f.best.length), f.aufsatz.clone(), f.mehr.clone()));
		for (ServerPlayer a : p.server.getPlayerList().getPlayers()) { ServerPlayNetworking.send(a, new Netz.Haut(p.getUUID(), f.skin)); if (a != p) ServerPlayNetworking.send(p, new Netz.Haut(a.getUUID(), profil(a).skin)); }
	}
}
