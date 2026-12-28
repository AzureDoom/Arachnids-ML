package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import mod.azure.arachnids.colony.ColonyBlockStore;
import mod.azure.arachnids.util.ModTags;

public final class HiveBuilder {

    private enum Task {
        SHORE,
        CARVE,
        LINE,
        FURNISH,
        PILE
    }

    private record Cell(
        BlockPos pos,
        Task task,
        @Nullable BlockState decoration
    ) {

        Cell(BlockPos pos, Task task) {
            this(pos, task, null);
        }
    }

    private static final int MAX_ATTEMPTS = 8;

    private static final int MAX_REFUSALS = 3;

    private static final int MAX_CARVE_ATTEMPTS = 64;

    private static final double GIVE_UP_PENALTY = 5.0D;

    private static final float PASSAGE_COVERAGE = 0.5F;

    private static final float HOLLOW_COVERAGE = 0.85F;

    private static final int PASSAGE_GLOW_SPACING = 9;

    private static final double SWING_SPREAD_SQR = 2.6D * 2.6D;

    private static final double CROWD_RADIUS_SQR = 9.0D;

    private static final double CROWD_PENALTY = 4.0D;

    private static final double BURIED_PENALTY = 1000.0D;

    private static final double TOP_DOWN_WEIGHT = 1.4D;

    private final HiveSection section;

    private final List<Cell> cells = new ArrayList<>();

    private final Map<BlockPos, Integer> attempts = new HashMap<>();

    private final Map<BlockPos, Integer> refusals = new HashMap<>();

    private final Map<UUID, BlockPos> reserved = new HashMap<>();

    private int preparedStage = -1;

    private long lastProgress = -1L;

    public HiveBuilder(HiveSection section) {
        this.section = section;
    }

    public HiveSection section() {
        return section;
    }

    public boolean isStalled(long gameTime, long limit) {
        if (lastProgress < 0L) {
            lastProgress = gameTime;
        }

        return gameTime - lastProgress > limit;
    }

    public @Nullable BlockPos findTarget(
        ServerLevel level,
        ColonyHive hive,
        @Nullable UUID worker,
        BlockPos standing
    ) {
        while (!section.isFinished()) {
            if (preparedStage != section.stage()) {
                preparedStage = section.stage();
                prepareStage(hive);
            }

            var open = openCells(level);

            if (open.isEmpty()) {
                section.advance();

                if (worker != null) {
                    lastProgress = level.getGameTime();
                }

                continue;
            }

            var target = pickBest(level, open, worker, standing);

            if (worker != null) {
                reserved.put(worker, target);
            }

            return target;
        }

        return null;
    }

    public void release(UUID worker) {
        reserved.remove(worker);
    }

    public void giveUpOn(BlockPos target) {
        refusals.merge(target, 1, Integer::sum);
    }

    public BlockPos standFor(BlockPos target) {
        var kind = section.kind();

        if (kind.isPassage()) {
            return section.path().get(Math.max(0, Math.min(section.stage(), section.path().size()) - 2));
        }

        if (kind == HiveSection.Kind.MOUND) {
            return target;
        }

        var center = section.start();
        var x = (double) target.getX() - center.getX();
        var z = (double) target.getZ() - center.getZ();
        var distance = Math.sqrt(x * x + z * z);
        var reach = Math.max(0.0D, Math.min(distance, section.stage()) - 3.0D);

        return distance < 0.5D
            ? center
            : center.offset((int) Math.round(x / distance * reach), 0, (int) Math.round(z / distance * reach));
    }

