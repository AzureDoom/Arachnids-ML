package mod.azure.arachnids.client.ik;

import mod.azure.azurelib.common.animation.AzAnimator;
import mod.azure.azurelib.common.animation.cache.AzBoneCache;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

import mod.azure.arachnids.ai.crawl.SurfaceCrawl;

public final class LegIkRig<T extends LivingEntity> {

    private static final Logger LOGGER = LoggerFactory.getLogger("ArachnidsLegIk");

    private static final Vector3fc UP = new Vector3f(0, 1, 0);

    private static final float EPS = 1.0e-6F;

    private final List<Leg> legs;

    @Nullable
    private final String bodyBone;

    private final float maxDrop;

    private final float dropPerLegLength;

    private final float risePerLegLength;

    private final float footRadius;

    private final int airGraceTicks;

    private final float maxRise;

    private final float maxJointBend;

    private final float maxBodyTilt;

    private final float bodyTiltWeight;

    private final float bodyHeightWeight;

    private final float response;

    private final float renderScaleWidth;

    private final float renderScaleHeight;

    private final double maxDistanceSqr;

    private final int iterations;

    private final Predicate<T> activeWhen;

    private final Map<T, Pose> poses = new WeakHashMap<>();

    private LegIkRig(Builder<T> b) {
        this.legs = List.copyOf(b.legs);
        this.bodyBone = b.bodyBone;
        this.maxDrop = b.maxDrop;
        this.dropPerLegLength = b.dropPerLegLength;
        this.risePerLegLength = b.risePerLegLength;
        this.footRadius = b.footRadius;
        this.airGraceTicks = b.airGraceTicks;
        this.maxRise = b.maxRise;
        this.maxJointBend = (float) Math.toRadians(b.maxJointBendDeg);
        this.maxBodyTilt = (float) Math.toRadians(b.maxBodyTiltDeg);
        this.bodyTiltWeight = b.bodyTiltWeight;
        this.bodyHeightWeight = b.bodyHeightWeight;
        this.response = b.response;
        this.renderScaleWidth = b.renderScaleWidth;
        this.renderScaleHeight = b.renderScaleHeight;
        this.maxDistanceSqr = b.maxDistance * b.maxDistance;
        this.iterations = b.iterations;
        this.activeWhen = b.activeWhen;
    }

    public static <T extends LivingEntity> Builder<T> builder() {
        return new Builder<>();
    }

    public record Leg(
        String name,
        String hipBone,
        String footBone,
        @Nullable Vector3fc tipOffsetPixels
    ) {}

