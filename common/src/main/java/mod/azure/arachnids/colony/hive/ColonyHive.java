package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.colony.ColonyBlockStore;

public final class ColonyHive {

    private static final int PLAN_RETRY_TICKS = 600;

    private static final int UPKEEP_INTERVAL_TICKS = 100;

    private static final int UPKEEP_EXPIRY_TICKS = 900;

    private static final int UPKEEP_SAMPLES = 8;

    private static final int STALL_TICKS = 1200;

    private static final int STALL_BLOCKS = 6;

    private static final int WORKERS_PER_SECTION = 3;

    private static final double HOME_RADIUS_SQR = 9.0D;

    private static final double THRONE_OFFSET = 4.0D;

    private static final int THRONE_CLEARANCE = 4;

    private static final int COVER_DEPTH = 9;

    private static final int REST_ATTEMPTS = 8;

    private static final int LINK_CLIMB = 2;

    private record Node(
        BlockPos pos,
        int reach
    ) {}

    private final List<HiveSection> sections = new ArrayList<>();

    private final Map<HiveSection, HiveBuilder> builders = new HashMap<>();

    private @Nullable HiveBuilder upkeep;

    private @Nullable UUID upkeepWorker;

    private long upkeepExpiry = 0L;

    private long nextPlanTime = 0L;

    private long nextUpkeepTime = 0L;

    private boolean brainHome = false;

    public List<HiveSection> getSections() {
        return Collections.unmodifiableList(sections);
    }

    public int countSections(HiveSection.Kind kind) {
        var count = 0;

        for (var section : sections) {
            if (section.kind() == kind) {
                count++;
            }
        }

        return count;
    }

    public @Nullable BlockPos getChamber() {
        for (var section : sections) {
            if (section.kind() == HiveSection.Kind.BRAIN_CHAMBER) {
                return section.start();
            }
        }

        return null;
    }

    public boolean isChamberReady() {
        for (var section : sections) {
            if (section.kind() == HiveSection.Kind.BRAIN_CHAMBER) {
                return section.isFinished();
            }
        }

        return false;
    }

    public @Nullable BlockPos getThrone() {
        var chamber = getChamber();

        if (chamber == null) {
            return null;
        }

        for (var section : sections) {
            if (section.kind() != HiveSection.Kind.DESCENT) {
                continue;
            }

            var path = section.path();
            var entrance = path.get(Math.max(0, path.size() - HiveSection.Kind.BRAIN_CHAMBER.radius()));
            var x = (double) chamber.getX() - entrance.getX();
            var z = (double) chamber.getZ() - entrance.getZ();
            var length = Math.sqrt(x * x + z * z);

            if (length > 0.5D) {
                return chamber.offset(
                    (int) Math.round(x / length * THRONE_OFFSET),
                    0,
                    (int) Math.round(z / length * THRONE_OFFSET)
                );
            }
        }

        return chamber;
    }

    public boolean isNearThrone(BlockPos pos, int range) {
        var throne = getThrone();

        if (throne == null || Math.abs(throne.getY() - pos.getY()) > 5) {
            return false;
        }

        var x = throne.getX() - pos.getX();
        var z = throne.getZ() - pos.getZ();
        return x * x + z * z < range * range;
    }

    public List<BlockPos> routeToThrone(BlockPos from) {
        var throne = getThrone();

        if (throne == null) {
            return List.of();
        }

        var route = new ArrayList<BlockPos>();

        if (!isNearThrone(from, HiveSection.Kind.BRAIN_CHAMBER.radius())) {
            route.addAll(route(from, getChamber()));
        }

        route.add(throne);
        return route;
    }

    public boolean isAtHome(BlockPos brain) {
        var chamber = getThrone();

        if (chamber == null || Math.abs(chamber.getY() - brain.getY()) > 3) {
            return false;
        }

        var x = (double) chamber.getX() - brain.getX();
        var z = (double) chamber.getZ() - brain.getZ();
        return x * x + z * z <= HOME_RADIUS_SQR;
    }