    public int work(
        ServerLevel level,
        ColonyBlockStore store,
        @Nullable UUID worker,
        BlockPos target,
        int limit
    ) {
        var open = openCells(level);
        var aimed = open.stream().filter(cell -> cell.pos().equals(target)).findFirst().orElse(null);

        if (aimed == null) {
            return 0;
        }

        open.removeIf(cell -> cell.task() != aimed.task() || cell.pos().distSqr(target) > SWING_SPREAD_SQR);
        open.sort(
            Comparator.comparingDouble(
                cell -> cell.pos().distSqr(target) - (cell.pos().getY() - target.getY()) * TOP_DOWN_WEIGHT
            )
        );
        var changed = 0;

        for (var cell : open) {
            if (changed >= limit) {
                break;
            }

            if (cell.task() == Task.CARVE && !cell.equals(aimed) && !isExposed(level, cell.pos())) {
                continue;
            }

            attempts.merge(cell.pos(), 1, Integer::sum);

            if (apply(level, store, cell, changed == 0)) {
                changed++;
            }
        }

        if (changed > 0 && worker != null) {
            lastProgress = level.getGameTime();
        }

        return changed;
    }

    private void prepareStage(ColonyHive hive) {
        cells.clear();
        attempts.clear();
        refusals.clear();
        var random = new Random(section.start().asLong() * 31L + section.stage());

        if (section.kind() == HiveSection.Kind.MOUND) {
            for (var pos : section.moundCells()) {
                if (!hive.isPlannedInterior(pos)) {
                    cells.add(new Cell(pos, Task.PILE));
                }
            }

            return;
        }

        for (var pos : section.shoringCells()) {
            if (!hive.isPlannedInterior(pos)) {
                cells.add(new Cell(pos, Task.SHORE));
            }
        }

        for (var pos : section.interiorCells()) {
            cells.add(new Cell(pos, Task.CARVE));
        }

        for (var pos : section.liningCells()) {
            if (!hive.isPlannedInterior(pos)) {
                cells.add(new Cell(pos, Task.LINE));
            }
        }

        if (section.isPatch()) {
            return;
        }

        if (section.isFurnishing()) {
            furnishHollow(hive, random);
        } else if (
            section.kind().isPassage() && section.stage() % PASSAGE_GLOW_SPACING == PASSAGE_GLOW_SPACING - 1
        ) {
            var node = section.path().get(section.stage());
            cells.add(new Cell(node.above(section.kind().height() - 1), Task.FURNISH, HivePalette.glow()));
        }
    }

    private void furnishHollow(ColonyHive hive, Random random) {
        var lichen = 5;
        var bones = 3;
        var skulls = 0;

        if (section.kind() == HiveSection.Kind.BRAIN_CHAMBER) {
            lichen = 16;
            bones = 6;
        } else if (section.kind() == HiveSection.Kind.LARDER) {
            bones = 12;
            skulls = 4;
        }

        var ceiling = new ArrayList<>(section.ceilingCells());
        Collections.shuffle(ceiling, random);

        for (var pos : ceiling.subList(0, Math.min(lichen, ceiling.size()))) {
            cells.add(new Cell(pos, Task.FURNISH, HivePalette.glow()));
        }

        var floor = new ArrayList<>(section.outerFloorCells());
        floor.removeIf(hive::isPassageway);
        Collections.shuffle(floor, random);

        for (var i = 0; i < Math.min(bones + skulls, floor.size()); i++) {
            var block = i < bones ? Blocks.BONE_BLOCK : Blocks.SKELETON_SKULL;
            cells.add(new Cell(floor.get(i), Task.FURNISH, block.defaultBlockState()));
        }
    }

    private List<Cell> openCells(ServerLevel level) {
        var open = new ArrayList<Cell>();
        Task current = null;

        for (var cell : cells) {
            if (current != null && cell.task() != current) {
                break;
            }

            if (needsWork(level, cell)) {
                current = cell.task();
                open.add(cell);
            }
        }

        return open;
    }

