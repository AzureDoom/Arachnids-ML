package mod.azure.arachnids.ai.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import mod.azure.arachnids.mob.brainbug.BrainBug;
import mod.azure.arachnids.mob.chariotbug.ChariotBug;

public final class BrainBugCarrySystem {

    private static final BrainBugCarrySystem INSTANCE = new BrainBugCarrySystem();

    public static BrainBugCarrySystem get() {
        return INSTANCE;
    }

    public static final int MAX_CARRIERS = 4;

    private static final double MAX_SPEED = 0.22D;

    private static final double SPEED_PER_CARRIER = MAX_SPEED;

    private final Map<UUID, Set<UUID>> carriersByBrain = new HashMap<>();

    private final Map<UUID, UUID> brainByCarrier = new HashMap<>();

    private final Map<UUID, Vec3> pendingPush = new HashMap<>();

    private static final long UNDER_ATTACK_TICKS = 100L;

    private final Map<UUID, Long> underAttackUntil = new HashMap<>();

    private static final double MAX_FLEE_DISTANCE = 30.0D;

    private static final double MAX_FLEE_DISTANCE_SQ = MAX_FLEE_DISTANCE * MAX_FLEE_DISTANCE;

    private final Map<UUID, Vec3> threatOriginByBrain = new HashMap<>();

    private final Set<UUID> wantsCarriers = new HashSet<>();

    private static final int MIN_CARRIERS_TO_MOVE = 3;

    private static final int MIN_CARRIERS_TO_RELOCATE = 2;

    private static final double RELOCATION_SPEED = 0.13D;

    private static final double WAYPOINT_RANGE_SQR = 2.25D;

    private static final double FINAL_RANGE_SQR = 0.09D;

    private static final int SHORT_HANDED_TICKS = 200;

    private static final int UNAIDED_TICKS = 400;

    private static final int STALL_TICKS = 30;

    private static final double STALL_PROGRESS_SQR = 0.6D;

    private static final double GLIDE_CLIMB = 0.2D;

    private final Map<UUID, Relocation> relocations = new HashMap<>();

    private static final class Relocation {

        private final Deque<BlockPos> route;

        private Vec3 anchor;

        private int waitTicks;

        private int stillTicks;

        private boolean gliding;

        private Relocation(List<BlockPos> route, Vec3 anchor) {
            this.route = new ArrayDeque<>(route);
            this.anchor = anchor;
        }
    }

    private BrainBugCarrySystem() {}

    public void beginRelocation(BrainBug brain, List<BlockPos> route) {
        if (!route.isEmpty()) {
            relocations.put(brain.getUUID(), new Relocation(route, brain.position()));
        }
    }

    public void endRelocation(BrainBug brain) {
        var relocation = relocations.remove(brain.getUUID());

        if (relocation != null && relocation.gliding) {
            land(brain);
        }
    }

    public boolean isRelocating(BrainBug brain) {
        return relocations.containsKey(brain.getUUID());
    }

    public boolean needsCarriers(BrainBug brain) {
        return isUnderAttack(brain) || isRelocating(brain);
    }

    public @Nullable Vec3 relocationDirection(BrainBug brain) {
        var relocation = relocations.get(brain.getUUID());

        if (relocation == null || relocation.route.isEmpty()) {
            return null;
        }

        var offset = horizontalOffset(brain, relocation.route.peek());
        return offset.lengthSqr() < 1.0E-4D ? null : offset.normalize();
    }

    public void tickRelocation(BrainBug brain) {
        var relocation = relocations.get(brain.getUUID());

        if (relocation == null || !brain.isAlive()) {
            return;
        }

        if (isUnderAttack(brain)) {
            if (relocation.gliding && !brain.level().noCollision(brain)) {
                followRoute(brain, relocation);
                return;
            }

            endRelocation(brain);
            return;
        }

        if (carrierCount(brain) >= MIN_CARRIERS_TO_RELOCATE) {
            relocation.waitTicks = 0;
        } else {
            relocation.waitTicks++;
        }

        if (relocation.gliding || canMoveCarried(brain)) {
            followRoute(brain, relocation);
        } else {
            relocation.anchor = brain.position();
            relocation.stillTicks = 0;
            brain.setDeltaMovement(0.0D, brain.getDeltaMovement().y, 0.0D);
        }
    }

