package de.clutch;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Setzt die selbst gebauten Blöcke einer Mission in die Stadt und stellt danach alles wieder her. */
final class Bauen {
	private final ServerLevel welt; private final List<Werk.Stein> steine; private final Map<String, BlockState> gelesen = new HashMap<>();
	Bauen(ServerLevel w, List<Werk.Stein> s) { welt = w; steine = s; }
	void setzen(boolean ja) {
		for (Werk.Stein s : steine) { BlockPos p = new BlockPos(s.x(), s.y(), s.z()); BlockState b = ja ? gelesen.computeIfAbsent(s.b(), Bauen::lesen) : Stadt.urzustand(p); if (b != null) welt.setBlock(p, b, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS); }
	}
	private static BlockState lesen(String b) {
		try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), b, false).blockState(); } catch (CommandSyntaxException e) { Clutch.LOG.warn("Unbekannter Block in eigener Mission: {}", b); return null; }
	}
}
