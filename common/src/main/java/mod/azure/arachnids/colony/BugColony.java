package mod.azure.arachnids.colony;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.group.SquadRegistry;
import mod.azure.arachnids.ai.group.TacticalRole;
import mod.azure.arachnids.ai.transport.BrainBugCarrySystem;
import mod.azure.arachnids.colony.hive.ColonyHive;
import mod.azure.arachnids.mob.brainbug.BrainBug;
import mod.azure.arachnids.mob.chariotbug.ChariotBug;
import mod.azure.arachnids.mob.heavy.HeavyArachnid;
import mod.azure.arachnids.mob.hopperbug.HopperBug;
import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.mob.tankerbug.TankerBug;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;
import mod.azure.arachnids.mob.worker.WorkerBug;

public final class BugColony {

    public static final int MAX_WORKERS = 6;

    public static final int MAX_WARRIORS = 10;

    public static final int MAX_HOPPERS = 4;

    public static final int MAX_CHARIOTS = 4;

    private static final int TICK_STEP = 20;

    private static final int RELOCATION_TIMEOUT_TICKS = 2400;

    private long colonyTicks = 0;

    private final BrainBug brain;

    private ColonyBounds bounds;

    private final ThreatEvaluator threatEval = new ThreatEvaluator();

    private final VirtualPopulation virtualPop = new VirtualPopulation();

    private final ColonyRegen regen = new ColonyRegen();

    private final ColonySpawner spawner = new ColonySpawner();

    private final ColonyBlockStore blockStore = new ColonyBlockStore();

    private final ColonyHive hive = new ColonyHive();

    private int relocationTicks = 0;

    private ColonyState state = ColonyState.PEACEFUL;

    private boolean disbandPending = false;

    private boolean initialSpawnDone = false;

    private final Set<UUID> activeWorkers = new LinkedHashSet<>();

    private final Set<UUID> activeWarriors = new LinkedHashSet<>();

    private final Set<UUID> activeHoppers = new LinkedHashSet<>();

    private final Set<UUID> activeChariots = new LinkedHashSet<>();

    private final Set<UUID> activeTankers = new LinkedHashSet<>();

    private final Set<UUID> activePlasmas = new LinkedHashSet<>();

    private final Set<UUID> activeScorpions = new LinkedHashSet<>();

    private LivingEntity warriorDirective = null;

    private final Random rng = new Random();

    private final ServerBossEvent bossBar = new ServerBossEvent(
        Component.literal("Bug Colony"),
        BossEvent.BossBarColor.GREEN,
        BossEvent.BossBarOverlay.NOTCHED_10
    );

    BugColony(BrainBug brain) {
        this.brain = brain;
        this.bounds = new ColonyBounds(brain.blockPosition());

        virtualPop.setVirtualChariots(0);
        virtualPop.setVirtualWorkers(0);
        virtualPop.setVirtualWarriors(0);
        virtualPop.setVirtualHoppers(0);
    }

    void initialSpawn(ServerLevel level) {
        if (initialSpawnDone)
            return;
        initialSpawnDone = true;
        doInitialSpawn(level);
        tickBossBar(level);
    }

