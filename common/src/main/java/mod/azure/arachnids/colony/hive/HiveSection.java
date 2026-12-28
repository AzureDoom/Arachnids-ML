package mod.azure.arachnids.colony.hive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class HiveSection {

    public enum Kind {

        DESCENT(3, 7),
        BRAIN_CHAMBER(9, 8),
        TUNNEL(2, 4),
        BREACH(2, 4),
        WARREN(6, 5),
        LARDER(5, 5),
        MOUND(9, 3);

        private final int radius;

        private final int height;

        Kind(int radius, int height) {
            this.radius = radius;
            this.height = height;
        }

        public int radius() {
            return radius;
        }

        public int height() {
            return height;
        }

        public boolean isHollow() {
            return this == BRAIN_CHAMBER || this == WARREN || this == LARDER;
        }

        public boolean isPassage() {
            return this == DESCENT || this == TUNNEL || this == BREACH;
        }
    }

    private static final int DEBRIS_TRAIL = 7;

    private static final int MOUND_INNER_RADIUS = 4;

    private static final int MOUND_FOOTING = 2;

    private static final double MOUND_GAP = 0.8D;

    private final Kind kind;

    private final List<BlockPos> path;

    private final boolean patch;

    private int stage;

    public HiveSection(Kind kind, List<BlockPos> path) {
        this(kind, path, 0, false);
    }

    private HiveSection(Kind kind, List<BlockPos> path, int stage, boolean patch) {
        this.kind = kind;
        this.path = List.copyOf(path);
        this.stage = stage;
        this.patch = patch;
    }

    public static HiveSection patch(Kind kind, BlockPos node) {
        return new HiveSection(kind, List.of(node), 0, true);
    }

    public Kind kind() {
        return kind;
    }

    public List<BlockPos> path() {
        return path;
    }

    public BlockPos start() {
        return path.getFirst();
    }

    public BlockPos end() {
        return path.getLast();
    }

    public int stage() {
        return stage;
    }

    public void advance() {
        stage++;
    }

    public boolean isPatch() {
        return patch;
    }

    public boolean isFinished() {
        return stage >= stageCount();
    }

    public boolean isFurnishing() {
        return !patch && kind.isHollow() && stage == stageCount() - 1;
    }

    private int stageCount() {
        if (kind == Kind.MOUND) {
            return kind.height() + MOUND_FOOTING;
        }

        if (kind.isHollow()) {
            return patch ? carvingStages() : carvingStages() + kind.height() + 4;
        }

        return path.size();
    }

    private int carvingStages() {
        return kind.radius() + 2;
    }

    public BlockPos workFront() {
        return kind.isPassage() ? path.get(Math.min(stage, path.size() - 1)) : start();
    }

    public List<BlockPos> openPath() {
        if (kind == Kind.MOUND) {
            return List.of();
        }

        if (isFinished()) {
            return path;
        }

        return kind.isHollow()
            ? stage > 2 ? path : List.of()
            : path.subList(0, Math.min(stage, path.size()));
    }

    public boolean isInterior(BlockPos pos) {
        if (kind == Kind.MOUND) {
            return false;
        }

        if (kind.isHollow()) {
            return isInsideHollow(
                pos.getX() - start().getX(),
                pos.getY() - start().getY(),
                pos.getZ() - start().getZ()
            );
        }

        for (var node : path) {
            if (isInsidePassage(pos.getX() - node.getX(), pos.getY() - node.getY(), pos.getZ() - node.getZ())) {
                return true;
            }
        }

        return false;
    }

    public List<BlockPos> shoringCells() {
        if (kind.isPassage()) {
            return passageCells(workFront(), false);
        }

        return kind.isHollow() && stage < carvingStages()
            ? hollowCells(
                (x, y, z) -> (ring(x, z) == stage || ring(x, z) == stage + 1) && isHollowLining(x, y, z)
            )
            : List.of();
    }

    public List<BlockPos> interiorCells() {
        if (kind.isPassage()) {
            var cells = new LinkedHashSet<BlockPos>();
            var current = Math.min(stage, path.size() - 1);

            for (var index = current; index >= Math.max(0, current - DEBRIS_TRAIL); index--) {
                cells.addAll(passageCells(path.get(index), true));
            }

            return List.copyOf(cells);
        }

        return kind.isHollow() && stage < carvingStages()
            ? hollowCells((x, y, z) -> ring(x, z) == stage && isInsideHollow(x, y, z))
            : List.of();
    }

    public List<BlockPos> liningCells() {
        if (patch) {
            return List.of();
        }

        if (kind.isPassage()) {
            return passageCells(workFront(), false);
        }

        return kind.isHollow()
            ? hollowCells((x, y, z) -> y == stage - carvingStages() - 1 && isHollowLining(x, y, z))
            : List.of();
    }

    public List<BlockPos> outerFloorCells() {
        return hollowCells((x, y, z) -> y == 0 && isInsideHollow(x, 0, z) && ring(x, z) >= kind.radius() - 1);
    }

    public List<BlockPos> ceilingCells() {
        return hollowCells((x, y, z) -> y > 1 && isInsideHollow(x, y, z) && !isInsideHollow(x, y + 1, z));
    }

    public List<BlockPos> moundCells() {
        var cells = new ArrayList<BlockPos>();

        if (kind != Kind.MOUND) {
            return cells;
        }

        var layer = stage - MOUND_FOOTING;
        var outX = end().getX() - start().getX();
        var outZ = end().getZ() - start().getZ();
        var outLength = Math.max(1.0D, Math.sqrt(outX * outX + outZ * outZ));

        for (var x = -kind.radius(); x <= kind.radius(); x++) {
            for (var z = -kind.radius(); z <= kind.radius(); z++) {
                var distance = Math.sqrt(x * x + z * z);

                if (distance < MOUND_INNER_RADIUS || distance > kind.radius()) {
                    continue;
                }

                if ((x * outX + z * outZ) / (distance * outLength) > MOUND_GAP) {
                    continue;
                }

                var pos = start().offset(x, layer, z);
                var crest = kind.height() + 0.4D - Math.abs(distance - MOUND_INNER_RADIUS - 1.5D) * 0.9D;

                if (layer < crest + roughness(pos.getX(), pos.getZ()) * 1.4D - 0.7D) {
                    cells.add(pos);
                }
            }
        }

        return cells;
    }

    private static double roughness(int x, int z) {
        var hash = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        hash ^= hash >>> 29;
        hash *= 0xBF58476D1CE4E5B9L;
        return (hash >>> 40 & 0xFFFF) / 65535.0D;
    }

    private static int ring(int x, int z) {
        return (int) Math.sqrt(x * x + z * z);
    }

    @FunctionalInterface
    private interface CellFilter {

        boolean accepts(int x, int y, int z);
    }

    private List<BlockPos> hollowCells(CellFilter filter) {
        var cells = new ArrayList<BlockPos>();
        var reach = kind.radius() + 1;

        for (var y = -1; y <= kind.height() + 1; y++) {
            for (var x = -reach; x <= reach; x++) {
                for (var z = -reach; z <= reach; z++) {
                    if (filter.accepts(x, y, z)) {
                        cells.add(start().offset(x, y, z));
                    }
                }
            }
        }

        return cells;
    }

    private List<BlockPos> passageCells(BlockPos node, boolean interior) {
        var cells = new ArrayList<BlockPos>();
        var reach = kind.radius() + 1;

        for (var y = -1; y <= kind.height(); y++) {
            for (var x = -reach; x <= reach; x++) {
                for (var z = -reach; z <= reach; z++) {
                    var inside = isInsidePassage(x, y, z);

                    if (interior ? inside : !inside && touchesPassage(x, y, z)) {
                        cells.add(node.offset(x, y, z));
                    }
                }
            }
        }

        return cells;
    }

    private boolean isInsideHollow(int x, int y, int z) {
        if (y < 0) {
            return false;
        }

        var radius = kind.radius() + 0.3D;
        var height = (double) kind.height();
        return (x * x + z * z) / (radius * radius) + y * y / (height * height) < 1.0D;
    }

    private boolean isHollowLining(int x, int y, int z) {
        if (isInsideHollow(x, y, z)) {
            return false;
        }

        for (var direction : Direction.values()) {
            if (isInsideHollow(x + direction.getStepX(), y + direction.getStepY(), z + direction.getStepZ())) {
                return true;
            }
        }

        return false;
    }

    private boolean isInsidePassage(int x, int y, int z) {
        if (y < 0 || y >= kind.height()) {
            return false;
        }

        var radius = kind.radius() + (y == kind.height() - 1 ? -0.6D : 0.4D);
        return x * x + z * z <= radius * radius;
    }

    private boolean touchesPassage(int x, int y, int z) {
        for (var direction : Direction.values()) {
            if (isInsidePassage(x + direction.getStepX(), y + direction.getStepY(), z + direction.getStepZ())) {
                return true;
            }
        }

        return false;
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putString("Kind", kind.name());
        tag.putInt("Stage", stage);
        tag.putLongArray("Path", path.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    public static @Nullable HiveSection load(CompoundTag tag) {
        var name = tag.getString("Kind");
        var path = new ArrayList<BlockPos>();

        for (var node : tag.getLongArray("Path")) {
            path.add(BlockPos.of(node));
        }

        for (var kind : Kind.values()) {
            if (kind.name().equals(name) && !path.isEmpty()) {
                return new HiveSection(kind, path, Math.max(0, tag.getInt("Stage")), false);
            }
        }

        return null;
    }
}
