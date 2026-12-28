package mod.azure.arachnids.colony.hive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import mod.azure.arachnids.colony.ColonyManager;
import mod.azure.arachnids.util.ModTags;

public final class PassageSense {

    private static final int CHECK_INTERVAL_TICKS = 10;

    private final Mob mob;

    private int nextCheck;

    private boolean inPassage;

    public PassageSense(Mob mob) {
        this.mob = mob;
    }

    public boolean squeezesPast(Entity other) {
        return other.getType().is(ModTags.ARACHNIDS) && isInPassage();
    }

    private boolean isInPassage() {
        if (mob.tickCount >= nextCheck) {
            nextCheck = mob.tickCount + CHECK_INTERVAL_TICKS;
            var colony = ColonyManager.get().colonyOf(mob);
            inPassage = colony != null && colony.getHive().isPassageway(mob.blockPosition());
        }

        return inPassage;
    }
}
