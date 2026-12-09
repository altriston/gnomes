package com.gnomemod.gnomes.world;

import com.gnomemod.gnomes.entity.GnomeEntity;
import com.gnomemod.gnomes.registry.ModEntities;
import com.gnomemod.gnomes.registry.ModStructures;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The whole gnome village in one piece. Every chunk that touches the village calls
 * postProcess and we only write blocks that are inside that chunk's box.
 */
public class GnomeVillagePiece extends StructurePiece {
    /** x, y(ground), z, rotation, variant */
    public static final int HOUSE_STRIDE = 5;

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STEM = Blocks.MUSHROOM_STEM.defaultBlockState();
    private static final BlockState CORNER = Blocks.DARK_OAK_LOG.defaultBlockState();
    private static final BlockState FLOOR = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState PODZOL = Blocks.PODZOL.defaultBlockState();
    private static final BlockState COARSE = Blocks.COARSE_DIRT.defaultBlockState();
    private static final BlockState PATH = Blocks.DIRT_PATH.defaultBlockState();

    private final BlockPos center;
    private final int[] houses;

    public GnomeVillagePiece(BlockPos center, int[] houses, BoundingBox box) {
        super(ModStructures.GNOME_VILLAGE_PIECE.get(), 0, box);
        this.center = center;
        this.houses = houses;
    }

    public GnomeVillagePiece(CompoundTag tag) {
        super(ModStructures.GNOME_VILLAGE_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"));
        this.houses = tag.getIntArray("Houses");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", center.getX());
        tag.putInt("CY", center.getY());
        tag.putInt("CZ", center.getZ());
        tag.putIntArray("Houses", houses);
    }

    // ------------------------------------------------------------------ generation

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        buildPlaza(level, box, random);

        for (int i = 0; i + HOUSE_STRIDE <= houses.length; i += HOUSE_STRIDE) {
            int hx = houses[i];
            int hy = houses[i + 1];
            int hz = houses[i + 2];
            int rot = houses[i + 3];
            int variant = houses[i + 4];

            // does this house touch the current chunk? (yard radius is 4)
            if (hx + 4 < box.minX() || hx - 4 > box.maxX() || hz + 4 < box.minZ() || hz - 4 > box.maxZ()) {
                continue;
            }
            buildHouse(level, box, random, hx, hy, hz, rot, variant);
            buildPath(level, box, hx, hy, hz, rot);
        }
    }

