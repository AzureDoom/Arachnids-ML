package mod.azure.arachnids.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.weapon.WeaponActions;

public record WeaponActionPayload(Action action) implements CustomPacketPayload {

    public static final Type<WeaponActionPayload> TYPE = new Type<>(CommonMod.modResource("weapon_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WeaponActionPayload> CODEC = StreamCodec.of(
        (buffer, payload) -> buffer.writeVarInt(payload.action.ordinal()),
        buffer -> new WeaponActionPayload(Action.byId(buffer.readVarInt()))
    );

    public enum Action {

        FIRE,
        RELOAD,
        MELEE,
        THROW_GRENADE,
        CYCLE_MODE;

        private static final Action[] VALUES = values();

        private static Action byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }

    public void handle(ServerPlayer player) {
        switch (action) {
            case FIRE -> WeaponActions.tryFire(player);
            case RELOAD -> WeaponActions.tryReload(player);
            case MELEE -> WeaponActions.tryMelee(player);
            case THROW_GRENADE -> WeaponActions.tryThrowGrenade(player);
            case CYCLE_MODE -> WeaponActions.tryCycleMode(player);
        }
    }

    @Override
    public @NotNull Type<WeaponActionPayload> type() {
        return TYPE;
    }
}
