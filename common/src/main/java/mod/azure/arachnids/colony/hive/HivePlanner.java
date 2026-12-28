package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import mod.azure.arachnids.CommonMod;

public final class HivePlanner {

    public static final int MIN_DEPTH = 14;

    private static final int EXPOSED_DEPTH = 8;

    private static final int THRONE_CLEARANCE = 7;

    private static final int BURROW_ATTEMPTS = 16;

    private static final int BRANCH_ATTEMPTS = 12;

    private static final int MAX_LEVEL_STEPS = 4;

    private static final int SETTLE_DEPTH = 24;

    private static final int MIN_TUNNEL_LENGTH = 14;

    private static final int EXTRA_TUNNEL_LENGTH = 16;

    private static final int MAX_BREACH_LENGTH = 72;

    private static final int BREACH_LEAD_IN = 5;

    private static final int MIN_COVER = 6;

    private static final int SPREAD = 44;

    private static final int PASSAGE_SPACING = 4;

    private static final int MOUTH_SPACING = 16;

    private static final float LOOP_CHANCE = 0.25F;

    private static final double MAX_BURROW_TURN = 1.3D;

    private static final double[] DETOURS = { 0.0D, 0.35D, -0.35D, 0.7D, -0.7D, 1.05D, -1.05D };

    private HivePlanner() {}

    private record Step(
        double x,
        int y,
        double z,
        double yaw
    ) {

        BlockPos node() {
            return BlockPos.containing(x, y, z);
        }
    }

    @FunctionalInterface
    private interface NodeFilter {

        boolean accepts(BlockPos node);
    }

    public static List<HiveSection> planNest(ServerLevel level, BlockPos origin, RandomSource random) {
        var depth = HiveTerrain.depthBelowSurface(level, origin);

        if (depth >= EXPOSED_DEPTH) {
            var site = settleOnFloor(level, origin);
            return HiveTerrain.canHollowOut(level, site, HiveSection.Kind.BRAIN_CHAMBER)
                ? List.of(new HiveSection(HiveSection.Kind.BRAIN_CHAMBER, List.of(site)))
                : List.of();
        }

        return planBurrow(level, origin, random);
    }

    private static List<HiveSection> planBurrow(ServerLevel level, BlockPos origin, RandomSource random) {
        var wanted = Math.max(MIN_DEPTH, CommonMod.getConfig().colonyConfigs.hiveDepth);
        List<BlockPos> deepest = List.of();

        for (var attempt = 0; attempt < BURROW_ATTEMPTS && fall(deepest) < wanted; attempt++) {
            var entry = settleOnFloor(
                level,
                origin.offset(random.nextInt(9) - 4, 2, random.nextInt(9) - 4)
            );
            var path = descend(level, entry, random.nextDouble() * Math.PI * 2.0D, wanted, random);

            if (fall(path) > fall(deepest)) {
                deepest = path;
            }
        }

        if (deepest.isEmpty()) {
            return List.of();
        }

        var mouth = deepest.getFirst();
        var inner = deepest.get(Math.min(6, deepest.size() - 1));
        var outward = mouth.offset(mouth.getX() - inner.getX(), 0, mouth.getZ() - inner.getZ());
        return List.of(
            new HiveSection(HiveSection.Kind.DESCENT, deepest),
            new HiveSection(HiveSection.Kind.BRAIN_CHAMBER, List.of(deepest.getLast())),
            new HiveSection(HiveSection.Kind.MOUND, List.of(mouth, outward))
        );
    }

    private static int fall(List<BlockPos> path) {
        return path.isEmpty() ? 0 : path.getFirst().getY() - path.getLast().getY();
    }

