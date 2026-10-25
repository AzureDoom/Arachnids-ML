package mod.azure.arachnids.mob.scorpionbug;

import mod.azure.azurelib.common.hitbox.AzHitboxSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.ai.core.Blackboard;
import mod.azure.arachnids.ai.core.MobBrainRuntime;
import mod.azure.arachnids.ai.util.NearestHostileTargetSelector;
import mod.azure.arachnids.ai.util.TargetingSystem;
import mod.azure.arachnids.config.ArachnidsConfig;
import mod.azure.arachnids.mob.ArachnidHitboxes;
import mod.azure.arachnids.mob.heavy.HeavyArachnid;
import mod.azure.arachnids.registry.SoundRegistry;

public class ScorpionBug extends HeavyArachnid {

    private final MobBrainRuntime<ScorpionBug> brainRuntime;

    public final ScorpionBugAnimationDispatcher animationDispatcher;

    public ScorpionBug(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        var config = config();
        this.brainRuntime = new MobBrainRuntime<>(
            this,
            new TargetingSystem<>(new NearestHostileTargetSelector<>(config.detectionRange), config.retargetInterval),
            ScorpionBugTree.create()
        );
        this.animationDispatcher = new ScorpionBugAnimationDispatcher(this);
    }

    public static ArachnidsConfig.ScorpionConfigs config() {
        return CommonMod.getConfig().scorpionBug;
    }

    @Override
    protected Blackboard brainBlackboard() {
        return brainRuntime.getBlackboard();
    }

    @Override
    public ArachnidsConfig.HeavyBugConfigs heavyConfig() {
        return config();
    }

    public static AttributeSupplier.@NotNull Builder createMobAttributes() {
        return createHeavyAttributes(config());
    }

    @Override
    protected void tickBrain() {
        brainRuntime.tick();
    }

    @Override
    public AzHitboxSet getHitboxSet() {
        return ArachnidHitboxes.SCORPION;
    }

    @Override
    protected void clientIdle() {
        animationDispatcher.clientIdle();
    }

    @Override
    protected void clientWalk() {
        animationDispatcher.clientWalk();
    }

    @Override
    protected void clientDeath() {
        animationDispatcher.clientDeath();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundRegistry.SCORPION_IDLE.get();
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource damageSourceIn) {
        return SoundRegistry.SCORPION_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return SoundRegistry.SCORPION_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState blockIn) {
        playSound(SoundRegistry.SCORPION_MOVING.get(), 0.5F, 1.0F);
    }
}
