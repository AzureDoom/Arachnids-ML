package mod.azure.arachnids.weapon;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public class PenetratingDamageSource extends DamageSource {

    private final float penetration;

    public PenetratingDamageSource(
        Holder<DamageType> type,
        @Nullable Entity direct,
        @Nullable Entity owner,
        float penetration
    ) {
        super(type, direct, owner);
        this.penetration = Math.clamp(penetration, 0F, 1F);
    }

    public int reduce(int armor) {
        return Math.round(armor * (1F - penetration));
    }
}