    public <E extends T> void apply(AzAnimator<?, E> animator, E entity, float partialTick) {
        var context = animator.context();

        if (context == null) {
            return;
        }

        var cache = context.boneCache();
        var model = cache.getBakedModel();

        if (model == null || cache.isEmpty()) {
            return;
        }

        var pose = poses.computeIfAbsent(entity, e -> new Pose());

        if (pose.model != model) {
            pose.bind(model, this);
        }

        if (pose.legs.isEmpty()) {
            return;
        }

        restoreAnimatedPose(cache, pose);

        var now = entity.tickCount + partialTick;
        var dt = pose.lastTime < 0 ? Float.MAX_VALUE : now - pose.lastTime;
        pose.lastTime = now;

        if (dt < 0 || dt > 20) {
            dt = Float.MAX_VALUE;
        }

        var alpha = dt == Float.MAX_VALUE ? 1F : 1F - (float) Math.exp(-response * dt);

        var ex = Mth.lerp(partialTick, entity.xo, entity.getX());
        var ey = Mth.lerp(partialTick, entity.yo, entity.getY());
        var ez = Mth.lerp(partialTick, entity.zo, entity.getZ());

        updateAirTicks(entity, pose);
        var targetWeight = isActive(entity, pose, ex, ey, ez) ? 1F : 0F;
        pose.weight += (targetWeight - pose.weight) * alpha;

        if (pose.weight < 1.0e-3F) {
            pose.weight = 0;
            pose.primed = false;
            return;
        }

        var yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        var scaleXZ = renderScaleWidth * entity.getScale();
        var scaleY = renderScaleHeight * entity.getScale();

        var crawl = SurfaceCrawl.of(entity);
        pose.tilted = crawl != null && crawl.orientation().isActive(crawl.isClinging());

        if (pose.tilted) {
            var half = (float) crawl.getCrawlHalf();
            crawl.orientation().interpolate(partialTick, pose.surface);
            pose.root.translation(0, half, 0)
                .rotate(pose.surface)
                .translate(0, -half, 0)
                .scale(scaleXZ, scaleY, scaleXZ)
                .rotateY((float) Math.PI);
        } else {
            pose.surface.identity();
            pose.root.identity().scale(scaleXZ, scaleY, scaleXZ).rotateY((float) Math.toRadians(180F - yaw));
        }

        pose.surface.transform(pose.normal.set(0, 1, 0));
        pose.surface.transform(pose.across.set(1, 0, 0));
        pose.surface.transform(pose.along.set(0, 0, 1));
        pose.root.getTranslation(pose.origin);

        pose.bodyReach = 0;

        for (int i = 0; i < pose.legs.size(); i++) {
            var leg = pose.legs.get(i);

            if (leg.lengthModel < 0) {
                leg.lengthModel = measureLeg(pose, leg);
            }

            var legLength = leg.lengthModel * scaleY;
            leg.drop = Math.max(maxDrop, dropPerLegLength * legLength);
            leg.rise = Math.max(maxRise, risePerLegLength * legLength);
            pose.bodyReach = Math.max(pose.bodyReach, leg.drop);

            computeTip(pose, leg, leg.animTip);

            pose.root.transformPosition(leg.animTip, pose.tmpA);
            var height = pose.tmpB.set(pose.tmpA).sub(pose.origin).dot(pose.normal);
            pose.tmpA.fma(-height, pose.normal);

            probe(entity, pose, leg, ex + pose.tmpA.x, ey + pose.tmpA.y, ez + pose.tmpA.z, scaleXZ);

            var targetDy = leg.probeHit ? Mth.clamp((float) leg.probeHeight, -leg.drop, leg.rise) : -leg.drop;

            if (!pose.primed) {
                leg.offset = targetDy;
            } else {
                leg.offset += (targetDy - leg.offset) * alpha;
            }
        }

        pose.primed = true;

        if (pose.body != null) {
            applyBody(pose, scaleY);
        }

        for (var leg : pose.legs) {
            pose.target.set(leg.animTip).add(0, leg.offset * pose.weight / scaleY, 0);
            solveLeg(pose, leg);
        }
    }

    private void updateAirTicks(T entity, Pose pose) {
        if (pose.lastAirTick != entity.tickCount) {
            pose.lastAirTick = entity.tickCount;
            pose.airTicks = entity.onGround() || pose.tilted ? 0 : pose.airTicks + 1;
        }
    }

    private boolean isActive(T entity, Pose pose, double x, double y, double z) {
        if (!activeWhen.test(entity) || pose.airTicks > airGraceTicks) {
            return false;
        }

        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        return camera.getPosition().distanceToSqr(x, y, z) <= maxDistanceSqr;
    }

    private static void restoreAnimatedPose(AzBoneCache cache, Pose pose) {
        for (var bone : pose.touchedBones) {
            if (!cache.wasRotationAnimatedThisFrame(bone)) {
                var s = bone.getInitialAzSnapshot();
                bone.updateRotation(s.getRotX(), s.getRotY(), s.getRotZ());
            }
        }

        if (pose.body != null && !cache.wasPositionAnimatedThisFrame(pose.body)) {
            var s = pose.body.getInitialAzSnapshot();
            pose.body.updatePosition(s.getOffsetX(), s.getOffsetY(), s.getOffsetZ());
        }
    }

