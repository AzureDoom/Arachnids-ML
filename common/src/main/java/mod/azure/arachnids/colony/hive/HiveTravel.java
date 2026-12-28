package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import mod.azure.arachnids.ai.crawl.SurfaceCrawl;
import mod.azure.arachnids.ai.crawl.SurfaceNavigator;

public final class HiveTravel {

    public enum Status {
        MOVING,
        ARRIVED,
        STUCK
    }

    private static final int REROUTE_TICKS = 160;

    private static final int STUCK_TICKS = 40;

    private static final int DETOUR_TICKS = 40;

    private static final int CRAWL_DETOUR_TICKS = 80;

    private static final double CRAWL_RANGE = 1.5D;

    private static final int MAX_FAILURES = 5;

    private static final int LOOKAHEAD = 2;

    private static final double PROGRESS_SQR = 1.0D;

    private static final double ON_ROUTE_SQR = 12.25D;

    private static final double HOP_RANGE_SQR = 36.0D;

    private static final double SHORT_HOP_SQR = 36.0D;

    private static final double MAX_ROUTE_CLIMB = 3.5D;

    private static final double NAVIGATION_SCALE = 2.2D;

    private static final double BASE_SPEED = 0.7D;

    private static final float TURN_SPEED = 18.0F;

    private @Nullable BlockPos goal;

    private List<BlockPos> route = List.of();

    private int index;

    private int rerouteTimer;

    private int stillTicks;

    private int detourTicks;

    private int failures;

    private Vec3 anchor = Vec3.ZERO;

    public void reset() {
        goal = null;
        route = List.of();
        index = 0;
        rerouteTimer = 0;
        stillTicks = 0;
        detourTicks = 0;
        failures = 0;
    }

    public Status moveTo(Mob mob, ColonyHive hive, BlockPos destination, double range, double speed) {
        if (Vec3.atBottomCenterOf(destination).distanceToSqr(mob.position()) <= range * range) {
            mob.getNavigation().stop();
            reset();
            return Status.ARRIVED;
        }

        if (!destination.equals(goal)) {
            failures = 0;
            stillTicks = 0;
            detourTicks = 0;
            anchor = mob.position();
            plan(mob, hive, destination);
        } else if (--rerouteTimer <= 0) {
            plan(mob, hive, destination);
        }

        if (mob.position().distanceToSqr(anchor) > PROGRESS_SQR) {
            anchor = mob.position();
            stillTicks = 0;
        } else if (++stillTicks > STUCK_TICKS) {
            stillTicks = 0;

            if (++failures >= MAX_FAILURES) {
                mob.getNavigation().stop();
                reset();
                return Status.STUCK;
            }

            plan(mob, hive, destination);

            if (failures % 2 == 1) {
                detourTicks = SurfaceCrawl.of(mob) == null ? DETOUR_TICKS : CRAWL_DETOUR_TICKS;
            } else {
                hopForward(mob, hive);
            }
        }

        advance(mob);

        var crawl = SurfaceCrawl.of(mob);

        if (crawl != null && (crawl.isOffFloor() || detourTicks > 0)) {
            crawlOnwards(crawl, destination, speed);
            return Status.MOVING;
        }

        if (detourTicks > 0) {
            detourTicks--;
            navigate(mob, index < route.size() ? route.get(index) : destination, speed);
            return Status.MOVING;
        }

        if (index >= route.size()) {
            approach(mob, hive, destination, speed);
            return Status.MOVING;
        }

        if (isOnRoute(mob)) {
            steer(mob, Vec3.atBottomCenterOf(route.get(Math.min(index + LOOKAHEAD, route.size() - 1))), speed);
        } else {
            navigate(mob, route.get(index), speed);
        }

        return Status.MOVING;
    }

    private void crawlOnwards(SurfaceCrawl crawl, BlockPos destination, double speed) {
        detourTicks = Math.max(0, detourTicks - 1);
        var next = index < route.size() ? route.get(Math.min(index + LOOKAHEAD, route.size() - 1)) : destination;

        if (crawl.navigator().moveTo(next, CRAWL_RANGE, speed) != SurfaceNavigator.Result.MOVING) {
            detourTicks = 0;

            if (crawl.isOffFloor()) {
                crawl.navigator().release();
            }
        }
    }

