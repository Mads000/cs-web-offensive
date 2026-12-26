package de.clutch;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.SavedData;

/** Merkt sich in der Welt, was der Spieler vor dem Einsatz hatte (Gegenstände, Ort, Leben), auch über einen Absturz hinweg. */
public class Sicherung extends SavedData {
	int fassung;
	private CompoundTag spieler = new CompoundTag();

	static Sicherung von(MinecraftServer s) {
		return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Sicherung::new, Sicherung::laden, DataFixTypes.LEVEL), "clutch");
	}
	private static Sicherung laden(CompoundTag t, HolderLookup.Provider r) { Sicherung s = new Sicherung(); s.fassung = t.getInt("fassung"); s.spieler = t.getCompound("spieler"); return s; }
	@Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) { t.putInt("fassung", fassung); t.put("spieler", spieler.copy()); return t; }

	static void merken(ServerPlayer p) {
		Sicherung s = von(p.server); CompoundTag t = new CompoundTag();
		t.put("inventar", p.getInventory().save(new ListTag())); t.putInt("platz", p.getInventory().selected);
		t.putString("welt", p.level().dimension().location().toString());
		t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot());
		t.putInt("modus", p.gameMode.getGameModeForPlayer().getId()); t.putFloat("leben", p.getHealth());
		t.putInt("essen", p.getFoodData().getFoodLevel()); t.putFloat("satt", p.getFoodData().getSaturationLevel());
		s.spieler.put(p.getStringUUID(), t); s.setDirty();
	}

	/** Gibt alles zurück. Tut nichts, wenn nichts gemerkt ist. */
	static void zurueck(ServerPlayer p) {
		Sicherung s = von(p.server); String u = p.getStringUUID();
		if (!s.spieler.contains(u, Tag.TAG_COMPOUND)) return;
		CompoundTag t = s.spieler.getCompound(u);
		p.closeContainer(); p.getInventory().clearContent(); p.getInventory().load(t.getList("inventar", Tag.TAG_COMPOUND)); p.getInventory().selected = t.getInt("platz");
		ServerLevel w = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("welt"))));
		if (w == null) { w = p.server.overworld(); var o = w.getSharedSpawnPos(); p.teleportTo(w, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0); }
		else p.teleportTo(w, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
		p.setGameMode(GameType.byId(t.getInt("modus"))); p.setHealth(Math.max(1, t.getFloat("leben"))); p.clearFire(); p.resetFallDistance();
		p.getFoodData().setFoodLevel(t.getInt("essen")); p.getFoodData().setSaturation(t.getFloat("satt"));
		p.inventoryMenu.broadcastFullState(); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
		s.spieler.remove(u); s.setDirty();
	}
}
