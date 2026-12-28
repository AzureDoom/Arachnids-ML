package mod.azure.arachnids.weapon;

import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Muzzle {

    private Muzzle() {}

    public static Vec3 position(Player shooter, GunStats stats, boolean aiming) {
        var eye = shooter.getEyePosition();
        var point = aiming ? stats.aimMuzzle() : stats.hipMuzzle();
        var muzzle = eye.add(offset(shooter, point.right(), point.up(), point.forward()));
        var hit = shooter.level()
            .clip(new ClipContext(eye, muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        return hit.getType() == HitResult.Type.MISS ? muzzle : eye;
    }

    public static Vec3 offset(Player shooter, double right, double up, double forward) {
        var look = shooter.getViewVector(1F);
        var top = shooter.getUpVector(1F);
        var side = look.cross(top);
        var sign = shooter.getMainArm() == HumanoidArm.LEFT ? -1D : 1D;
        return side.scale(right * sign).add(top.scale(up)).add(look.scale(forward));
    }
}
