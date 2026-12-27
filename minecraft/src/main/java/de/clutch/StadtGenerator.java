package de.clutch;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Legt statt zufälliger Landschaft die fertige Stadt in die Welt, Chunk für Chunk. */
public class StadtGenerator extends ChunkGenerator {
	public static final MapCodec<StadtGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, StadtGenerator::new));
	public StadtGenerator(BiomeSource b) { super(b); }
	@Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

	@Override public CompletableFuture<ChunkAccess> fillFromNoise(Blender b, RandomState r, StructureManager s, ChunkAccess c) {
		short[] d = Stadt.chunk(c.getPos().x, c.getPos().z);
		if (d == null) return CompletableFuture.completedFuture(c);
		BlockState[] pal = Stadt.palette(); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int y = 0; y < Stadt.SY; y++) {
			int h = y + Stadt.UNTEN; LevelChunkSection t = c.getSection(c.getSectionIndex(h));
			for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
				BlockState b1 = pal[d[y << 8 | z << 4 | x] & 0xFFFF]; if (b1.isAir()) continue;
				if (b1.hasBlockEntity()) c.setBlockState(p.set(c.getPos().getMinBlockX() + x, h, c.getPos().getMinBlockZ() + z), b1, false);
				else t.setBlockState(x, h & 15, z, b1, false);
			}
		}
		Heightmap.primeHeightmaps(c, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
		return CompletableFuture.completedFuture(c);
	}
	@Override public void applyCarvers(WorldGenRegion w, long s, RandomState r, BiomeManager b, StructureManager m, ChunkAccess c, GenerationStep.Carving g) { }
	@Override public void buildSurface(WorldGenRegion w, StructureManager s, RandomState r, ChunkAccess c) { }
	@Override public void applyBiomeDecoration(WorldGenLevel w, ChunkAccess c, StructureManager s) { }
	@Override public void spawnOriginalMobs(WorldGenRegion w) { }
	@Override public int getGenDepth() { return 256; }
	@Override public int getSeaLevel() { return 0; }
	@Override public int getMinY() { return 0; }
	@Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState r) { return Stadt.Y0 + 5; }
	@Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState r) { return new NoiseColumn(0, new BlockState[0]); }
	@Override public void addDebugScreenInfo(List<String> l, RandomState r, BlockPos p) { }
}
