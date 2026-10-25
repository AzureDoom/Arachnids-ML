package mod.azure.arachnids.colony;

import net.minecraft.nbt.CompoundTag;

import mod.azure.arachnids.CommonMod;

public final class ColonyRegen {

    private float workerAccum = 0F;

    private float warriorAccum = 0F;

    private float hopperAccum = 0F;

    private float chariotAccum = 0F;

    private float tankerAccum = 0F;

    private float plasmaAccum = 0F;

    private float scorpionAccum = 0F;

    public RegenResult tick(ColonyState state, boolean workersDead, boolean brainSafe) {
        var rate = computeRate(state, workersDead, brainSafe);

        if (rate <= 0) {
            return RegenResult.NONE;
        }

        workerAccum += rate;
        warriorAccum += rate;
        hopperAccum += rate;
        chariotAccum += rate;

        var workers = consume(workerAccum);
        workerAccum -= workers;
        var warriors = consume(warriorAccum);
        warriorAccum -= warriors;
        var hoppers = consume(hopperAccum);
        hopperAccum -= hoppers;
        var chariots = consume(chariotAccum);
        chariotAccum -= chariots;

        var heavyRate = CommonMod.getConfig().colonyConfigs.colonyHeavyRegenRate;

        if (rate < 0.08F) {
            heavyRate /= 3F;
        }

        tankerAccum += heavyRate;
        plasmaAccum += heavyRate;
        scorpionAccum += heavyRate;

        var tankers = consume(tankerAccum);
        tankerAccum -= tankers;
        var plasmas = consume(plasmaAccum);
        plasmaAccum -= plasmas;
        var scorpions = consume(scorpionAccum);
        scorpionAccum -= scorpions;

        return new RegenResult(workers, warriors, hoppers, chariots, tankers, plasmas, scorpions);
    }

    public CompoundTag save() {
        var tag = new CompoundTag();

        tag.putFloat("WorkerAccum", workerAccum);
        tag.putFloat("WarriorAccum", warriorAccum);
        tag.putFloat("HopperAccum", hopperAccum);
        tag.putFloat("ChariotAccum", chariotAccum);
        tag.putFloat("TankerAccum", tankerAccum);
        tag.putFloat("PlasmaAccum", plasmaAccum);
        tag.putFloat("ScorpionAccum", scorpionAccum);

        return tag;
    }

    public void load(CompoundTag tag) {
        workerAccum = tag.getFloat("WorkerAccum");
        warriorAccum = tag.getFloat("WarriorAccum");
        hopperAccum = tag.getFloat("HopperAccum");
        chariotAccum = tag.getFloat("ChariotAccum");
        tankerAccum = tag.getFloat("TankerAccum");
        plasmaAccum = tag.getFloat("PlasmaAccum");
        scorpionAccum = tag.getFloat("ScorpionAccum");
    }

    private float computeRate(ColonyState state, boolean workersDead, boolean brainSafe) {
        if (state == ColonyState.PANIC && workersDead)
            return 0F;
        if (workersDead && state != ColonyState.PEACEFUL)
            return 0F;
        if (brainSafe && !workersDead)
            return 0.08F;
        return 0.025F;
    }

    private int consume(float accum) {
        return (int) accum;
    }

    public record RegenResult(
        int workers,
        int warriors,
        int hoppers,
        int chariots,
        int tankers,
        int plasmas,
        int scorpions
    ) {

        public static final RegenResult NONE = new RegenResult(0, 0, 0, 0, 0, 0, 0);

        public boolean isEmpty() {
            return workers == 0 && warriors == 0 && hoppers == 0 && chariots == 0
                && tankers == 0 && plasmas == 0 && scorpions == 0;
        }
    }
}
