package com.gnomemod.gnomes.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

/**
 * Stores active Magic Pollen zones for one dimension and spawns extra hostile mobs inside them.
 */
public class PollenData extends SavedData {
    private static final String NAME = "gnomes_pollen_zones";

    /** 10 minutes. */
    public static final long DURATION_TICKS = 20L * 60L * 10L;
    /** Zone is 5x5 blocks: radius 2 around the center block. */
    private static final int RADIUS = 2;
    /** A spawn attempt every N ticks per zone. */
    private static final int SPAWN_INTERVAL = 30;
    /** Max hostile mobs near a zone (keeps the game from lagging). */
    private static final int MAX_MOBS_NEAR = 8;
    private static final int MAX_ZONES = 64;

    private static class Zone {
        final BlockPos center;
        long expiresAt;

        Zone(BlockPos center, long expiresAt) {
            this.center = center;
            this.expiresAt = expiresAt;
        }
    }

    private final List<Zone> zones = new ArrayList<>();

    public static PollenData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(PollenData::new, PollenData::load, null), NAME);
    }

    public void addZone(BlockPos center, long expiresAt) {
        for (Zone z : zones) {
            if (z.center.equals(center)) {
                z.expiresAt = expiresAt;
                setDirty();
                return;
            }
        }
        if (zones.size() >= MAX_ZONES) {
            zones.remove(0);
        }
        zones.add(new Zone(center.immutable(), expiresAt));
        setDirty();
    }

    public void tick(ServerLevel level) {
        if (zones.isEmpty()) {
            return;
        }
        long time = level.getGameTime();
        boolean removed = zones.removeIf(z -> z.expiresAt <= time);
        if (removed) {
            setDirty();
        }
        for (Zone zone : zones) {
            // only work in loaded chunks
            if (!level.isLoaded(zone.center)) {
                continue;
            }
            if (time % 10 == 0) {
                spawnParticles(level, zone);
            }
            if (time % SPAWN_INTERVAL == 0) {
                trySpawn(level, zone);
            }
        }
    }

    private void spawnParticles(ServerLevel level, Zone zone) {
        RandomSource r = level.getRandom();
        double cx = zone.center.getX() + 0.5;
        double cz = zone.center.getZ() + 0.5;
        for (int i = 0; i < 4; i++) {
            double x = cx + (r.nextDouble() * 2 - 1) * (RADIUS + 0.5);
            double z = cz + (r.nextDouble() * 2 - 1) * (RADIUS + 0.5);
            double y = zone.center.getY() + r.nextDouble() * 1.5;
            level.sendParticles(ParticleTypes.WITCH, x, y, z, 1, 0.0, 0.05, 0.0, 0.0);
        }
    }

    private void trySpawn(ServerLevel level, Zone zone) {
        AABB area = new AABB(zone.center).inflate(RADIUS + 6, 4, RADIUS + 6);
        if (level.getEntitiesOfClass(Monster.class, area).size() >= MAX_MOBS_NEAR) {
            return;
        }
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 6; attempt++) {
            int x = zone.center.getX() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            int z = zone.center.getZ() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            BlockPos pos = null;
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos candidate = new BlockPos(x, zone.center.getY() + dy, z);
                if (level.getBlockState(candidate).isAir()
                        && level.getBlockState(candidate.above()).isAir()
                        && level.getBlockState(candidate.below()).isSolid()) {
                    pos = candidate;
                    break;
                }
            }
            if (pos == null) {
                continue;
            }
            var biome = level.getBiome(pos);
            Optional<MobSpawnSettings.SpawnerData> data = level.getChunkSource().getGenerator()
                    .getMobsAt(biome, level.structureManager(), MobCategory.MONSTER, pos)
                    .getRandom(random);
            if (data.isEmpty()) {
                continue;
            }
            EntityType<?> type = data.get().type;
            if (!SpawnPlacements.isSpawnPositionOk(type, level, pos)) {
                continue;
            }
            var entity = type.create(level);
            if (!(entity instanceof Mob mob)) {
                continue;
            }
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!mob.checkSpawnObstruction(level)) {
                mob.discard();
                continue;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null);
            level.addFreshEntityWithPassengers(mob);
            level.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    12, 0.3, 0.4, 0.3, 0.05);
            return;
        }
    }

    // ---- saving ----

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Zone z : zones) {
            CompoundTag t = new CompoundTag();
            t.putInt("X", z.center.getX());
            t.putInt("Y", z.center.getY());
            t.putInt("Z", z.center.getZ());
            t.putLong("Expires", z.expiresAt);
            list.add(t);
        }
        tag.put("Zones", list);
        return tag;
    }

    public static PollenData load(CompoundTag tag, HolderLookup.Provider registries) {
        PollenData data = new PollenData();
        ListTag list = tag.getList("Zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            data.zones.add(new Zone(new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z")), t.getLong("Expires")));
        }
        return data;
    }
}
