package mod.azure.arachnids.config;

import mod.azure.azurelib.common.config.Config;
import mod.azure.azurelib.common.config.Configurable;

import mod.azure.arachnids.CommonMod;

@Config(id = CommonMod.MOD_ID)
public class ArachnidsConfig {

    @Configurable
    public boolean debugPathingParticlesEnabled = false;

    @Configurable
    @Configurable.Synchronized
    public EntityConfigs entityConfigs = new EntityConfigs();

    @Configurable
    @Configurable.Comment("Tanker Bug: slow armoured siege bug with a flamethrower, stomp and burrow ambush")
    public TankerConfigs tankerBug = new TankerConfigs();

    @Configurable
    @Configurable.Comment("Plasma Bug: long range artillery bug")
    public PlasmaConfigs plasmaBug = new PlasmaConfigs();

    @Configurable
    @Configurable.Comment("Scorpion Bug: armoured direct-fire bug with a tail plasma cannon and pincers")
    public ScorpionConfigs scorpionBug = new ScorpionConfigs();

    @Configurable
    @Configurable.Comment("Heavy bugs (Tanker, Plasma, Scorpion) only appear as part of a Brain Bug colony")
    public ColonyConfigs colonyConfigs = new ColonyConfigs();

    public static class EntityConfigs {

        @Configurable
        @Configurable.Synchronized
        public float brainBugHealth = 200F;

        @Configurable
        @Configurable.Synchronized
        public float brainBugAttackDamage = 3F;

        @Configurable
        @Configurable.Synchronized
        public float chariotBugHealth = 10F;

        @Configurable
        @Configurable.Synchronized
        public float chariotBugAttackDamage = 1F;

        @Configurable
        @Configurable.Synchronized
        public float hopperBugHealth = 40F;

        @Configurable
        @Configurable.Synchronized
        public float hopperBugAttackDamage = 9F;

        @Configurable
        @Configurable.Synchronized
        public double hopperBugKnockbackRes = 0.8D;

        @Configurable
        @Configurable.Synchronized
        public float warriorBugHealth = 60F;

        @Configurable
        @Configurable.Synchronized
        public float warriorBugAttackDamage = 10F;

        @Configurable
        @Configurable.Synchronized
        public float warriorBugArmor = 14F;

        @Configurable
        @Configurable.Synchronized
        public float warriorBugArmorToughness = 4F;

        @Configurable
        @Configurable.Synchronized
        public double warriorBugKnockbackRes = 0.8D;

        @Configurable
        @Configurable.Synchronized
        public float workerBugHealth = 20F;

        @Configurable
        @Configurable.Synchronized
        public float workerBugAttackDamage = 7F;
    }

    public static class HeavyBugConfigs {

        @Configurable
        public float health = 200F;

        @Configurable
        public float armor = 20F;

        @Configurable
        public float armorToughness = 8F;

        @Configurable
        @Configurable.DecimalRange(min = 0, max = 1)
        public double knockbackResistance = 0.9D;

        @Configurable
        @Configurable.Comment("Ground speed in blocks per tick while pursuing")
        @Configurable.DecimalRange(min = 0, max = 1)
        public double moveSpeed = 0.12D;

        @Configurable
        @Configurable.Comment("Maximum body turn rate in degrees per tick")
        @Configurable.DecimalRange(min = 0.5, max = 45)
        public float turnSpeed = 3F;

        @Configurable
        @Configurable.Comment("Radius used to look for targets")
        @Configurable.DecimalRange(min = 4, max = 128)
        public double detectionRange = 32D;

        @Configurable
        @Configurable.Comment("Targets further away than this are dropped")
        @Configurable.DecimalRange(min = 4, max = 160)
        public double pursuitRange = 48D;

        @Configurable
        @Configurable.Comment("Ticks between full target rescans (higher is cheaper)")
        @Configurable.Range(min = 1, max = 200)
        public int retargetInterval = 20;

        @Configurable
        @Configurable.Comment("Damage multiplier for explosion damage")
        @Configurable.DecimalRange(min = 0, max = 10)
        public float explosionDamageMultiplier = 1.5F;

        @Configurable
        @Configurable.Comment("Damage multiplier for hits from behind (more than 120 degrees off the facing)")
        @Configurable.DecimalRange(min = 0, max = 10)
        public float rearDamageMultiplier = 1.0F;

        @Configurable
        @Configurable.Comment("Damage multiplier for hits from the side (60-120 degrees off the facing)")
        @Configurable.DecimalRange(min = 0, max = 10)
        public float sideDamageMultiplier = 1.0F;

        @Configurable
        @Configurable.Comment("Push smaller entities out of the way using the body hitboxes")
        public boolean pushSmallEntities = true;