    private static List<BlockPos> descend(
        ServerLevel level,
        BlockPos entry,
        double direction,
        int wanted,
        RandomSource random
    ) {
        NodeFilter filter = node -> HiveTerrain.canTunnelThrough(level, node, HiveSection.Kind.DESCENT);

        if (!filter.accepts(entry)) {
            return List.of();
        }

        var slope = new ArrayList<Step>();
        slope.add(new Step(entry.getX() + 0.5D, entry.getY(), entry.getZ() + 0.5D, direction));
        var levelSteps = 0;

        while (entry.getY() - slope.getLast().y() < wanted) {
            var last = slope.getLast();
            var landing = random.nextInt(6) == 0 && levelSteps == 0;
            var rises = landing
                ? new int[] { 0, -1 }
                : levelSteps < MAX_LEVEL_STEPS ? new int[] { -1, 0 } : new int[] { -1 };
            var yaw = Math.clamp(
                last.yaw() + random.nextGaussian() * 0.08D,
                direction - MAX_BURROW_TURN,
                direction + MAX_BURROW_TURN
            );
            var next = step(last, yaw, rises, filter);

            if (next == null) {
                break;
            }

            levelSteps = next.y() == last.y() ? levelSteps + 1 : 0;
            slope.add(next);
        }

        while (slope.size() > 1 && entry.getY() - slope.getLast().y() >= MIN_DEPTH) {
            var floor = levelRun(slope.getLast(), HiveSection.Kind.BRAIN_CHAMBER.radius() + 1, filter);

            if (floor != null) {
                var center = floor.getLast().node();

                if (
                    HiveTerrain.depthBelowSurface(level, center) >= MIN_DEPTH
                        && HiveTerrain.canHollowOut(level, center, HiveSection.Kind.BRAIN_CHAMBER)
                ) {
                    slope.addAll(floor);
                    return slope.stream().map(Step::node).toList();
                }
            }

            slope.removeLast();
        }

        return List.of();
    }

    private static @Nullable List<Step> levelRun(Step from, int length, NodeFilter filter) {
        var run = new ArrayList<Step>();
        var last = from;

        while (run.size() < length) {
            last = step(last, last.yaw(), new int[] { 0 }, filter);

            if (last == null) {
                return null;
            }

            run.add(last);
        }

        return run;
    }

    private static @Nullable Step step(Step from, double yaw, int[] rises, NodeFilter filter) {
        for (var rise : rises) {
            for (var detour : DETOURS) {
                var heading = yaw + detour;
                var stride = 1.0D / Math.max(Math.abs(Math.cos(heading)), Math.abs(Math.sin(heading)));
                var next = new Step(
                    from.x() + Math.cos(heading) * stride,
                    from.y() + rise,
                    from.z() + Math.sin(heading) * stride,
                    heading
                );

                if (filter.accepts(next.node())) {
                    return next;
                }
            }
        }

        return null;
    }

    private static BlockPos settleOnFloor(ServerLevel level, BlockPos pos) {
        var settled = pos;

        for (var rise = 0; rise < SETTLE_DEPTH && !HiveTerrain.isOpen(level, settled); rise++) {
            settled = settled.above();
        }

        for (var depth = 0; depth < SETTLE_DEPTH; depth++) {
            var below = settled.below();

            if (!level.isLoaded(below) || !HiveTerrain.isOpen(level, below)) {
                return settled;
            }

            settled = below;
        }

        return pos;
    }

    public static List<HiveSection> planBranch(ServerLevel level, ColonyHive hive, RandomSource random) {
        var hollows = hive.getSections()
            .stream()
            .filter(section -> section.kind().isHollow() && section.isFinished())
            .toList();

        if (hollows.isEmpty()) {
            return List.of();
        }

        var breaches = hive.countSections(HiveSection.Kind.BREACH);
        var rooms = hive.countSections(HiveSection.Kind.WARREN) + hive.countSections(HiveSection.Kind.LARDER);
        var wantsBreach = breaches < CommonMod.getConfig().colonyConfigs.hiveMaxBugHoles
            && breaches * 2 < Math.max(1, rooms);

        if (wantsBreach) {
            for (var attempt = 0; attempt < BRANCH_ATTEMPTS; attempt++) {
                var breach = planBreach(level, hive, hollows.get(random.nextInt(hollows.size())), random);

                if (!breach.isEmpty()) {
                    return breach;
                }
            }
        }

        for (var attempt = 0; attempt < BRANCH_ATTEMPTS; attempt++) {
            var source = hollows.get(random.nextInt(hollows.size()));
            var target = random.nextFloat() < LOOP_CHANCE ? findLoopTarget(hollows, source, random) : null;
            var tunnel = target != null
                ? planLoop(level, hive, source, target, random)
                : planRoom(level, hive, source, random);

            if (!tunnel.isEmpty()) {
                return tunnel;
            }
        }

        return List.of();
    }

