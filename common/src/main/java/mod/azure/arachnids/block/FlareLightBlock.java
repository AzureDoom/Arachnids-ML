package mod.azure.arachnids.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.entity.projectile.FlareProjectile;

public class FlareLightBlock extends Block {

    private static final int CHECK_INTERVAL = 10;

    private static final double SEARCH_RANGE = 96D;

    public FlareLightBlock() {
        super(
            Properties.of()
                .replaceable()
                .noCollission()
                .noOcclusion()
                .noLootTable()
                .instabreak()
                .pushReaction(PushReaction.DESTROY)
                .lightLevel(state -> 15)
        );
    }

    @Override
    public void onPlace(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState previous,
        boolean moved
    ) {
        super.onPlace(state, level, pos, previous, moved);
        level.scheduleTick(pos, this, CHECK_INTERVAL);
    }

    @Override
    public void tick(
        @NotNull BlockState state,
        @NotNull ServerLevel level,
        @NotNull BlockPos pos,
        @NotNull RandomSource random
    ) {
        var flares = level.getEntitiesOfClass(
            FlareProjectile.class,
            new AABB(pos).inflate(SEARCH_RANGE),
            flare -> flare.isLighting(pos)
        );
        if (flares.isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, this, CHECK_INTERVAL);
        }
    }

    @Override
    public @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return Shapes.empty();
    }

    @Override
    public boolean propagatesSkylightDown(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos
    ) {
        return true;
    }

    @Override
    public float getShadeBrightness(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos
    ) {
        return 1F;
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
