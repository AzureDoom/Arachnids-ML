package mod.azure.arachnids.weapon;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class SpreadModel {

    private static final float MOVING_MULTIPLIER = 1.35F;

    private static final float AIRBORNE_MULTIPLIER = 1.8F;

    private static final float CROUCH_MULTIPLIER = 0.8F;

    private static final float SCOPE_MULTIPLIER = 0.35F;

    private SpreadModel() {}

    public static float coneDegrees(Player player, GunStats stats, float bloom, boolean aiming, boolean scoped) {
        var spread = stats.accuracy().spread() + bloom;
        if (aiming) {
            spread *= stats.accuracy().aimMultiplier() * (scoped ? SCOPE_MULTIPLIER : 1F);
        }
        if (!player.onGround() && !player.isPassenger()) {
            spread *= AIRBORNE_MULTIPLIER;
        } else if (player.getKnownMovement().horizontalDistanceSqr() > 0.03D * 0.03D) {
            spread *= MOVING_MULTIPLIER;
        }
        if (player.isCrouching()) {
            spread *= CROUCH_MULTIPLIER;
        }
        return Math.max(0F, spread);
    }

    public static Vec3 randomDirection(Vec3 forward, float coneDegrees, RandomSource random) {
        if (coneDegrees <= 0F) {
            return forward;
        }
        var angle = Math.toRadians(coneDegrees) * Math.sqrt(random.nextDouble());
        var theta = random.nextDouble() * Mth.TWO_PI;
        var reference = Math.abs(forward.y) > 0.99D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        var right = forward.cross(reference).normalize();
        var up = right.cross(forward).normalize();
        var offset = right.scale(Math.cos(theta)).add(up.scale(Math.sin(theta)));
        return forward.scale(Math.cos(angle)).add(offset.scale(Math.sin(angle))).normalize();
    }
}
