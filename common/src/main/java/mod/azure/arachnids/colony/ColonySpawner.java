package mod.azure.arachnids.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

import mod.azure.arachnids.mob.brainbug.BrainBug;
import mod.azure.arachnids.mob.chariotbug.ChariotBug;
import mod.azure.arachnids.mob.hopperbug.HopperBug;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;
import mod.azure.arachnids.mob.worker.WorkerBug;
import mod.azure.arachnids.registry.EntityRegistry;

public final class ColonySpawner {

    public ChariotBug trySpawnChariot(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        var pos = findSpawnPos(level, bounds, rng);
        if (pos == null)
            return null;

        var entity = EntityRegistry.CHARIOTBUG.get().create(level);
        if (entity == null)
            return null;

        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rng.nextFloat() * 360, 0);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    public WorkerBug trySpawnWorker(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        var pos = findSpawnPos(level, bounds, rng);
        if (pos == null)
            return null;

        var entity = EntityRegistry.WORKERBUG.get().create(level);
        if (entity == null)
            return null;

        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rng.nextFloat() * 360, 0);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    public WarriorBug trySpawnWarrior(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        var pos = findSpawnPos(level, bounds, rng);
        if (pos == null)
            return null;

        var entity = EntityRegistry.WARRIORBUG.get().create(level);
        if (entity == null)
            return null;

        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rng.nextFloat() * 360, 0);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    public HopperBug trySpawnHopper(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        var pos = findSpawnPos(level, bounds, rng);
        if (pos == null)
            return null;

        var entity = EntityRegistry.HOPPERBUG.get().create(level);
        if (entity == null)
            return null;

        entity.moveTo(pos.getX() + 0.5, pos.getY() + 5, pos.getZ() + 0.5, rng.nextFloat() * 360, 0);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    public TankerBug trySpawnTanker(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        var tanker = trySpawnHeavy(level, bounds, EntityRegistry.TANKERBUG.get(), rng);

        if (tanker != null) {
            var config = TankerBug.config();

            if (config.burrowEnabled && rng.nextFloat() < config.burrowAmbushSpawnChance) {
                tanker.burrow();
            }
        }

        return tanker;
    }

    public PlasmaBug trySpawnPlasma(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        return trySpawnHeavy(level, bounds, EntityRegistry.PLASMABUG.get(), rng);
    }

    public ScorpionBug trySpawnScorpion(ServerLevel level, ColonyBounds bounds, BrainBug brain, Random rng) {
        return trySpawnHeavy(level, bounds, EntityRegistry.SCORPIONBUG.get(), rng);
    }

    private <T extends Mob> T trySpawnHeavy(ServerLevel level, ColonyBounds bounds, EntityType<T> type, Random rng) {
        var pos = findHeavySpawnPos(level, bounds, type, rng);

        if (pos == null)
            return null;

        var entity = type.create(level);

        if (entity == null)
            return null;

        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rng.nextFloat() * 360, 0);
        entity.setPersistenceRequired();
        level.addFreshEntity(entity);
        return entity;
    }

    private BlockPos findHeavySpawnPos(ServerLevel level, ColonyBounds bounds, EntityType<?> type, Random rng) {
        var centre = bounds.centre();
        var minRadius = ColonyBounds.SPAWN_RADIUS_H;
        var maxRadius = ColonyBounds.RADIUS_H - 4;

        for (var attempt = 0; attempt < 16; attempt++) {
            var angle = rng.nextDouble() * Math.PI * 2;
            var radius = minRadius + rng.nextDouble() * (maxRadius - minRadius);
            var x = centre.getX() + (int) Math.round(Math.cos(angle) * radius);
            var z = centre.getZ() + (int) Math.round(Math.sin(angle) * radius);

            if (!level.isLoaded(new BlockPos(x, centre.getY(), z)))
                continue;

            var y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var pos = new BlockPos(x, y, z);
            var below = pos.below();

            if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(below).isEmpty())
                continue;

            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP))
                continue;

            if (!level.noCollision(type.getSpawnAABB(x + 0.5, y, z + 0.5)))
                continue;

            return pos;
        }

        return null;
    }

    private BlockPos findSpawnPos(ServerLevel level, ColonyBounds bounds, Random rng) {
        var aabb = bounds.spawnAABB();
        int minX = (int) aabb.minX, maxX = (int) aabb.maxX;
        int minY = (int) aabb.minY, maxY = (int) aabb.maxY;
        int minZ = (int) aabb.minZ, maxZ = (int) aabb.maxZ;

        for (var attempt = 0; attempt < 8; attempt++) {
            var x = minX + rng.nextInt(Math.max(1, maxX - minX));
            var z = minZ + rng.nextInt(Math.max(1, maxZ - minZ));

            for (var y = maxY; y >= minY; y--) {
                var floor = BlockPos.containing(x, y, z);
                var above = floor.above();

                if (
                    !level.getBlockState(floor).isAir()
                        && level.getBlockState(above).isAir()
                        && level.getBlockState(above.above()).isAir()
                ) {
                    return above;
                }
            }
        }
        return null;
    }
}