    private void probe(T entity, Pose pose, LegState leg, double wx, double wy, double wz, float scaleXZ) {
        var dx = wx - leg.probeX;
        var dy = wy - leg.probeY;
        var dz = wz - leg.probeZ;

        if (
            leg.probeTick == entity.tickCount && dx * dx + dz * dz < 0.04
                && (pose.tilted ? dy * dy < 0.04 : Math.abs(dy) < 0.05)
        ) {
            return;
        }

        leg.probeTick = entity.tickCount;
        leg.probeX = wx;
        leg.probeY = wy;
        leg.probeZ = wz;

        var normal = pose.normal;
        var top = leg.rise + 0.05;
        var bottom = -leg.drop - 0.05;
        leg.probeHit = false;
        leg.probeHeight = -leg.drop;

        var radius = footRadius * scaleXZ;
        var samples = radius > 0 ? FOOTPRINT.length : 1;

        for (int i = 0; i < samples; i++) {
            var across = FOOTPRINT[i][0] * radius;
            var along = FOOTPRINT[i][1] * radius;
            var px = wx + pose.across.x * across + pose.along.x * along;
            var py = wy + pose.across.y * across + pose.along.y * along;
            var pz = wz + pose.across.z * across + pose.along.z * along;
            var hit = entity.level()
                .clip(
                    new ClipContext(
                        new Vec3(px + normal.x * top, py + normal.y * top, pz + normal.z * top),
                        new Vec3(px + normal.x * bottom, py + normal.y * bottom, pz + normal.z * bottom),
                        ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE,
                        entity
                    )
                );

            if (hit.getType() != HitResult.Type.BLOCK) {
                continue;
            }

            var point = hit.getLocation();
            var height = (point.x - px) * normal.x + (point.y - py) * normal.y + (point.z - pz) * normal.z;

            if (!leg.probeHit || height > leg.probeHeight) {
                leg.probeHit = true;
                leg.probeHeight = height;
            }
        }
    }