    private void doInitialSpawn(ServerLevel level) {
        for (var i = 0; i < MAX_CHARIOTS && !isAtActiveCap(); i++) {
            var c = spawner.trySpawnChariot(level, this, rng);
            if (c != null)
                registerChariot(c);
            else
                virtualPop.regenChariot(1);
        }
        for (var i = 0; i < MAX_WORKERS && !isAtActiveCap(); i++) {
            var w = spawner.trySpawnWorker(level, this, rng);
            if (w != null)
                registerWorker(w);
            else
                virtualPop.regenWorker(1);
        }
        for (var i = 0; i < MAX_WARRIORS && !isAtActiveCap(); i++) {
            var wa = spawner.trySpawnWarrior(level, this, rng);
            if (wa != null)
                registerWarrior(wa);
            else
                virtualPop.regenWarrior(1);
        }
        if (hasSurfaceAccess()) {
            for (var i = 0; i < MAX_HOPPERS && !isAtActiveCap(); i++) {
                var h = spawner.trySpawnHopper(level, this, rng);
                if (h != null)
                    registerHopper(h);
                else
                    virtualPop.regenHopper(1);
            }
        }

        var colonyConfig = CommonMod.getConfig().colonyConfigs;

        for (var i = 0; i < Math.min(colonyConfig.colonyInitialTankers, maxTankers()); i++) {
            var t = spawner.trySpawnTanker(level, this, rng);
            if (t != null)
                registerTanker(t);
            else
                virtualPop.regenTanker(1);
        }
        for (var i = 0; i < Math.min(colonyConfig.colonyInitialPlasmaBugs, maxPlasmas()); i++) {
            var p = spawner.trySpawnPlasma(level, this, rng);
            if (p != null)
                registerPlasma(p);
            else
                virtualPop.regenPlasma(1);
        }
        for (var i = 0; i < Math.min(colonyConfig.colonyInitialScorpions, maxScorpions()); i++) {
            var sc = spawner.trySpawnScorpion(level, this, rng);
            if (sc != null)
                registerScorpion(sc);
            else
                virtualPop.regenScorpion(1);
        }
        updateBossBar();
    }

    private static int maxTankers() {
        return CommonMod.getConfig().colonyConfigs.colonyMaxTankers;
    }

    private static int maxPlasmas() {
        return CommonMod.getConfig().colonyConfigs.colonyMaxPlasmaBugs;
    }

    private static int maxScorpions() {
        return CommonMod.getConfig().colonyConfigs.colonyMaxScorpions;
    }

    private static int maxMembers() {
        return MAX_WORKERS + MAX_WARRIORS + MAX_CHARIOTS + MAX_HOPPERS + maxTankers() + maxPlasmas() + maxScorpions();
    }

    public void tick(ServerLevel level) {
        if (disbandPending)
            return;
        if (!brain.isAlive()) {
            disband();
            return;
        }

        if (!initialSpawnDone) {
            initialSpawn(level);
        }

        bounds.updateCentre(brain.blockPosition());
        bounds.updateSurface(
            level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, brain.getBlockX(), brain.getBlockZ())
        );

        colonyTicks++;

        threatEval.tick(level, bounds.territoryAABB());
        var newState = threatEval.evaluateState();
        if (!isBrainProtected())
            newState = ColonyState.PANIC;
        state = newState;

        if (colonyTicks % 4 == 0) {
            updateWarriorDirectives(level);
        }

        tickRegen(level);

        hive.tick(level, brain.blockPosition(), activeWorkers.size(), blockStore);
        tickRelocation();

        if (colonyTicks % 3 == 0) {
            despawnFarMembers(level);
        }

