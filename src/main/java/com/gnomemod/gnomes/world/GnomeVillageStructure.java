package com.gnomemod.gnomes.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.gnomemod.gnomes.registry.ModStructures;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A small village of mushroom houses for gnomes. Spawns in dark forests (see the
 * structure json and biome tag in the data folder).
 */
public class GnomeVillageStructure extends Structure {
    public static final MapCodec<GnomeVillageStructure> CODEC = simpleCodec(GnomeVillageStructure::new);

    public GnomeVillageStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        int cx = chunkPos.getMiddleBlockX();
        int cz = chunkPos.getMiddleBlockZ();
        ChunkGenerator gen = context.chunkGenerator();
        LevelHeightAccessor accessor = context.heightAccessor();
        RandomState randomState = context.randomState();

        int cy = groundY(gen, accessor, randomState, cx, cz);
        if (!isDryLand(gen, accessor, randomState, cx, cz, cy)) {
            return Optional.empty();
        }

        RandomSource random = context.random();
        int wanted = 4 + random.nextInt(4); // 4..7 houses
        List<int[]> houses = new ArrayList<>();
        int minY = cy;
        int maxY = cy;

        for (int attempt = 0; attempt < 80 && houses.size() < wanted; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 8.0 + random.nextDouble() * 9.0; // 8..17 blocks from the center
            int hx = cx + (int) Math.round(Math.cos(angle) * dist);
            int hz = cz + (int) Math.round(Math.sin(angle) * dist);

            boolean tooClose = false;
            for (int[] h : houses) {
                int dx = h[0] - hx;
                int dz = h[2] - hz;
                if (dx * dx + dz * dz < 10 * 10) {
                    tooClose = true;
                    break;
                }
            }
            if (tooClose) {
                continue;
            }

            int hy = groundY(gen, accessor, randomState, hx, hz);
            if (!isDryLand(gen, accessor, randomState, hx, hz, hy)) {
                continue;
            }
            // skip steep spots
            boolean steep = false;
            int[][] probes = {{3, 3}, {-3, 3}, {3, -3}, {-3, -3}};
            for (int[] p : probes) {
                int py = groundY(gen, accessor, randomState, hx + p[0], hz + p[1]);
                if (Math.abs(py - hy) > 4) {
                    steep = true;
                    break;
                }
            }
            if (steep) {
                continue;
            }

            int vx = cx - hx;
            int vz = cz - hz;
            int rot;
            if (Math.abs(vz) >= Math.abs(vx)) {
                rot = vz > 0 ? 0 : 2;
            } else {
                rot = vx > 0 ? 3 : 1;
            }
            int variant = random.nextInt(2);
            houses.add(new int[]{hx, hy, hz, rot, variant});
            minY = Math.min(minY, hy);
            maxY = Math.max(maxY, hy);
        }

        if (houses.size() < 3) {
            return Optional.empty();
        }

        int[] flat = new int[houses.size() * GnomeVillagePiece.HOUSE_STRIDE];
        for (int i = 0; i < houses.size(); i++) {
            System.arraycopy(houses.get(i), 0, flat, i * GnomeVillagePiece.HOUSE_STRIDE, GnomeVillagePiece.HOUSE_STRIDE);
        }

        BlockPos center = new BlockPos(cx, cy, cz);
        BoundingBox box = new BoundingBox(cx - 26, minY - 8, cz - 26, cx + 26, maxY + 14, cz + 26);
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new GnomeVillagePiece(center, flat, box))));
    }

    /** Y of the top solid block of the terrain at x,z (before features like trees). */
    private static int groundY(ChunkGenerator gen, LevelHeightAccessor accessor, RandomState rs, int x, int z) {
        return gen.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, accessor, rs) - 1;
    }

    private static boolean isDryLand(ChunkGenerator gen, LevelHeightAccessor accessor, RandomState rs, int x, int z, int groundY) {
        if (groundY <= gen.getSeaLevel()) {
            return false;
        }
        NoiseColumn column = gen.getBaseColumn(x, z, accessor, rs);
        return column.getBlock(groundY).getFluidState().isEmpty();
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.GNOME_VILLAGE.get();
    }
}