    private static List<HiveSection> planBreach(
        ServerLevel level,
        ColonyHive hive,
        HiveSection source,
        RandomSource random
    ) {
        if (HiveTerrain.depthBelowSurface(level, source.start()) > level.getHeight()) {
            return List.of();
        }

        NodeFilter filter = node -> isAllowed(level, hive, source, null, node, HiveSection.Kind.BREACH);
        var path = new ArrayList<Step>();
        path.add(leave(source, random.nextDouble() * Math.PI * 2.0D));

        if (!filter.accepts(path.getFirst().node())) {
            return List.of();
        }

        while (path.size() < MAX_BREACH_LENGTH) {
            var last = path.getLast();

            if (HiveTerrain.depthBelowSurface(level, last.node()) <= 0) {
                var mouth = last.node();

                if (!hive.isClearOfMouths(mouth, MOUTH_SPACING)) {
                    return List.of();
                }

                var inner = path.get(Math.max(0, path.size() - 7)).node();
                var outward = mouth.offset(mouth.getX() - inner.getX(), 0, mouth.getZ() - inner.getZ());
                return List.of(
                    new HiveSection(HiveSection.Kind.BREACH, path.stream().map(Step::node).toList()),
                    new HiveSection(HiveSection.Kind.MOUND, List.of(mouth, outward))
                );
            }

            var rises = path.size() < BREACH_LEAD_IN || random.nextInt(7) == 0
                ? new int[] { 0, 1 }
                : new int[] { 1, 0 };
            var next = step(last, last.yaw() + random.nextGaussian() * 0.12D, rises, filter);

            if (next == null) {
                return List.of();
            }

            path.add(next);
        }

        return List.of();
    }

    private static List<HiveSection> planRoom(
        ServerLevel level,
        ColonyHive hive,
        HiveSection source,
        RandomSource random
    ) {
        var kind = hive.countSections(HiveSection.Kind.WARREN) > hive.countSections(HiveSection.Kind.LARDER) * 2
            ? HiveSection.Kind.LARDER
            : HiveSection.Kind.WARREN;
        NodeFilter filter = node -> isAllowed(level, hive, source, null, node, HiveSection.Kind.TUNNEL);
        var length = MIN_TUNNEL_LENGTH + random.nextInt(EXTRA_TUNNEL_LENGTH + 1);
        var path = new ArrayList<Step>();
        path.add(leave(source, random.nextDouble() * Math.PI * 2.0D));

        if (!filter.accepts(path.getFirst().node())) {
            return List.of();
        }

        while (path.size() < length) {
            var last = path.getLast();
            var shallow = HiveTerrain.depthBelowSurface(level, last.node()) <= MIN_COVER + kind.height();
            var climb = shallow ? -1 : path.size() < 3 || random.nextInt(3) != 0 ? 0 : random.nextInt(3) - 1;
            var next = step(
                last,
                last.yaw() + random.nextGaussian() * 0.18D,
                climb == 0 ? new int[] { 0 } : new int[] { climb, 0 },
                filter
            );

            if (next == null) {
                return List.of();
            }

            path.add(next);
        }

        var landing = levelRun(path.getLast(), kind.radius() + 1, filter);

        if (landing == null) {
            return List.of();
        }

        path.addAll(landing);
        var room = path.getLast().node();

        if (
            HiveTerrain.depthBelowSurface(level, room) < kind.height() + MIN_COVER
                || !isClearOfHollows(hive, room, kind.radius() + 3)
                || !HiveTerrain.canHollowOut(level, room, kind)
        ) {
            return List.of();
        }

        return List.of(
            new HiveSection(HiveSection.Kind.TUNNEL, path.stream().map(Step::node).toList()),
            new HiveSection(kind, List.of(room))
        );
    }

