package mod.azure.arachnids.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;

public record ReloadStatusPayload(int ticks) implements CustomPacketPayload {

    public static final Type<ReloadStatusPayload> TYPE = new Type<>(CommonMod.modResource("reload_status"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ReloadStatusPayload> CODEC = StreamCodec.of(
        (buffer, payload) -> buffer.writeVarInt(payload.ticks),
        buffer -> new ReloadStatusPayload(buffer.readVarInt())
    );

    @Override
    public @NotNull Type<ReloadStatusPayload> type() {
        return TYPE;
    }
}
