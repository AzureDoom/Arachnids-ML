package mod.azure.arachnids.weapon;

import com.google.common.collect.MapMaker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class ShooterState {

    private static final Map<ServerPlayer, ShooterState> STATES = new MapMaker().weakKeys().makeMap();

    double nextShotTick = Double.NEGATIVE_INFINITY;

    long lastShotTick = Long.MIN_VALUE / 2;

    long nextDryFireTick;

    long nextBashTick;

    long nextGrenadeTick;

    long nextModeTick;

    long drawReadyTick;

    float bloom;

    boolean aiming;

    int lastSelectedSlot = -1;

    @Nullable
    Item lastHeldItem;

    long reloadDoneTick = -1;

    int reloadSlot = -1;

    boolean reloadingFlare;

    @Nullable
    Item reloadItem;

    private ShooterState() {}

    public static ShooterState of(ServerPlayer player) {
        return STATES.computeIfAbsent(player, ignored -> new ShooterState());
    }

    public boolean isReloading() {
        return reloadDoneTick >= 0;
    }

    void startReload(long doneTick, int slot, Item item, boolean flare) {
        this.reloadDoneTick = doneTick;
        this.reloadSlot = slot;
        this.reloadItem = item;
        this.reloadingFlare = flare;
    }

    void clearReload() {
        this.reloadDoneTick = -1;
        this.reloadSlot = -1;
        this.reloadItem = null;
        this.reloadingFlare = false;
    }
}
