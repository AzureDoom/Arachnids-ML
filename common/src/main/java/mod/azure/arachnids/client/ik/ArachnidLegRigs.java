package mod.azure.arachnids.client.ik;

import net.minecraft.world.entity.PathfinderMob;

import mod.azure.arachnids.mob.plasmabug.PlasmaBug;
import mod.azure.arachnids.mob.scorpionbug.ScorpionBug;
import mod.azure.arachnids.mob.tankerbug.TankerBug;

public final class ArachnidLegRigs {

    public static final LegIkRig<PathfinderMob> WARRIOR_WORKER = LegIkRig.<PathfinderMob>builder()
        .body("core")
        .leg("left_front", "lLeg1_1", "lLeg1_4")
        .leg("right_front", "rLeg1_5", "rLeg1_8")
        .leg("left_rear", "lLeg2_1", "lLeg2_4")
        .leg("right_rear", "rLeg2_1", "rLeg2_4")
        .reach(1.25F, 0.75F)
        .maxJointBend(70)
        .bodyTilt(20, 0.75F)
        .bodyHeight(0.35F)
        .build();

    public static final LegIkRig<TankerBug> TANKER = LegIkRig.<TankerBug>builder()
        .body("main")
        .leg("left_arm_front", "lArm1_1", "lHand1_Finger1")
        .leg("right_arm_front", "rArm1_1", "rhand1_Finger1")
        .leg("left_arm_rear", "lArm2_1", "lHand2_Finger1")
        .leg("right_arm_rear", "rArm2_1", "rHand2_Finger1")
        .leg("left_leg_1", "lLeg1_1", "lLeg1_3")
        .leg("right_leg_1", "rLeg1_1", "rLeg1_3")
        .leg("left_leg_2", "lLeg2_1", "lLeg2_3")
        .leg("right_leg_2", "rLeg2_1", "rLeg2_3")
        .leg("left_leg_3", "lLeg3_1", "lLeg3_3")
        .leg("right_leg_3", "rLeg3_1", "rLeg3_3")
        .leg("left_leg_4", "lLeg4_1", "lLeg4_3")
        .leg("right_leg_4", "rLeg4_1", "rLeg4_3")
        .reach(1.5F, 1.0F)
        .reachFromLegLength(0.5F, 0.35F)
        .footRadius(0.4F)
        .maxJointBend(90)
        .iterations(10)
        .bodyTilt(30, 0.85F)
        .bodyHeight(0.6F)
        .response(0.45F)
        .build();

    public static final LegIkRig<ScorpionBug> SCORPION = LegIkRig.<ScorpionBug>builder()
        .body("thighs")
        .leg("left_front", "lLeg1_1", "lLeg1_3")
        .leg("right_front", "rLeg1_1", "rLeg1_3")
        .leg("left_rear", "lLeg2_1", "lLeg2_3")
        .leg("right_rear", "rLeg2_1", "rLeg2_3")
        .reach(1.5F, 1.0F)
        .reachFromLegLength(0.5F, 0.35F)
        .footRadius(0.4F)
        .maxJointBend(90)
        .iterations(10)
        .bodyTilt(32, 0.85F)
        .bodyHeight(0.6F)
        .response(0.5F)
        .build();

    public static final LegIkRig<PlasmaBug> PLASMA = LegIkRig.<PlasmaBug>builder()
        .body("body")
        .leg("left_1", "lLeg1_1", "lLeg1_Foot")
        .leg("right_1", "rLeg1_1", "rLeg1_Foot")
        .leg("left_2", "lLeg2_1", "lLeg2_Foot")
        .leg("right_2", "rLeg2_1", "rLeg2_Foot")
        .leg("left_3", "lLeg3_1", "lLeg3_Foot")
        .leg("right_3", "rLeg3_1", "rLeg3_Foot")
        .leg("left_4", "lLeg4_1", "lLeg4_Foot")
        .leg("right_4", "rLeg4_1", "rLeg4_Foot")
        .reach(1.5F, 1.0F)
        .reachFromLegLength(0.5F, 0.35F)
        .footRadius(0.4F)
        .maxJointBend(90)
        .iterations(10)
        .bodyTilt(30, 0.85F)
        .bodyHeight(0.6F)
        .response(0.45F)
        .build();

    private ArachnidLegRigs() {}
}