    private void followRoute(BrainBug brain, Relocation relocation) {
        var route = relocation.route;

        while (route.size() > 1 && horizontalOffset(brain, route.peek()).lengthSqr() <= WAYPOINT_RANGE_SQR) {
            route.poll();
        }

        var offset = horizontalOffset(brain, route.peek());

        if (route.size() == 1 && offset.lengthSqr() <= FINAL_RANGE_SQR) {
            endRelocation(brain);
            return;
        }

        var step = offset.normalize().scale(Math.min(RELOCATION_SPEED, offset.length()));
        turnTowards(brain, offset);

        if (relocation.gliding) {
            var climb = Mth.clamp(route.peek().getY() - brain.getY(), -GLIDE_CLIMB, GLIDE_CLIMB);
            brain.setDeltaMovement(step.x, climb, step.z);
            brain.hasImpulse = true;
            brain.fallDistance = 0.0F;
            return;
        }

        brain.setDeltaMovement(step.x, brain.getDeltaMovement().y, step.z);
        brain.hasImpulse = true;

        if (brain.position().distanceToSqr(relocation.anchor) > STALL_PROGRESS_SQR) {
            relocation.anchor = brain.position();
            relocation.stillTicks = 0;
        } else if (++relocation.stillTicks > STALL_TICKS) {
            relocation.gliding = true;
            brain.noPhysics = true;
        }
    }

    private static void land(BrainBug brain) {
        brain.noPhysics = false;
        brain.setDeltaMovement(Vec3.ZERO);
        var floor = Math.ceil(brain.getY() - 0.05D);

        for (var lift = 0; lift <= 3 && !brain.level().noCollision(brain); lift++) {
            brain.setPos(brain.getX(), floor + lift, brain.getZ());
        }
    }

    private static Vec3 horizontalOffset(BrainBug brain, BlockPos node) {
        return new Vec3(node.getX() + 0.5D - brain.getX(), 0.0D, node.getZ() + 0.5D - brain.getZ());
    }

    private static void turnTowards(BrainBug brain, Vec3 offset) {
        var wanted = (float) (Mth.atan2(offset.z, offset.x) * Mth.RAD_TO_DEG) - 90.0F;
        var yaw = Mth.approachDegrees(brain.getYRot(), wanted, 4.0F);
        brain.setYRot(yaw);
        brain.yBodyRot = yaw;
        brain.yHeadRot = yaw;
    }

    public boolean tryRegister(BrainBug brain, ChariotBug carrier) {
        if (!brain.isAlive())
            return false;

        var brainId = brain.getUUID();
        var carrierId = carrier.getUUID();

        var carriers = carriersByBrain.computeIfAbsent(brainId, k -> new LinkedHashSet<>());
        if (carriers.size() >= MAX_CARRIERS)
            return false;

        carriers.add(carrierId);
        brainByCarrier.put(carrierId, brainId);
        return true;
    }

    public void unregister(ChariotBug carrier) {
        var carrierId = carrier.getUUID();
        var brainId = brainByCarrier.remove(carrierId);
        if (brainId == null)
            return;

        var carriers = carriersByBrain.get(brainId);
        if (carriers != null) {
            carriers.remove(carrierId);
            if (carriers.isEmpty()) {
                carriersByBrain.remove(brainId);
            }
        }

        pendingPush.remove(brainId);
    }

    public void pushCarried(ChariotBug carrier, Vec3 direction) {
        var brainId = brainByCarrier.get(carrier.getUUID());
        if (brainId == null)
            return;

        var contribution = direction.normalize().scale(SPEED_PER_CARRIER);
        pendingPush.merge(brainId, contribution, Vec3::add);
    }

