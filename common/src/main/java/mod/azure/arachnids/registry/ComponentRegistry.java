package mod.azure.arachnids.registry;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

import java.util.function.Supplier;

import mod.azure.arachnids.services.ArachnidsServices;

public final class ComponentRegistry {

    public static final Supplier<DataComponentType<Integer>> LOADED_AMMO = registerCount("loaded_ammo");

    public static final Supplier<DataComponentType<Integer>> LOADED_FLARES = registerCount("loaded_flares");

    public static final Supplier<DataComponentType<Integer>> ROUNDS_LEFT = registerCount("rounds_left");

    public static final Supplier<DataComponentType<Boolean>> SCOPED = registerFlag("scoped");

    public static final Supplier<DataComponentType<Boolean>> FLARE_MODE = registerFlag("flare_mode");

    private ComponentRegistry() {}

    private static Supplier<DataComponentType<Integer>> registerCount(String name) {
        return register(name, ExtraCodecs.NON_NEGATIVE_INT, ByteBufCodecs.VAR_INT);
    }

    private static Supplier<DataComponentType<Boolean>> registerFlag(String name) {
        return register(name, Codec.BOOL, ByteBufCodecs.BOOL);
    }

    private static <T> Supplier<DataComponentType<T>> register(
        String name,
        Codec<T> codec,
        StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec
    ) {
        return ArachnidsServices.COMMON_REGISTRY.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            name,
            () -> DataComponentType.<T>builder().persistent(codec).networkSynchronized(streamCodec).build()
        );
    }

    public static void initialize() {}
}
