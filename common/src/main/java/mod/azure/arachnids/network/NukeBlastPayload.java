package mod.azure.arachnids.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;

public record NukeBlastPayload(
    Vec3 position,
    float radius
) implements CustomPacketPayload {

    public static final Type<NukeBlastPayload> TYPE = new Type<>(CommonMod.modResource("nuke_blast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NukeBlastPayload> CODEC = StreamCodec.of(
        (buffer, payload) -> {
            buffer.writeVec3(payload.position);
            buffer.writeFloat(payload.radius);
        },
        buffer -> new NukeBlastPayload(buffer.readVec3(), buffer.readFloat())
    );

    @Override
    public @NotNull Type<NukeBlastPayload> type() {
        return TYPE;
    }
}