    public void setBrainHome() {
        brainHome = true;
    }

    public boolean isPlannedInterior(BlockPos pos) {
        for (var section : sections) {
            if (section.isInterior(pos)) {
                return true;
            }
        }

        return false;
    }

    public boolean isPassageway(BlockPos pos) {
        for (var section : sections) {
            if (section.kind().isPassage() && section.isInterior(pos)) {
                return true;
            }
        }

        return false;
    }

    public List<BlockPos> openMouths() {
        var mouths = new ArrayList<BlockPos>();

        for (var section : sections) {
            if (section.kind() == HiveSection.Kind.DESCENT && section.stage() > 0) {
                mouths.add(section.start());
            } else if (section.kind() == HiveSection.Kind.BREACH && section.isFinished()) {
                mouths.add(section.end());
            }
        }

        return mouths;
    }

    public boolean isClearOfMouths(BlockPos pos, int spacing) {
        for (var section : sections) {
            if (section.kind() == HiveSection.Kind.MOUND) {
                var x = section.start().getX() - pos.getX();
                var z = section.start().getZ() - pos.getZ();

                if (x * x + z * z < spacing * spacing) {
                    return false;
                }
            }
        }

        return true;
    }

    public void tick(ServerLevel level, BlockPos brain, int workers, ColonyBlockStore store) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        var now = level.getGameTime();
        var random = level.getRandom();

        if (now >= nextPlanTime && !workersAreBusy(workers)) {
            var planned = plan(level, brain, random);

            if (planned.isEmpty()) {
                nextPlanTime = now + PLAN_RETRY_TICKS;
            } else {
                sections.addAll(planned);
            }
        }

        if (workers > 0) {
            clearStalls(level, store, now);
        }

        if (upkeep != null && now >= upkeepExpiry) {
            upkeep = null;
        }