    public void applyPushes(BrainBug brain) {
        var brainId = brain.getUUID();

        if (!isUnderAttack(brain) && isRelocating(brain)) {
            pendingPush.remove(brainId);
            return;
        }

        if (!canMoveCarried(brain)) {
            pendingPush.remove(brainId);
            brain.setDeltaMovement(0.0D, brain.getDeltaMovement().y, 0.0D);
            return;
        }

        var push = pendingPush.remove(brainId);
        if (push == null)
            return;

        var horizontal = Math.sqrt(push.x * push.x + push.z * push.z);
        if (horizontal > MAX_SPEED) {
            var scale = MAX_SPEED / horizontal;
            push = new Vec3(push.x * scale, 0.0D, push.z * scale);
        }

        brain.setDeltaMovement(push.x, brain.getDeltaMovement().y, push.z);
        brain.hasImpulse = true;
    }

    public boolean isCarried(BrainBug brain) {
        var carriers = carriersByBrain.get(brain.getUUID());
        return carriers != null && !carriers.isEmpty();
    }

    public boolean canMoveCarried(BrainBug brain) {
        if (isUnderAttack(brain)) {
            return !hasFledFarEnough(brain) && carrierCount(brain) >= MIN_CARRIERS_TO_MOVE;
        }

        var relocation = relocations.get(brain.getUUID());

        if (relocation == null) {
            return false;
        }

        var carriers = carrierCount(brain);
        return carriers >= MIN_CARRIERS_TO_RELOCATE
            || carriers > 0 && relocation.waitTicks > SHORT_HANDED_TICKS
            || relocation.waitTicks > UNAIDED_TICKS;
    }

    public int carrierCount(BrainBug brain) {
        var carriers = carriersByBrain.get(brain.getUUID());
        return carriers == null ? 0 : carriers.size();
    }

    public boolean hasOpenSlot(BrainBug brain) {
        var carriers = carriersByBrain.get(brain.getUUID());
        return carriers == null || carriers.size() < MAX_CARRIERS;
    }

    public boolean isRegistered(ChariotBug carrier) {
        return brainByCarrier.containsKey(carrier.getUUID());
    }

    public void removeBrain(BrainBug brain) {
        var brainId = brain.getUUID();
        var carriers = carriersByBrain.remove(brainId);
        if (carriers != null) {
            for (var carrierId : carriers) {
                brainByCarrier.remove(carrierId);
            }
        }
        pendingPush.remove(brainId);
        relocations.remove(brainId);
        threatOriginByBrain.remove(brainId);
        underAttackUntil.remove(brainId);
        wantsCarriers.remove(brainId);
    }

    public void signalUnderAttack(BrainBug brain, Vec3 threatOrigin) {
        var brainId = brain.getUUID();

        underAttackUntil.put(brainId, brain.level().getGameTime() + UNDER_ATTACK_TICKS);

        threatOriginByBrain.putIfAbsent(brainId, threatOrigin);
    }

    public boolean hasFledFarEnough(BrainBug brain) {
        var origin = threatOriginByBrain.get(brain.getUUID());
        if (origin == null)
            return false;

        var dx = brain.getX() - origin.x;
        var dz = brain.getZ() - origin.z;
        return (dx * dx + dz * dz) >= MAX_FLEE_DISTANCE_SQ;
    }

    public void clearAttackSignal(BrainBug brain) {
        var brainId = brain.getUUID();
        underAttackUntil.remove(brainId);
        threatOriginByBrain.remove(brainId);
        pendingPush.remove(brainId);
        wantsCarriers.remove(brainId);
    }

    public Vec3 getThreatOrigin(BrainBug brain) {
        return threatOriginByBrain.get(brain.getUUID());
    }

    public boolean isUnderAttack(BrainBug brain) {
        var brainId = brain.getUUID();

        if (hasFledFarEnough(brain)) {
            clearAttackSignal(brain);
            brain.setDeltaMovement(0.0D, brain.getDeltaMovement().y, 0.0D);
            return false;
        }

        var until = underAttackUntil.get(brainId);
        if (until == null)
            return false;

        if (brain.level().getGameTime() > until) {
            underAttackUntil.remove(brainId);
            threatOriginByBrain.remove(brainId);
            return false;
        }

        return true;
    }

    public void signalWantsCarriers(BrainBug brain) {
        wantsCarriers.add(brain.getUUID());
    }

    public void clearWantsCarriers(BrainBug brain) {
        wantsCarriers.remove(brain.getUUID());
    }

    public boolean wantsCarriersExist() {
        return !wantsCarriers.isEmpty();
    }
}
