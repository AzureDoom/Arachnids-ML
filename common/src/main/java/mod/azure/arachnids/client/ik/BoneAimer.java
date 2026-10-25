package mod.azure.arachnids.client.ik;

import mod.azure.azurelib.common.animation.AzAnimator;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class BoneAimer<T extends LivingEntity> {

    private final String boneName;

    private final Vector3fc localAxis;

    private final float maxAngle;

    private final float response;

    private final float renderScale;

    private final Map<T, State> states = new WeakHashMap<>();

    public BoneAimer(String boneName, Vector3fc localAxis, float maxAngleDeg, float response, float renderScale) {
        this.boneName = boneName;
        this.localAxis = new Vector3f(localAxis).normalize();
        this.maxAngle = (float) Math.toRadians(maxAngleDeg);
        this.response = response;
        this.renderScale = renderScale;
    }

    public <E extends T> void apply(
        AzAnimator<?, E> animator,
        E entity,
        @Nullable Vec3 targetWorld,
        float partialTick
    ) {
        var context = animator.context();

        if (context == null) {
            return;
        }

        var cache = context.boneCache();
        var model = cache.getBakedModel();

        if (model == null || cache.isEmpty()) {
            return;
        }

        var state = states.computeIfAbsent(entity, e -> new State());

        if (state.model != model) {
            state.bind(model, boneName);
        }

        var bone = state.bone;

        if (bone == null) {
            return;
        }

        if (!cache.wasRotationAnimatedThisFrame(bone)) {
            var s = bone.getInitialAzSnapshot();
            bone.updateRotation(s.getRotX(), s.getRotY(), s.getRotZ());
        }

        var now = entity.tickCount + partialTick;
        var dt = state.lastTime < 0 ? 1F : Mth.clamp(now - state.lastTime, 0F, 5F);
        state.lastTime = now;
        var alpha = 1F - (float) Math.exp(-response * dt);
        state.weight += ((targetWorld != null && entity.isAlive() ? 1F : 0F) - state.weight) * alpha;

        if (state.weight < 1.0E-3F || targetWorld == null) {
            return;
        }

        var yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        var scale = renderScale * entity.getScale();
        var ex = Mth.lerp(partialTick, entity.xo, entity.getX());
        var ey = Mth.lerp(partialTick, entity.yo, entity.getY());
        var ez = Mth.lerp(partialTick, entity.zo, entity.getZ());
        state.root.identity().scale(scale).rotateY((float) Math.toRadians(180F - yaw)).invert();
        var target = state.root.transformPosition(
            (float) (targetWorld.x - ex),
            (float) (targetWorld.y - ey),
            (float) (targetWorld.z - ez),
            state.tmpA
        );

        jointFrame(state, bone, state.frame);
        var origin = state.frame.getTranslation(state.tmpB);
        state.frame.getNormalizedRotation(state.world);

        var current = state.world.transform(state.tmpC.set(localAxis));
        var desired = target.sub(origin).normalize();
        var angle = (float) Math.acos(Mth.clamp(current.dot(desired), -1F, 1F));

        if (angle < 1.0E-4F) {
            return;
        }

        var axis = current.cross(desired, state.tmpD);

        if (axis.lengthSquared() < 1.0E-8F) {
            return;
        }

        axis.normalize();
        state.delta.fromAxisAngleRad(axis.x, axis.y, axis.z, Math.min(angle, maxAngle) * state.weight);

        var parent = state.parents.get(bone);

        if (parent == null) {
            state.parent.identity();
        } else {
            jointFrame(state, parent, state.frame);
            state.frame.getNormalizedRotation(state.parent);
        }

        state.local.set(state.parent).conjugate().mul(state.delta).mul(state.world);
        writeEuler(bone, state.local, state.m3);
    }

    private static void jointFrame(State state, AzBone bone, Matrix4f out) {
        var parent = state.parents.get(bone);

        if (parent == null) {
            out.identity();
        } else {
            jointFrame(state, parent, out);
            out.translate(-parent.getPivotX() / 16F, -parent.getPivotY() / 16F, -parent.getPivotZ() / 16F);
        }

        out.translate(-bone.getPosX() / 16F, bone.getPosY() / 16F, bone.getPosZ() / 16F)
            .translate(bone.getPivotX() / 16F, bone.getPivotY() / 16F, bone.getPivotZ() / 16F)
            .rotateZ(bone.getRotZ())
            .rotateY(bone.getRotY())
            .rotateX(bone.getRotX())
            .scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
    }

    private static void writeEuler(AzBone bone, Quaternionf local, Matrix3f m) {
        local.get(m);
        var sy = -m.m02;
        float x, y, z;

        if (Math.abs(sy) < 0.99999F) {
            y = (float) Math.asin(sy);
            x = (float) Math.atan2(m.m12, m.m22);
            z = (float) Math.atan2(m.m01, m.m00);
        } else {
            y = sy > 0 ? Mth.HALF_PI : -Mth.HALF_PI;
            x = 0;
            z = (float) Math.atan2(-m.m10, m.m11);
        }

        bone.updateRotation(x, y, z);
    }

    private static final class State {

        @Nullable
        AzBakedModel model;

        @Nullable
        AzBone bone;

        final Map<AzBone, AzBone> parents = new IdentityHashMap<>();

        float weight;

        float lastTime = -1;

        final Matrix4f root = new Matrix4f(), frame = new Matrix4f();

        final Matrix3f m3 = new Matrix3f();

        final Vector3f tmpA = new Vector3f(), tmpB = new Vector3f(), tmpC = new Vector3f(), tmpD = new Vector3f();

        final Quaternionf world = new Quaternionf(), parent = new Quaternionf(), delta = new Quaternionf(),
            local = new Quaternionf();

        void bind(AzBakedModel model, String boneName) {
            this.model = model;
            parents.clear();

            for (var top : model.getTopLevelBones()) {
                map(top);
            }

            bone = model.getBoneOrNull(boneName);
        }

        private void map(AzBone bone) {
            for (var child : bone.getChildBones()) {
                parents.put(child, bone);
                map(child);
            }
        }
    }
}