    private static @Nullable HiveSection findLoopTarget(
        List<HiveSection> hollows,
        HiveSection source,
        RandomSource random
    ) {
        var candidates = hollows.stream().filter(section -> !section.start().equals(source.start())).toList();
        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    private static List<HiveSection> planLoop(
        ServerLevel level,
        ColonyHive hive,
        HiveSection source,
        HiveSection target,
        RandomSource random
    ) {
        NodeFilter filter = node -> isAllowed(level, hive, source, target, node, HiveSection.Kind.TUNNEL);
        var goal = target.start();
        var direct = yawTowards(source.start().getX() + 0.5D, source.start().getZ() + 0.5D, goal);
        var path = new ArrayList<Step>();
        path.add(leave(source, direct + (random.nextDouble() - 0.5D) * 2.4D));

        if (!filter.accepts(path.getFirst().node())) {
            return List.of();
        }

        var limit = SPREAD * 2;

        while (path.size() < limit) {
            var last = path.getLast();

            if (last.y() == goal.getY() && horizontalDistanceSqr(last.node(), goal) <= square(target.kind().radius())) {
                return path.size() < MIN_TUNNEL_LENGTH / 2
                    ? List.of()
                    : List.of(
                        new HiveSection(HiveSection.Kind.TUNNEL, path.stream().map(Step::node).toList())
                    );
            }

            var turn = yawTowards(last.x(), last.z(), goal) - last.yaw();
            var yaw = last.yaw() + Math.atan2(Math.sin(turn), Math.cos(turn)) * 0.3D + random.nextGaussian() * 0.12D;
            var climb = path.size() < 3 ? 0 : Integer.signum(goal.getY() - last.y());
            var next = step(last, yaw, climb == 0 ? new int[] { 0 } : new int[] { climb, 0 }, filter);

            if (next == null) {
                return List.of();
            }

            path.add(next);
        }

        return List.of();
    }

    private static Step leave(HiveSection source, double yaw) {
        var edge = source.kind().radius();
        return new Step(
            source.start().getX() + 0.5D + Math.cos(yaw) * edge,
            source.start().getY(),
            source.start().getZ() + 0.5D + Math.sin(yaw) * edge,
            yaw
        );
    }

    private static boolean isAllowed(
        ServerLevel level,
        ColonyHive hive,
        HiveSection source,
        @Nullable HiveSection target,
        BlockPos node,
        HiveSection.Kind kind
    ) {
        var chamber = hive.getChamber();

        if (chamber == null || horizontalDistanceSqr(node, chamber) > square(SPREAD)) {
            return false;
        }

        if (kind != HiveSection.Kind.BREACH && HiveTerrain.depthBelowSurface(level, node) < MIN_COVER) {
            return false;
        }

        if (hive.isNearThrone(node, THRONE_CLEARANCE)) {
            return false;
        }

        for (var section : hive.getSections()) {
            if (section.kind().isHollow()) {
                if (target != null && section.start().equals(target.start())) {
                    continue;
                }

                var spacing = section.start().equals(source.start()) ? -1 : 4;

                if (
                    horizontalDistanceSqr(node, section.start()) < square(section.kind().radius() + spacing)
                        && Math.abs(node.getY() - section.start().getY()) <= section.kind().height() + 1
                ) {
                    return false;
                }
            } else if (section.kind().isPassage() && isCrowding(section, target, node)) {
                return false;
            }
        }

        return HiveTerrain.canTunnelThrough(level, node, kind);
    }

    private static boolean isCrowding(HiveSection passage, @Nullable HiveSection target, BlockPos node) {
        if (target != null && horizontalDistanceSqr(node, target.start()) <= square(target.kind().radius() + 1)) {
            return false;
        }

        var spacing = PASSAGE_SPACING + (passage.kind() == HiveSection.Kind.DESCENT ? 2 : 0);

        for (var other : passage.path()) {
            if (
                horizontalDistanceSqr(node, other) < square(spacing)
                    && Math.abs(node.getY() - other.getY()) <= passage.kind().height() + 1
            ) {
                return true;
            }
        }

        return false;
    }

    private static boolean isClearOfHollows(ColonyHive hive, BlockPos center, int radius) {
        return hive.getSections()
            .stream()
            .filter(section -> section.kind().isHollow())
            .noneMatch(section -> section.start().distSqr(center) < square(section.kind().radius() + radius));
    }

    private static double horizontalDistanceSqr(BlockPos first, BlockPos second) {
        var x = (double) first.getX() - second.getX();
        var z = (double) first.getZ() - second.getZ();
        return x * x + z * z;
    }

    private static double yawTowards(double x, double z, BlockPos target) {
        return Math.atan2(target.getZ() + 0.5D - z, target.getX() + 0.5D - x);
    }

    private static double square(int value) {
        return (double) value * value;
    }
}