        if (upkeep == null && now >= nextUpkeepTime) {
            nextUpkeepTime = now + UPKEEP_INTERVAL_TICKS;
            upkeepExpiry = now + UPKEEP_EXPIRY_TICKS;
            upkeepWorker = null;
            upkeep = findUpkeep(level, random);
        }
    }

    private boolean workersAreBusy(int workers) {
        var wanted = isChamberReady() ? Mth.clamp(workers / WORKERS_PER_SECTION, 1, 3) : 1;
        return availableSections().size() >= wanted;
    }

    private List<HiveSection> plan(ServerLevel level, BlockPos brain, RandomSource random) {
        if (getChamber() == null) {
            return HivePlanner.planNest(level, brain, random);
        }

        var passages = countSections(HiveSection.Kind.TUNNEL) + countSections(HiveSection.Kind.BREACH);

        return isChamberReady() && passages < CommonMod.getConfig().colonyConfigs.hiveMaxTunnels
            ? HivePlanner.planBranch(level, this, random)
            : List.of();
    }

    private void clearStalls(ServerLevel level, ColonyBlockStore store, long now) {
        for (var builder : List.copyOf(builders.values())) {
            if (!builder.isStalled(now, STALL_TICKS)) {
                continue;
            }

            var front = builder.section().workFront();
            var target = builder.findTarget(level, this, null, front);

            if (target == null) {
                finish(builder);
                continue;
            }

            if (builder.work(level, store, null, target, STALL_BLOCKS) == 0) {
                builder.giveUpOn(target);
            }
        }
    }

    private @Nullable HiveBuilder findUpkeep(ServerLevel level, RandomSource random) {
        var finished = sections.stream()
            .filter(section -> section.kind() != HiveSection.Kind.MOUND && section.isFinished())
            .toList();

        if (finished.isEmpty()) {
            return null;
        }

        for (var sample = 0; sample < UPKEEP_SAMPLES; sample++) {
            var section = finished.get(random.nextInt(finished.size()));
            var node = section.path().get(random.nextInt(section.path().size()));
            var builder = new HiveBuilder(HiveSection.patch(section.kind(), node));
            var target = builder.findTarget(level, this, null, node);

            if (target != null) {
                return builder;
            }
        }

        return null;
    }

    public boolean hasWork(ServerLevel level, UUID worker) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
            && (isUpkeepOpenTo(worker) || !availableSections().isEmpty());
    }

    private boolean isUpkeepOpenTo(UUID worker) {
        return upkeep != null && (upkeepWorker == null || upkeepWorker.equals(worker));
    }

    public @Nullable HiveBuilder claimBuilder(UUID workerId, BlockPos worker) {
        if (isUpkeepOpenTo(workerId)) {
            upkeepWorker = workerId;
            return upkeep;
        }

        HiveSection nearest = null;
        var nearestDistance = Double.MAX_VALUE;

        for (var section : availableSections()) {
            var distance = section.workFront().distSqr(worker);

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = section;
            }
        }

        return nearest == null ? null : builders.computeIfAbsent(nearest, HiveBuilder::new);
    }

    public void finish(HiveBuilder builder) {
        if (builder == upkeep) {
            upkeep = null;
        }

        builders.remove(builder.section());
    }

    private List<HiveSection> availableSections() {
        var available = new ArrayList<HiveSection>();

        for (var i = 0; i < sections.size(); i++) {
            var section = sections.get(i);

            if (section.isFinished()) {
                continue;
            }

            var independent = i == 0
                || section.kind() == HiveSection.Kind.TUNNEL
                || section.kind() == HiveSection.Kind.BREACH;

            if (!independent && !sections.get(i - 1).isFinished()) {
                continue;
            }

            if (
                section.kind() == HiveSection.Kind.MOUND && !brainHome
                    && sections.get(i - 1).kind() == HiveSection.Kind.BRAIN_CHAMBER
            ) {
                continue;
            }

            available.add(section);
        }

        return available;
    }

    private List<Node> openNodes() {
        var nodes = new ArrayList<Node>();

        for (var section : sections) {
            var reach = section.kind().isHollow() ? section.kind().radius() : 0;

            for (var pos : section.openPath()) {
                nodes.add(new Node(pos, reach));
            }
        }

        return nodes;
    }

    public boolean isInside(BlockPos pos) {
        for (var section : sections) {
            if (!section.openPath().isEmpty() && section.isInterior(pos)) {
                return true;
            }
        }

        return false;
    }

    public @Nullable BlockPos nearestNode(BlockPos pos) {
        var nodes = openNodes();
        var index = nearestIndex(nodes, pos);
        return index < 0 ? null : nodes.get(index).pos();
    }

    public @Nullable BlockPos findDen(RandomSource random) {
        var dens = sections.stream()
            .filter(section -> section.kind().isHollow() && section.isFinished())
            .toList();

        if (dens.isEmpty()) {
            return null;
        }

        var den = dens.get(random.nextInt(dens.size()));
        var spread = Math.max(1, den.kind().radius() - 3);
        return den.start().offset(random.nextInt(spread * 2 + 1) - spread, 0, random.nextInt(spread * 2 + 1) - spread);
    }

    public @Nullable BlockPos findRestSpot(RandomSource random) {
        for (var attempt = 0; attempt < REST_ATTEMPTS; attempt++) {
            var spot = findDen(random);

            if (spot == null) {
                return null;
            }

            if (!isPassageway(spot) && !isNearThrone(spot, THRONE_CLEARANCE)) {
                return spot;
            }
        }

        return null;
    }

    public @Nullable BlockPos findAttendantSpot(RandomSource random) {
        var throne = getThrone();

        if (throne == null || !isChamberReady()) {
            return null;
        }

        for (var attempt = 0; attempt < REST_ATTEMPTS; attempt++) {
            var angle = random.nextDouble() * Math.PI * 2.0D;
            var distance = 3.5D + random.nextDouble() * 2.5D;
            var spot = throne.offset(
                (int) Math.round(Math.cos(angle) * distance),
                0,
                (int) Math.round(Math.sin(angle) * distance)
            );

            if (isPlannedInterior(spot.above()) && !isPassageway(spot)) {
                return spot;
            }
        }

        return null;
    }

    public boolean isSolidGround(BlockPos surface, double margin) {
        for (var section : sections) {
            var reach = section.kind().radius() + margin;

            for (var node : section.path()) {
                if (
                    section.kind() != HiveSection.Kind.MOUND
                        && node.getY() + section.kind().height() < surface.getY() - COVER_DEPTH
                ) {
                    continue;
                }

                var x = (double) node.getX() - surface.getX();
                var z = (double) node.getZ() - surface.getZ();

                if (x * x + z * z < reach * reach) {
                    return false;
                }
            }
        }

        return true;
    }

    public @Nullable BlockPos findStroll(BlockPos from, int min, int max, RandomSource random) {
        var candidates = new ArrayList<BlockPos>();

        for (var node : openNodes()) {
            var distance = node.pos().distSqr(from);

            if (distance >= min * min && distance <= max * max) {
                candidates.add(node.pos());
            }
        }

        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    public List<BlockPos> route(BlockPos from, BlockPos to) {
        var nodes = openNodes();
        var start = nearestIndex(nodes, from);
        var goal = nearestIndex(nodes, to);

        if (start < 0 || goal < 0) {
            return List.of();
        }

        var previous = new int[nodes.size()];
        Arrays.fill(previous, -1);
        previous[start] = start;
        var queue = new ArrayDeque<Integer>();
        queue.add(start);

        while (!queue.isEmpty() && previous[goal] < 0) {
            var current = queue.poll();

            for (var next = 0; next < nodes.size(); next++) {
                if (previous[next] < 0 && isLinked(nodes.get(current), nodes.get(next))) {
                    previous[next] = current;
                    queue.add(next);
                }
            }
        }

        if (previous[goal] < 0) {
            return List.of();
        }

        var route = new LinkedList<BlockPos>();

        for (var index = goal; index != start; index = previous[index]) {
            route.addFirst(nodes.get(index).pos());
        }

        route.addFirst(nodes.get(start).pos());
        return new ArrayList<>(route);
    }

    private static boolean isLinked(Node first, Node second) {
        if (Math.abs(first.pos().getY() - second.pos().getY()) > LINK_CLIMB) {
            return false;
        }

        var x = Math.abs(first.pos().getX() - second.pos().getX());
        var z = Math.abs(first.pos().getZ() - second.pos().getZ());
        var reach = Math.max(first.reach(), second.reach());
        return reach == 0
            ? Math.max(x, z) <= 1
            : x * x + z * z <= (reach + 1) * (reach + 1);
    }

    private static int nearestIndex(List<Node> nodes, BlockPos pos) {
        var best = -1;
        var bestScore = Double.MAX_VALUE;

        for (var i = 0; i < nodes.size(); i++) {
            var node = nodes.get(i).pos();
            var x = (double) node.getX() - pos.getX();
            var y = (double) node.getY() - pos.getY();
            var z = (double) node.getZ() - pos.getZ();
            var score = x * x + z * z + y * y * 3.0D;

            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }

        return best;
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        var list = new ListTag();

        for (var section : sections) {
            list.add(section.save());
        }

        tag.put("Sections", list);
        tag.putBoolean("BrainHome", brainHome);
        return tag;
    }

    public void load(CompoundTag tag) {
        sections.clear();
        builders.clear();
        upkeep = null;
        brainHome = tag.getBoolean("BrainHome");
        var list = tag.getList("Sections", Tag.TAG_COMPOUND);

        for (var i = 0; i < list.size(); i++) {
            var section = HiveSection.load(list.getCompound(i));

            if (section != null) {
                sections.add(section);
            }
        }
    }
}
