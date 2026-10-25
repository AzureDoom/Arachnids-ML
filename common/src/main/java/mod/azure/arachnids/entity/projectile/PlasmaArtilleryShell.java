package mod.azure.arachnids.entity.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public class PlasmaArtilleryShell extends ArachnidPlasmaProjectile {

    public static final double GRAVITY = 0.04D;

    public PlasmaArtilleryShell(EntityType<? extends PlasmaArtilleryShell> type, Level level) {
        super(type, level);
    }

    @Override
    protected double gravity() {
        return GRAVITY;
    }

    @Override
    protected int lifetime() {
        return 300;
    }

    @Override
    protected double impactShakeRadius() {
        return 24D;
    }

    @Override
    protected Vector3f trailColour() {
        return new Vector3f(0.45F, 0.75F, 1.0F);
    }
}