        pruneDeadMembers(level);
        tickBossBar(level);
    }

    private void tickRelocation() {
        var carrySystem = BrainBugCarrySystem.get();

        if (!hive.isChamberReady()) {
            return;
        }

        if (carrySystem.isUnderAttack(brain)) {
            return;
        }

        if (carrySystem.isRelocating(brain)) {
            relocationTicks += TICK_STEP;

            if (relocationTicks > RELOCATION_TIMEOUT_TICKS) {
                settleBrain();
            }

            return;
        }

        relocationTicks = 0;

        if (hive.isAtHome(brain.blockPosition())) {
            hive.setBrainHome();
            return;
        }

        carrySystem.beginRelocation(brain, hive.routeToThrone(brain.blockPosition()));
    }

    private void settleBrain() {
        var throne = hive.getThrone();
        relocationTicks = 0;
        BrainBugCarrySystem.get().endRelocation(brain);

        if (throne != null) {
            brain.moveTo(
                throne.getX() + 0.5D,
                throne.getY(),
                throne.getZ() + 0.5D,
                brain.getYRot(),
                brain.getXRot()
            );
        }
    }

    public void registerWorker(WorkerBug bug) {
        activeWorkers.add(bug.getUUID());
    }

    public void registerWarrior(WarriorBug bug) {
        activeWarriors.add(bug.getUUID());
    }

    public void registerHopper(HopperBug bug) {
        activeHoppers.add(bug.getUUID());
    }

    public void registerChariot(ChariotBug bug) {
        activeChariots.add(bug.getUUID());
    }

    public void registerTanker(TankerBug bug) {
        activeTankers.add(bug.getUUID());
    }

    public void registerPlasma(PlasmaBug bug) {
        activePlasmas.add(bug.getUUID());
    }

    public void registerScorpion(ScorpionBug bug) {
        activeScorpions.add(bug.getUUID());
    }

    public boolean isMember(Mob mob) {
        var id = mob.getUUID();
        return activeWorkers.contains(id) || activeWarriors.contains(id)
            || activeHoppers.contains(id) || activeChariots.contains(id)
            || activeTankers.contains(id) || activePlasmas.contains(id) || activeScorpions.contains(id);
    }

    public void onMemberHurt(DamageSource source, float amount) {
        threatEval.onMemberHurt(source, amount);
    }

    public void onMemberDeath(Mob member) {
        var id = member.getUUID();
        if (activeChariots.remove(id))
            virtualPop.killVirtualChariots();
        else if (activeWorkers.remove(id))
            virtualPop.killVirtualWorker();
        else if (activeWarriors.remove(id))
            virtualPop.killVirtualWarrior();
        else if (activeHoppers.remove(id))
            virtualPop.killVirtualHopper();
        else {
            activeTankers.remove(id);
            activePlasmas.remove(id);
            activeScorpions.remove(id);
        }
    }

    public void onExplosion() {
        threatEval.onExplosion();
    }

    public void disband() {
        disbandPending = true;
        state = ColonyState.DISBANDED;
        bossBar.removeAllPlayers();
        bossBar.setVisible(false);
    }

    public ColonyState getState() {
        return state;
    }

    public BrainBug getBrain() {
        return brain;
    }

    public ColonyBounds getBounds() {
        return bounds;
    }

    public boolean isDisbanded() {
        return disbandPending;
    }

    public LivingEntity getWarriorDirective() {
        return warriorDirective;
    }

    public ColonyHive getHive() {
        return hive;
    }

    public ColonyBlockStore getBlockStore() {
        return blockStore;
    }

    public int activeWorkerCount() {
        return activeWorkers.size();
    }

    public int activeWarriorCount() {
        return activeWarriors.size();
    }

    public int activeHopperCount() {
        return activeHoppers.size();
    }

    public int activeChariotCount() {
        return activeChariots.size();
    }

    public int activeTankerCount() {
        return activeTankers.size();
    }

    public int activePlasmaCount() {
        return activePlasmas.size();
    }

    public int activeScorpionCount() {
        return activeScorpions.size();
    }

    public boolean hasLivingWorkers() {
        return !activeWorkers.isEmpty() || virtualPop.getVirtualWorkers() > 0;
    }

    public boolean isAtActiveCap() {
        int current = activeWorkers.size() + activeWarriors.size()
            + activeChariots.size() + activeHoppers.size()
            + activeTankers.size() + activePlasmas.size() + activeScorpions.size();
        return current >= maxMembers();
    }

    public BlockPos patrolCentre() {
        return bounds.centre();
    }

    private void updateWarriorDirectives(ServerLevel level) {
        var highest = threatEval.highestThreat();
        if (state == ColonyState.PEACEFUL || highest == null) {
            warriorDirective = null;
            return;
        }

        warriorDirective = highest;

        for (var wid : activeWarriors) {
            var entity = level.getEntity(wid);
            if (entity instanceof WarriorBug warrior) {
                var board = SquadRegistry.get().getOrJoinSquad(warrior);
                if (board != null && highest.isAlive()) {
                    board.targetPriority.remove(highest);
                    board.targetPriority.addFirst(highest);
                    board.roleTargets.put(TacticalRole.FRONTLINE, highest);
                    board.roleTargets.put(TacticalRole.FLANKER, highest);
                    board.roleTargets.put(TacticalRole.SUPPORT, highest);
                }
            }
        }

        directHeavies(level, activeTankers, highest);
        directHeavies(level, activePlasmas, highest);
        directHeavies(level, activeScorpions, highest);
    }

    private static void directHeavies(ServerLevel level, Set<UUID> members, LivingEntity threat) {
        for (var id : members) {
            if (level.getEntity(id) instanceof HeavyArachnid heavy) {
                heavy.receiveColonyDirective(threat);
            }
        }
    }

    private void tickRegen(ServerLevel level) {
        var workersDead = !hasLivingWorkers();
        var brainSafe = (state != ColonyState.PANIC);

        var result = regen.tick(state, workersDead, brainSafe);
        if (result.isEmpty())
            return;

        var aboveGround = hasSurfaceAccess();
        var playerNearby = isPlayerNear(level);

        var wantChariots = (MAX_CHARIOTS - activeChariots.size()) - virtualPop.getVirtualChariots();
        for (var i = 0; i < result.chariots() && wantChariots > 0 && !isAtActiveCap(); i++, wantChariots--) {
            if (playerNearby) {
                var w = spawner.trySpawnChariot(level, this, rng);
                if (w != null)
                    registerChariot(w);
            } else
                virtualPop.regenChariot(1);
        }

        var wantWorkers = (MAX_WORKERS - activeWorkers.size()) - virtualPop.getVirtualWorkers();
        for (var i = 0; i < result.workers() && wantWorkers > 0 && !isAtActiveCap(); i++, wantWorkers--) {
            if (playerNearby) {
                var w = spawner.trySpawnWorker(level, this, rng);
                if (w != null)
                    registerWorker(w);
            } else
                virtualPop.regenWorker(1);
        }

        int wantWarriors = (MAX_WARRIORS - activeWarriors.size()) - virtualPop.getVirtualWarriors();
        for (var i = 0; i < result.warriors() && wantWarriors > 0 && !isAtActiveCap(); i++, wantWarriors--) {
            if (playerNearby) {
                var wa = spawner.trySpawnWarrior(level, this, rng);
                if (wa != null)
                    registerWarrior(wa);
            } else
                virtualPop.regenWarrior(1);
        }

        if (aboveGround) {
            var wantHoppers = (MAX_HOPPERS - activeHoppers.size()) - virtualPop.getVirtualHoppers();
            for (var i = 0; i < result.hoppers() && wantHoppers > 0 && !isAtActiveCap(); i++, wantHoppers--) {
                if (playerNearby) {
                    var h = spawner.trySpawnHopper(level, this, rng);
                    if (h != null)
                        registerHopper(h);
                } else
                    virtualPop.regenHopper(1);
            }
        }

        tickHeavyRegen(level, result, playerNearby);
    }

    private void tickHeavyRegen(ServerLevel level, ColonyRegen.RegenResult result, boolean playerNearby) {
        var wantTankers = maxTankers() - activeTankers.size() - virtualPop.getVirtualTankers();
        virtualPop.regenTanker(Math.max(0, Math.min(result.tankers(), wantTankers)));
        var wantPlasmas = maxPlasmas() - activePlasmas.size() - virtualPop.getVirtualPlasmas();
        virtualPop.regenPlasma(Math.max(0, Math.min(result.plasmas(), wantPlasmas)));
        var wantScorpions = maxScorpions() - activeScorpions.size() - virtualPop.getVirtualScorpions();
        virtualPop.regenScorpion(Math.max(0, Math.min(result.scorpions(), wantScorpions)));

        if (!playerNearby || isAtActiveCap())
            return;

        if (activeTankers.size() < maxTankers() && virtualPop.takeVirtualTanker()) {
            var t = spawner.trySpawnTanker(level, this, rng);
            if (t != null)
                registerTanker(t);
            else
                virtualPop.regenTanker(1);
        }
        if (activePlasmas.size() < maxPlasmas() && virtualPop.takeVirtualPlasma()) {
            var p = spawner.trySpawnPlasma(level, this, rng);
            if (p != null)
                registerPlasma(p);
            else
                virtualPop.regenPlasma(1);
        }
        if (activeScorpions.size() < maxScorpions() && virtualPop.takeVirtualScorpion()) {
            var sc = spawner.trySpawnScorpion(level, this, rng);
            if (sc != null)
                registerScorpion(sc);
            else
                virtualPop.regenScorpion(1);
        }
    }

    private void despawnFarMembers(ServerLevel level) {
        despawnSet(level, activeChariots);
        despawnSet(level, activeWorkers);
        despawnSet(level, activeWarriors);
        despawnSet(level, activeHoppers);

        virtualPop.regenTanker(despawnHeavySet(level, activeTankers));
        virtualPop.regenPlasma(despawnHeavySet(level, activePlasmas));
        virtualPop.regenScorpion(despawnHeavySet(level, activeScorpions));
    }

    private int despawnHeavySet(ServerLevel level, Set<UUID> members) {
        if (isPlayerNear(level))
            return 0;

        List<Entity> discard = new ArrayList<>();
        var iterator = members.iterator();

        while (iterator.hasNext()) {
            var entity = level.getEntity(iterator.next());

            if (entity == null || !entity.isAlive()) {
                iterator.remove();
                continue;
            }

            if (bounds.isFarAway(entity)) {
                discard.add(entity);
                iterator.remove();
            }
        }

        for (var entity : discard)
            entity.discard();

        return discard.size();
    }

    private void despawnSet(ServerLevel level, Set<UUID> members) {
        List<Entity> discardEntities = new ArrayList<>();
        var iterator = members.iterator();
        while (iterator.hasNext()) {
            var id = iterator.next();
            var entity = level.getEntity(id);
            if (entity == null || !entity.isAlive()) {
                iterator.remove();
                continue;
            }
            if (!isPlayerNear(level) && bounds.isFarAway(entity)) {
                discardEntities.add(entity);
                iterator.remove();
            }
        }
        for (var entity : discardEntities)
            entity.discard();
    }

    private void pruneDeadMembers(ServerLevel level) {
        pruneSet(level, activeWorkers);
        pruneSet(level, activeWarriors);
        pruneSet(level, activeHoppers);
        pruneSet(level, activeChariots);
        pruneSet(level, activeTankers);
        pruneSet(level, activePlasmas);
        pruneSet(level, activeScorpions);
    }

    private void pruneSet(ServerLevel level, Set<UUID> members) {
        members.removeIf(id -> {
            var entity = level.getEntity(id);
            return entity == null || !entity.isAlive();
        });
    }

    private boolean isAboveGround() {
        var surfY = brain.level()
            .getHeight(
                Heightmap.Types.WORLD_SURFACE,
                brain.getBlockX(),
                brain.getBlockZ()
            );
        return brain.getBlockY() >= surfY - 2;
    }

    private boolean hasSurfaceAccess() {
        return isAboveGround() || !hive.openMouths().isEmpty();
    }

    private boolean isBrainProtected() {
        if (!isAboveGround())
            return true;
        return bounds.isInsideTerritory(brain.blockPosition());
    }

    private boolean isPlayerNear(ServerLevel level) {
        var expanded = bounds.territoryAABB().inflate(32);
        return !level.getEntitiesOfClass(
            Player.class,
            expanded,
            p -> !p.isSpectator() && !p.isCreative()
        ).isEmpty();
    }

    private void tickBossBar(ServerLevel level) {
        var expanded = bounds.territoryAABB().inflate(32);
        var nearby = level.getEntitiesOfClass(ServerPlayer.class, expanded, p -> !p.isSpectator());
        for (var player : nearby)
            bossBar.addPlayer(player);
        for (var player : List.copyOf(bossBar.getPlayers()))
            if (!nearby.contains(player))
                bossBar.removePlayer(player);
        updateBossBar();
    }

    private void updateBossBar() {
        bossBar.setName(Component.literal("Bug Colony - " + formatState()));
        bossBar.setColor(colorState());
        var maxMembers = Math.max(1, maxMembers());
        var current = activeChariots.size() + virtualPop.getVirtualChariots()
            + activeWorkers.size() + virtualPop.getVirtualWorkers()
            + activeWarriors.size() + virtualPop.getVirtualWarriors()
            + activeHoppers.size() + virtualPop.getVirtualHoppers()
            + activeTankers.size() + virtualPop.getVirtualTankers()
            + activePlasmas.size() + virtualPop.getVirtualPlasmas()
            + activeScorpions.size() + virtualPop.getVirtualScorpions();
        bossBar.setProgress(Math.clamp((float) current / maxMembers, 0.0f, 1.0f));
        bossBar.setVisible(!disbandPending);
    }

    private String formatState() {
        return switch (state) {
            case PEACEFUL -> "Peaceful";
            case PANIC -> "Under Attack";
            case DISBANDED -> "Disbanded";
            default -> state.name();
        };
    }

    private BossEvent.BossBarColor colorState() {
        return switch (state) {
            case PANIC -> BossEvent.BossBarColor.YELLOW;
            case DISBANDED -> BossEvent.BossBarColor.RED;
            default -> BossEvent.BossBarColor.WHITE;
        };
    }

    private static ListTag saveUuidSet(Set<UUID> ids) {
        var list = new ListTag();
        for (var id : ids) {
            var entry = new CompoundTag();
            entry.putUUID("Id", id);
            list.add(entry);
        }
        return list;
    }

    private static void loadUuidSet(CompoundTag tag, String key, Set<UUID> target) {
        target.clear();
        if (!tag.contains(key, Tag.TAG_LIST))
            return;
        var list = tag.getList(key, Tag.TAG_COMPOUND);
        for (var i = 0; i < list.size(); i++) {
            var entry = list.getCompound(i);
            if (entry.hasUUID("Id"))
                target.add(entry.getUUID("Id"));
        }
    }

    public CompoundTag save() {
        var tag = new CompoundTag();

        tag.put("Bounds", bounds.save());
        tag.putString("State", state.name());
        tag.putBoolean("DisbandPending", disbandPending);
        tag.putBoolean("InitialSpawnDone", initialSpawnDone);

        tag.put("ActiveWorkers", saveUuidSet(activeWorkers));
        tag.put("ActiveWarriors", saveUuidSet(activeWarriors));
        tag.put("ActiveHoppers", saveUuidSet(activeHoppers));
        tag.put("ActiveChariots", saveUuidSet(activeChariots));
        tag.put("ActiveTankers", saveUuidSet(activeTankers));
        tag.put("ActivePlasmas", saveUuidSet(activePlasmas));
        tag.put("ActiveScorpions", saveUuidSet(activeScorpions));

        tag.put("VirtualPopulation", virtualPop.save());
        tag.put("Regen", regen.save());
        tag.put("Threats", threatEval.save());
        tag.put("BlockStore", blockStore.save());
        tag.put("Hive", hive.save());

        return tag;
    }

    public static BugColony load(BrainBug brain, CompoundTag tag, ServerLevel level) {
        var colony = new BugColony(brain);

        if (tag.contains("Bounds", Tag.TAG_COMPOUND))
            colony.bounds = ColonyBounds.load(tag.getCompound("Bounds"));

        if (tag.contains("State", Tag.TAG_STRING)) {
            try {
                colony.state = ColonyState.valueOf(tag.getString("State"));
            } catch (IllegalArgumentException ignored) {
                colony.state = ColonyState.PEACEFUL;
            }
        }

        colony.disbandPending = tag.getBoolean("DisbandPending");
        colony.initialSpawnDone = tag.getBoolean("InitialSpawnDone");

        loadUuidSet(tag, "ActiveWorkers", colony.activeWorkers);
        loadUuidSet(tag, "ActiveWarriors", colony.activeWarriors);
        loadUuidSet(tag, "ActiveHoppers", colony.activeHoppers);
        loadUuidSet(tag, "ActiveChariots", colony.activeChariots);
        loadUuidSet(tag, "ActiveTankers", colony.activeTankers);
        loadUuidSet(tag, "ActivePlasmas", colony.activePlasmas);
        loadUuidSet(tag, "ActiveScorpions", colony.activeScorpions);

        if (tag.contains("VirtualPopulation", Tag.TAG_COMPOUND))
            colony.virtualPop.load(tag.getCompound("VirtualPopulation"));

        if (tag.contains("Regen", Tag.TAG_COMPOUND))
            colony.regen.load(tag.getCompound("Regen"));

        if (tag.contains("Threats", Tag.TAG_COMPOUND))
            colony.threatEval.load(tag.getCompound("Threats"), level);

        if (tag.contains("BlockStore", Tag.TAG_COMPOUND))
            colony.blockStore.load(tag.getCompound("BlockStore"));

        if (tag.contains("Hive", Tag.TAG_COMPOUND))
            colony.hive.load(tag.getCompound("Hive"));

        colony.updateBossBar();
        return colony;
    }
}
