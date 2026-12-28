package mod.azure.arachnids.client.render;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import mod.azure.azurelib.common.model.AzBone;
import mod.azure.azurelib.common.util.client.RenderUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.client.weapon.ClientWeaponState;
import mod.azure.arachnids.weapon.Guns;

public record ArmRig(
    Segment right,
    Segment left,
    Point aimOffset,
    Point scopedAimOffset,
    Point muzzle,
    Point flareMuzzle
) {

    private static final String DIRECTORY = "arm_rigs";

    private static final float GRIP_INSET = 0.6F;

    private static volatile Map<ResourceLocation, ArmRig> rigs = Map.of();

    public static void reload(ResourceManager manager) {
        var loaded = new HashMap<ResourceLocation, ArmRig>();
        manager.listResources(
            DIRECTORY,
            id -> id.getNamespace().equals(CommonMod.MOD_ID) && id.getPath().endsWith(".json")
        ).forEach((id, resource) -> {
            try (var reader = resource.openAsReader()) {
                var key = id.withPath(path -> path.substring(DIRECTORY.length() + 1, path.length() - 5));
                loaded.put(key, parse(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception exception) {
                CommonMod.LOGGER.warn("Invalid arm rig {}", id, exception);
            }
        });
        rigs = Map.copyOf(loaded);
    }

    @Nullable
    public static ArmRig get(ItemStack stack) {
        return rigs.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public Point aimOffset(ItemStack stack) {
        return Guns.usesScope(stack) ? scopedAimOffset : aimOffset;
    }

    public Segment segment(HumanoidArm side) {
        return side == HumanoidArm.RIGHT ? right : left;
    }

    private static ArmRig parse(JsonObject json) {
        var aim = point(json, "ads_offset");
        return new ArmRig(
            segment(json.getAsJsonObject("right")),
            segment(json.getAsJsonObject("left")),
            aim,
            json.has("scoped_ads_offset") ? point(json, "scoped_ads_offset") : aim,
            point(json, "muzzle"),
            point(json, json.has("flare_muzzle") ? "flare_muzzle" : "muzzle")
        );
    }

    private static Segment segment(JsonObject json) {
        return new Segment(
            point(json, "hand"),
            point(json, "shoulder"),
            json.get("width").getAsFloat(),
            json.get("reach").getAsFloat()
        );
    }

    private static Point point(JsonObject json, String key) {
        var array = json.getAsJsonArray(key);
        return new Point(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
    }

    public record Point(
        float x,
        float y,
        float z
    ) {}

    public record Segment(
        Point hand,
        Point shoulder,
        float width,
        float reach
    ) {

        public Segment follow(AzBone bone) {
            var moved = new Point(
                hand.x - bone.getPosX(),
                hand.y + bone.getPosY(),
                hand.z + bone.getPosZ()
            );
            return new Segment(moved, shoulder, width, reach);
        }

        public Segment anchor(AzBone root, Point aimOffset) {
            var blend = ClientWeaponState.aimBlend();
            var local = new PoseStack();
            RenderUtils.prepMatrixForBone(local, root);
            var anchored = new Vector3f(
                (shoulder.x - aimOffset.x * blend) / 16F,
                (shoulder.y - aimOffset.y * blend) / 16F,
                (shoulder.z - aimOffset.z * blend) / 16F
            );
            new Matrix4f(local.last().pose()).invert().transformPosition(anchored);
            return new Segment(
                hand,
                new Point(anchored.x * 16F, anchored.y * 16F, anchored.z * 16F),
                width,
                reach
            );
        }

        void apply(PoseStack pose, boolean mirrored) {
            var side = mirrored ? -1F : 1F;
            var direction = new Vector3f((shoulder.x - hand.x) * side, shoulder.y - hand.y, shoulder.z - hand.z);
            direction.normalize();
            var across = new Vector3f(direction).cross(0F, 1F, 0F);
            if (across.lengthSquared() < 1.0E-4F) {
                across.set(1F, 0F, 0F);
            }
            across.normalize();
            var facing = new Vector3f(across).cross(direction);
            pose.translate(hand.x * side / 16F, hand.y / 16F, hand.z / 16F);
            pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(across, direction, facing)));
            pose.scale(width, width * reach, width);
            pose.translate(0F, GRIP_INSET / 16F, 0F);
        }
    }
}
