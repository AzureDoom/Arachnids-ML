package mod.azure.arachnids.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.IntSupplier;

import mod.azure.arachnids.weapon.AmmoInventory;

public class MagazineItem extends Item {

    private static final int BAR_COLOR = 0xD8A24A;

    private final IntSupplier rounds;

    public MagazineItem(IntSupplier rounds) {
        super(new Item.Properties().stacksTo(16));
        this.rounds = rounds;
    }

    public int rounds() {
        return rounds.getAsInt();
    }

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        var size = AmmoInventory.magazineSize(this);
        return AmmoInventory.rounds(stack, size) < size;
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        var size = AmmoInventory.magazineSize(this);
        return Math.max(1, Math.round(13F * AmmoInventory.rounds(stack, size) / size));
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        var size = AmmoInventory.magazineSize(this);
        tooltip.add(
            Component.translatable("tooltip.arachnids.rounds", AmmoInventory.rounds(stack, size), size)
                .withStyle(ChatFormatting.GRAY)
        );
    }
}