        @Configurable
        @Configurable.Comment("Entities wider than this are not pushed")
        public float pushMaxEntityWidth = 1.5F;

        @Configurable
        public float pushStrength = 0.35F;
    }

    public static class TankerConfigs extends HeavyBugConfigs {

        public TankerConfigs() {
            health = 300F;
            armor = 24F;
            armorToughness = 12F;
            knockbackResistance = 1.0D;
            moveSpeed = 0.11D;
            turnSpeed = 2.5F;
            detectionRange = 32D;
            pursuitRange = 48D;
            explosionDamageMultiplier = 2.0F;
        }

        @Configurable
        @Configurable.Comment(
            "Flamethrower damage per pulse (applied every flameDamageInterval ticks while inside the stream)"
        )
        public float flameDamage = 4F;

        @Configurable
        @Configurable.Range(min = 1, max = 40)
        public int flameDamageInterval = 5;

        @Configurable
        @Configurable.Comment("Seconds a target burns after being caught in the stream")
        public float flameIgniteSeconds = 6F;

        @Configurable
        @Configurable.DecimalRange(min = 4, max = 48)
        public double flameRange = 24D;

        @Configurable
        @Configurable.Comment(
            "Minimum distance from the antennae (the nozzle) to the target; anything closer gets stomped instead"
        )
        @Configurable.DecimalRange(min = 2, max = 48)
        public double flameMinRange = 6D;

        @Configurable
        @Configurable.Comment("How fast the stream re-aims at the target while firing, degrees per tick")
        public float flameAimSpeed = 1.5F;

        @Configurable
        @Configurable.Comment("Half-angle of the side-to-side sweep while firing, degrees")
        public float flameSweepAngle = 12F;

        @Configurable
        @Configurable.Range(min = 0, max = 2400)
        public int flameCooldown = 120;

        @Configurable
        @Configurable.Comment("Let the flamethrower set blocks on fire (also requires mobGriefing)")
        public boolean flameIgnitesBlocks = false;

        @Configurable
        public float stompDamage = 18F;

        @Configurable
        @Configurable.DecimalRange(min = 1, max = 12)
        public double stompRadius = 4.5D;

        @Configurable
        @Configurable.Comment("Stomp when the target is this close to the front legs, or next to / under the body")
        public double stompTriggerRange = 5.5D;

        @Configurable
        public float stompKnockback = 1.6F;

        @Configurable
        @Configurable.Range(min = 0, max = 2400)
        public int stompCooldown = 60;

        @Configurable
        @Configurable.Comment("Damage multiplier for the head underside and back weak points")
        public float weakPointMultiplier = 2.5F;

        @Configurable
        @Configurable.Comment("Fraction of armour ignored by weak point hits (0 = none, 1 = all)")
        @Configurable.DecimalRange(min = 0, max = 1)
        public float weakPointArmorBypass = 0.75F;

        @Configurable
        @Configurable.Comment("Enables burrowing / ambush emergence")
        public boolean burrowEnabled = true;

        @Configurable
        @Configurable.Comment("Chance a tanker spawned by a colony starts burrowed, guarding the hive in ambush")
        @Configurable.DecimalRange(min = 0, max = 1)
        public float burrowAmbushSpawnChance = 0.35F;

        @Configurable
        @Configurable.Comment("A burrowed tanker emerges when a target comes within this range")
        public double burrowTriggerRange = 12D;

        @Configurable
        @Configurable.Comment(
            "Re-burrow after being without a target for burrowIdleTicks (off = only scripted/spawn ambushes)"
        )
        public boolean reburrowWhenIdle = false;

        @Configurable
        @Configurable.Range(min = 100, max = 24000)
        public int burrowIdleTicks = 1200;

        @Configurable
        @Configurable.Comment("Strength of the camera shake when emerging")
        public float emergeShakeIntensity = 1.2F;

        @Configurable
        public double emergeShakeRadius = 32D;
    }

    public static class PlasmaConfigs extends HeavyBugConfigs {

        public PlasmaConfigs() {
            health = 160F;
            armor = 22F;
            armorToughness = 8F;
            knockbackResistance = 1.0D;
            moveSpeed = 0.045D;
            turnSpeed = 2F;
            detectionRange = 64D;
            pursuitRange = 80D;
            retargetInterval = 40;
        }

        @Configurable
        public float artilleryDirectDamage = 20F;

        @Configurable
        @Configurable.Comment("Explosion radius of the artillery shell")
        public float artilleryExplosionPower = 3.5F;

        @Configurable
        @Configurable.Comment("Artillery shells break blocks (also requires mobGriefing)")
        public boolean artilleryBreaksBlocks = false;

        @Configurable
        public boolean artillerySetsFire = false;

