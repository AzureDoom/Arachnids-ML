package mod.azure.arachnids.entity.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public class ScorpionPlasmaBolt extends ArachnidPlasmaProjectile {

    public ScorpionPlasmaBolt(EntityType<? extends ScorpionPlasmaBolt> type, Level level) {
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
        return new Vector3f(0.55F, 1.0F, 0.65F);
    }
}
