package mod.azure.arachnids.entity.projectile;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class WarriorPlasmaBall extends ArachnidPlasmaProjectile {

    private static final Vector3f COLOUR = new Vector3f(0.65F, 0.2F, 1.0F);

    public WarriorPlasmaBall(EntityType<? extends WarriorPlasmaBall> type, Level level) {
        super(type, level);
    }

    @Override
    protected double gravity() {
        return 0;
    }

    @Override
    protected int lifetime() {
        return 40;
    }

    @Override
    protected double impactShakeRadius() {
        return 0;
    }

    @Override
    protected Vector3f trailColour() {
        return COLOUR;
    }

    @Override
    protected void spawnTrail() {
        level().addParticle(new DustParticleOptions(COLOUR, 0.8F), getX(), getY(), getZ(), 0, 0, 0);
    }

    @Override
    protected void impact(Vec3 at) {
        if (isRemoved()) {
            return;
        }

        if (level() instanceof ServerLevel server) {
            server.sendParticles(new DustParticleOptions(COLOUR, 1.1F), at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 6, 0.15, 0.15, 0.15, 0.15);
        }

        discard();
    }
}
