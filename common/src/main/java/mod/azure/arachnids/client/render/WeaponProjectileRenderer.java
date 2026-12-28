package mod.azure.arachnids.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.azure.azurelib.common.render.entity.AzEntityModelRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import mod.azure.azurelib.common.render.entity.AzEntityRendererPipeline;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

import mod.azure.arachnids.CommonMod;
import mod.azure.arachnids.entity.projectile.FragGrenade;
import mod.azure.arachnids.entity.projectile.TacticalOxygenNuke;
import mod.azure.arachnids.entity.projectile.WeaponProjectile;

public class WeaponProjectileRenderer<T extends WeaponProjectile> extends AzEntityRenderer<T> {

    private WeaponProjectileRenderer(
        EntityRendererProvider.Context context,
        String model,
        String texture,
        float scale,
        float centerY
    ) {
        super(
            AzEntityRendererConfig.<T>builder(
                CommonMod.modResource("geo/item/" + model + ".geo.json"),
                CommonMod.modResource("textures/item/" + texture + ".png")
            )
                .setScale(scale)
                .setModelRenderer(
                    (pipeline, layers) -> new AzEntityModelRenderer<>((AzEntityRendererPipeline<T>) pipeline, layers) {

                        @Override
                        protected void applyRotations(
                            T entity,
                            PoseStack pose,
                            float age,
                            float yaw,
                            float partialTick,
                            float nativeScale
                        ) {
                            orient(entity, pose, partialTick, centerY, scale);
                        }
                    }
                )
                .build(),
            context
        );
    }

    public static WeaponProjectileRenderer<TacticalOxygenNuke> nuke(EntityRendererProvider.Context context) {
        return new WeaponProjectileRenderer<>(context, "ton", "tactical_oxygen_nuke", 0.6F, 6F);
    }

    public static WeaponProjectileRenderer<FragGrenade> grenade(EntityRendererProvider.Context context) {
        return new WeaponProjectileRenderer<>(context, "mz90", "mz-90_fragmentation_grenade", 0.45F, 5F);
    }

    private static void orient(
        WeaponProjectile entity,
        PoseStack pose,
        float partialTick,
        float centerY,
        float scale
    ) {
        var shift = MuzzleAlignment.offset(entity, partialTick);
        pose.translate(shift.x / scale, (shift.y + entity.getBbHeight() * 0.5F) / scale, shift.z / scale);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        if (entity instanceof FragGrenade grenade) {
            pose.mulPose(Axis.XP.rotationDegrees(grenade.spin(partialTick)));
        } else {
            pose.mulPose(
                Axis.XP.rotationDegrees(90F - Mth.lerp(partialTick, entity.xRotO, entity.getXRot()))
            );
        }
        pose.translate(0F, -centerY / 16F, 0F);
    }
}