    private static final double[][] FOOTPRINT = { { 0, 0 }, { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

    private static float measureLeg(Pose pose, LegState leg) {
        var length = 0F;
        var previous = new Vector3f();

        for (int j = 0; j < leg.chain.length; j++) {
            jointFrame(pose, leg.chain[j], pose.mA);
            var origin = pose.mA.getTranslation(new Vector3f());

            if (j > 0) {
                length += origin.distance(previous);
            }

            previous.set(origin);
        }

        jointFrame(pose, leg.chain[leg.chain.length - 1], pose.mA);
        var tip = pose.mA.transformPosition(new Vector3f(leg.tipLocal));
        return length + tip.distance(previous);
    }

    private void applyBody(Pose pose, float scaleY) {
        double sxx = 0, sxz = 0, szz = 0, sx = 0, sz = 0, n = 0, sxy = 0, szy = 0, sy = 0;

        for (var leg : pose.legs) {
            if (!leg.probeHit) {
                continue;
            }

            double x = leg.animTip.x, z = leg.animTip.z, y = leg.offset / scaleY;
            sxx += x * x;
            sxz += x * z;
            szz += z * z;
            sx += x;
            sz += z;
            sxy += x * y;
            szy += z * y;
            sy += y;
            n++;
        }

        if (n == 0) {
            return;
        }

        double a = 0, b = 0, c = sy / n;

        if (n >= 3) {
            var det = sxx * (szz * n - sz * sz) - sxz * (sxz * n - sz * sx) + sx * (sxz * sz - szz * sx);

            if (Math.abs(det) > 1.0e-9) {
                a = (sxy * (szz * n - sz * sz) - sxz * (szy * n - sz * sy) + sx * (szy * sz - szz * sy)) / det;
                b = (sxx * (szy * n - sy * sz) - sxy * (sxz * n - sz * sx) + sx * (sxz * sy - szy * sx)) / det;
                c = (sxx * (szz * sy - sz * szy) - sxz * (sxz * sy - sz * sxy) + sx * (sxz * szy - szz * sxy)) / det;
            }
        }

        var body = pose.body;
        jointFrame(pose, body, pose.mA);
        pose.mA.getNormalizedRotation(pose.qBody);
        parentRotation(pose, body, pose.qParent);
        pose.tmpA.set((float) -a, 1F, (float) -b).normalize();
        UP.cross(pose.tmpA, pose.tmpB);
        var axisLen = pose.tmpB.length();

        if (axisLen > EPS && bodyTiltWeight > 0) {
            var angle = (float) Math.acos(Mth.clamp(pose.tmpA.y, -1F, 1F));
            angle = Math.min(angle, maxBodyTilt) * bodyTiltWeight * pose.weight;
            pose.tmpB.div(axisLen);
            pose.qDelta.fromAxisAngleRad(pose.tmpB.x, pose.tmpB.y, pose.tmpB.z, angle);
            pose.qLocal.set(pose.qParent).conjugate().mul(pose.qDelta).mul(pose.qBody);
            writeEuler(body, pose.qLocal, pose.m3);
        }

        if (bodyHeightWeight > 0) {
            var reach = Math.max(maxDrop, pose.bodyReach) / scaleY;
            var dy = Mth.clamp((float) c, -reach, reach * 0.5F) * bodyHeightWeight * pose.weight;
            pose.tmpA.set(0, dy, 0);
            pose.qParent.conjugate(pose.qLocal).transform(pose.tmpA);
            body.updatePosition(
                body.getPosX() - pose.tmpA.x * 16F,
                body.getPosY() + pose.tmpA.y * 16F,
                body.getPosZ() + pose.tmpA.z * 16F
            );
        }
    }

    private void solveLeg(Pose pose, LegState leg) {
        var chain = leg.chain;
        var count = chain.length;

        for (int j = 0; j < count; j++) {
            jointFrame(pose, chain[j], pose.mA);
            pose.mA.getTranslation(pose.origins[j]);
            pose.mA.getNormalizedRotation(pose.rots[j]);
            pose.bend[j] = 0;

            if (j == count - 1) {
                pose.mA.transformPosition(leg.tipLocal, pose.tip);
            }
        }

        parentRotation(pose, chain[0], pose.qParent);

        var target = pose.target;

        for (int iter = 0; iter < iterations; iter++) {
            if (pose.tip.distanceSquared(target) < 1.0e-5F) {
                break;
            }

            for (int j = count - 1; j >= 0; j--) {
                var origin = pose.origins[j];
                var toTip = pose.tmpA.set(pose.tip).sub(origin);
                var toTarget = pose.tmpB.set(target).sub(origin);

                var axis = UP.cross(toTip, pose.tmpC);

                if (axis.lengthSquared() < EPS) {
                    UP.cross(toTarget, axis);

                    if (axis.lengthSquared() < EPS) {
                        continue;
                    }
                }

                axis.normalize();

                toTip.fma(-axis.dot(toTip), axis);
                toTarget.fma(-axis.dot(toTarget), axis);

                if (toTip.lengthSquared() < EPS || toTarget.lengthSquared() < EPS) {
                    continue;
                }

                var cross = toTip.cross(toTarget, pose.tmpD);
                var angle = (float) Math.atan2(axis.dot(cross), toTip.dot(toTarget));

                var clamped = Mth.clamp(pose.bend[j] + angle, -maxJointBend, maxJointBend);
                angle = clamped - pose.bend[j];

                if (Math.abs(angle) < 1.0e-6F) {
                    continue;
                }

                pose.bend[j] = clamped;
                pose.qDelta.fromAxisAngleRad(axis.x, axis.y, axis.z, angle);

                pose.rots[j].premul(pose.qDelta);

                for (int k = j + 1; k < count; k++) {
                    rotateAbout(pose.origins[k], origin, pose.qDelta, pose.tmpD);
                    pose.rots[k].premul(pose.qDelta);
                }

                rotateAbout(pose.tip, origin, pose.qDelta, pose.tmpD);
            }
        }

        for (int j = 0; j < count; j++) {
            if (pose.bend[j] == 0) {
                continue;
            }

            var parent = j == 0 ? pose.qParent : pose.rots[j - 1];
            pose.qLocal.set(parent).conjugate().mul(pose.rots[j]);
            writeEuler(chain[j], pose.qLocal, pose.m3);
        }
    }

    private static void rotateAbout(Vector3f point, Vector3f origin, Quaternionf q, Vector3f scratch) {
        scratch.set(point).sub(origin);
        q.transform(scratch);
        point.set(origin).add(scratch);
    }

    private static void jointFrame(Pose pose, AzBone bone, Matrix4f out) {
        var parent = pose.parents.get(bone);

        if (parent == null) {
            out.identity();
        } else {
            jointFrame(pose, parent, out);
            out.translate(-parent.getPivotX() / 16F, -parent.getPivotY() / 16F, -parent.getPivotZ() / 16F);
        }

        out.translate(-bone.getPosX() / 16F, bone.getPosY() / 16F, bone.getPosZ() / 16F)
            .translate(bone.getPivotX() / 16F, bone.getPivotY() / 16F, bone.getPivotZ() / 16F)
            .rotateZ(bone.getRotZ())
            .rotateY(bone.getRotY())
            .rotateX(bone.getRotX())
            .scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
    }

    private static void parentRotation(Pose pose, AzBone bone, Quaternionf out) {
        var parent = pose.parents.get(bone);

        if (parent == null) {
            out.identity();
            return;
        }

        jointFrame(pose, parent, pose.mB);
        pose.mB.getNormalizedRotation(out);
    }

    private static void computeTip(Pose pose, LegState leg, Vector3f out) {
        jointFrame(pose, leg.chain[leg.chain.length - 1], pose.mA);
        pose.mA.transformPosition(leg.tipLocal, out);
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

    private static final class LegState {

        final String name;

        final AzBone[] chain;

        final Vector3f tipLocal;

        final Vector3f animTip = new Vector3f();

        float offset;

        int probeTick = Integer.MIN_VALUE;

        double probeX, probeY, probeZ, probeHeight;

        boolean probeHit;

        float lengthModel = -1;

        float drop, rise;

        LegState(String name, AzBone[] chain, Vector3f tipLocal) {
            this.name = name;
            this.chain = chain;
            this.tipLocal = tipLocal;
        }
    }

    private static final class Pose {

        @Nullable
        AzBakedModel model;

        final Map<AzBone, AzBone> parents = new IdentityHashMap<>();

        List<LegState> legs = Collections.emptyList();

        final List<AzBone> touchedBones = new ArrayList<>();

        @Nullable
        AzBone body;

        float weight;

        float lastTime = -1;

        boolean primed;

        boolean tilted;

        final Quaternionf surface = new Quaternionf();

        final Vector3f normal = new Vector3f(), across = new Vector3f(), along = new Vector3f(), origin =
            new Vector3f();

        float bodyReach;

        int airTicks;

        int lastAirTick = Integer.MIN_VALUE;

        Vector3f[] origins = new Vector3f[0];

        Quaternionf[] rots = new Quaternionf[0];

        float[] bend = new float[0];

        final Matrix4f root = new Matrix4f(), mA = new Matrix4f(), mB = new Matrix4f();

        final Matrix3f m3 = new Matrix3f();

        final Vector3f tip = new Vector3f(), target = new Vector3f();

        final Vector3f tmpA = new Vector3f(), tmpB = new Vector3f(), tmpC = new Vector3f(), tmpD = new Vector3f();

        final Quaternionf qParent = new Quaternionf(), qDelta = new Quaternionf(), qLocal = new Quaternionf(),
            qBody = new Quaternionf();

        void bind(AzBakedModel model, LegIkRig<?> rig) {
            this.model = model;
            parents.clear();
            touchedBones.clear();
            primed = false;

            for (var top : model.getTopLevelBones()) {
                mapParents(top);
            }

            var resolved = new ArrayList<LegState>();
            var maxChain = 0;

            for (var leg : rig.legs) {
                var hip = model.getBoneOrNull(leg.hipBone());
                var foot = model.getBoneOrNull(leg.footBone());

                if (hip == null || foot == null) {
                    LOGGER.warn(
                        "Leg IK '{}': missing bone {}",
                        leg.name(),
                        hip == null ? leg.hipBone() : leg.footBone()
                    );
                    continue;
                }

                var chain = new ArrayList<AzBone>();

                for (var b = foot; b != null; b = parents.get(b)) {
                    chain.add(b);

                    if (b == hip) {
                        break;
                    }
                }

                if (chain.get(chain.size() - 1) != hip) {
                    LOGGER.warn("Leg IK '{}': {} is not an ancestor of {}", leg.name(), leg.hipBone(), leg.footBone());
                    continue;
                }

                Collections.reverse(chain);

                var tip = leg.tipOffsetPixels() != null
                    ? new Vector3f(leg.tipOffsetPixels()).div(16F)
                    : autoTip(foot);

                resolved.add(new LegState(leg.name(), chain.toArray(AzBone[]::new), tip));
                touchedBones.addAll(chain);
                maxChain = Math.max(maxChain, chain.size());
            }

            legs = resolved;
            body = rig.bodyBone == null ? null : model.getBoneOrNull(rig.bodyBone);

            if (rig.bodyBone != null && body == null) {
                LOGGER.warn("Leg IK: missing body bone {}", rig.bodyBone);
            }

            if (body != null && !touchedBones.contains(body)) {
                touchedBones.add(body);
            }

            origins = new Vector3f[maxChain];
            rots = new Quaternionf[maxChain];
            bend = new float[maxChain];

            for (int i = 0; i < maxChain; i++) {
                origins[i] = new Vector3f();
                rots[i] = new Quaternionf();
            }
        }

        private void mapParents(AzBone bone) {
            for (var child : bone.getChildBones()) {
                parents.put(child, bone);
                mapParents(child);
            }
        }

        private static Vector3f autoTip(AzBone foot) {
            var px = foot.getPivotX() / 16F;
            var py = foot.getPivotY() / 16F;
            var pz = foot.getPivotZ() / 16F;
            var best = new Vector3f();
            var bestDist = -1F;
            var p = new Vector3f();

            for (var cube : foot.getCubes()) {
                var transform = cube.transform();

                for (var quad : cube.quads()) {
                    if (quad == null) {
                        continue;
                    }

                    for (var vertex : quad.vertices()) {
                        p.set(vertex.position());

                        if (!transform.identity()) {
                            transform.pose().transformPosition(p);
                        }

                        p.sub(px, py, pz);
                        var d = p.lengthSquared();

                        if (d > bestDist) {
                            bestDist = d;
                            best.set(p);
                        }
                    }
                }
            }

            return best;
        }
    }

    public static final class Builder<T extends LivingEntity> {

        private final List<Leg> legs = new ArrayList<>();

        @Nullable
        private String bodyBone;

        private float maxDrop = 1.25F;

        private float dropPerLegLength;

        private float risePerLegLength;

        private float footRadius;

        private int airGraceTicks = 6;

        private float maxRise = 0.75F;

        private float maxJointBendDeg = 70F;

        private float maxBodyTiltDeg = 20F;

        private float bodyTiltWeight = 0.75F;

        private float bodyHeightWeight = 0.35F;

        private float response = 0.6F;

        private float renderScaleWidth = 1F;

        private float renderScaleHeight = 1F;

        private double maxDistance = 48;

        private int iterations = 6;

        private Predicate<T> activeWhen = e -> e.isAlive() && !e.isPassenger();

        public Builder<T> leg(String name, String hipBone, String footBone) {
            legs.add(new Leg(name, hipBone, footBone, null));
            return this;
        }

        public Builder<T> leg(String name, String hipBone, String footBone, float tipX, float tipY, float tipZ) {
            legs.add(new Leg(name, hipBone, footBone, new Vector3f(tipX, tipY, tipZ)));
            return this;
        }

        public Builder<T> body(String bone) {
            this.bodyBone = bone;
            return this;
        }

        public Builder<T> reach(float maxDrop, float maxRise) {
            this.maxDrop = maxDrop;
            this.maxRise = maxRise;
            return this;
        }

        public Builder<T> reachFromLegLength(float drop, float rise) {
            this.dropPerLegLength = drop;
            this.risePerLegLength = rise;
            return this;
        }

        public Builder<T> footRadius(float blocks) {
            this.footRadius = blocks;
            return this;
        }

        public Builder<T> airGrace(int ticks) {
            this.airGraceTicks = ticks;
            return this;
        }

        public Builder<T> maxJointBend(float degrees) {
            this.maxJointBendDeg = degrees;
            return this;
        }

        public Builder<T> bodyTilt(float maxDegrees, float weight) {
            this.maxBodyTiltDeg = maxDegrees;
            this.bodyTiltWeight = weight;
            return this;
        }

        public Builder<T> bodyHeight(float weight) {
            this.bodyHeightWeight = weight;
            return this;
        }

        public Builder<T> response(float perTick) {
            this.response = perTick;
            return this;
        }

        public Builder<T> renderScale(float width, float height) {
            this.renderScaleWidth = width;
            this.renderScaleHeight = height;
            return this;
        }

        public Builder<T> maxDistance(double blocks) {
            this.maxDistance = blocks;
            return this;
        }

        public Builder<T> iterations(int iterations) {
            this.iterations = iterations;
            return this;
        }

        public Builder<T> activeWhen(Predicate<T> predicate) {
            this.activeWhen = predicate;
            return this;
        }

        public LegIkRig<T> build() {
            return new LegIkRig<>(this);
        }
    }
}
