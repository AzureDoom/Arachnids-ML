package mod.azure.arachnids.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.mob.chariotbug.ChariotBug;
import mod.azure.arachnids.mob.hopperbug.HopperBug;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;
import mod.azure.arachnids.mob.worker.WorkerBug;
import mod.azure.arachnids.registry.EntityRegistry;

public final class ColonySpawner {

    private static final int FLYER_ALTITUDE = 8;

    private static final double HEAVY_SPAWN_MARGIN = 3.0D;

    public ChariotBug trySpawnChariot(ServerLevel level, BugColony colony, Random rng) {
        return trySpawnGround(level, colony, EntityRegistry.CHARIOTBUG.get(), rng);
    }

    public WorkerBug trySpawnWorker(ServerLevel level, BugColony colony, Random rng) {
        return trySpawnGround(level, colony, EntityRegistry.WORKERBUG.get(), rng);
    }

    public WarriorBug trySpawnWarrior(ServerLevel level, BugColony colony, Random rng) {
        return trySpawnGround(level, colony, pickWarrior(rng), rng);
    }

    public HopperBug trySpawnHopper(ServerLevel level, BugColony colony, Random rng) {
        var mouths = colony.getHive().openMouths();
        var origin = mouths.isEmpty() ? colony.getBounds().centre() : mouths.get(rng.nextInt(mouths.size()));
        var x = origin.getX() + rng.nextInt(9) - 4;
        var z = origin.getZ() + rng.nextInt(9) - 4;
        var y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + FLYER_ALTITUDE;
        return spawnAt(level, new BlockPos(x, y, z), pickHopper(rng), rng);
    }

    private static EntityType<? extends WarriorBug> pickWarrior(Random rng) {
        var config = CommonMod.getConfig().colonyConfigs;
        var roll = rng.nextFloat();

        if (roll < config.colonyTigerWarriorChance) {
            return EntityRegistry.TIGER_WARRIOR.get();
        }

        return roll < config.colonyTigerWarriorChance + config.colonyPlasmaWarriorChance
            ? EntityRegistry.PLASMA_WARRIOR.get()
            : EntityRegistry.WARRIORBUG.get();
    }

    private static EntityType<? extends HopperBug> pickHopper(Random rng) {
        return rng.nextFloat() < CommonMod.getConfig().colonyConfigs.colonyFireflyChance
            ? EntityRegistry.FIREFLY.get()
            : EntityRegistry.HOPPERBUG.get();
    }

    private <T extends Mob> T trySpawnGround(ServerLevel level, BugColony colony, EntityType<T> type, Random rng) {
        var pos = findDenPos(level, colony, type);

        if (pos == null)
            pos = findSpawnPos(level, colony.getBounds(), rng);

        return pos == null ? null : spawnAt(level, pos, type, rng);
    }

    private static <T extends Mob> T spawnAt(ServerLevel level, BlockPos pos, EntityType<T> type, Random rng) {
        var entity = type.create(level);

        if (entity == null)
            return null;

        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rng.nextFloat() * 360, 0);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    private static BlockPos findDenPos(ServerLevel level, BugColony colony, EntityType<?> type) {
        for (var attempt = 0; attempt < 6; attempt++) {
            var pos = colony.getHive().findDen(level.getRandom());

            if (pos == null)
                return null;

            if (
                level.isLoaded(pos)
                    && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))
            )
                return pos;
        }

        return null;
    }

    public TankerBug trySpawnTanker(ServerLevel level, BugColony colony, Random rng) {
        var tanker = trySpawnHeavy(level, colony, EntityRegistry.TANKERBUG.get(), rng);

        if (tanker != null) {
            var config = TankerBug.config();

            if (config.burrowEnabled && rng.nextFloat() < config.burrowAmbushSpawnChance) {
                tanker.burrow();
            }
        }

        return tanker;
    }

    public PlasmaBug trySpawnPlasma(ServerLevel level, BugColony colony, Random rng) {
        return trySpawnHeavy(level, colony, EntityRegistry.PLASMABUG.get(), rng);
    }

    public ScorpionBug trySpawnScorpion(ServerLevel level, BugColony colony, Random rng) {
        return trySpawnHeavy(level, colony, EntityRegistry.SCORPIONBUG.get(), rng);
    }

    private <T extends Mob> T trySpawnHeavy(ServerLevel level, BugColony colony, EntityType<T> type, Random rng) {
        var pos = findHeavySpawnPos(level, colony, type, rng);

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

    private BlockPos findHeavySpawnPos(ServerLevel level, BugColony colony, EntityType<?> type, Random rng) {
        var centre = colony.getBounds().centre();
        var minRadius = ColonyBounds.SPAWN_RADIUS_H;
        var maxRadius = ColonyBounds.RADIUS_H - 4;

        for (var attempt = 0; attempt < 32; attempt++) {
            var angle = rng.nextDouble() * Math.PI * 2;
            var radius = minRadius + rng.nextDouble() * (maxRadius - minRadius);
            var x = centre.getX() + (int) Math.round(Math.cos(angle) * radius);
            var z = centre.getZ() + (int) Math.round(Math.sin(angle) * radius);

            if (!level.isLoaded(new BlockPos(x, centre.getY(), z)))
                continue;

            var y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var pos = new BlockPos(x, y, z);
            var below = pos.below();

            if (!colony.getHive().isSolidGround(pos, HEAVY_SPAWN_MARGIN))
                continue;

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