    public static void steer(Mob mob, Vec3 point, double speed) {
        if (!mob.getNavigation().isDone()) {
            mob.getNavigation().stop();
        }

        var x = point.x - mob.getX();
        var z = point.z - mob.getZ();
        var distance = Math.sqrt(x * x + z * z);

        if (distance < 0.05D) {
            return;
        }

        var step = Math.min(speed, distance) / distance;
        mob.setDeltaMovement(x * step, mob.getDeltaMovement().y, z * step);
        mob.hasImpulse = true;

        var wanted = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        var yaw = Mth.approachDegrees(mob.getYRot(), wanted, TURN_SPEED);
        mob.setYRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
    }

    private void approach(Mob mob, ColonyHive hive, BlockPos destination, double speed) {
        if (hive.isInside(mob.blockPosition()) && hive.isInside(destination)) {
            steer(mob, Vec3.atBottomCenterOf(destination), speed);
        } else {
            navigate(mob, destination, speed);
        }
    }

    private static void navigate(Mob mob, BlockPos pos, double speed) {
        if (!mob.getNavigation().isDone()) {
            return;
        }

        var modifier = Math.sqrt(speed / NAVIGATION_SCALE) / BASE_SPEED;

        if (!mob.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, modifier)) {
            steer(mob, Vec3.atBottomCenterOf(pos), speed);
        }
    }

    private void plan(Mob mob, ColonyHive hive, BlockPos destination) {
        goal = destination;
        rerouteTimer = REROUTE_TICKS;
        index = 0;
        route = destination.distSqr(mob.blockPosition()) <= SHORT_HOP_SQR
            ? List.of()
            : hive.route(mob.blockPosition(), destination);
        mob.getNavigation().stop();
    }

    private void advance(Mob mob) {
        var best = index;
        var bestDistance = Double.MAX_VALUE;

        for (var i = index; i < Math.min(route.size(), index + LOOKAHEAD + 3); i++) {
            var node = route.get(i);

            if (Math.abs(node.getY() - mob.getY()) > MAX_ROUTE_CLIMB) {
                continue;
            }

            var distance = horizontalDistanceSqr(mob, node);

            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }

        index = best;

        if (!route.isEmpty() && index == route.size() - 1 && bestDistance <= PROGRESS_SQR) {
            index = route.size();
        }
    }

    private boolean isOnRoute(Mob mob) {
        for (var i = index; i < Math.min(route.size(), index + 2); i++) {
            var node = route.get(i);

            if (
                Math.abs(node.getY() - mob.getY()) <= MAX_ROUTE_CLIMB
                    && (horizontalDistanceSqr(mob, node) <= ON_ROUTE_SQR || i > 0 && isBetween(mob, i - 1))
            ) {
                return true;
            }
        }

        return false;
    }

    private boolean isBetween(Mob mob, int from) {
        var first = Vec3.atBottomCenterOf(route.get(from));
        var second = Vec3.atBottomCenterOf(route.get(from + 1));
        var x = second.x - first.x;
        var z = second.z - first.z;
        var length = x * x + z * z;

        if (length < 1.0D) {
            return false;
        }

        var along = Mth.clamp(((mob.getX() - first.x) * x + (mob.getZ() - first.z) * z) / length, 0.0D, 1.0D);
        var offX = first.x + x * along - mob.getX();
        var offZ = first.z + z * along - mob.getZ();
        return offX * offX + offZ * offZ <= ON_ROUTE_SQR;
    }

    private void hopForward(Mob mob, ColonyHive hive) {
        if (!hive.isInside(mob.blockPosition())) {
            return;
        }

        for (var i = Math.min(route.size() - 1, index + LOOKAHEAD + 1); i >= 0; i--) {
            var spot = Vec3.atBottomCenterOf(route.get(i));

            if (
                spot.distanceToSqr(mob.position()) <= HOP_RANGE_SQR
                    && mob.level().noCollision(mob, mob.getType().getSpawnAABB(spot.x, spot.y, spot.z))
            ) {
                mob.setPos(spot.x, spot.y, spot.z);
                return;
            }
        }
    }

    private static double horizontalDistanceSqr(Mob mob, BlockPos node) {
        var x = node.getX() + 0.5D - mob.getX();
        var z = node.getZ() + 0.5D - mob.getZ();
        return x * x + z * z;
    }
}