    private BlockPos pickBest(
        ServerLevel level,
        List<Cell> open,
        @Nullable UUID worker,
        BlockPos standing
    ) {
        var best = open.getFirst().pos();
        var bestScore = Double.MAX_VALUE;

        for (var cell : open) {
            var pos = cell.pos();
            var score = Math.sqrt(pos.distSqr(standing)) + refusals.getOrDefault(pos, 0) * GIVE_UP_PENALTY;

            if (cell.task() == Task.CARVE) {
                score -= (pos.getY() - section.workFront().getY()) * TOP_DOWN_WEIGHT;

                if (!isExposed(level, pos)) {
                    score += BURIED_PENALTY;
                }
            }

            for (var claim : reserved.entrySet()) {
                if (!claim.getKey().equals(worker) && claim.getValue().distSqr(pos) < CROWD_RADIUS_SQR) {
                    score += CROWD_PENALTY;
                }
            }

            if (score < bestScore) {
                bestScore = score;
                best = pos;
            }
        }

        return best;
    }

    private static boolean isExposed(ServerLevel level, BlockPos pos) {
        for (var direction : Direction.values()) {
            if (HiveTerrain.isOpen(level, pos.relative(direction))) {
                return true;
            }
        }

        return false;
    }

    private boolean needsWork(ServerLevel level, Cell cell) {
        var pos = cell.pos();

        var isCarving = cell.task() == Task.CARVE;

        if (
            !level.isLoaded(pos)
                || attempts.getOrDefault(pos, 0) >= (isCarving ? MAX_CARVE_ATTEMPTS : MAX_ATTEMPTS)
                || !isCarving && refusals.getOrDefault(pos, 0) >= MAX_REFUSALS
        ) {
            return false;
        }

        var state = level.getBlockState(pos);

        return switch (cell.task()) {
            case SHORE -> state.getBlock() instanceof FallingBlock;
            case CARVE -> needsCarving(level, pos, state);
            case LINE -> needsLining(level, pos, state);
            case FURNISH -> state.isAir() && isSupported(level, cell);
            case PILE -> HiveTerrain.isOpen(level, pos) && !HiveTerrain.isOpen(level, pos.below());
        };
    }

    private boolean needsCarving(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }

        if (section.isPatch() && HivePalette.isDecoration(state)) {
            return false;
        }

        return state.canBeReplaced() || HiveTerrain.isDiggable(level, pos);
    }

    private boolean needsLining(ServerLevel level, BlockPos pos, BlockState state) {
        var floor = isFloor(pos);

        if (HiveTerrain.isOpen(level, pos)) {
            return floor || section.kind().isHollow();
        }

        if (!state.getFluidState().isEmpty()) {
            return true;
        }

        if (state.is(floor ? ModTags.HIVE_FLOORS : ModTags.HIVE_WALLS) || !HiveTerrain.isDiggable(level, pos)) {
            return false;
        }

        return HivePalette.chance(pos, 3) < (section.kind().isHollow() ? HOLLOW_COVERAGE : PASSAGE_COVERAGE);
    }

    private static boolean isSupported(ServerLevel level, Cell cell) {
        if (cell.decoration() != null && cell.decoration().is(Blocks.GLOW_LICHEN)) {
            var above = cell.pos().above();
            return level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
        }

        var below = cell.pos().below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    private boolean isFloor(BlockPos pos) {
        return section.isInterior(pos.above()) && !section.isInterior(pos.below());
    }

    private boolean apply(ServerLevel level, ColonyBlockStore store, Cell cell, boolean announce) {
        var pos = cell.pos();
        var state = level.getBlockState(pos);

        if (
            cell.task() == Task.PILE
                && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()
        ) {
            return false;
        }

        if (!HiveTerrain.isOpen(level, pos) && state.getFluidState().isEmpty()) {
            if (announce) {
                level.levelEvent(2001, pos, Block.getId(state));
            }

            store.deposit(state);
        }

        return level.setBlockAndUpdate(pos, switch (cell.task()) {
            case CARVE -> Blocks.CAVE_AIR.defaultBlockState();
            case SHORE -> HivePalette.wall(pos);
            case LINE -> isFloor(pos) ? HivePalette.floor(pos) : HivePalette.wall(pos);
            case FURNISH -> cell.decoration();
            case PILE -> HivePalette.spoil(level, pos, store);
        });
    }
}
