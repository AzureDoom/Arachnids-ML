package mod.azure.arachnids.mob;

import mod.azure.azurelib.common.hitbox.AzHitboxSet;

public final class ArachnidHitboxes {

    public static final String WEAK_POINT = "weak_point";

    public static final String HEAD = "head";

    public static final String LEG = "leg";

    public static final String WING = "wing";

    public static final String ARMOR = "armor";

    public static final String PINCER = "pincer";

    public static final String PROBOSCIS = "proboscis";

    public static final String TAIL = "tail";

    public static final String PLASMA_SAC = "plasma_sac";

    private static final float LEG_MULTIPLIER = 0.5F;

    private static final float WING_MULTIPLIER = 0.5F;

    private static final float ARMOR_MULTIPLIER = 0.5F;

    private static final float FACE_MULTIPLIER = 2.0F;

    public static final AzHitboxSet WARRIOR_WORKER = AzHitboxSet.builder()
        .add("core")
        .add("body", "head", h -> h)
        .add("topJaw1", h -> h.tag(HEAD))
        .add("topJaw2", h -> h.tag(HEAD))
        .add("lowJaw", h -> h.tag(HEAD))
        .add("lLeg1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_4", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_5", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_6", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_7", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_8", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_4", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_4", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .build();

    public static final AzHitboxSet HOPPER = AzHitboxSet.builder()
        .add("core")
        .add("body", "head", h -> h)
        .add("topJaw1", h -> h.tag(HEAD))
        .add("topJaw2", h -> h.tag(HEAD))
        .add("lowJaw2", h -> h.tag(HEAD))
        .add("lowJaw3", h -> h.tag(HEAD))
        .add("lWing2", h -> h.inflate(0.5F).damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("rWing2", h -> h.inflate(0.5F).damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lLeg1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_4", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_5", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_6", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_7", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_8", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_4", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_4", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .build();

    public static final AzHitboxSet BRAIN_BUG = AzHitboxSet.builder()
        .add(
            "face",
            "mouth",
            h -> h.anchorAtPivot()
                .size(19, 17, 4)
                .offset(-0.5F, 3.6F, -1)
                .damageMultiplier(FACE_MULTIPLIER)
                .tag(WEAK_POINT)
        )
        .add("brainSucker1", h -> h.inflate(1).tag(PROBOSCIS))
        .add(
            "brainSucker2",
            h -> h.anchorAtPivot()
                .size(4, 20, 5.5F)
                .offset(0, -9.9F, 1.5F)
                .tag(PROBOSCIS)
        )
        .add("brain", "main", h -> h.anchorAtPivot().size(38, 55, 30).offset(0, 27.5F, -16))
        .add("base", "main", h -> h.anchorAtPivot().size(34, 8, 35).offset(0, -4, -17.5F))
        .add(
            "body00_lower",
            "body00",
            h -> h.anchorAtPivot().size(30, 27, 29).offset(0, 5.5F, 14.25F)
        )
        .add(
            "body00_upper",
            "body00",
            h -> h.anchorAtPivot().size(36, 41, 30).offset(0, 26.5F, 14)
        )
        .add("body01")
        .add("body02")
        .add(
            "plate_front_l",
            "bone",
            h -> h.anchorAtPivot()
                .size(5, 43, 28)
                .offset(21.5F, 0.5F, 1)
                .damageMultiplier(ARMOR_MULTIPLIER)
                .tag(ARMOR)
        )
        .add(
            "plate_front_r",
            "bone",
            h -> h.anchorAtPivot()
                .size(5, 43, 28)
                .offset(-21.5F, 0.5F, 1)
                .damageMultiplier(ARMOR_MULTIPLIER)
                .tag(ARMOR)
        )
        .add(
            "plate_mid_l",
            "bone2",
            h -> h.anchorAtPivot()
                .size(4, 32, 30)
                .offset(20, 23, 14)
                .damageMultiplier(ARMOR_MULTIPLIER)
                .tag(ARMOR)
        )
        .add(
            "plate_mid_r",
            "bone2",
            h -> h.anchorAtPivot()
                .size(4, 32, 30)
                .offset(-20, 23, 14)
                .damageMultiplier(ARMOR_MULTIPLIER)
                .tag(ARMOR)
        )
        .add(
            "plate_rear_l",
            "bone3",
            h -> h.anchorAtPivot()
                .size(5, 24, 18)
                .offset(17.5F, 19, 9)
                .damageMultiplier(ARMOR_MULTIPLIER)
                .tag(ARMOR)
        )
        .add(
            "plate_rear_r",
            "bone3",
            h -> h.anchorAtPivot()
                .size(5, 24, 18)
                .offset(-17.5F, 19, 9)
                .damageMultiplier(ARMOR_MULTIPLIER)
                .tag(ARMOR)
        )
        .add("lPinsir1", h -> h.tag(PINCER))
        .add(
            "lPinsir2",
            h -> h.anchorAtPivot()
                .size(4, 8.7F, 9.6F)
                .offset(0, -3.8F, -3.5F)
                .tag(PINCER)
        )
        .add(
            "lPinsir3",
            h -> h.anchorAtPivot()
                .size(3, 11.9F, 6.4F)
                .offset(0, 5.9F, -1.4F)
                .tag(PINCER)
        )
        .add("lPinsir4", h -> h.inflate(1).tag(PINCER))
        .add("rPinsir1", h -> h.tag(PINCER))
        .add(
            "rPinsir2",
            h -> h.anchorAtPivot()
                .size(4, 8.7F, 9.6F)
                .offset(0, -3.8F, -3.5F)
                .tag(PINCER)
        )
        .add(
            "rPinsir3",
            h -> h.anchorAtPivot()
                .size(3, 11.9F, 6.4F)
                .offset(0, 5.9F, -1.4F)
                .tag(PINCER)
        )
        .add("rPinsir4", h -> h.inflate(1).tag(PINCER))
        .add("lLeg1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg5_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg5_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg5_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg5_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg5_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg5_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .build();

    public static final AzHitboxSet TANKER = AzHitboxSet.builder()
        .add("main")
        .add("chest")
        .add("neck", h -> h.tag(HEAD))
        .add("head", h -> h.tag(HEAD))
        .add(
            "head_underside",
            "head",
            h -> h.anchorAtPivot().size(30, 4, 22).offset(-2, -19.5F, -13).tag(WEAK_POINT).tag(HEAD)
        )
        .add(
            "back_weakpoint",
            "main",
            h -> h.anchorAtPivot().size(14, 4, 14).offset(0, 17, 38).tag(WEAK_POINT)
        )
        .add("lAntenna", h -> h.inflate(1).tag(HEAD))
        .add("rAntenna", h -> h.inflate(1).tag(HEAD))
        .add("lSmallArm1", h -> h.inflate(1).tag(HEAD))
        .add("lSmallArm2", h -> h.inflate(1).tag(HEAD))
        .add("rSmallArm1", h -> h.inflate(1).tag(HEAD))
        .add("rSmallArm2", h -> h.inflate(1).tag(HEAD))
        .add("lArm1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lArm1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lArm1_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lHand1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lArm2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lArm2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lArm2_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lhand2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rArm1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rArm1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rArm1_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rHand1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rArm2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rArm2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rArm2_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rhand2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_1", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_2", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .build();

    public static final AzHitboxSet SCORPION = AzHitboxSet.builder()
        .add("thighs")
        .add("chest")
        .add("head", h -> h.tag(HEAD))
        .add("lJaw", h -> h.tag(HEAD))
        .add("rJaw", h -> h.tag(HEAD))
        .add("lArm1", h -> h.tag(PINCER))
        .add("lArm2", h -> h.tag(PINCER))
        .add("lArm3", h -> h.tag(PINCER))
        .add("rArm1", h -> h.tag(PINCER))
        .add("rArm2", h -> h.tag(PINCER))
        .add("rArm3", h -> h.tag(PINCER))
        .add("tail1", h -> h.tag(TAIL))
        .add("tail2", h -> h.tag(TAIL))
        .add("tail3", h -> h.tag(TAIL))
        .add("tail4", h -> h.tag(TAIL))
        .add("tail5", h -> h.tag(TAIL))
        .add("tail6", h -> h.tag(TAIL))
        .add("stinger", h -> h.tag(TAIL))
        .add("lLeg1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_3", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .build();

    public static final AzHitboxSet PLASMA = AzHitboxSet.builder()
        .add("body")
        .add("neck", h -> h.tag(HEAD))
        .add("head", h -> h.tag(HEAD))
        .add("Butt", h -> h.tag(PLASMA_SAC))
        .add("Butt2", h -> h.tag(PLASMA_SAC))
        .add("Butt3", h -> h.tag(PLASMA_SAC))
        .add("Butt4", h -> h.tag(PLASMA_SAC))
        .add("Butt5", h -> h.tag(PLASMA_SAC))
        .add("Butt6", h -> h.tag(PLASMA_SAC))
        .add("Butt7", h -> h.tag(PLASMA_SAC))
        .add("lWing1", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lWing2", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lWing3", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("rWing1", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("rWing2", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("rWing3", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lowWing1", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lowWing2", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lowWing3", h -> h.damageMultiplier(WING_MULTIPLIER).tag(WING))
        .add("lLeg1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg1_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg2_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg3_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("lLeg4_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg1_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg2_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg3_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_1", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_2", h -> h.damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_3", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .add("rLeg4_Foot", h -> h.inflate(1).damageMultiplier(LEG_MULTIPLIER).tag(LEG))
        .build();

    private ArachnidHitboxes() {}
}
