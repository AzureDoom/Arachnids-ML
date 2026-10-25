package mod.azure.arachnids.ai.heavy;

import mod.azure.azurelib.common.hitbox.AzHitboxes;
import mod.azure.azurelib.common.hitbox.AzOrientedBox;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import mod.azure.arachnids.util.ModTags;

public final class HeavyCombat {

    private HeavyCombat() {}

    /** Anything hostile-able that isn't an arachnid, a spectator or a creative player. */
    public static boolean canHarm(Mob attacker, Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity == attacker || !living.isAlive()) {
            return false;
        }

        if (living.isSpectator() || (living instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            return false;
        }

        return !entity.getType().is(ModTags.ARACHNIDS);
    }

    public static DamageSource source(Entity attacker, ResourceKey<DamageType> type) {
        var holder = attacker.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
        return new DamageSource(holder, attacker);
    }

    public static DamageSource source(Entity direct, @Nullable Entity owner, ResourceKey<DamageType> type) {
        var holder = direct.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
        return new DamageSource(holder, direct, owner);
    }

    /** Horizontal knockback away from a point, plus a little lift. */
    public static void knockAway(LivingEntity target, Vec3 from, double strength, double lift) {
        var away = target.position().subtract(from).multiply(1, 0, 1);

        if (away.lengthSqr() < 1.0E-4D) {
            return;
        }

        var resistance = 1.0D - target.getAttributeValue(
            net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE
        );

        if (resistance <= 0) {
            return;
        }

        var push = away.normalize().scale(strength * resistance);
        target.push(push.x, lift * resistance, push.z);
        target.hurtMarked = true;
    }

    /**
     * World box of a named hitbox, when a client has recently reported this entity's pose.
     */
    public static @Nullable AzOrientedBox liveBox(Entity entity, String hitbox) {
        return AzHitboxes.getWorldBox(entity, hitbox);
    }

    /**
     * Point at the end of a hitbox box along the entity's facing (the "muzzle"), or a fallback relative to the entity
     * (forward, up in blocks) when no live pose is available.
     */
    public static Vec3 muzzle(Mob mob, String hitbox, double fallbackForward, double fallbackUp) {
        var box = liveBox(mob, hitbox);
        var facing = Vec3.directionFromRotation(0, mob.getYRot());

        if (box == null) {
            return mob.position().add(facing.scale(fallbackForward)).add(0, fallbackUp, 0);
        }

        // Project the box half extents onto the facing to find its front face.
        var reach = Math.abs(box.axisX().dot(facing)) * box.halfExtentX()
            + Math.abs(box.axisY().dot(facing)) * box.halfExtentY()
            + Math.abs(box.axisZ().dot(facing)) * box.halfExtentZ();
        return box.center().add(facing.scale(reach));
    }

    /** Centre of a hitbox, or a fallback relative to the entity (forward, up) when no live pose is available. */
    public static Vec3 centreOf(Mob mob, String hitbox, double fallbackForward, double fallbackUp) {
        var box = liveBox(mob, hitbox);

        if (box != null) {
            return box.center();
        }

        var facing = Vec3.directionFromRotation(0, mob.getYRot());
        return mob.position().add(facing.scale(fallbackForward)).add(0, fallbackUp, 0);
    }

    /** Distance from point p to the segment a-b. */
    public static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        var ab = b.subtract(a);
        var lengthSqr = ab.lengthSqr();

        if (lengthSqr < 1.0E-8D) {
            return p.distanceTo(a);
        }

        var t = Math.max(0, Math.min(1, p.subtract(a).dot(ab) / lengthSqr));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    public static double segmentParam(Vec3 p, Vec3 a, Vec3 b) {
        var ab = b.subtract(a);
        var lengthSqr = ab.lengthSqr();
        return lengthSqr < 1.0E-8D ? 0 : Math.max(0, Math.min(1, p.subtract(a).dot(ab) / lengthSqr));
    }
}
