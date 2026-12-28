package mod.azure.arachnids.mob.plasmawarrior;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.BehaviorNode;
import mod.azure.arachnids.mob.warriorbug.WarriorBug;

public class PlasmaWarriorBug extends WarriorBug {

    public PlasmaWarriorBug(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.@NotNull Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
            .add(Attributes.FOLLOW_RANGE, 16.0F)
            .add(Attributes.ATTACK_DAMAGE, CommonMod.getConfig().entityConfigs.plasmaWarriorAttackDamage)
            .add(Attributes.ARMOR, CommonMod.getConfig().entityConfigs.plasmaWarriorArmor)
            .add(Attributes.ARMOR_TOUGHNESS, CommonMod.getConfig().entityConfigs.plasmaWarriorArmorToughness)
            .add(Attributes.KNOCKBACK_RESISTANCE, CommonMod.getConfig().entityConfigs.plasmaWarriorKnockbackRes)
            .add(Attributes.MAX_HEALTH, CommonMod.getConfig().entityConfigs.plasmaWarriorHealth);
    }

    @Override
    protected BehaviorNode<WarriorBug> createBehavior() {
        return PlasmaWarriorBugTree.create();
    }
}
