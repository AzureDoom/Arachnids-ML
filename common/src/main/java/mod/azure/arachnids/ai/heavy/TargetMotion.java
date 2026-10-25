package mod.azure.arachnids.ai.heavy;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Estimates a target's velocity from its server-side positions. Player deltaMovement isn't reliable on the server, so
 * lead calculations use this instead.
 */
public final class TargetMotion {

    @Nullable
    private Entity tracked;

    private Vec3 lastPos = Vec3.ZERO;

    private Vec3 velocity = Vec3.ZERO;

    public void reset() {
        tracked = null;
        velocity = Vec3.ZERO;
    }

    public void sample(@Nullable Entity target) {
        if (target == null) {
            return;
        }

        if (target != tracked) {
            tracked = target;
            lastPos = target.position();
            velocity = Vec3.ZERO;
            return;
        }

        var delta = target.position().subtract(lastPos);
        lastPos = target.position();

        // Ignore teleports.
        if (delta.lengthSqr() > 9.0D) {
            velocity = Vec3.ZERO;
            return;
        }

        velocity = velocity.scale(0.7D).add(delta.scale(0.3D));
    }

    /** Horizontal velocity estimate, blocks per tick. Vertical motion is ignored (jumps would spoil the lead). */
    public Vec3 velocity() {
        return new Vec3(velocity.x, 0, velocity.z);
    }
}
