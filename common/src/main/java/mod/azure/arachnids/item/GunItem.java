package mod.azure.arachnids.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import mod.azure.arachnids.weapon.GunStats;
import mod.azure.arachnids.weapon.Guns;

public class GunItem extends Item {

    private final GunStats stats;

    public GunItem(GunStats stats) {
        super(new Item.Properties().stacksTo(1));
        this.stats = stats;
    }

    public GunStats stats() {
        return stats;
    }

    public ItemStack loadedStack() {
        var stack = new ItemStack(this);
        Guns.setLoaded(stack, stats, stats.magazineSize().getAsInt());
        return stack;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(
        @NotNull Level level,
        @NotNull Player player,
        @NotNull InteractionHand hand
    ) {
        var stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity entity) {
        return 72000;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean canAttackBlock(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player
    ) {
        return false;
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        tooltip.add(loadedLine("tooltip.arachnids.loaded", stack, stats));
        if (stats.flareLauncher() != null) {
            tooltip.add(loadedLine("tooltip.arachnids.flares", stack, stats.flareLauncher()));
        }
        tooltip.add(
            Component.translatable("tooltip.arachnids.uses", stats.ammo().get().getDescription())
                .withStyle(ChatFormatting.DARK_GRAY)
        );
        if (stats.scopable()) {
            var scoped = Guns.hasScope(stack);
            tooltip.add(
                Component.translatable(scoped ? "tooltip.arachnids.scope.fitted" : "tooltip.arachnids.scope.none")
                    .withStyle(scoped ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)
            );
        }
    }

    private static Component loadedLine(String key, ItemStack stack, GunStats stats) {
        return Component.translatable(key, Guns.loaded(stack, stats), stats.magazineSize().getAsInt())
            .withStyle(ChatFormatting.GRAY);
    }
}