    private void buildPlaza(WorldGenLevel level, BoundingBox box, RandomSource random) {
        int cx = center.getX();
        int cz = center.getZ();
        if (cx + 4 < box.minX() || cx - 4 > box.maxX() || cz + 4 < box.minZ() || cz - 4 > box.maxZ()) {
            return;
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 10) {
                    continue;
                }
                int x = cx + dx;
                int z = cz + dz;
                if (!box.isInside(new BlockPos(x, box.minY(), z))) {
                    continue;
                }
                int gy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                BlockPos ground = new BlockPos(x, gy, z);
                put(level, box, ground, random.nextInt(3) == 0 ? COARSE : PODZOL);
                for (int up = 1; up <= 4; up++) {
                    put(level, box, ground.above(up), AIR);
                }
                // mushroom-stem stools around the fire
                if ((Math.abs(dx) == 2 && dz == 0) || (Math.abs(dz) == 2 && dx == 0)) {
                    put(level, box, ground.above(), STEM);
                }
                if (dx == 0 && dz == 0) {
                    put(level, box, ground.above(), Blocks.CAMPFIRE.defaultBlockState());
                }
            }
        }
    }

    private static BlockPos toWorld(int hx, int hy, int hz, int rot, int lx, int ly, int lz) {
        int dx;
        int dz;
        switch (rot) {
            case 0 -> { dx = lx; dz = lz; }
            case 1 -> { dx = -lz; dz = lx; }
            case 2 -> { dx = -lx; dz = -lz; }
            default -> { dx = lz; dz = -lx; }
        }
        return new BlockPos(hx + dx, hy + ly, hz + dz);
    }

    private void buildHouse(WorldGenLevel level, BoundingBox box, RandomSource random,
                            int hx, int hy, int hz, int rot, int variant) {
        BlockState cap = (variant == 0 ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).defaultBlockState();
        BlockState capUnder = cap.setValue(HugeMushroomBlock.DOWN, false); // pores on the underside

        // 1) yard: clear space, level the ground
        for (int lx = -4; lx <= 4; lx++) {
            for (int lz = -4; lz <= 4; lz++) {
                for (int ly = 1; ly <= 9; ly++) {
                    put(level, box, toWorld(hx, hy, hz, rot, lx, ly, lz), AIR);
                }
                for (int ly = -4; ly <= -1; ly++) {
                    BlockPos p = toWorld(hx, hy, hz, rot, lx, ly, lz);
                    if (box.isInside(p) && !level.getBlockState(p).isSolid()) {
                        put(level, box, p, DIRT);
                    }
                }
                BlockPos top = toWorld(hx, hy, hz, rot, lx, 0, lz);
                if (box.isInside(top) && !level.getBlockState(top).isSolid()) {
                    put(level, box, top, PODZOL);
                }
            }
        }

        // 2) floor
        for (int lx = -2; lx <= 2; lx++) {
            for (int lz = -2; lz <= 2; lz++) {
                put(level, box, toWorld(hx, hy, hz, rot, lx, 0, lz), FLOOR);
            }
        }

        // 3) walls (5x5 ring, 3 high), corner logs, doorway at the front (lz = +2)
        for (int lx = -2; lx <= 2; lx++) {
            for (int lz = -2; lz <= 2; lz++) {
                if (Math.max(Math.abs(lx), Math.abs(lz)) != 2) {
                    continue;
                }
                boolean corner = Math.abs(lx) == 2 && Math.abs(lz) == 2;
                for (int ly = 1; ly <= 3; ly++) {
                    BlockState state;
                    if (corner) {
                        state = CORNER;
                    } else if (lz == 2 && lx == 0 && ly <= 2) {
                        state = AIR; // doorway 1x2
                    } else if (ly == 2 && ((Math.abs(lx) == 2 && lz == 0) || (lz == -2 && lx == 0))) {
                        state = GLASS; // windows
                    } else {
                        state = STEM;
                    }
                    put(level, box, toWorld(hx, hy, hz, rot, lx, ly, lz), state);
                }
            }
        }

        // 4) mushroom cap roof
        for (int lx = -3; lx <= 3; lx++) {
            for (int lz = -3; lz <= 3; lz++) {
                if (Math.abs(lx) == 3 && Math.abs(lz) == 3) {
                    continue;
                }
                put(level, box, toWorld(hx, hy, hz, rot, lx, 4, lz), capUnder);
            }
        }
        for (int lx = -2; lx <= 2; lx++) {
            for (int lz = -2; lz <= 2; lz++) {
                put(level, box, toWorld(hx, hy, hz, rot, lx, 5, lz), cap);
            }
        }
        for (int lx = -1; lx <= 1; lx++) {
            for (int lz = -1; lz <= 1; lz++) {
                put(level, box, toWorld(hx, hy, hz, rot, lx, 6, lz), cap);
            }
        }
        put(level, box, toWorld(hx, hy, hz, rot, 0, 7, 0), cap);

        // 5) furniture
        put(level, box, toWorld(hx, hy, hz, rot, 0, 3, 0),
                Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        put(level, box, toWorld(hx, hy, hz, rot, -1, 1, -1), Blocks.CRAFTING_TABLE.defaultBlockState());
        put(level, box, toWorld(hx, hy, hz, rot, 1, 1, -1), Blocks.BARREL.defaultBlockState());
        put(level, box, toWorld(hx, hy, hz, rot, 0, 1, 0), Blocks.RED_CARPET.defaultBlockState());
        put(level, box, toWorld(hx, hy, hz, rot, 0, 1, 1), Blocks.RED_CARPET.defaultBlockState());

        // lantern post next to the door
        put(level, box, toWorld(hx, hy, hz, rot, 2, 1, 3), Blocks.DARK_OAK_FENCE.defaultBlockState());
        put(level, box, toWorld(hx, hy, hz, rot, 2, 2, 3), Blocks.LANTERN.defaultBlockState());

        // a few small mushrooms in the yard
        for (int lx = -4; lx <= 4; lx++) {
            for (int lz = -4; lz <= 4; lz++) {
                if (Math.max(Math.abs(lx), Math.abs(lz)) <= 3) {
                    continue;
                }
                if (random.nextInt(14) == 0) {
                    BlockPos p = toWorld(hx, hy, hz, rot, lx, 1, lz);
                    put(level, box, p, random.nextBoolean()
                            ? Blocks.RED_MUSHROOM.defaultBlockState()
                            : Blocks.BROWN_MUSHROOM.defaultBlockState());
                }
            }
        }

        // 6) gnomes (1-2 per house), spawned only by the chunk that contains the spot
        int count = 1 + random.nextInt(2);
        for (int g = 0; g < count; g++) {
            BlockPos spawn = toWorld(hx, hy, hz, rot, random.nextInt(3) - 1, 1, 3 + random.nextInt(2));
            spawnGnome(level, box, random, spawn);
        }
    }

    /** Dirt path from the village center to the door of a house. */
    private void buildPath(WorldGenLevel level, BoundingBox box, int hx, int hy, int hz, int rot) {
        BlockPos door = toWorld(hx, hy, hz, rot, 0, 0, 4);
        int x0 = center.getX();
        int z0 = center.getZ();
        int x1 = door.getX();
        int z1 = door.getZ();
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int s = 0; s <= steps; s++) {
            double t = steps == 0 ? 0 : (double) s / steps;
            int x = (int) Math.round(x0 + (x1 - x0) * t);
            int z = (int) Math.round(z0 + (z1 - z0) * t);
            if (!box.isInside(new BlockPos(x, box.minY(), z))) {
                continue;
            }
            int gy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            BlockPos ground = new BlockPos(x, gy, z);
            BlockState existing = level.getBlockState(ground);
            if (existing.is(Blocks.GRASS_BLOCK) || existing.is(Blocks.DIRT)
                    || existing.is(Blocks.PODZOL) || existing.is(Blocks.COARSE_DIRT)) {
                put(level, box, ground, PATH);
                if (!level.getBlockState(ground.above()).isSolid()) {
                    put(level, box, ground.above(), AIR);
                }
            }
        }
    }

    private void spawnGnome(WorldGenLevel level, BoundingBox box, RandomSource random, BlockPos pos) {
        if (!box.isInside(pos)) {
            return;
        }
        GnomeEntity gnome = ModEntities.GNOME.get().create(level.getLevel());
        if (gnome == null) {
            return;
        }
        gnome.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        gnome.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        gnome.setPersistenceRequired();
        gnome.setHome(center);
        level.addFreshEntityWithPassengers(gnome);
    }

    private static void put(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
