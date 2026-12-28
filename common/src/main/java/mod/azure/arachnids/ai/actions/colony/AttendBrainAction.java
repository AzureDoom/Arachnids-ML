package mod.azure.arachnids.ai.actions.colony;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.colony.BugColony;
import mod.azure.arachnids.mob.chariotbug.ChariotBug;

public final class AttendBrainAction extends ColonyPatrolAction<ChariotBug> {

    public AttendBrainAction(double speed, int priority) {
        super(speed, 0.0F, priority);
    }

    @Override
    protected @Nullable BlockPos pickDestination(ChariotBug mob, BugColony colony) {
        return colony.getHive().findAttendantSpot(mob.getRandom());
    }
}
