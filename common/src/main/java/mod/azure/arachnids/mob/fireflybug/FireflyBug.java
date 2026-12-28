package mod.azure.arachnids.mob.fireflybug;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.mob.hopperbug.HopperBug;

public class FireflyBug extends HopperBug {

    public FireflyBug(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.@NotNull Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
            .add(Attributes.FOLLOW_RANGE, 16.0F)
            .add(Attributes.ATTACK_DAMAGE, CommonMod.getConfig().entityConfigs.fireflyAttackDamage)
            .add(Attributes.KNOCKBACK_RESISTANCE, CommonMod.getConfig().entityConfigs.fireflyKnockbackRes)
            .add(Attributes.MAX_HEALTH, CommonMod.getConfig().entityConfigs.fireflyHealth);
    }

    @Override
    protected BehaviorNode<HopperBug> createBehavior() {
        return FireflyBugTree.create();
    }

    @Override
    public boolean tryPickUpTarget(LivingEntity target) {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }
}
