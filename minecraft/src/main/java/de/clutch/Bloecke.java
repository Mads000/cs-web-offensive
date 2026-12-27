package de.clutch;

import com.google.gson.Gson;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Möbel und Straßenmöbel der Stadt, angemeldet aus karten/bloecke.json (erzeugt von werkzeug/bloecke.py). */
public final class Bloecke {
	private record Eintrag(String name, int licht, boolean weich, List<double[]> kasten) { }
	public static final List<Block> ALLE = new ArrayList<>();

	static void anmelden() {
		try (InputStreamReader r = new InputStreamReader(Stadt.datei("bloecke.json"), StandardCharsets.UTF_8)) {
			for (Eintrag e : new Gson().fromJson(r, Eintrag[].class)) {
				BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.WOOD).noOcclusion().lightLevel(z -> e.licht).isValidSpawn((z, w, o, t) -> false).isSuffocating((z, w, o) -> false).isViewBlocking((z, w, o) -> false).isRedstoneConductor((z, w, o) -> false);
				if (e.weich) p.noCollission();
				ALLE.add(Registry.register(BuiltInRegistries.BLOCK, Clutch.id(e.name), new Moebel(p, e.kasten)));
			}
		} catch (IOException e) { throw new IllegalStateException("Möbelliste fehlt", e); }
	}

	private static final class Moebel extends HorizontalDirectionalBlock {
		private final Map<Direction, VoxelShape> form = new EnumMap<>(Direction.class);
		Moebel(Properties p, List<double[]> kasten) {
			super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
			for (Direction d : Direction.Plane.HORIZONTAL) { VoxelShape s = Shapes.empty(); for (double[] k : kasten) s = Shapes.or(s, drehen(k, d)); form.put(d, s.optimize()); }
		}
		private static VoxelShape drehen(double[] k, Direction d) {
			double x0 = k[0], z0 = k[2], x1 = k[3], z1 = k[5];
			double[] q = switch (d) { case EAST -> new double[] { 16 - z1, x0, 16 - z0, x1 }; case SOUTH -> new double[] { 16 - x1, 16 - z1, 16 - x0, 16 - z0 }; case WEST -> new double[] { z0, 16 - x1, z1, 16 - x0 }; default -> new double[] { x0, z0, x1, z1 }; };
			return Shapes.box(q[0] / 16, k[1] / 16, q[1] / 16, q[2] / 16, k[4] / 16, q[3] / 16);
		}
		@Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(p -> new Moebel(p, List.of())); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override protected VoxelShape getShape(BlockState z, BlockGetter w, BlockPos o, CollisionContext k) { return form.get(z.getValue(FACING)); }
		@Override protected float getShadeBrightness(BlockState z, BlockGetter w, BlockPos o) { return 1; }
	}
	private Bloecke() { }
}