        @Configurable
        @Configurable.DecimalRange(min = 4, max = 160)
        public double artilleryMinRange = 10D;

        @Configurable
        @Configurable.DecimalRange(min = 8, max = 160)
        public double artilleryMaxRange = 64D;

        @Configurable
        @Configurable.Range(min = 0, max = 6000)
        public int artilleryCooldown = 200;

        @Configurable
        @Configurable.Comment("Shell flight time grows with distance: base + distance * perBlock ticks")
        public int artilleryFlightTicksBase = 25;

        @Configurable
        public float artilleryFlightTicksPerBlock = 0.8F;

        @Configurable
        @Configurable.Comment("Damage multiplier on the abdomen while it is charging")
        public float chargingAbdomenMultiplier = 2.0F;

        @Configurable
        @Configurable.Comment("Abdomen damage taken during one charge that cancels the shot (0 = never)")
        public float chargeInterruptDamage = 20F;

        @Configurable
        @Configurable.Comment("How far from where it first engaged it will creep to get in range")
        public double leashRadius = 8D;

        @Configurable
        @Configurable.Comment("Weak close-range shove when enemies get right next to it")
        public boolean defensivePulseEnabled = true;

        @Configurable
        public float defensivePulseDamage = 4F;

        @Configurable
        public double defensivePulseRange = 4.5D;

        @Configurable
        @Configurable.Range(min = 0, max = 2400)
        public int defensivePulseCooldown = 80;

        @Configurable
        @Configurable.Comment("When hurt, ask nearby arachnids to attack the attacker")
        public boolean callForProtection = true;

        @Configurable
        public double protectionCallRadius = 24D;
    }

    public static class ScorpionConfigs extends HeavyBugConfigs {

        public ScorpionConfigs() {
            health = 180F;
            armor = 20F;
            armorToughness = 10F;
            knockbackResistance = 0.95D;
            moveSpeed = 0.16D;
            turnSpeed = 3.5F;
            detectionRange = 40D;
            pursuitRange = 56D;
            rearDamageMultiplier = 1.6F;
            sideDamageMultiplier = 1.25F;
        }

        @Configurable
        public float plasmaDirectDamage = 14F;

        @Configurable
        public float plasmaExplosionPower = 1.5F;

        @Configurable
        public boolean plasmaBreaksBlocks = false;

        @Configurable
        @Configurable.Comment("Bolt speed in blocks per tick")
        public float plasmaSpeed = 1.8F;

        @Configurable
        public double plasmaMinRange = 7D;

        @Configurable
        public double plasmaMaxRange = 32D;

        @Configurable
        @Configurable.Range(min = 0, max = 2400)
        public int plasmaCooldown = 80;

        @Configurable
        @Configurable.Comment("Damage per pincer that connects")
        public float pincerDamage = 12F;

        @Configurable
        @Configurable.Comment("Multiplier applied to each pincer when both connect in the same swing")
        public float combinedPincerMultiplier = 1.5F;

        @Configurable
        public float pincerKnockback = 1.2F;

        @Configurable
        @Configurable.Comment("Range in front of the scorpion at which it starts a pincer swing")
        public double pincerEngageRange = 5.5D;

        @Configurable
        @Configurable.Range(min = 0, max = 2400)
        public int pincerCooldown = 30;

        @Configurable
        @Configurable.Comment("Ticks after any attack before the other attack type may start")
        @Configurable.Range(min = 0, max = 200)
        public int sharedAttackLockout = 15;
    }

    public static class ColonyConfigs {

        @Configurable
        @Configurable.Comment("Most Tanker Bugs a colony keeps (alive + held in reserve)")
        @Configurable.Range(min = 0, max = 8)
        public int colonyMaxTankers = 1;

        @Configurable
        @Configurable.Range(min = 0, max = 8)
        public int colonyMaxPlasmaBugs = 2;

        @Configurable
        @Configurable.Range(min = 0, max = 8)
        public int colonyMaxScorpions = 2;

        @Configurable
        @Configurable.Comment("Heavy bugs created when the colony is founded (capped by the maximums)")
        @Configurable.Range(min = 0, max = 8)
        public int colonyInitialTankers = 1;

        @Configurable
        @Configurable.Range(min = 0, max = 8)
        public int colonyInitialPlasmaBugs = 1;

        @Configurable
        @Configurable.Range(min = 0, max = 8)
        public int colonyInitialScorpions = 1;

        @Configurable
        @Configurable.Comment(
            "Heavy bugs regrown per second while the colony is safe (a third of this when threatened). 0.01 = one every ~100 s"
        )
        @Configurable.DecimalRange(min = 0, max = 1)
        public float colonyHeavyRegenRate = 0.01F;
    }
}
