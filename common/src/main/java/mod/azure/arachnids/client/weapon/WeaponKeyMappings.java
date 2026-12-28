package mod.azure.arachnids.client.weapon;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class WeaponKeyMappings {

    public static final KeyMapping RELOAD = key("reload", GLFW.GLFW_KEY_R);

    public static final KeyMapping CYCLE_MODE = key("cycle_mode", GLFW.GLFW_KEY_V);

    public static final KeyMapping MELEE = key("melee", GLFW.GLFW_KEY_C);

    public static final KeyMapping THROW_GRENADE = key("throw_grenade", GLFW.GLFW_KEY_G);

    public static final List<KeyMapping> ALL = List.of(RELOAD, CYCLE_MODE, MELEE, THROW_GRENADE);

    private WeaponKeyMappings() {}

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.arachnids." + name, InputConstants.Type.KEYSYM, code, "category.arachnids.binds");
    }
}
