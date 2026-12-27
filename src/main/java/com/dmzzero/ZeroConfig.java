package com.dmzzero;

import com.dmzzero.command.CommandText;
import com.dmzzero.chamber.TrainingOwner;
import com.dmzzero.compat.UltraKeys;
import com.dmzzero.moon.SummonerGone;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.music.FightTrack;
import com.dmzzero.blast.BlastColor;
import com.dmzzero.blast.BlastHold;
import com.dmzzero.blast.BlastTap;
import com.dmzzero.potential.Potential;
import com.dmzzero.carts.CartMath;
import com.dmzzero.hud.MasteryPlace;
import com.dmzzero.settings.ConfigHeader;
import com.dmzzero.settings.ServerProfile;
import com.dmzzero.settings.SettingsTree;
import com.dmzzero.sound.KiSound;
import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ZeroConfig {
    public static final List<String> WISH_DRAGONS = List.of("shenron", "porunga", "porunga_daima");
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final Server SERVER;
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;
    private static volatile Map<ForgeConfigSpec.ConfigValue<?>, Object> fromServer;

    static {
        Pair<Server, ForgeConfigSpec> server = new ForgeConfigSpec.Builder().configure(Server::new);
        SERVER = server.getLeft();
        SERVER_SPEC = server.getRight();
        Pair<Client, ForgeConfigSpec> client = new ForgeConfigSpec.Builder().configure(Client::new);
        CLIENT = client.getLeft();
        CLIENT_SPEC = client.getRight();
    }

    private ZeroConfig() {
    }

    public static void useServerValues(Map<String, ?> sent) {
        if (sent == null) {
            fromServer = null;
            return;
        }
        Map<ForgeConfigSpec.ConfigValue<?>, Object> byValue = new IdentityHashMap<>();
        for (SettingsTree.Item item : SettingsTree.of(SERVER_SPEC)) {
            Object v = sent.get(item.path());
            byValue.put(item.value(), v instanceof String name && item.type().isEnum() ? ServerProfile.value(name, item.type(), null, null) : v);
        }
        fromServer = byValue;
    }

    public static void awaitServerValues() {
        if (fromServer == null) useServerValues(Map.of());
    }

    public static <T> T read(ForgeConfigSpec.ConfigValue<T> value, T fallback) {
        Map<ForgeConfigSpec.ConfigValue<?>, Object> sent = fromServer;
        if (sent != null && sent.containsKey(value)) {
            Object v = sent.get(value);
            return v != null && fallback != null && fallback.getClass().isInstance(v) ? cast(v) : fallback;
        }
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean serverHas(ForgeConfigSpec.ConfigValue<?> value) {
        Map<ForgeConfigSpec.ConfigValue<?>, Object> sent = fromServer;
        return sent == null || sent.get(value) != null;
    }

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object v) {
        return (T) v;
    }

    public static final class Server {
        public final ForgeConfigSpec.BooleanValue transformations;
        public final ForgeConfigSpec.BooleanValue auras;
        public final ForgeConfigSpec.BooleanValue lightning;
        public final ForgeConfigSpec.BooleanValue cracks;
        public final ForgeConfigSpec.BooleanValue destruction;
        public final ForgeConfigSpec.DoubleValue destructionStrength;
        public final ForgeConfigSpec.BooleanValue masteryCalms;
        public final ForgeConfigSpec.DoubleValue smoothAt;
        public final ForgeConfigSpec.DoubleValue calmAt;
        public final ForgeConfigSpec.BooleanValue firstTime;
        public final ForgeConfigSpec.BooleanValue clashes;
        public final ForgeConfigSpec.BooleanValue water;
        public final ForgeConfigSpec.BooleanValue standoffs;
        public final ForgeConfigSpec.DoubleValue standoffRange;
        public final ForgeConfigSpec.BooleanValue wake;
        public final ForgeConfigSpec.BooleanValue sonicBoom;
        public final ForgeConfigSpec.BooleanValue nimbusWake;
        public final ForgeConfigSpec.DoubleValue nimbusSpeed;
        public final ForgeConfigSpec.DoubleValue carSpeed;
        public final ForgeConfigSpec.DoubleValue capsuleCorpSpeed;
        public final ForgeConfigSpec.DoubleValue spacePodSpeed;
        public final ForgeConfigSpec.DoubleValue friezaCapsuleSpeed;
        public final ForgeConfigSpec.BooleanValue waystoneKi;
        public final ForgeConfigSpec.DoubleValue waystoneKiPerLevel;
        public final ForgeConfigSpec.BooleanValue ultimineStrength;
        public final ForgeConfigSpec.IntValue ultimineStrengthPerBlock;
        public final ForgeConfigSpec.IntValue ultimineMaxExtra;
        public final ForgeConfigSpec.BooleanValue conditions;
        public final ForgeConfigSpec.BooleanValue kiBlastLaser;
        public final ForgeConfigSpec.BooleanValue kiBlastSpread;
        public final ForgeConfigSpec.DoubleValue kiBlastSpreadDamage;
        public final ForgeConfigSpec.DoubleValue kiBlastSpreadMin;
        public final ForgeConfigSpec.DoubleValue kiBlastSpreadMax;
        public final ForgeConfigSpec.DoubleValue kiBlastSpreadSlowest;
        public final ForgeConfigSpec.DoubleValue kiBlastSpreadFastest;
        public final ForgeConfigSpec.BooleanValue kiBlastChain;
        public final ForgeConfigSpec.IntValue kiBlastChainJumps;
        public final ForgeConfigSpec.DoubleValue kiBlastChainReach;
        public final ForgeConfigSpec.DoubleValue kiBlastChainDamage;
        public final ForgeConfigSpec.DoubleValue kiBlastChainFlight;
        public final ForgeConfigSpec.BooleanValue kiBlastCharged;
        public final ForgeConfigSpec.IntValue kiBlastChargeSeconds;
        public final ForgeConfigSpec.DoubleValue kiBlastChargeDamage;
        public final ForgeConfigSpec.DoubleValue kiBlastChargeSize;
        public final ForgeConfigSpec.DoubleValue kiBlastChargeKi;
        public final ForgeConfigSpec.BooleanValue kiBlastChargeJoin;
        public final ForgeConfigSpec.BooleanValue kiBlastTargets;
        public final ForgeConfigSpec.IntValue kiBlastTargetsMax;
        public final ForgeConfigSpec.DoubleValue kiBlastTargetSeconds;
        public final ForgeConfigSpec.IntValue kiBlastTargetReach;
        public final ForgeConfigSpec.DoubleValue kiBlastTargetFlight;
        public final ForgeConfigSpec.DoubleValue kiBlastTargetDamage;
        public final ForgeConfigSpec.DoubleValue kiBlastTargetKi;
        public final ForgeConfigSpec.DoubleValue wakeSpeed;
        public final ForgeConfigSpec.IntValue wakeHeight;
        public final ForgeConfigSpec.DoubleValue boomSpeed;
        public final ForgeConfigSpec.BooleanValue takeoffs;
        public final ForgeConfigSpec.DoubleValue takeoffSpeed;
        public final ForgeConfigSpec.BooleanValue takeoffSound;
        public final ForgeConfigSpec.BooleanValue landings;
        public final ForgeConfigSpec.DoubleValue landingSpeed;
        public final ForgeConfigSpec.BooleanValue landingSound;
        public final ForgeConfigSpec.BooleanValue heavyLandings;
        public final ForgeConfigSpec.DoubleValue heavyLandingSpeed;
        public final ForgeConfigSpec.BooleanValue throughTrees;
        public final ForgeConfigSpec.DoubleValue throughSpeed;
        public final ForgeConfigSpec.IntValue throughAhead;
        public final ForgeConfigSpec.BooleanValue fullSpeedMining;
        public final ForgeConfigSpec.DoubleValue miningSpeed;
        public final ForgeConfigSpec.BooleanValue underwaterMining;
        public final ForgeConfigSpec.DoubleValue underwaterMiningSpeed;
        public final ForgeConfigSpec.BooleanValue ladderSpeed;
        public final ForgeConfigSpec.DoubleValue ladderMaxBoost;
        public final ForgeConfigSpec.BooleanValue rowSpeed;
        public final ForgeConfigSpec.DoubleValue rowMaxBoost;
        public final ForgeConfigSpec.BooleanValue cartPunch;
        public final ForgeConfigSpec.DoubleValue cartMaxSpeed;
        public final ForgeConfigSpec.DoubleValue cartRollSeconds;
        public final ForgeConfigSpec.BooleanValue drawSpeed;
        public final ForgeConfigSpec.DoubleValue drawMaxBoost;
        public final ForgeConfigSpec.BooleanValue arrowStrength;
        public final ForgeConfigSpec.DoubleValue arrowStrengthShare;
        public final ForgeConfigSpec.BooleanValue lava;
        public final ForgeConfigSpec.BooleanValue backups;
        public final ForgeConfigSpec.IntValue backupKeep;
        public final ForgeConfigSpec.IntValue backupMinutes;
        public final ForgeConfigSpec.BooleanValue characterTransfers;
        public final ForgeConfigSpec.BooleanValue runningDust;
        public final ForgeConfigSpec.DoubleValue runningSpeed;
        public final ForgeConfigSpec.BooleanValue lightFeet;
        public final ForgeConfigSpec.IntValue lightFeetFlyLevel;
        public final ForgeConfigSpec.BooleanValue senseNames;
        public final ForgeConfigSpec.BooleanValue rivals;
        public final ForgeConfigSpec.DoubleValue rivalBonus;
        public final ForgeConfigSpec.IntValue rivalCooldown;
        public final ForgeConfigSpec.BooleanValue rivalShadows;
        public final ForgeConfigSpec.DoubleValue shadowStrength;
        public final ForgeConfigSpec.IntValue shadowCooldown;
        public final ForgeConfigSpec.IntValue shadowMinutes;
        public final ForgeConfigSpec.BooleanValue teachKi;
        public final ForgeConfigSpec.BooleanValue groupShare;
        public final ForgeConfigSpec.BooleanValue transfusion;
        public final ForgeConfigSpec.DoubleValue transfusionSeconds;
        public final ForgeConfigSpec.DoubleValue transfusionHealth;
        public final ForgeConfigSpec.IntValue maxDonors;
        public final ForgeConfigSpec.BooleanValue toss;
        public final ForgeConfigSpec.DoubleValue tossShare;
        public final ForgeConfigSpec.IntValue tossRange;
        public final ForgeConfigSpec.IntValue tossCooldown;
        public final ForgeConfigSpec.BooleanValue tossPastFull;
        public final ForgeConfigSpec.BooleanValue tossIntoCharge;
        public final ForgeConfigSpec.BooleanValue senzuToss;
        public final ForgeConfigSpec.IntValue senzuTossCooldown;
        public final ForgeConfigSpec.BooleanValue senzuEatOnCatch;
        public final ForgeConfigSpec.BooleanValue nature;
        public final ForgeConfigSpec.IntValue natureRange;
        public final ForgeConfigSpec.DoubleValue natureBars;
        public final ForgeConfigSpec.IntValue natureCooldown;
        public final ForgeConfigSpec.IntValue natureArea;
        public final ForgeConfigSpec.BooleanValue fusionMoments;
        public final ForgeConfigSpec.IntValue fightWaitSeconds;
        public final ForgeConfigSpec.BooleanValue duels;
        public final ForgeConfigSpec.IntValue duelRadius;
        public final ForgeConfigSpec.IntValue duelMinutes;
        public final ForgeConfigSpec.IntValue challengeRange;
        public final ForgeConfigSpec.IntValue challengeSeconds;
        public final ForgeConfigSpec.IntValue ringOutSeconds;
        public final ForgeConfigSpec.BooleanValue duelOptOut;
        public final ForgeConfigSpec.IntValue duelDeclineWait;
        public final ForgeConfigSpec.BooleanValue duelHeals;
        public final ForgeConfigSpec.BooleanValue duelKeepOut;
        public final ForgeConfigSpec.IntValue duelWatchRange;
        public final ForgeConfigSpec.DoubleValue potentialTp;
        public final ForgeConfigSpec.DoubleValue potentialMastery;
        public final List<ForgeConfigSpec.DoubleValue> potentialChances = new ArrayList<>();
        public final Map<String, List<ForgeConfigSpec.DoubleValue>> potentialRaceChances;
        public final Map<String, List<ForgeConfigSpec.DoubleValue>> potentialClassChances;
        public final ForgeConfigSpec.DoubleValue zenkaiPerLevel;
        public final ForgeConfigSpec.BooleanValue zenkaiRaises;
        public final ForgeConfigSpec.DoubleValue zenkaiRaiseChance;
        public final ForgeConfigSpec.BooleanValue useUltraPotential;
        public final ForgeConfigSpec.BooleanValue sense;
        public final ForgeConfigSpec.IntValue senseRange;
        public final ForgeConfigSpec.DoubleValue senseRatio;
        public final ForgeConfigSpec.BooleanValue awakening;
        public final ForgeConfigSpec.BooleanValue potentialWish;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> potentialWishDragons;
        public final ForgeConfigSpec.IntValue potentialWishUpTo;
        public final ForgeConfigSpec.BooleanValue tenaciousBody;
        public final ForgeConfigSpec.IntValue tenaciousBodyBonus;
        public final ForgeConfigSpec.BooleanValue chamberDepths;
        public final ForgeConfigSpec.BooleanValue chamberSummary;
        public final ForgeConfigSpec.IntValue chamberOutAt;
        public final ForgeConfigSpec.IntValue chamberDeepAt;
        public final ForgeConfigSpec.IntValue chamberFarAt;
        public final ForgeConfigSpec.DoubleValue chamberOutTp;
        public final ForgeConfigSpec.DoubleValue chamberDeepTp;
        public final ForgeConfigSpec.DoubleValue chamberFarTp;
        public final ForgeConfigSpec.IntValue chamberCycleMinutes;
        public final ForgeConfigSpec.BooleanValue chamberThinAir;
        public final ForgeConfigSpec.BooleanValue htcOnTop;
        public final ForgeConfigSpec.BooleanValue scouterChannels;
        public final ForgeConfigSpec.BooleanValue scouterPings;
        public final ForgeConfigSpec.IntValue scouterPingRange;
        public final ForgeConfigSpec.BooleanValue scouterSpikes;
        public final ForgeConfigSpec.IntValue scouterSpikeRange;
        public final ForgeConfigSpec.DoubleValue scouterSpikeRatio;
        public final ForgeConfigSpec.IntValue scouterSpikeMin;
        public final ForgeConfigSpec.BooleanValue scouterMute;
        public final ForgeConfigSpec.BooleanValue scouterSpyglass;
        public final ForgeConfigSpec.IntValue scouterSpyglassRange;
        public final ForgeConfigSpec.BooleanValue scouterCharges;
        public final ForgeConfigSpec.BooleanValue scouterClashes;
        public final ForgeConfigSpec.IntValue scouterReadRange;
        public final ForgeConfigSpec.BooleanValue cloakMaps;
        public final ForgeConfigSpec.BooleanValue cloakMapsOps;
        public final ForgeConfigSpec.BooleanValue battles;
        public final ForgeConfigSpec.IntValue stageRadius;
        public final ForgeConfigSpec.IntValue battleMinutes;
        public final ForgeConfigSpec.IntValue battleJoinSeconds;
        public final ForgeConfigSpec.IntValue battleMaxFighters;
        public final ForgeConfigSpec.IntValue battleAnnounceRange;
        public final ForgeConfigSpec.BooleanValue namekianDiet;
        public final ForgeConfigSpec.IntValue waterHunger;
        public final ForgeConfigSpec.DoubleValue waterSaturation;
        public final ForgeConfigSpec.DoubleValue namekianFoodFactor;
        public final ForgeConfigSpec.BooleanValue majinDiet;
        public final ForgeConfigSpec.DoubleValue majinSweetsFactor;
        public final ForgeConfigSpec.BooleanValue combinedBeams;
        public final ForgeConfigSpec.IntValue beamFireWindow;
        public final ForgeConfigSpec.IntValue beamMaxAngle;
        public final ForgeConfigSpec.IntValue beamMaxCombined;
        public final ForgeConfigSpec.DoubleValue beamDamageShare;
        public final ForgeConfigSpec.DoubleValue beamSizeShare;
        public final ForgeConfigSpec.DoubleValue beamKillShare;
        public final ForgeConfigSpec.BooleanValue twinBeam;
        public final ForgeConfigSpec.DoubleValue twinDamageShare;
        public final ForgeConfigSpec.DoubleValue twinDamageScale;
        public final ForgeConfigSpec.DoubleValue twinSizeShare;
        public final ForgeConfigSpec.DoubleValue twinKiShare;
        public final ForgeConfigSpec.DoubleValue twinOverhaulPush;
        public final ForgeConfigSpec.BooleanValue twinCreate;
        public final ForgeConfigSpec.IntValue twinLimit;
        public final ForgeConfigSpec.BooleanValue beamRecoil;
        public final ForgeConfigSpec.DoubleValue recoilStrength;
        public final ForgeConfigSpec.BooleanValue smash;
        public final ForgeConfigSpec.DoubleValue smashSpeed;
        public final ForgeConfigSpec.BooleanValue smashDestruction;
        public final ForgeConfigSpec.BooleanValue techniqueNames;
        public final ForgeConfigSpec.BooleanValue moonDestroyable;
        public final ForgeConfigSpec.BooleanValue moonWithPlus;
        public final ForgeConfigSpec.IntValue moonReturnDays;
        public final ForgeConfigSpec.BooleanValue moonWish;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> moonWishDragons;
        public final ForgeConfigSpec.BooleanValue moonOnlyByWish;
        public final ForgeConfigSpec.BooleanValue moonRevertsOozaru;
        public final ForgeConfigSpec.BooleanValue moonDayReverts;
        public final ForgeConfigSpec.BooleanValue moonHoldsOozaru;
        public final ForgeConfigSpec.BooleanValue moonGoldenNeedsMoon;
        public final ForgeConfigSpec.BooleanValue moonGoldenByMoon;
        public final ForgeConfigSpec.BooleanValue moonOozaruAnyMoon;
        public final ForgeConfigSpec.DoubleValue moonOozaruLookDegrees;
        public final ForgeConfigSpec.BooleanValue fakeMoonLasts;
        public final ForgeConfigSpec.EnumValue<SummonerGone> fakeMoonSummonerGone;
        public final ForgeConfigSpec.IntValue fakeMoonTimerMinutes;
        public final ForgeConfigSpec.BooleanValue fakeMoonDestroyable;
        public final ForgeConfigSpec.IntValue fakeMoonBreakPower;
        public final ForgeConfigSpec.BooleanValue fakeMoonAnyone;
        public final ForgeConfigSpec.BooleanValue fakeMoonRevertsOozaru;
        public final ForgeConfigSpec.BooleanValue soundFar;
        public final ForgeConfigSpec.BooleanValue soundDelay;
        public final ForgeConfigSpec.IntValue soundSpeed;
        public final ForgeConfigSpec.IntValue soundRange;
        public final ForgeConfigSpec.BooleanValue clashColors;
        public final ForgeConfigSpec.BooleanValue swat;
        public final ForgeConfigSpec.DoubleValue swatReach;
        public final ForgeConfigSpec.DoubleValue swatMaxShare;
        public final ForgeConfigSpec.DoubleValue swatMaxSize;
        public final ForgeConfigSpec.IntValue swatMissTicks;
        public final ForgeConfigSpec.DoubleValue swatBoost;
        public final ForgeConfigSpec.BooleanValue swatFireballs;
        public final ForgeConfigSpec.BooleanValue healing;
        public final ForgeConfigSpec.IntValue healMinutes;
        public final ForgeConfigSpec.IntValue healPerSecond;
        public final ForgeConfigSpec.IntValue healMaxBlocks;
        public final ForgeConfigSpec.BooleanValue healMakeRoom;
        public final ForgeConfigSpec.BooleanValue healKiBlasts;
        public final ForgeConfigSpec.BooleanValue healImpacts;
        public final ForgeConfigSpec.BooleanValue healFallen;
        public final ForgeConfigSpec.BooleanValue healWish;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> healWishDragons;
        public final ForgeConfigSpec.IntValue healWishPerSecond;
        public final ForgeConfigSpec.DoubleValue healMillisPerTick;
        public final ForgeConfigSpec.BooleanValue ftbClaims;
        public final ForgeConfigSpec.BooleanValue compassSearch;
        public final ForgeConfigSpec.BooleanValue transformBurst;
        public final ForgeConfigSpec.DoubleValue burstRadius;
        public final ForgeConfigSpec.DoubleValue burstStrength;
        public final ForgeConfigSpec.IntValue burstCooldown;
        public final ForgeConfigSpec.BooleanValue burstBlasts;
        public final ForgeConfigSpec.BooleanValue burstBeams;
        public final ForgeConfigSpec.DoubleValue burstBeamRatio;
        public final ForgeConfigSpec.BooleanValue giants;
        public final ForgeConfigSpec.DoubleValue giantScale;
        public final ForgeConfigSpec.BooleanValue giantStomp;
        public final ForgeConfigSpec.DoubleValue stompStrength;
        public final ForgeConfigSpec.IntValue stompCooldown;
        public final ForgeConfigSpec.BooleanValue stompCraters;
        public final ForgeConfigSpec.BooleanValue giantSteady;
        public final ForgeConfigSpec.DoubleValue giantSteadyRatio;
        public final ForgeConfigSpec.BooleanValue tailCut;
        public final ForgeConfigSpec.DoubleValue tailCutChance;
        public final ForgeConfigSpec.BooleanValue tailRegrow;
        public final ForgeConfigSpec.DoubleValue tailRegrowDays;
        public final ForgeConfigSpec.BooleanValue fightMastery;
        public final ForgeConfigSpec.DoubleValue masteryDuel;
        public final ForgeConfigSpec.DoubleValue masteryBattle;
        public final ForgeConfigSpec.DoubleValue masteryRival;
        public final ForgeConfigSpec.IntValue masteryCooldown;
        public final ForgeConfigSpec.BooleanValue beamCancel;
        public final ForgeConfigSpec.DoubleValue beamCancelRefund;
        public final ForgeConfigSpec.BooleanValue shrinkEndsCharge;
        public final ForgeConfigSpec.BooleanValue beamDeflect;
        public final ForgeConfigSpec.DoubleValue deflectRatio;
        public final ForgeConfigSpec.DoubleValue deflectShare;
        public final ForgeConfigSpec.IntValue deflectAngle;
        public final ForgeConfigSpec.BooleanValue villages;
        public final ForgeConfigSpec.DoubleValue heroDiscount;
        public final ForgeConfigSpec.DoubleValue villainMarkup;
        public final ForgeConfigSpec.BooleanValue villagersFlee;
        public final ForgeConfigSpec.IntValue fleeRange;
        public final ForgeConfigSpec.BooleanValue golemsAttack;
        public final ForgeConfigSpec.BooleanValue animalFear;
        public final ForgeConfigSpec.DoubleValue animalFearRadius;
        public final ForgeConfigSpec.DoubleValue animalFearRatio;
        public final ForgeConfigSpec.DoubleValue animalFearSpeed;
        public final ForgeConfigSpec.BooleanValue standPoses;
        public final ForgeConfigSpec.BooleanValue standFusionPoses;
        public final ForgeConfigSpec.BooleanValue standGinyuPoses;
        public final ForgeConfigSpec.BooleanValue lifts;
        public final ForgeConfigSpec.DoubleValue liftReach;
        public final ForgeConfigSpec.BooleanValue liftPartyOnly;
        public final ForgeConfigSpec.IntValue liftFloatSeconds;
        public final ForgeConfigSpec.BooleanValue carryAnimals;
        public final ForgeConfigSpec.BooleanValue carryVillagers;
        public final ForgeConfigSpec.DoubleValue carryMaxWidth;
        public final ForgeConfigSpec.BooleanValue liftThroughPortals;
        public final ForgeConfigSpec.BooleanValue shoulder;
        public final ForgeConfigSpec.DoubleValue shoulderReach;
        public final ForgeConfigSpec.IntValue shoulderMost;
        public final ForgeConfigSpec.DoubleValue shoulderKiCost;
        public final ForgeConfigSpec.BooleanValue shoulderPartyOnly;
        public final ForgeConfigSpec.BooleanValue diary;
        public final ForgeConfigSpec.BooleanValue kamiWatch;
        public final ForgeConfigSpec.IntValue watchCrouchSeconds;
        public final ForgeConfigSpec.DoubleValue watchShare;
        public final ForgeConfigSpec.IntValue watchMax;
        public final ForgeConfigSpec.IntValue newsRange;
        public final ForgeConfigSpec.IntValue statusPermission;
        public final Map<ZeroCommand, ForgeConfigSpec.IntValue> commandLevels = new EnumMap<>(ZeroCommand.class);
        public final ForgeConfigSpec.BooleanValue statusTiming;
        public final ForgeConfigSpec.IntValue statusSeconds;
        public final ForgeConfigSpec.BooleanValue leaves;
        public final ForgeConfigSpec.BooleanValue chargeLeaves;
        public final ForgeConfigSpec.BooleanValue leafStrip;
        public final ForgeConfigSpec.IntValue leafStripTier;
        public final ForgeConfigSpec.BooleanValue ceilings;
        public final ForgeConfigSpec.IntValue ceilingTier;
        public final ForgeConfigSpec.IntValue ceilingStalactites;
        public final ForgeConfigSpec.BooleanValue arrivals;
        public final ForgeConfigSpec.IntValue arrivalCooldown;
        public final ForgeConfigSpec.BooleanValue senseEye;
        public final ForgeConfigSpec.IntValue senseEyeWait;
        public final ForgeConfigSpec.IntValue chamberLimitDays;
        public final ForgeConfigSpec.BooleanValue chamberWish;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> chamberWishDragons;
        public final ForgeConfigSpec.IntValue chamberWishDays;
        public final ForgeConfigSpec.DoubleValue chamberMastery;
        public final ForgeConfigSpec.BooleanValue training;
        public final ForgeConfigSpec.EnumValue<TrainingOwner> trainingWithUltra;
        public final ForgeConfigSpec.BooleanValue trainingOnlyInChamber;
        public final ForgeConfigSpec.IntValue trainingMaxOpponents;
        public final ForgeConfigSpec.IntValue trainingTpPercent;
        public final ForgeConfigSpec.IntValue trainingMasteryPercent;
        public final ForgeConfigSpec.BooleanValue overcharge;
        public final ForgeConfigSpec.DoubleValue overchargePerLevel;
        public final ForgeConfigSpec.DoubleValue overchargeMax;
        public final ForgeConfigSpec.IntValue overchargeFillSeconds;
        public final ForgeConfigSpec.IntValue overchargeFadeSeconds;
        public final ForgeConfigSpec.BooleanValue overchargeSpend;
        public final ForgeConfigSpec.DoubleValue overchargeSpendDamage;
        public final ForgeConfigSpec.BooleanValue overchargeSpendCharged;
        public final ForgeConfigSpec.IntValue senzuDays;
        public final ForgeConfigSpec.BooleanValue strikeNames;
        public final ForgeConfigSpec.BooleanValue techniqueSets;
        public final ForgeConfigSpec.IntValue techniqueSetMax;
        public final ForgeConfigSpec.IntValue techniqueSetSeconds;
        public final ForgeConfigSpec.BooleanValue techniqueBooks;
        public final ForgeConfigSpec.DoubleValue techniqueBookPrice;
        public final ForgeConfigSpec.BooleanValue arrowBounce;
        public final ForgeConfigSpec.DoubleValue arrowRatio;
        public final ForgeConfigSpec.IntValue arrowMinPower;
        public final ForgeConfigSpec.BooleanValue arrowCatch;
        public final ForgeConfigSpec.BooleanValue weaponRing;
        public final ForgeConfigSpec.DoubleValue weaponRingRatio;
        public final ForgeConfigSpec.IntValue weaponRingMinPower;
        public final ForgeConfigSpec.DoubleValue weaponRingMaxShare;
        public final ForgeConfigSpec.BooleanValue watchCreatures;
        public final ForgeConfigSpec.BooleanValue underdog;
        public final ForgeConfigSpec.DoubleValue underdogMinRatio;
        public final ForgeConfigSpec.DoubleValue underdogPerRatio;
        public final ForgeConfigSpec.DoubleValue underdogMax;
        public final ForgeConfigSpec.IntValue underdogCooldown;
        public final ForgeConfigSpec.BooleanValue cannonDrill;
        public final ForgeConfigSpec.IntValue cannonDepth;
        public final ForgeConfigSpec.DoubleValue cannonHardness;
        public final ForgeConfigSpec.BooleanValue saibamanSeeds;
        public final ForgeConfigSpec.DoubleValue seedChance;
        public final ForgeConfigSpec.DoubleValue sproutedSeedChance;
        public final ForgeConfigSpec.IntValue sproutSeconds;
        public final ForgeConfigSpec.IntValue sproutsPerPlayer;
        public final ForgeConfigSpec.BooleanValue punchRecords;
        public final ForgeConfigSpec.IntValue punchWindow;
        public final ForgeConfigSpec.BooleanValue glindMagic;
        public final ForgeConfigSpec.BooleanValue telekinesis;
        public final ForgeConfigSpec.DoubleValue tkRange;
        public final ForgeConfigSpec.DoubleValue tkHoldDistance;
        public final ForgeConfigSpec.IntValue tkMaxSeconds;
        public final ForgeConfigSpec.DoubleValue tkKiCost;
        public final ForgeConfigSpec.DoubleValue tkKiPerSecond;
        public final ForgeConfigSpec.DoubleValue tkStrengthRatio;
        public final ForgeConfigSpec.BooleanValue tkPlayers;
        public final ForgeConfigSpec.BooleanValue tkItems;
        public final ForgeConfigSpec.DoubleValue tkThrowSpeed;
        public final ForgeConfigSpec.DoubleValue tkThrowDamage;
        public final ForgeConfigSpec.IntValue tkCooldown;
        public final ForgeConfigSpec.IntValue tkBreakFreeSeconds;
        public final ForgeConfigSpec.BooleanValue glindTransmission;
        public final ForgeConfigSpec.BooleanValue rockLift;
        public final ForgeConfigSpec.DoubleValue rockHardness;
        public final ForgeConfigSpec.DoubleValue rockKiCost;
        public final ForgeConfigSpec.DoubleValue rockThrowSpeed;
        public final ForgeConfigSpec.DoubleValue rockDamage;
        public final ForgeConfigSpec.IntValue rockCooldown;
        public final ForgeConfigSpec.IntValue rockClusterBlocks;
        public final ForgeConfigSpec.IntValue rockClusterTicks;
        public final ForgeConfigSpec.IntValue rockClusterRadius;
        public final ForgeConfigSpec.DoubleValue rockClusterKiCost;
        public final ForgeConfigSpec.DoubleValue rockClusterDamage;
        public final ForgeConfigSpec.IntValue rockClusterPerTier;
        public final ForgeConfigSpec.IntValue rockClusterMost;
        public final ForgeConfigSpec.BooleanValue wave;
        public final ForgeConfigSpec.DoubleValue waveRange;
        public final ForgeConfigSpec.DoubleValue waveAngle;
        public final ForgeConfigSpec.DoubleValue waveStrength;
        public final ForgeConfigSpec.DoubleValue waveKiCost;
        public final ForgeConfigSpec.IntValue waveCooldown;
        public final ForgeConfigSpec.BooleanValue mend;
        public final ForgeConfigSpec.IntValue mendSeconds;
        public final ForgeConfigSpec.DoubleValue mendShare;
        public final ForgeConfigSpec.DoubleValue mendKiPerSecond;
        public final ForgeConfigSpec.BooleanValue mendFriends;
        public final ForgeConfigSpec.DoubleValue mendFriendRange;
        public final ForgeConfigSpec.BooleanValue mendFriendsPartyOnly;
        public final ForgeConfigSpec.BooleanValue kiMastery;
        public final ForgeConfigSpec.DoubleValue kiMasteryCost;
        public final ForgeConfigSpec.DoubleValue kiMasteryDamage;
        public final ForgeConfigSpec.BooleanValue patternWish;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> patternWishDragons;
        public final ForgeConfigSpec.IntValue patternPicks;
        public final ForgeConfigSpec.BooleanValue kikonoShiftClick;
        public final ForgeConfigSpec.BooleanValue namekOreXp;
        public final ForgeConfigSpec.BooleanValue senzuGarden;
        public final ForgeConfigSpec.DoubleValue senzuRipenDays;
        public final ForgeConfigSpec.IntValue senzuBeans;
        public final ForgeConfigSpec.IntValue senzuBushes;
        public final ForgeConfigSpec.IntValue korinRange;
        public final ForgeConfigSpec.DoubleValue korinSpeed;
        public final ForgeConfigSpec.BooleanValue senzuRipeNotice;
        public final ForgeConfigSpec.BooleanValue gardenList;
        public final ForgeConfigSpec.BooleanValue awayNotice;
        public final ForgeConfigSpec.IntValue awayNoticeMax;
        public final ForgeConfigSpec.BooleanValue plowing;
        public final ForgeConfigSpec.DoubleValue plowTpShare;
        public final ForgeConfigSpec.IntValue plowBlocksPerDay;
        public final ForgeConfigSpec.BooleanValue waterfall;
        public final ForgeConfigSpec.IntValue waterfallHeight;
        public final ForgeConfigSpec.IntValue waterfallSeconds;
        public final ForgeConfigSpec.DoubleValue waterfallTpShare;
        public final ForgeConfigSpec.IntValue waterfallPaysPerDay;
        public final ForgeConfigSpec.BooleanValue ajissaGrowth;
        public final ForgeConfigSpec.DoubleValue ajissaHours;
        public final ForgeConfigSpec.BooleanValue mightTree;
        public final ForgeConfigSpec.DoubleValue mightGrowDays;
        public final ForgeConfigSpec.DoubleValue mightFruitDays;
        public final ForgeConfigSpec.IntValue mightDrainRadius;
        public final ForgeConfigSpec.IntValue mightDrainSeconds;
        public final ForgeConfigSpec.IntValue mightMaxDrained;
        public final ForgeConfigSpec.IntValue mightTrees;
        public final ForgeConfigSpec.BooleanValue gravityRoomOff;
        public final ForgeConfigSpec.IntValue gravityRoomEmptySeconds;
        public final ForgeConfigSpec.BooleanValue gravityPull;
        public final ForgeConfigSpec.DoubleValue gravityPullMax;
        public final ForgeConfigSpec.BooleanValue traderGoods;
        public final ForgeConfigSpec.IntValue traderGoodsCount;
        public final ForgeConfigSpec.DoubleValue traderPrices;
        public final ForgeConfigSpec.BooleanValue flowerDyes;
        public final ForgeConfigSpec.BooleanValue createRecipes;
        public final ForgeConfigSpec.BooleanValue farmersDelightRecipes;
        public final ForgeConfigSpec.BooleanValue botanyPotsRecipes;
        public final ForgeConfigSpec.BooleanValue flowerStew;
        public final ForgeConfigSpec.BooleanValue geteIngots;
        public final ForgeConfigSpec.BooleanValue piglinGoods;
        public final ForgeConfigSpec.DoubleValue piglinGoodsChance;
        public final ForgeConfigSpec.BooleanValue snifferFinds;
        public final ForgeConfigSpec.DoubleValue snifferFindsChance;
        public final ForgeConfigSpec.BooleanValue chestFinds;
        public final ForgeConfigSpec.DoubleValue dungeonChests;
        public final ForgeConfigSpec.DoubleValue mineshaftChests;
        public final ForgeConfigSpec.DoubleValue shipwreckChests;
        public final ForgeConfigSpec.DoubleValue buriedTreasureChests;
        public final ForgeConfigSpec.BooleanValue meditationRest;
        public final ForgeConfigSpec.DoubleValue meditationNights;
        public final ForgeConfigSpec.BooleanValue sleepRefill;
        public final ForgeConfigSpec.DoubleValue sleepHealShare;
        public final ForgeConfigSpec.BooleanValue senzuKeptInBackpacks;
        public final ForgeConfigSpec.BooleanValue senzuAutoStore;
        public final ForgeConfigSpec.BooleanValue senzuRefill;
        public final ForgeConfigSpec.BooleanValue senzuBottomlessBag;
        public final ForgeConfigSpec.BooleanValue cropHarvest;
        public final ForgeConfigSpec.BooleanValue compost;
        public final ForgeConfigSpec.BooleanValue battleCries;
        public final ForgeConfigSpec.BooleanValue punchChampion;
        public final ForgeConfigSpec.BooleanValue gravityFuelWarning;
        public final ForgeConfigSpec.IntValue gravityFuelSeconds;
        public final ForgeConfigSpec.BooleanValue capsuleCase;
        public final ForgeConfigSpec.BooleanValue healingBottles;
        public final ForgeConfigSpec.DoubleValue healingBottleRestores;
        public final ForgeConfigSpec.IntValue healingBottleCooldown;

        private static ForgeConfigSpec.ConfigValue<List<? extends String>> dragons(ForgeConfigSpec.Builder b, String key, String wish) {
            return b.comment("Dragons that offer " + wish + ", by id: shenron, porunga, porunga_daima or a datapack's own.")
                    .defineListAllowEmpty(List.of(key), () -> WISH_DRAGONS, o -> o instanceof String s && !s.isBlank());
        }

        Server(ForgeConfigSpec.Builder b) {
            ConfigHeader.define(b);
            b.push("growth");
            b.push("potential");
            awakening = b.comment("The first master to unlock your power (Guru, Elder Kai or Babidi) raises Potential by 1, up to 5.")
                    .define("awakening", true);
            potentialWish = b.comment("Dragons can raise the wisher's Potential by 1, once per summoning.")
                    .define("wish", true);
            potentialWishDragons = dragons(b, "wishDragons", "Raise my Potential");
            potentialWishUpTo = b.comment("Highest Potential a wish can reach. Past it the dragon refuses and waits for another wish.")
                    .defineInRange("wishUpTo", Potential.MAX, Potential.MIN + 1, Potential.MAX);
            potentialTp = b.comment("TP bonus for each Potential level above 1. At 0.5, Potential 3 earns x2.")
                    .defineInRange("tpPerLevel", Potential.TP_PER_LEVEL, 0.0, 10.0);
            potentialMastery = b.comment("Form mastery bonus for each Potential level above 1.")
                    .defineInRange("masteryPerLevel", Potential.MASTERY_PER_LEVEL, 0.0, 10.0);
            for (int p = Potential.MIN; p <= Potential.MAX; p++) {
                potentialChances.add(b.comment("Percent chance a new character rolls Potential " + p + ". The five are scaled to add up to 100.")
                        .defineInRange("chance" + p, Potential.defaultChance(p), 0.0, 100.0));
            }
            potentialRaceChances = ownPotentialChances(b, Potential.RACES, "this race", "leaves it to the class, then the general chance");
            potentialClassChances = ownPotentialChances(b, Potential.CLASSES, "this class", "uses the general chance");
            zenkaiPerLevel = b.comment("Zenkai boost added for each Potential level above 1, in normal boosts. 0 turns it off.")
                    .defineInRange("zenkaiPerLevel", 1.0, 0.0, 4.0);
            zenkaiRaises = b.comment("A Zenkai has a chance to raise Potential by 1, up to 5. zenkaiRaiseChance sets the chance.")
                    .define("zenkaiRaises", false);
            zenkaiRaiseChance = b.comment("Percent chance that a Zenkai raises Potential, when zenkaiRaises is on.")
                    .defineInRange("zenkaiRaiseChance", 5.0, 0.0, 100.0);
            useUltraPotential = b.comment("With DMZ Ultra 0.7.0 or later, use Ultra's Potential instead of DMZ Zero's. A change takes effect after a restart.")
                    .define("useUltraPotential", false);
            b.pop();

            b.push("tenaciousBody");
            tenaciousBody = b.comment("Human passive: faster stamina regen. Lost when turned into an android.")
                    .define("enabled", true);
            tenaciousBodyBonus = b.comment("Extra stamina regen with Tenacious Body, in percent.")
                    .defineInRange("bonus", 25, 0, 500);
            b.pop();

            b.push("kiMastery");
            kiMastery = b.comment("In a fully mastered transformation, ki techniques cost less ki and ki blasts hit harder.")
                    .define("enabled", true);
            kiMasteryCost = b.comment("What a ki technique's ki cost is multiplied by at full mastery. 0.5 is half.")
                    .defineInRange("costMultiplier", 0.5, 0.0, 1.0);
            kiMasteryDamage = b.comment("Extra ki blast damage at full mastery, as a share. 0.15 is 15% more.")
                    .defineInRange("damageBonus", 0.15, 0.0, 2.0);
            b.pop();

            b.push("formMastery");
            fightMastery = b.comment("Winning a duel or battle, or beating your rival, while in a form gives that form mastery.")
                    .define("enabled", true);
            masteryDuel = b.comment("Mastery for a duel win, in percent of the form's max mastery.")
                    .defineInRange("duelWin", 5.0, 0.0, 100.0);
            masteryBattle = b.comment("Mastery for a battle win, in percent of the form's max mastery.")
                    .defineInRange("battleWin", 8.0, 0.0, 100.0);
            masteryRival = b.comment("Mastery for beating your rival, in percent of the form's max mastery.")
                    .defineInRange("rivalWin", 10.0, 0.0, 100.0);
            masteryCooldown = b.comment("Minutes before the same player earns mastery from a win again.")
                    .defineInRange("cooldownMinutes", 10, 0, 1440);
            b.pop();

            b.push("underdog");
            underdog = b.comment("Beating something with more battle power than you pays extra TP, more the bigger the gap.")
                    .define("enabled", true);
            underdogMinRatio = b.comment("How many times your battle power the foe needs before it pays extra.")
                    .defineInRange("minRatio", 1.25, 1.0, 100.0);
            underdogPerRatio = b.comment("Extra TP for each time stronger the foe is, as a share of DMZ's TP for the kill.")
                    .defineInRange("perRatio", 0.5, 0.0, 10.0);
            underdogMax = b.comment("Most extra TP from one kill, as a share of DMZ's TP for the kill.")
                    .defineInRange("maxBonus", 2.0, 0.0, 100.0);
            underdogCooldown = b.comment("Minutes before beating the same player pays extra again. Creatures have no wait.")
                    .defineInRange("playerCooldownMinutes", 10, 0, 10080);
            b.pop();

            b.push("rivals");
            rivals = b.comment("Whoever last beat you becomes your rival. Beating them back pays a title and bonus TP.")
                    .define("enabled", true);
            rivalBonus = b.comment("Bonus TP for beating your rival, as a share of DMZ's TP for that kill.")
                    .defineInRange("bonus", 1.0, 0.0, 100.0);
            rivalCooldown = b.comment("Minutes before the same rival pays a bonus again.")
                    .defineInRange("cooldownMinutes", 30, 0, 10080);
            rivalShadows = b.comment("/dmzzero rival shadow calls up a copy of your rival that knocks down instead of killing.")
                    .define("shadows", true);
            shadowStrength = b.comment("Shadow strength compared with the real rival. 1 is equal.")
                    .defineInRange("shadowStrength", 1.0, 0.25, 2.0);
            shadowCooldown = b.comment("Minutes between rival shadows. 0 lets you call up the next one as soon as the last is gone.")
                    .defineInRange("shadowCooldownMinutes", 0, 0, 1440);
            shadowMinutes = b.comment("Minutes before a rival shadow fades.")
                    .defineInRange("shadowMinutes", 5, 1, 60);
            b.pop();

            b.push("diary");
            diary = b.comment("Keep a training diary: /dmzzero today shows the TP you earned and time in each form, today and yesterday.")
                    .define("enabled", true);
            b.pop();
            b.pop();

            b.push("fighting");
            b.push("impacts");
            transformations = b.comment("Transforming cracks the ground, strikes lightning and sends out a shockwave.")
                    .define("transformations", true);
            auras = b.comment("Charging ki cracks the ground. Longer charges and stronger forms crack more.")
                    .define("auras", true);
            lightning = b.comment("Lightning near players in forms that have it. Visual only: no fire, no damage.")
                    .define("lightning", true);
            cracks = b.comment("Crack marks on the ground around charging and transforming players. Visual only.")
                    .define("groundCracks", true);
            destruction = b.comment("Auras and transformations break glass, plants and stone. Follows DMZ's ki griefing rules.")
                    .define("destruction", true);
            destructionStrength = b.comment("How much auras and transformations break. 1 is normal, 2 reaches twice as far and breaks twice as much.")
                    .defineInRange("destructionStrength", 1.0, 0.25, 3.0);
            masteryCalms =b.comment("Mastered forms stop flickering past smoothAt and stop breaking things at calmAt.")
                    .define("masteryCalms", true);
            smoothAt = b.comment("Share of max mastery at which a form stops flickering.")
                    .defineInRange("smoothAt", 0.5, 0.0, 1.0);
            calmAt = b.comment("Share of max mastery at which a form stops cracking and breaking things. Above 1 means never.")
                    .defineInRange("calmAt", 1.0, 0.0, 2.0);
            firstTime = b.comment("A character's first time in a form gets a bigger burst and the form's name on screen.")
                    .define("firstTimeMoments", true);
            clashes = b.comment("Beam and strike clashes crack the ground, shake the camera and explode when they end.")
                    .define("clashes", true);
            water = b.comment("Charging and transforming over water throws spray and splashes.")
                    .define("waterReactions", true);
            lava = b.comment("Charging near lava throws up embers, and shockwaves make it spit. No damage, no blocks changed.")
                    .define("lavaReactions", true);
            standoffs = b.comment("Two players facing each other with auras up throw sparks and crack the ground between them.")
                    .define("standoffs", true);
            standoffRange = b.comment("Most blocks between two players for a standoff.")
                    .defineInRange("standoffRange", 8.0, 2.0, 32.0);
            clashColors = b.comment("Clash and standoff sparks use each side's color.")
                    .define("clashColors", true);
            leaves = b.comment("Shockwaves, sonic booms and smashes near trees tear leaves loose. Particles only.")
                    .define("leaves", true);
            chargeLeaves = b.comment("Charging ki or powering up near trees shakes a few leaves loose. Particles only.")
                    .define("chargeLeaves", true);
            leafStrip = b.comment("With destruction on, strong forms' shockwaves strip leaf blocks. They heal like other ki damage.")
                    .define("leafStrip", true);
            leafStripTier = b.comment("Weakest form tier whose shockwave strips leaf blocks. Super Saiyan 3 is 4.")
                    .defineInRange("leafStripTier", 4, 1, 5);
            ceilings = b.comment("Strong shockwaves and clashes shake dust from the ceiling above them.")
                    .define("ceilings", true);
            ceilingTier = b.comment("Weakest form tier whose shockwave shakes ceilings. Super Saiyan 2 is 3.")
                    .defineInRange("ceilingTier", 3, 1, 5);
            ceilingStalactites = b.comment("Most stalactites one shockwave or clash knocks down, with destruction on. They hurt nobody and heal. 0 is none.")
                    .defineInRange("ceilingStalactites", 8, 0, 32);
            b.pop();

            b.push("transformBurst");
            transformBurst = b.comment("Finishing a transformation sends a shockwave that pushes enemies and ki blasts away. Party members are spared.")
                    .define("enabled", true);
            burstRadius = b.comment("Burst radius in a tier 1 form, in blocks. Each tier above adds 1.")
                    .defineInRange("radius", 5.0, 1.0, 32.0);
            burstStrength = b.comment("Burst push strength. 1 is normal.")
                    .defineInRange("strength", 1.0, 0.0, 5.0);
            burstCooldown = b.comment("Seconds before the same player's next burst.")
                    .defineInRange("cooldownSeconds", 10, 0, 600);
            burstBlasts = b.comment("The burst also throws incoming ki blasts back the way they came.")
                    .define("deflectBlasts", true);
            burstBeams = b.comment("The burst also knocks a beam aimed at you into the sky. Party members' beams and clashing beams are spared.")
                    .define("deflectBeams", true);
            burstBeamRatio = b.comment("Times the caster's battle power you need in your new form to knock their beam away.")
                    .defineInRange("beamRatio", 1.0, 0.1, 100.0);
            b.pop();

            b.push("giants");
            giants = b.comment("Giant forms like the Great Ape stomp when they land and shrug off knockback from smaller fighters.")
                    .define("enabled", true);
            giantScale = b.comment("Size, in times normal, that counts as a giant. The Great Ape is 3.8, the Orange Giant 2.8.")
                    .defineInRange("minScale", 2.5, 1.1, 20.0);
            giantStomp = b.comment("A giant landing from a fall pushes away everyone nearby that it may hit.")
                    .define("stomp", true);
            stompStrength = b.comment("Stomp push strength. 1 is normal.")
                    .defineInRange("stompStrength", 1.0, 0.0, 5.0);
            stompCooldown = b.comment("Seconds between one giant's stomps.")
                    .defineInRange("stompCooldownSeconds", 2, 0, 60);
            stompCraters = b.comment("Stomps leave a small crater that heals like other ki damage. Follows DMZ's ki griefing rules.")
                    .define("craters", true);
            giantSteady = b.comment("Fighters much smaller than a giant can't knock it back.")
                    .define("steady", true);
            giantSteadyRatio = b.comment("Attacker size, as a share of the giant's, needed to knock it back.")
                    .defineInRange("steadyRatio", 0.6, 0.0, 1.0);
            b.pop();

            b.push("tails");
            tailCut = b.comment("A melee hit from behind can cut off a Saiyan's tail, unless it's wrapped around the waist.")
                    .define("cutFromBehind", false);
            tailCutChance = b.comment("Chance that a melee hit from behind cuts the tail. 1 is every hit.")
                    .defineInRange("cutChance", 0.2, 0.0, 1.0);
            tailRegrow = b.comment("A tail lost in a fight, from behind or to a Destructo Disc, grows back. Dende's removal stays.")
                    .define("regrow", false);
            tailRegrowDays = b.comment("In-game days before a lost tail grows back.")
                    .defineInRange("regrowDays", 3.0, 0.1, 100.0);
            b.pop();

            b.push("smash");
            smash = b.comment("Heavy knockback slams the target into the block it hits, with dust and cracks.")
                    .define("enabled", true);
            smashSpeed = b.comment("Knockback speed that counts as a smash, in blocks per tick. DMZ's momentum punch is 1.8.")
                    .defineInRange("speed", 1.0, 0.2, 10.0);
            smashDestruction = b.comment("A smash a player causes breaks glass and plants and cracks the block hit. Follows [fighting.impacts] destruction.")
                    .define("destruction", true);
            b.pop();

            b.push("swat");
            swat = b.comment("Punch an incoming ki ball at the right moment to knock it where you look. Not beams or Spirit Bombs.")
                    .define("enabled", true);
            swatReach = b.comment("Most blocks from you a ki ball can be when you punch it.")
                    .defineInRange("reach", 3.5, 1.5, 6.0);
            swatMaxShare = b.comment("Strongest ki ball you can swat: one dealing at most this share of your max health.")
                    .defineInRange("maxShare", 0.5, 0.0, 10.0);
            swatMaxSize = b.comment("Biggest ki ball you can swat. DMZ's small ki ball is 3, medium 10, giant 17.5.")
                    .defineInRange("maxSize", 10.0, 0.0, 1000.0);
            swatMissTicks = b.comment("Ticks after a missed swat before the next punch can swat.")
                    .defineInRange("missTicks", 8, 0, 100);
            swatBoost = b.comment("Speed of a swatted ki ball, in times its incoming speed.")
                    .defineInRange("speedBoost", 1.2, 0.5, 4.0);
            swatFireballs = b.comment("Blaze and ghast fireballs, wither skulls and shulker bullets can be swatted too. They break no blocks after.")
                    .define("fireballs", true);
            b.pop();

            b.push("arrows");
            arrowBounce = b.comment("Arrows and tridents glance off fighters far stronger than whoever shot them.")
                    .define("bounce", true);
            arrowRatio = b.comment("Times the shooter's battle power you need for its arrows to bounce off. DMZ gives every mob one.")
                    .defineInRange("ratio", 10.0, 1.0, 1000.0);
            arrowMinPower = b.comment("Battle power you need before any arrow bounces off, skeletons' included.")
                    .defineInRange("minPower", 1000, 0, Integer.MAX_VALUE);
            arrowCatch = b.comment("Punch an incoming arrow at the right moment to catch it. Uses the [fighting.swat] reach.")
                    .define("catching", true);
            b.pop();

            b.push("bows");
            drawSpeed = b.comment("The higher your DragonMineZ speed, the faster you draw a bow.")
                    .define("enabled", true);
            drawMaxBoost = b.comment("Most extra drawing speed. 0.5 is 50% faster than vanilla.")
                    .defineInRange("maxBoost", 0.5, 0.0, 0.5);
            arrowStrength = b.comment("Arrows you shoot from a bow or crossbow carry a share of your DragonMineZ strength. Tridents don't.")
                    .define("strength", true);
            arrowStrengthShare = b.comment("Share of your punch damage a fully drawn arrow adds. A half-drawn one adds half.")
                    .defineInRange("strengthShare", 0.25, 0.0, 1.0);
            b.pop();

            b.push("weapons");
            weaponRing = b.comment("A weapon that barely hurts a far stronger fighter rings off with sparks. The damage stays the same.")
                    .define("ring", true);
            weaponRingRatio = b.comment("Times the attacker's battle power a fighter needs for weapons to ring off.")
                    .defineInRange("ratio", 10.0, 1.0, 1000.0);
            weaponRingMinPower = b.comment("Battle power a fighter needs before any weapon rings off.")
                    .defineInRange("minPower", 1000, 0, Integer.MAX_VALUE);
            weaponRingMaxShare = b.comment("Most of the fighter's max health a hit can take and still ring off.")
                    .defineInRange("maxShare", 0.05, 0.0, 1.0);
            b.pop();

            b.push("callouts");
            techniqueNames = b.comment("Fired ki attacks carry their technique name, shown over the caster on DMZ Zero clients.")
                    .define("techniqueNames", true);
            strikeNames = b.comment("Strike attacks send their technique name to DMZ Zero clients nearby, shown over the striker.")
                    .define("strikeNames", true);
            battleCries = b.comment("Players can write what they shout for each of their techniques, instead of its name.")
                    .define("battleCries", true);
            b.pop();

            b.push("techniqueSets");
            techniqueSets = b.comment("Save your technique slots as named sets and swap them: the Skills menu, /dmzzero techniques, or the ; key.")
                    .define("enabled", true);
            techniqueSetMax = b.comment("Sets each character can keep.")
                    .defineInRange("maxSets", 4, 1, 16);
            techniqueSetSeconds = b.comment("Seconds between two switches. 0 is no wait.")
                    .defineInRange("switchSeconds", 3, 0, 600);
            b.pop();

            b.push("techniqueBooks");
            techniqueBooks = b.comment("Players can write their own ki attacks in a book for others to learn: /dmzzero techniques write.")
                    .define("enabled", true);
            techniqueBookPrice = b.comment("TP price of learning from a book. 1 is DragonMineZ's own price to import a technique, 0 is free.")
                    .defineInRange("price", 1.0, 0.0, 10.0);
            b.pop();
            b.pop();

            b.push("beams");
            b.push("cancel");
            beamCancel = b.comment("The Cancel attack key (M) ends your own ki wave early, or lets go of a technique you're charging.")
                    .define("enabled", true);
            beamCancelRefund = b.comment("Share of the ki a cancelled charge took that comes back. 1 is all of it, 0 none.")
                    .defineInRange("refund", 1.0, 0.0, 1.0);
            shrinkEndsCharge = b.comment("A Great Ape shrinking back ends any charge of a Great Ape technique, even a bought one. No ki back.")
                    .define("shrinkEnds", true);
            b.pop();

            b.push("deflect");
            beamDeflect = b.comment("Blocking a much weaker fighter's beam knocks it into the sky. You have to face it.")
                    .define("enabled", true);
            deflectRatio = b.comment("Times the caster's battle power you need to deflect a player's beam.")
                    .defineInRange("ratio", 3.0, 1.0, 100.0);
            deflectShare = b.comment("A creature's beam can be deflected if its hit would take at most this share of your max health.")
                    .defineInRange("share", 0.25, 0.0, 10.0);
            deflectAngle = b.comment("Most degrees you can look away from a beam and still deflect it.")
                    .defineInRange("angle", 60, 10, 120);
            b.pop();

            b.push("combined");
            combinedBeams = b.comment("Party members' beams fired together in the same direction merge into one bigger beam.")
                    .define("enabled", true);
            beamFireWindow = b.comment("Most ticks between beams for them to merge. 20 ticks is 1 second.")
                    .defineInRange("fireWindowTicks", 20, 1, 200);
            beamMaxAngle = b.comment("Most degrees between beam directions for them to merge.")
                    .defineInRange("maxAngle", 75, 1, 120);
            beamMaxCombined = b.comment("Most beams in one combined beam.")
                    .defineInRange("maxBeams", 4, 2, 16);
            beamDamageShare = b.comment("Share of each joining beam's damage the combined beam gains.")
                    .defineInRange("damageShare", 1.0, 0.0, 5.0);
            beamSizeShare = b.comment("Share of each joining beam's size the combined beam gains.")
                    .defineInRange("sizeShare", 0.5, 0.0, 5.0);
            beamKillShare = b.comment("When a combined beam kills, each player whose beam joined it gets this share of DragonMineZ's kill TP. 0 turns it off.")
                    .defineInRange("killShare", 0.5, 0.0, 1.0);
            b.pop();

            b.push("twin");
            twinBeam = b.comment("Tapping another ki attack's slot while charging one fires both as one. Both go on cooldown.")
                    .define("enabled", true);
            twinDamageShare = b.comment("Share of the second attack's damage the combined attack gains. At 1 it does the full damage of both. 0 adds none.")
                    .defineInRange("damageShare", 1.0, 0.0, 5.0);
            twinDamageScale = b.comment("How far the weaker attack's damage rises to the stronger one's. At 1 both count as the stronger. 0 turns this off.")
                    .defineInRange("damageScale", 0.5, 0.0, 1.0);
            twinSizeShare = b.comment("Share of the second attack's size the combined attack gains.")
                    .defineInRange("sizeShare", 0.5, 0.0, 5.0);
            twinKiShare = b.comment("Share of the cheaper attack's ki you pay, in either order. The costlier one costs its full ki. At 1 both do.")
                    .defineInRange("kiShare", 0.25, 0.0, 5.0);
            twinCreate = b.comment("Players can save two attacks as one in DragonMineZ's attack creation, for the TP of both.")
                    .define("create", true);
            twinLimit = b.comment("How many times attacks can be combined. At 1, a combined attack can't be combined again.")
                    .defineInRange("limit", 1, 1, 5);
            twinOverhaulPush = b.comment("With Overhaul, how much harder a combined attack pushes in a beam clash. 0.35 is 35% harder. 0 turns this off.")
                    .defineInRange("overhaulPush", 0.35, 0.0, 5.0);
            b.pop();

            b.push("recoil");
            beamRecoil = b.comment("Firing a beam pushes you back. Waves push the most, ki balls not at all.")
                    .define("enabled", true);
            recoilStrength = b.comment("Recoil strength. At 1, a full wave fired straight down lifts you about 5 blocks.")
                    .defineInRange("strength", 1.0, 0.0, 5.0);
            b.pop();

            b.push("cannon");
            cannonDrill = b.comment("A player's Special Beam Cannon bores a one-block tunnel through what it hits and keeps going.")
                    .define("enabled", true);
            cannonDepth = b.comment("Most blocks one Special Beam Cannon bores through.")
                    .defineInRange("depth", 8, 1, 64);
            cannonHardness = b.comment("Hardest block it bores through. Stone is 1.5, obsidian 50. Bedrock never gives.")
                    .defineInRange("maxHardness", 50.0, 0.0, 1000.0);
            b.pop();
            b.pop();

            b.push("ki");
            b.push("blast");
            kiBlastLaser = b.comment("Players may fire a laser instead of the basic ki blast, at the same ki cost, damage and cooldown.")
                    .define("laser", true);
            kiBlastSpread = b.comment("Players may tap a spread shot: three smaller blasts, for one blast's ki cost and cooldown.")
                    .define("spread", true);
            kiBlastSpreadDamage = b.comment("Damage of each spread blast, as a share of one basic ki blast's.")
                    .defineInRange("spreadDamage", 0.4, 0.1, 1.0);
            kiBlastSpreadMin = b.comment("Fewest degrees a spread's two outer blasts turn away from your aim, in any direction, up and down included.")
                    .defineInRange("spreadAngleMin", 5.0, 0.0, 90.0);
            kiBlastSpreadMax = b.comment("Most degrees a spread's two outer blasts turn away from your aim. Each one picks its own at random.")
                    .defineInRange("spreadAngleMax", 12.0, 0.0, 90.0);
            kiBlastSpreadSlowest = b.comment("Slowest a spread blast can fly, times a basic ki blast's speed. Each one picks its own at random.")
                    .defineInRange("spreadSlowest", 0.8, 0.1, 3.0);
            kiBlastSpreadFastest = b.comment("Fastest a spread blast can fly, times a basic ki blast's speed.")
                    .defineInRange("spreadFastest", 1.15, 0.1, 3.0);
            kiBlastChain = b.comment("Players may tap a chain shot: a blast that jumps from enemy to enemy, for one blast's ki cost and cooldown.")
                    .define("chain", true);
            kiBlastChainJumps = b.comment("Most jumps a chain shot makes after its first hit.")
                    .defineInRange("chainJumps", 2, 1, 5);
            kiBlastChainReach = b.comment("How far one jump can go, in blocks.")
                    .defineInRange("chainReach", 8.0, 3.0, 16.0);
            kiBlastChainDamage = b.comment("Damage of a chain shot's first hit, times a basic ki blast's. Each jump hits weaker than the one before.")
                    .defineInRange("chainDamage", 0.75, 0.1, 2.0);
            kiBlastChainFlight = b.comment("Seconds one jump takes.")
                    .defineInRange("chainFlightSeconds", 0.3, 0.1, 2.0);
            kiBlastCharged = b.comment("Players may hold for a charged ball: it grows in front of you and flies when you let go.")
                    .define("charged", true);
            kiBlastChargeSeconds = b.comment("Seconds until a charged ball is full. It flies on its own then.")
                    .defineInRange("chargeSeconds", 3, 1, 10);
            kiBlastChargeDamage = b.comment("Damage of a full charged ball, times a basic ki blast's.")
                    .defineInRange("chargeDamage", 3.0, 1.0, 10.0);
            kiBlastChargeSize = b.comment("Size of a full charged ball, times a basic ki blast's.")
                    .defineInRange("chargeSize", 3.0, 1.0, 6.0);
            kiBlastChargeKi = b.comment("Ki a charged ball takes each second while it grows, as a share of your max ki.")
                    .defineInRange("chargeKiPerSecond", 0.05, 0.0, 1.0);
            kiBlastChargeJoin = b.comment("Allies' charged balls that touch while growing join into one, thrown by whoever lets go last.")
                    .define("chargeJoin", true);
            kiBlastTargets = b.comment("Players may hold to place targets where they aim, and a ki blast hits each one when they let go.")
                    .define("targets", true);
            kiBlastTargetsMax = b.comment("Most targets one hold can place.")
                    .defineInRange("targetsMax", 5, 1, 10);
            kiBlastTargetSeconds = b.comment("Seconds between targets while you hold.")
                    .defineInRange("targetSeconds", 0.5, 0.2, 2.0);
            kiBlastTargetReach = b.comment("How far away a target can be, in blocks. The server's view and simulation distance limit it too.")
                    .defineInRange("targetReach", 24, 4, 64);
            kiBlastTargetFlight = b.comment("Seconds a blast flies before it lands on its target. It flies faster the farther the target is.")
                    .defineInRange("targetFlightSeconds", 1.0, 0.5, 5.0);
            kiBlastTargetDamage = b.comment("Damage of each blast at a target, times a basic ki blast's.")
                    .defineInRange("targetDamage", 1.0, 0.1, 3.0);
            kiBlastTargetKi = b.comment("Ki each target after the first takes, as a share of your max ki. The ki blast's own cost pays for the first.")
                    .defineInRange("targetKi", 0.02, 0.0, 0.2);
            b.pop();

            b.push("share");
            teachKi = b.comment("Giving ki teaches both players each other's ki, so Power Sense can name them.")
                    .define("teachKi", true);
            groupShare = b.comment("Three or more players giving ki to one crack the ground around them. Visual only.")
                    .define("groupShare", true);
            b.pop();

            b.push("transfusion");
            transfusion = b.comment("Giving ki to a knocked-down player gets them up when the bar fills. Uses a World Boss revive.")
                    .define("enabled", true);
            transfusionSeconds = b.comment("Seconds a transfusion takes with one donor. Each extra donor makes it faster.")
                    .defineInRange("seconds", 8.0, 1.0, 120.0);
            transfusionHealth = b.comment("Share of max health a player gets up with.")
                    .defineInRange("health", 0.25, 0.05, 1.0);
            maxDonors = b.comment("Most donors that speed up one transfusion.")
                    .defineInRange("maxDonors", 5, 1, 32);
            b.pop();

            b.push("toss");
            toss = b.comment("Ctrl+Alt+left-click a player to throw them some of your ki.")
                    .define("enabled", true);
            tossShare = b.comment("Share of your max ki in one toss.")
                    .defineInRange("share", 0.15, 0.01, 1.0);
            tossRange = b.comment("Most blocks a toss reaches.")
                    .defineInRange("range", 16, 4, 64);
            tossCooldown = b.comment("Seconds between tosses.")
                    .defineInRange("cooldownSeconds", 8, 0, 600);
            tossPastFull = b.comment("With Ki Boost, a toss caught at full ki goes past full, up to the catcher's overcharge, then fades back.")
                    .define("pastFull", true);
            tossIntoCharge = b.comment("A toss caught while charging a technique pays for more charge first. The rest goes to the ki bar.")
                    .define("intoCharge", true);
            b.pop();

            b.push("senzuToss");
            senzuToss = b.comment("With a senzu bean in your hand, the same Ctrl+Alt+left-click throws the bean instead, as far as the [ki.toss] range.")
                    .define("enabled", true);
            senzuTossCooldown = b.comment("Seconds between senzu throws.")
                    .defineInRange("cooldownSeconds", 2, 0, 600);
            senzuEatOnCatch = b.comment("Whoever catches a senzu eats it at once if it restores something they're missing. Otherwise it goes in their inventory.")
                    .define("eatOnCatch", true);
            b.pop();

            b.push("nature");
            nature = b.comment("Animals, villagers and plants near a charging Spirit Bomb add energy to it. Nothing is harmed.")
                    .define("enabled", true);
            natureRange = b.comment("Blocks around the caster that give energy.")
                    .defineInRange("range", 24, 4, 64);
            natureBars = b.comment("Most energy nature adds to one Spirit Bomb, in the caster's ki bars.")
                    .defineInRange("bars", 1.0, 0.05, 10.0);
            natureCooldown = b.comment("Minutes before an area gives energy again.")
                    .defineInRange("cooldownMinutes", 10, 0, 1440);
            natureArea = b.comment("Blocks around a spot that gave energy that count as drained.")
                    .defineInRange("area", 64, 8, 512);
            b.pop();

            b.push("powerSense");
            sense = b.comment("Weaker players nearby feel a much stronger player transform, with the direction.")
                    .define("enabled", true);
            senseRange = b.comment("Blocks it's felt from. Doubled with DMZ's Ki Sense skill.")
                    .defineInRange("range", 160, 16, 1024);
            senseRatio = b.comment("How many times stronger in battle power the transforming player must be.")
                    .defineInRange("ratio", 1.5, 1.0, 1000.0);
            senseNames = b.comment("Name the player when you know their ki: you fought, partied or are rivals.")
                    .define("names", true);
            arrivals = b.comment("You feel it when a DMZ saga fighter or world boss far stronger than you appears nearby.")
                    .define("arrivals", true);
            arrivalCooldown = b.comment("Seconds before the same player feels another arrival.")
                    .defineInRange("arrivalCooldownSeconds", 30, 0, 3600);
            senseEye = b.comment("Putting on DragonMineZ's Demon Eye is felt like a transformation.")
                    .define("demonEye", true);
            senseEyeWait = b.comment("Seconds before the same player's Demon Eye is felt again.")
                    .defineInRange("demonEyeWaitSeconds", 30, 0, 3600);
            b.pop();

            b.push("kamiWatch");
            kamiWatch = b.comment("Crouch still on Kami's Lookout to sense every strong power in the dimension, with direction and distance.")
                    .define("enabled", true);
            watchCrouchSeconds = b.comment("Seconds to crouch still before the watch starts.")
                    .defineInRange("crouchSeconds", 3, 0, 30);
            watchShare = b.comment("Weakest power sensed, as a share of your own battle power.")
                    .defineInRange("minShare", 0.25, 0.0, 10.0);
            watchMax = b.comment("Most powers shown at once, strongest first.")
                    .defineInRange("maxShown", 12, 1, 32);
            watchCreatures = b.comment("The watch also senses DMZ's strong creatures and saga fighters, not only players.")
                    .define("creatures", true);
            b.pop();

            b.push("scouters");
            scouterChannels = b.comment("Scouters work as radios: /sc <message> or a chat line starting with # reaches the same scouter color.")
                    .define("channels", true);
            scouterPings = b.comment("DMZ Zero players can ping what they aim at (Y) for their scouter channel.")
                    .define("pings", true);
            scouterPingRange = b.comment("Most blocks a ping reaches.")
                    .defineInRange("pingRange", 128, 16, 512);
            scouterSpikes = b.comment("A scouter warns you when a power level nearby suddenly jumps.")
                    .define("spikeAlerts", true);
            scouterSpikeRange = b.comment("Most blocks a scouter picks up a power spike from.")
                    .defineInRange("spikeRange", 192, 16, 1024);
            scouterSpikeRatio = b.comment("How many times higher a reading must get within 3 seconds to count as a spike.")
                    .defineInRange("spikeRatio", 1.5, 1.1, 1000.0);
            scouterSpikeMin = b.comment("Readings below this never count as a spike.")
                    .defineInRange("spikeMin", 1000, 0, Integer.MAX_VALUE);
            scouterMute = b.comment("Players can mute someone's scouter talk and pings with /dmzzero scouter mute <player>.")
                    .define("mute", true);
            scouterSpyglass = b.comment("Looking through a spyglass while wearing a scouter reads power from farther away.")
                    .define("spyglass", true);
            scouterSpyglassRange = b.comment("Most blocks a scouter reads power from through a spyglass. Without one it reads 20.")
                    .defineInRange("spyglassRange", 128, 20, 256);
            scouterCharges = b.comment("While you wear a scouter, players charging a technique or a charged ball nearby show how far it has got.")
                    .define("charges", true);
            scouterClashes = b.comment("While you wear a scouter, a beam clash nearby shows how far ahead each side is.")
                    .define("clashes", true);
            scouterReadRange = b.comment("Most blocks away a scouter reads a charge or a beam clash.")
                    .defineInRange("readRange", 64, 8, 192);
            b.pop();

            b.push("cloak");
            cloakMaps = b.comment("JourneyMap's maps leave out players in an Anti-Ki Cloaking Device, and Glinds whose Divine Ki you can't sense.")
                    .define("maps", true);
            cloakMapsOps = b.comment("Ops still see them on JourneyMap. Ops are players at permission level 2 or above.")
                    .define("opsSee", false);
            b.pop();

            b.push("overcharge");
            overcharge = b.comment("With DMZ's Ki Boost skill, ki charges past full during DMZ's ki overcharge (the surge) and fades back after.")
                    .define("enabled", true);
            overchargePerLevel = b.comment("Percent past full that each Ki Boost level adds.")
                    .defineInRange("percentPerLevel", 12.5, 0.0, 100.0);
            overchargeMax = b.comment("Most percent past full, whatever the Ki Boost level.")
                    .defineInRange("maxPercent", 50.0, 0.0, 400.0);
            overchargeFillSeconds = b.comment("Charging in an overcharge fills the whole extra at least this fast. 0 leaves it to DMZ's own charging.")
                    .defineInRange("fillSeconds", 8, 0, 600);
            overchargeFadeSeconds = b.comment("Seconds the whole extra takes to fade back to full after the overcharge. 0 drops it at once.")
                    .defineInRange("fadeSeconds", 10, 0, 600);
            overchargeSpend = b.comment("A technique fired with ki past full uses up the extra for more damage: 1% more per 1% past full.")
                    .define("spend", true);
            overchargeSpendDamage = b.comment("Most extra damage from spending the overcharge, as a share: 0.25 is 25% more.")
                    .defineInRange("spendDamage", 0.25, 0.0, 1.0);
            overchargeSpendCharged = b.comment("A charged ball thrown with ki past full uses up the extra for more damage, like a technique.")
                    .define("spendCharged", true);
            b.pop();
            b.pop();

            b.push("travel");
            b.push("flight");
            wake = b.comment("Fast, low flight leaves a wake of spray, leaves, dust or snow.")
                    .define("wake", true);
            nimbusWake = b.comment("Riding a Flying Nimbus or a Black Nimbus fast and low leaves the same wake.")
                    .define("nimbusWake", true);
            wakeSpeed = b.comment("Flight speed that leaves a wake, in blocks per tick. DMZ's flight tops out near 2.")
                    .defineInRange("wakeSpeed", 0.6, 0.1, 10.0);
            wakeHeight = b.comment("Most blocks above the ground that still leave a wake.")
                    .defineInRange("wakeHeight", 5, 1, 16);
            sonicBoom = b.comment("Flying faster than boomSpeed sets off a sonic boom. With destruction on, it breaks glass nearby.")
                    .define("sonicBoom", true);
            boomSpeed = b.comment("Flight speed that sets off a sonic boom, in blocks per tick.")
                    .defineInRange("boomSpeed", 1.5, 0.2, 20.0);
            takeoffs = b.comment("Flying off the ground fast kicks up a ring of dust. With destruction on, it blows nearby grass away.")
                    .define("takeoffs", true);
            takeoffSpeed = b.comment("Speed, in blocks per tick, that counts as taking off. Only the first few ticks off the ground count.")
                    .defineInRange("takeoffSpeed", 0.5, 0.1, 10.0);
            takeoffSound = b.comment("Taking off fast plays a whoosh. Off keeps the dust and the grass blowing away.")
                    .define("takeoffSound", true);
            landings = b.comment("A hard landing from a dive or a long fall kicks up dust with a thud. DMZ Zero players crouch a moment.")
                    .define("landings", true);
            landingSpeed = b.comment("Falling speed, in blocks per tick, that counts as a hard landing. 0.9 is about a 7 block fall.")
                    .defineInRange("landingSpeed", 0.9, 0.2, 10.0);
            landingSound = b.comment("A hard landing plays a thud and the sound of the ground. Off keeps the dust and the crouch.")
                    .define("landingSound", true);
            heavyLandings = b.comment("DragonMineZ's weights make you land harder: a deeper thud, more dust, and smaller drops count.")
                    .define("heavyLandings", true);
            heavyLandingSpeed = b.comment("Falling speed that counts with all the weight that suits you. 0.58 is about a 3 block fall.")
                    .defineInRange("heavyLandingSpeed", 0.58, 0.2, 10.0);
            throughTrees = b.comment("Fast flight breaks leaves and glass in your path instead of stopping you. Needs destruction on.")
                    .define("throughTrees", true);
            throughSpeed = b.comment("Flight speed, in blocks per tick, that breaks through leaves and glass.")
                    .defineInRange("throughSpeed", 0.6, 0.1, 10.0);
            throughAhead = b.comment("Ticks of flight cleared ahead of a flyer, plus their ping. Raise it if flyers still bump into leaves.")
                    .defineInRange("throughAhead", 6, 0, 10);
            fullSpeedMining = b.comment("Flying with DragonMineZ's Fly skill, you mine as fast as you do on the ground.")
                    .define("fullSpeedMining", true);
            miningSpeed = b.comment("Share of your mining speed on the ground you keep in flight. 1 is all of it, 0.2 is vanilla's.")
                    .defineInRange("miningSpeed", 1.0, 0.2, 1.0);
            b.pop();

            b.push("underwater");
            underwaterMining = b.comment("With your head underwater you mine as fast as on land, swimming or standing.")
                    .define("fullSpeedMining", true);
            underwaterMiningSpeed = b.comment("Share of your mining speed on land you keep underwater. It never goes below vanilla's.")
                    .defineInRange("miningSpeed", 1.0, 0.04, 1.0);
            b.pop();

            b.push("ladders");
            ladderSpeed = b.comment("The higher your DragonMineZ speed, the faster you climb up and down ladders and vines.")
                    .define("enabled", true);
            ladderMaxBoost = b.comment("Most extra climbing speed. 0.5 is 50% faster than vanilla.")
                    .defineInRange("maxBoost", 0.5, 0.0, 0.5);
            b.pop();

            b.push("boats");
            rowSpeed = b.comment("The higher your DragonMineZ speed, the faster you row a boat on water.")
                    .define("enabled", true);
            rowMaxBoost = b.comment("Most extra rowing speed. 0.5 is 50% faster than vanilla.")
                    .defineInRange("maxBoost", 0.5, 0.0, 0.5);
            b.pop();

            b.push("minecarts");
            cartPunch = b.comment("Punching a minecart on rails with an empty hand sends it down the track. Crouch to break it instead.")
                    .define("punch", true);
            cartMaxSpeed = b.comment("Blocks per second the strongest punch sends a minecart. 8 is as fast as plain rails let one go.")
                    .defineInRange("maxSpeed", CartMath.RAIL_LIMIT, 1.0, CartMath.RAIL_LIMIT);
            cartRollSeconds = b.comment("Seconds a punched minecart keeps its speed before it slows down.")
                    .defineInRange("rollSeconds", 3.0, 0.0, 30.0);
            b.pop();

            b.push("running");
            runningDust = b.comment("Running faster than vanilla sprinting kicks up dust, sand, snow or bits of grass behind you. No blocks change.")
                    .define("dust", true);
            runningSpeed = b.comment("Running speed, in blocks per tick, that kicks up dust. Vanilla sprinting is about 0.28, sprint jumping 0.36.")
                    .defineInRange("speed", 0.4, 0.1, 10.0);
            b.pop();

            b.push("lightFeet");
            lightFeet = b.comment("Fighters who can fly don't trample farmland when they jump or land.")
                    .define("enabled", true);
            lightFeetFlyLevel = b.comment("DragonMineZ Fly skill level needed to step lightly.")
                    .defineInRange("flyLevel", 1, 1, 100);
            b.pop();

            b.push("lifts");
            lifts = b.comment("Crouch and right-click a player with an empty hand, then stand up, to ride on their back.")
                    .define("enabled", true);
            liftReach = b.comment("Most blocks away the other player can be to climb on.")
                    .defineInRange("reach", 4.0, 1.0, 8.0);
            liftPartyOnly = b.comment("Only party members can climb on each other's backs. Off: others can too, once the carrier crouch-clicks them back.")
                    .define("partyOnly", false);
            liftFloatSeconds = b.comment("Seconds of slow falling after you let go in the air. 0 turns it off.")
                    .defineInRange("floatSeconds", 5, 0, 30);
            carryAnimals = b.comment("Crouch and right-click an animal with an empty hand to carry it over your head. Pets only by their owner.")
                    .define("carryAnimals", true);
            carryVillagers = b.comment("The same for villagers and wandering traders.")
                    .define("carryVillagers", true);
            carryMaxWidth = b.comment("Widest animal or villager you can pick up, in blocks. A cow is 0.9, a polar bear 1.4.")
                    .defineInRange("carryMaxWidth", 1.5, 0.3, 4.0);
            liftThroughPortals = b.comment("What you carry and a friend on your back go with you through portals, the Time Chamber door and /tp.")
                    .define("throughPortals", true);
            b.pop();

            b.push("shoulder");
            shoulder = b.comment("Party members crouching right next to someone using DragonMineZ's Instant Transmission go along.")
                    .define("enabled", true);
            shoulderReach = b.comment("Most blocks from the traveller someone can crouch and still go along.")
                    .defineInRange("reach", 1.5, 0.5, 4.0);
            shoulderMost = b.comment("Most people who can go along at once.")
                    .defineInRange("most", 4, 0, 8);
            shoulderKiCost = b.comment("Share of the traveller's max ki each person taken along costs.")
                    .defineInRange("kiCost", 0.05, 0.0, 1.0);
            shoulderPartyOnly = b.comment("Only the traveller's DragonMineZ party can go along.")
                    .define("partyOnly", true);
            b.pop();

            b.push("vehicles");
            nimbusSpeed = b.comment("How fast both Nimbuses fly, climb and boost, as a share of DragonMineZ's own. 2 is twice as fast.")
                    .defineInRange("nimbus", 1.0, 0.25, 2.0);
            carSpeed = b.comment("How fast the Car drives, as a share of DragonMineZ's own. 2 is twice as fast.")
                    .defineInRange("car", 1.0, 0.25, 2.0);
            capsuleCorpSpeed = b.comment("How fast the Capsule Corp. 576 flies, climbs and boosts, as a share of DragonMineZ's own. 2 is twice as fast.")
                    .defineInRange("capsuleCorp576", 1.0, 0.25, 2.0);
            spacePodSpeed = b.comment("How fast the Space Pod flies, climbs and boosts, as a share of DragonMineZ's own. 2 is twice as fast.")
                    .defineInRange("spacePod", 1.0, 0.25, 2.0);
            friezaCapsuleSpeed = b.comment("How fast Frieza's Capsule goes, climbs and boosts, as a share of DragonMineZ's own. 2 is twice as fast.")
                    .defineInRange("friezaCapsule", 1.0, 0.25, 2.0);
            b.pop();

            b.push("waystones");
            waystoneKi = b.comment("With Waystones, a trip costs ki instead of XP levels. Without enough ki it costs XP as usual.")
                    .define("kiCost", false);
            waystoneKiPerLevel = b.comment("Share of your max ki each XP level of a trip costs. 0.1 is a tenth.")
                    .defineInRange("kiPerLevel", 0.1, 0.0, 1.0);
            b.pop();
            b.pop();

            b.push("versus");
            fightWaitSeconds = b.comment("Seconds after you deal or take damage before you can start a duel or battle. 0 turns the wait off.")
                    .defineInRange("fightWaitSeconds", 5, 0, 300);
            b.push("duels");
            duels = b.comment("/dmzzero duel <player> starts a one-on-one fight in a ring. Lethal hits knock down instead.")
                    .define("enabled", true);
            duelRadius = b.comment("Ring radius, in blocks.")
                    .defineInRange("radius", 24, 8, 128);
            duelMinutes = b.comment("Minutes before a duel ends in a draw.")
                    .defineInRange("minutes", 5, 1, 60);
            challengeRange = b.comment("Most blocks away you can challenge someone from.")
                    .defineInRange("challengeRange", 64, 8, 1024);
            challengeSeconds = b.comment("Seconds a challenge stays open.")
                    .defineInRange("challengeSeconds", 60, 10, 600);
            ringOutSeconds = b.comment("Seconds outside the ring before you lose by ring-out.")
                    .defineInRange("ringOutSeconds", 5, 1, 60);
            duelOptOut = b.comment("Players can turn duel challenges away with /dmzzero duel off.")
                    .define("optOut", true);
            duelDeclineWait = b.comment("Seconds before someone you declined can challenge you again. 0 turns the wait off.")
                    .defineInRange("declineWaitSeconds", 60, 0, 3600);
            duelHeals = b.comment("When a duel ends, the damage in and around its ring heals right away, at the healing wish's speed.")
                    .define("healsAfter", true);
            duelKeepOut = b.comment("Players can't walk into a duel's ring, and those inside move to a safe spot in sight. Creative and duels-off are free.")
                    .define("keepOut", true);
            duelWatchRange = b.comment("Players up to this many blocks outside the ring watch a duel: they're told how it starts and ends. 0 is nobody.")
                    .defineInRange("watchRange", 16, 0, 256);
            b.pop();

            b.push("battles");
            battles = b.comment("/dmzzero battle open starts a free-for-all on a Null Realm stage. The last one standing wins.")
                    .define("enabled", true);
            stageRadius = b.comment("Stage radius, in blocks.")
                    .defineInRange("stageRadius", 28, 12, 64);
            battleMinutes = b.comment("Minutes before a battle ends in a draw.")
                    .defineInRange("minutes", 10, 1, 60);
            battleJoinSeconds = b.comment("Seconds to join an open battle.")
                    .defineInRange("joinSeconds", 60, 10, 600);
            battleMaxFighters = b.comment("Most fighters in one battle.")
                    .defineInRange("maxFighters", 16, 2, 64);
            battleAnnounceRange = b.comment("Blocks the battle announcement reaches from the opener. 0 is the whole server.")
                    .defineInRange("announceRange", 0, 0, 100000);
            b.pop();

            b.push("fusion");
            fusionMoments = b.comment("Fusing and splitting up throw aura bursts, and a pair's first fusion shows the fused name.")
                    .define("moments", true);
            b.pop();
            b.pop();

            b.push("world");
            b.push("healing");
            healing = b.comment("Blocks broken in ki fights come back after delayMinutes, unless something was placed there since.")
                    .define("enabled", true);
            healMinutes = b.comment("Minutes before damaged blocks start coming back.")
                    .defineInRange("delayMinutes", 10, 0, 10080);
            healPerSecond = b.comment("Most blocks restored per second in each dimension.")
                    .defineInRange("blocksPerSecond", 160, 1, 4000);
            healMaxBlocks = b.comment("Most damaged blocks remembered per dimension.")
                    .defineInRange("maxBlocks", 50000, 0, 1000000);
            healMakeRoom = b.comment("When the list is full, let go of the damage farthest from players so new damage still heals.")
                    .define("makeRoom", true);
            healKiBlasts = b.comment("Heal craters, cut terrain and laser explosions from DMZ's ki attacks. Those blocks drop nothing.")
                    .define("kiBlasts", true);
            healImpacts = b.comment("Heal DMZ Zero's own damage: glass, plants and roughened ground.")
                    .define("impacts", true);
            healFallen = b.comment("Sand and gravel that fall into a hole waiting to heal go back up when it heals, and drop nothing.")
                    .define("fallenBlocks", true);
            healWish = b.comment("Dragons can grant Heal the land: all damage in the wisher's dimension comes back fast.")
                    .define("wish", true);
            healWishDragons = dragons(b, "wishDragons", "Heal the land");
            healWishPerSecond = b.comment("Blocks restored per second after the wish.")
                    .defineInRange("wishBlocksPerSecond", 2000, 1, 20000);
            healMillisPerTick = b.comment("Most server time healing may use each tick, in ms, shared by every dimension. The rest waits a tick.")
                    .defineInRange("millisPerTick", 1.0, 0.05, 50.0);
            b.pop();

            b.push("claims");
            ftbClaims = b.comment("Ki, DragonMineZ's craters and Glind spells do only what FTB Chunks allows by hand. Bursts and stomps follow its PvP.")
                    .define("ftbChunks", true);
            b.pop();

            b.push("explorersCompass");
            compassSearch = b.comment("With Explorer's Compass, DragonMineZ's one-of-a-kind structures are found at once instead of by a long search.")
                    .define("quickSearch", true);
            b.pop();

            b.push("ultimine");
            ultimineStrength = b.comment("With FTB Ultimine, stronger fighters break more blocks at once: one more for each strengthPerBlock.")
                    .define("strength", false);
            ultimineStrengthPerBlock = b.comment("DragonMineZ strength for each extra block Ultimine breaks.")
                    .defineInRange("strengthPerBlock", 50, 1, 1000000);
            ultimineMaxExtra = b.comment("Most extra blocks strength can add to Ultimine's own limit.")
                    .defineInRange("maxExtraBlocks", 128, 0, 4096);
            b.pop();

            b.push("moon");
            moonDestroyable = b.comment("Ki attacks fired at the moon through open sky destroy it. No Oozaru by moonlight until it returns.")
                    .define("destroyable", true);
            moonWithPlus = b.comment("Ki attacks also destroy the moon next to DragonMine Z Plus older than 2.7.0, which keeps its own Moon in the sky.")
                    .define("withPlus", false);
            moonReturnDays = b.comment("In-game days until a destroyed moon returns. One day is 20 minutes.")
                    .defineInRange("returnDays", 3, 1, 100);
            moonWish = b.comment("While a moon is gone, dragons can grant Bring back the moon.")
                    .define("wish", true);
            moonWishDragons = dragons(b, "wishDragons", "Bring back the moon");
            moonOnlyByWish = b.comment("A destroyed moon never comes back by itself, only by the wish. Ops can still restore it.")
                    .define("onlyByWish", false);
            moonRevertsOozaru = b.comment("Destroying the moon reverts Oozaru in that dimension, unless a Fake Moon is near them.")
                    .define("revertsOozaru", true);
            moonDayReverts = b.comment("Saiyans who went Oozaru at night shrink back to normal when the day comes, unless a Fake Moon is near them.")
                    .define("dayRevertsOozaru", true);
            moonHoldsOozaru = b.comment("Oozaru can't descend to base themselves: only daybreak or destroying the moon or Fake Moon turns them back.")
                    .define("holdsOozaru", false);
            moonGoldenNeedsMoon = b.comment("From base, Golden Oozaru needs the moon or a Fake Moon, like Oozaru. Off: from base any time, as in DragonMineZ.")
                    .define("goldenNeedsMoon", true);
            moonGoldenByMoon = b.comment("An Oozaru with Golden Oozaru next turns Golden by looking at the moon, the way Oozaru starts, with no key.")
                    .define("goldenByMoon", false);
            moonOozaruAnyMoon = b.comment("Every moon but the new moon lets a Saiyan go Oozaru. Off: the full moon only, 1 night in 8, as in DragonMineZ.")
                    .define("oozaruAnyMoon", true);
            moonOozaruLookDegrees = b.comment("How far off the moon you can look to start the Oozaru charge. 0 is DragonMineZ's rule: looking straight up.")
                    .defineInRange("oozaruLookDegrees", 18.0, 0.0, 45.0);
            b.pop();

            b.push("fakeMoon");
            fakeMoonLasts = b.comment("A player's Fake Moon stays up until a ki attack destroys it, not 20 seconds. A new one replaces their old one.")
                    .define("lasts", true);
            fakeMoonSummonerGone = b.comment("What a lasting Fake Moon does when its summoner logs out or goes to another dimension.")
                    .defineEnum("summonerGone", SummonerGone.STAYS);
            fakeMoonTimerMinutes = b.comment("With summonerGone on TIMER, a Fake Moon whose summoner is gone stays until this long after it was summoned.")
                    .defineInRange("timerMinutes", 5, 1, 120);
            fakeMoonDestroyable = b.comment("Ki waves, beams, lasers and big ki balls aimed at a Fake Moon destroy it if they carry enough battle power.")
                    .define("destroyable", true);
            fakeMoonBreakPower = b.comment("Battle power that destroys a Fake Moon, in percent of its summoner's battle power when they summoned it.")
                    .defineInRange("breakPower", 50, 1, 1000);
            fakeMoonAnyone = b.comment("Any player's ki attack destroys a Fake Moon, whatever their battle power. Off: they need breakPower.")
                    .define("anyone", false);
            fakeMoonRevertsOozaru = b.comment("Oozaru a Fake Moon made shrink back when it's destroyed or a lasting one goes, unless another is near them.")
                    .define("revertsOozaru", true);
            b.pop();

            b.push("sound");
            soundFar = b.comment("Sonic booms and strong forms' bursts can be heard far away, out to the range below.")
                    .define("far", true);
            soundDelay = b.comment("Far-off booms reach players a moment after the flash, at the speed of sound. Up close nothing changes.")
                    .define("delay", true);
            soundSpeed = b.comment("How fast sound travels, in blocks a second. A block is a metre, so 343 is real.")
                    .defineInRange("speed", 343, 50, 2000);
            soundRange = b.comment("How far a sonic boom or a strong form's burst can be heard, in blocks.")
                    .defineInRange("range", 192, 48, 512);
            b.pop();

            b.push("villages");
            villages = b.comment("Villagers react to DMZ alignment: good fighters pay less, evil ones pay more and are feared.")
                    .define("enabled", true);
            heroDiscount = b.comment("Price cut for good fighters, in percent.")
                    .defineInRange("heroDiscount", 20.0, 0.0, 90.0);
            villainMarkup = b.comment("Price increase for evil fighters, in percent.")
                    .defineInRange("villainMarkup", 40.0, 0.0, 400.0);
            villagersFlee = b.comment("Villagers flee evil fighters and call iron golems when enough of them panic.")
                    .define("villagersFlee", true);
            fleeRange = b.comment("Blocks an evil fighter has to come within before villagers flee.")
                    .defineInRange("fleeRange", 8, 1, 16);
            golemsAttack = b.comment("Iron golems attack evil fighters on sight.")
                    .define("golemsAttack", true);
            b.pop();

            b.push("animals");
            animalFear = b.comment("Animals run from a raised aura far stronger than they are. Horses rear, wolves whine, and your own pets stay.")
                    .define("enabled", true);
            animalFearRadius = b.comment("Blocks around a raised aura that animals run from.")
                    .defineInRange("radius", 12.0, 2.0, 48.0);
            animalFearRatio = b.comment("How many times stronger than an animal you have to be before it runs. DMZ gives a cow about 13, a horse 56.")
                    .defineInRange("ratio", 10.0, 1.0, 1000.0);
            animalFearSpeed = b.comment("How fast they run, as a share of their walking speed.")
                    .defineInRange("runSpeed", 1.6, 0.5, 3.0);
            b.pop();

            b.push("armorStands");
            standPoses = b.comment("Crouch and right-click an armor stand with an empty hand to pose it. A click on its legs goes back a pose.")
                    .define("enabled", true);
            standFusionPoses = b.comment("Posing an armor stand goes through the Fusion Dance's two poses too.")
                    .define("fusionPoses", true);
            standGinyuPoses = b.comment("Posing an armor stand goes through the Ginyu Force's five poses too.")
                    .define("ginyuPoses", true);
            b.pop();

            b.push("diets");
            namekianDiet = b.comment("Water bottles feed Namekians, and other food fills them less.")
                    .define("namekianDiet", true);
            waterHunger = b.comment("Hunger a water bottle fills for a Namekian.")
                    .defineInRange("waterHunger", 4, 0, 20);
            waterSaturation = b.comment("Saturation modifier of a water bottle for a Namekian. Bread is 0.6.")
                    .defineInRange("waterSaturation", 0.3, 0.0, 5.0);
            namekianFoodFactor = b.comment("Share of the usual hunger and saturation other food gives a Namekian. At least 1 per bite.")
                    .defineInRange("namekianFoodFactor", 0.5, 0.0, 1.0);
            majinDiet = b.comment("Food in the dmzzero:sweets tag fills Majins more.")
                    .define("majinDiet", true);
            majinSweetsFactor = b.comment("Times the usual hunger and saturation sweets give a Majin.")
                    .defineInRange("majinSweetsFactor", 2.0, 1.0, 10.0);
            senzuDays = b.comment("In-game days one senzu bean keeps your hunger bar full. One day is 20 minutes. 0 turns it off.")
                    .defineInRange("senzuDays", 10, 0, 100);
            b.pop();

            b.push("timeChamber");
            chamberDepths = b.comment("Farther from the Time Chamber house the air gets hotter, colder and thinner, and TP rises. No damage.")
                    .define("depths", true);
            chamberOutAt = b.comment("Blocks from the house where depth 1 starts.")
                    .defineInRange("outAt", 64, 8, 100000);
            chamberDeepAt = b.comment("Blocks from the house where depth 2 and thin air start.")
                    .defineInRange("deepAt", 192, 16, 100000);
            chamberFarAt = b.comment("Blocks from the house where depth 3 starts.")
                    .defineInRange("farAt", 384, 32, 100000);
            chamberOutTp = b.comment("TP multiplier at depth 1, on top of every other TP bonus.")
                    .defineInRange("outTp", 1.25, 1.0, 100.0);
            chamberDeepTp = b.comment("TP multiplier at depth 2.")
                    .defineInRange("deepTp", 1.5, 1.0, 100.0);
            chamberFarTp = b.comment("TP multiplier at depth 3.")
                    .defineInRange("farTp", 2.0, 1.0, 100.0);
            chamberCycleMinutes = b.comment("Minutes for one hot and one cold spell.")
                    .defineInRange("cycleMinutes", 6, 1, 120);
            chamberThinAir = b.comment("From depth 2, exertion uses up air and running out leaves you winded. Frost Demons and Majins don't need it.")
                    .define("thinAir", true);
            htcOnTop = b.comment("DMZ's Time Chamber TP bonus multiplies with its other TP bonuses instead of adding to them.")
                    .define("htcOnTop", true);
            chamberLimitDays = b.comment("In-game days each character may spend in the Time Chamber, as in the show. One day is 20 minutes. 0 is no limit.")
                    .defineInRange("limitDays", 2, 0, 1000);
            chamberWish = b.comment("Dragons can grant more time in the Time Chamber.")
                    .define("wish", true);
            chamberWishDragons = dragons(b, "wishDragons", "more Time Chamber time");
            chamberWishDays = b.comment("In-game days each wish adds.")
                    .defineInRange("wishDays", 2, 1, 1000);
            chamberMastery = b.comment("DMZ's passive form mastery is multiplied by this while you stay transformed in the Time Chamber. 1 is off.")
                    .defineInRange("masteryMultiplier", 3.0, 1.0, 10.0);
            chamberSummary = b.comment("Leaving the Time Chamber gives a line with how long you were inside, the TP you earned and how deep you went.")
                    .define("summary", true);

            b.push("training");
            training = b.comment("Refight the bosses and mobs you've beaten as copies that drop nothing (key K). withUltra picks this or Ultra's.")
                    .define("enabled", true);
            trainingWithUltra = b.comment("With DMZ Ultra 0.7.0 or later: ULTRA runs Ultra's training, ZERO runs DMZ Zero's on K (Mr. Popo still offers Ultra's).")
                    .defineEnum("withUltra", TrainingOwner.ULTRA);
            trainingOnlyInChamber = b.comment("Training copies only come in the Time Chamber.")
                    .define("onlyInChamber", true);
            trainingMaxOpponents = b.comment("Training copies each player can have out at once. Every player training adds this many mobs.")
                    .defineInRange("maxOpponents", 3, 1, 20);
            trainingTpPercent = b.comment("Percent of the usual TP a fight with a training copy pays, after every other bonus.")
                    .defineInRange("tpPercent", 50, 0, 100);
            trainingMasteryPercent = b.comment("Percent of the usual form mastery a fight with a training copy pays, hits dealt and taken.")
                    .defineInRange("masteryPercent", 50, 0, 100);
            b.pop();
            b.pop();

            b.push("saibamen");
            saibamanSeeds = b.comment("DMZ's Saibamen drop seeds. Plant one in farmland or dirt and a Saibaman climbs out.")
                    .define("enabled", true);
            seedChance = b.comment("Chance a wild Saibaman drops a seed when a player kills it.")
                    .defineInRange("dropChance", 0.35, 0.0, 1.0);
            sproutedSeedChance = b.comment("Chance a Saibaman grown from a seed drops one. Above 0 lets a player keep a supply going.")
                    .defineInRange("sproutedDropChance", 0.0, 0.0, 1.0);
            sproutSeconds = b.comment("Seconds from planting until the Saibaman climbs out.")
                    .defineInRange("sproutSeconds", 60, 1, 3600);
            sproutsPerPlayer = b.comment("Most seeds one player can have growing at once.")
                    .defineInRange("maxPerPlayer", 3, 1, 32);
            b.pop();

            b.push("garden");
            gardenList = b.comment("/dmzzero garden lists your senzu bushes, Saibaman seeds and Trees of Might, and where they are.")
                    .define("enabled", true);
            awayNotice = b.comment("On joining, a chat line names what of yours became ready while you were away.")
                    .define("awayNotice", true);
            awayNoticeMax = b.comment("Most things that line names. The rest are only counted.")
                    .defineInRange("awayNoticeMax", 6, 1, 64);
            b.pop();

            b.push("senzuGarden");
            senzuGarden = b.comment("A senzu bean planted in farmland grows a bush that gives senzu beans.")
                    .define("enabled", true);
            senzuRipenDays = b.comment("In-game days a bush takes to ripen, after planting and after each picking. One day is 20 minutes.")
                    .defineInRange("daysToRipen", 3.0, 0.1, 30.0);
            senzuBeans = b.comment("Senzu beans each ripe bush gives when picked.")
                    .defineInRange("beansPerPick", 1, 1, 8);
            senzuBushes = b.comment("Senzu bushes each player can have growing at once.")
                    .defineInRange("bushesPerPlayer", 3, 1, 16);
            korinRange = b.comment("A bush planted within this many blocks of DragonMineZ's Korin ripens faster. 0 turns it off.")
                    .defineInRange("korinRange", 32, 0, 128);
            korinSpeed = b.comment("How many times faster a bush near Korin ripens.")
                    .defineInRange("korinSpeed", 2.0, 1.0, 10.0);
            senzuRipeNotice = b.comment("A chat line tells you when one of your bushes ripens while you're online.")
                    .define("ripeNotice", true);
            b.pop();

            b.push("plowing");
            plowing = b.comment("Crouching and punching grass or dirt with an empty hand plows it into farmland, for a little TP.")
                    .define("enabled", true);
            plowTpShare = b.comment("TP for each plowed block, as a share of DMZ's TP per hit. 0 pays nothing.")
                    .defineInRange("tpShare", 0.5, 0.0, 5.0);
            plowBlocksPerDay = b.comment("Plowed blocks a day that pay TP. Plowing past it still works.")
                    .defineInRange("blocksPerDay", 64, 0, 1000);
            b.pop();

            b.push("waterfall");
            waterfall = b.comment("Standing still under a waterfall pays a little TP every so often, up to a daily count.")
                    .define("enabled", true);
            waterfallHeight = b.comment("Blocks of falling water, counted up from your head, that make a waterfall.")
                    .defineInRange("height", 3, 1, 16);
            waterfallSeconds = b.comment("Seconds of standing still under the falls for each payment.")
                    .defineInRange("seconds", 10, 1, 600);
            waterfallTpShare = b.comment("TP for each payment, as a share of DMZ's TP per hit. 0 pays nothing.")
                    .defineInRange("tpShare", 0.5, 0.0, 5.0);
            waterfallPaysPerDay = b.comment("Payments a day. Staying under the falls past it pays nothing until the next in-game day.")
                    .defineInRange("paysPerDay", 30, 0, 1000);
            b.pop();

            b.push("ajissa");
            ajissaGrowth = b.comment("An Ajissa sapling a Namekian plants grows into a tree within an in-game day.")
                    .define("enabled", true);
            ajissaHours = b.comment("Most in-game hours a sapling takes to grow. It grows somewhere between a quarter of this and all of it.")
                    .defineInRange("maxHours", 24.0, 1.0, 240.0);
            b.pop();

            b.push("treeOfMight");
            mightTree = b.comment("A Might Tree Fruit planted in grass grows a Tree of Might that drains the land and bears fruit.")
                    .define("enabled", true);
            mightGrowDays = b.comment("In-game days the tree takes to grow.")
                    .defineInRange("daysToGrow", 3.0, 0.1, 30.0);
            mightFruitDays = b.comment("In-game days between its fruits. At most 3 hang at once.")
                    .defineInRange("fruitDays", 2.0, 0.1, 30.0);
            mightDrainRadius = b.comment("Blocks around the grown tree whose grass it drains to coarse dirt. 0 drains nothing.")
                    .defineInRange("drainRadius", 8, 0, 12);
            mightDrainSeconds = b.comment("Seconds between drained blocks.")
                    .defineInRange("drainSeconds", 30, 5, 600);
            mightMaxDrained = b.comment("Most grass blocks one tree drains.")
                    .defineInRange("maxDrained", 120, 0, 400);
            mightTrees = b.comment("Trees of Might each player can have at once.")
                    .defineInRange("treesPerPlayer", 1, 1, 8);
            b.pop();

            b.push("punchMachine");
            punchRecords = b.comment("DMZ's Punch Machine remembers each player's best hit and best total over a few seconds.")
                    .define("enabled", true);
            punchWindow = b.comment("Seconds a total runs from your first hit. Changing it starts the totals' records over.")
                    .defineInRange("windowSeconds", 10, 1, 60);
            punchChampion = b.comment("The server keeps the hardest Punch Machine hit. /dmzzero pmchampion shows it.")
                    .define("champion", true);
            b.pop();

            b.push("patternWish");
            patternWish = b.comment("Dragons can grant clothing patterns of the wisher's choice, picked from a menu.")
                    .define("enabled", true);
            patternWishDragons = dragons(b, "dragons", "the clothing pattern wish");
            patternPicks = b.comment("Clothing patterns each wish lets you pick.")
                    .defineInRange("picks", 3, 1, 20);
            b.pop();

            b.push("kikonoStation");
            kikonoShiftClick = b.comment("Shift-clicking a pattern or base item at a Kikono Station puts it in its own slot, not in the crafting grid.")
                    .define("shiftClick", true);
            b.pop();

            b.push("namekOres");
            namekOreXp = b.comment("Namek's coal, lapis, diamond and emerald ores give experience like Earth's. Off: none, as in DragonMineZ.")
                    .define("experience", true);
            b.pop();

            b.push("gravityRoom");
            gravityRoomOff = b.comment("A Gravity Device switches itself off once no player has been in its room for a while.")
                    .define("enabled", true);
            gravityRoomEmptySeconds = b.comment("Seconds the room stays empty before the device switches off.")
                    .defineInRange("emptySeconds", 30, 1, 3600);
            gravityFuelWarning = b.comment("Players in a gravity room are warned when its Gravity Device is about to run out of star energy.")
                    .define("fuelWarning", true);
            gravityFuelSeconds = b.comment("Seconds of star energy left when the warning comes.")
                    .defineInRange("fuelWarningSeconds", 30, 5, 600);
            gravityPull = b.comment("Dropped items, arrows and other things in the air fall faster in a gravity room.")
                    .define("pull", true);
            gravityPullMax = b.comment("The most gravity things fall with, however high the Gravity Device is set.")
                    .defineInRange("maxPull", 10.0, 1.0, 100.0);
            b.pop();

            b.push("capsuleCase");
            capsuleCase = b.comment("The Capsule Case opens. Off, it stays shut and keeps its capsules.")
                    .define("enabled", true);
            b.pop();

            b.push("healingBottle");
            healingBottles = b.comment("Glass bottles fill with DragonMineZ's Healing Liquid. Off, they fill with water, and filled ones still work.")
                    .define("enabled", true);
            healingBottleRestores = b.comment("How much of your health, ki and stamina a bottle restores. 0.25 is a quarter.")
                    .defineInRange("restores", 0.25, 0.01, 1.0);
            healingBottleCooldown = b.comment("Seconds before you can drink another bottle.")
                    .defineInRange("cooldownSeconds", 15, 0, 600);
            b.pop();

            b.push("senzuBag");
            senzuAutoStore = b.comment("Senzu you pick up go into a Senzu Bag you carry. Each player: /dmzzero senzustore off.")
                    .define("autoStore", true);
            senzuRefill = b.comment("When you eat the last senzu in your hand, the next one of that kind comes out of a Senzu Bag you carry.")
                    .define("refill", true);
            senzuBottomlessBag = b.comment("The Bottomless Senzu Bag (creative tab) works. Off, it does nothing and keeps its beans.")
                    .define("bottomless", true);
            senzuKeptInBackpacks = b.comment("With Sophisticated Backpacks installed: its Feeding Upgrade doesn't feed you senzu.")
                    .define("keptInBackpacks", true);
            b.pop();

            b.push("cropHarvest");
            cropHarvest = b.comment("Right-clicking a ripe DragonMineZ crop picks it and replants it with one of its seeds.")
                    .define("enabled", true);
            b.pop();

            b.push("compost");
            compost = b.comment("DragonMineZ's leaves, flowers and other plants go in a composter. A change takes effect after a restart.")
                    .define("enabled", true);
            b.pop();

            b.push("trader");
            traderGoods = b.comment("New wandering traders also sell a few DragonMineZ goods.")
                    .define("enabled", true);
            traderGoodsCount = b.comment("DragonMineZ goods each wandering trader brings.")
                    .defineInRange("goods", 2, 1, 8);
            traderPrices = b.comment("How much their DragonMineZ goods cost. 2 is twice the emeralds.")
                    .defineInRange("prices", 1.0, 0.1, 10.0);
            b.pop();

            b.push("piglins");
            piglinGoods = b.comment("Piglins sometimes barter a DragonMineZ good instead of their usual one.")
                    .define("enabled", true);
            piglinGoodsChance = b.comment("Chance that a barter gives a DragonMineZ good.")
                    .defineInRange("chance", 0.15, 0.0, 1.0);
            b.pop();

            b.push("sniffers");
            snifferFinds = b.comment("Sniffers sometimes dig up one of DragonMineZ's plants, flowers or saplings.")
                    .define("enabled", true);
            snifferFindsChance = b.comment("Chance that a dig finds something of DragonMineZ's.")
                    .defineInRange("chance", 0.5, 0.0, 1.0);
            b.pop();

            b.push("chests");
            chestFinds = b.comment("Some vanilla structure chests also hold 2 to 4 DragonMineZ capsules, senzu beans or other goods.")
                    .define("enabled", true);
            dungeonChests = b.comment("Chance for a dungeon chest. 0 leaves them alone.")
                    .defineInRange("dungeons", 0.5, 0.0, 1.0);
            mineshaftChests = b.comment("Chance for a mineshaft chest. 0 leaves them alone.")
                    .defineInRange("mineshafts", 0.25, 0.0, 1.0);
            shipwreckChests = b.comment("Chance for a shipwreck's treasure chest. 0 leaves them alone.")
                    .defineInRange("shipwrecks", 0.5, 0.0, 1.0);
            buriedTreasureChests = b.comment("Chance for a buried treasure chest. 0 leaves them alone.")
                    .defineInRange("buriedTreasure", 1.0, 0.0, 1.0);
            b.pop();

            b.push("phantoms");
            meditationRest = b.comment("DragonMineZ's Meditation skill keeps phantoms away for longer without sleep.")
                    .define("meditation", true);
            meditationNights = b.comment("Extra sleepless nights before phantoms come, per Meditation level.")
                    .defineInRange("nightsPerLevel", 1.0, 0.0, 10.0);
            b.pop();

            b.push("sleep");
            sleepRefill = b.comment("A full night's sleep refills ki and stamina.").define("refill", true);
            sleepHealShare = b.comment("How much of your health a full night's sleep heals. 1 is all of it, 0 none.")
                    .defineInRange("healShare", 1.0, 0.0, 1.0);
            b.pop();

            b.push("recipes");
            flowerDyes = b.comment("DragonMineZ's flowers craft into dyes. A change takes effect after /reload or a restart.")
                    .define("flowerDyes", true);
            createRecipes = b.comment("With Create installed: crush Namek's ores, mill its flowers and saw its logs. Takes effect after /reload.")
                    .define("create", true);
            farmersDelightRecipes = b.comment("With Farmer's Delight installed: cut DragonMineZ's logs, flowers and meat. Takes effect after /reload.")
                    .define("farmersDelight", true);
            botanyPotsRecipes = b.comment("With Botany Pots installed: grow DragonMineZ's crops in its pots, on Namek's soil too. Takes effect after /reload.")
                    .define("botanyPots", true);
            flowerStew =b.comment("DragonMineZ's flowers make suspicious stew. A change takes effect after /reload or a restart.")
                    .define("flowerStew", true);
            geteIngots = b.comment("A Gete Block crafts back into 9 Gete Ingots. A change takes effect after /reload or a restart.")
                    .define("geteIngots", true);
            b.pop();
            b.pop();

            b.push("magic");
            glindMagic = b.comment("Glinds cast spells with DMZ's Action key in Racial mode. Needs DMZ Zero on the player's client.")
                    .define("enabled", true);
            glindTransmission = b.comment("Glinds have DMZ's Instant Transmission at its top level from the start.")
                    .define("instantTransmission", true);

            b.push("telekinesis");
            telekinesis = b.comment("A Glind spell: lift a weaker mob, or pull a dropped item to you. Cast again to throw what you hold.")
                    .define("enabled", true);
            tkRange = b.comment("Most blocks away you can grab something.")
                    .defineInRange("range", 16.0, 2.0, 48.0);
            tkHoldDistance = b.comment("Blocks in front of you that a held mob floats.")
                    .defineInRange("holdDistance", 4.0, 2.0, 10.0);
            tkMaxSeconds = b.comment("Longest you can hold something before it drops.")
                    .defineInRange("maxSeconds", 10, 1, 60);
            tkKiCost = b.comment("Share of your max ki a grab costs. 0.05 is 5%.")
                    .defineInRange("kiCost", 0.05, 0.0, 1.0);
            tkKiPerSecond = b.comment("Share of your max ki each second of holding costs.")
                    .defineInRange("kiPerSecond", 0.02, 0.0, 1.0);
            tkStrengthRatio = b.comment("You can lift things up to this many times your own power. 1 is as strong as you.")
                    .defineInRange("strengthRatio", 1.0, 0.1, 10.0);
            tkPlayers = b.comment("Glinds can also lift weaker players, where PvP is on. A held player breaks free by charging ki.")
                    .define("players", false);
            tkItems = b.comment("Telekinesis pulls dropped items and experience to you.")
                    .define("items", true);
            tkThrowSpeed = b.comment("Blocks a tick a thrown mob flies.")
                    .defineInRange("throwSpeed", 1.8, 0.2, 4.0);
            tkThrowDamage = b.comment("Share of your melee damage a thrown mob takes when it slams into something at full speed.")
                    .defineInRange("throwDamage", 0.5, 0.0, 5.0);
            tkCooldown = b.comment("Seconds after a throw or a drop before you can grab again.")
                    .defineInRange("cooldownSeconds", 2, 0, 60);
            tkBreakFreeSeconds = b.comment("Seconds a held player has to charge ki to break free.")
                    .defineInRange("breakFreeSeconds", 2, 1, 30);
            b.pop();

            b.push("rockLift");
            rockLift = b.comment("A Glind spell: tear a block with open air above it out of the ground, hold it, and throw it.")
                    .define("enabled", true);
            rockHardness = b.comment("Hardest block it can tear out. Stone is 1.5, deepslate 3, obsidian 50.")
                    .defineInRange("maxHardness", 3.0, 0.0, 50.0);
            rockKiCost = b.comment("Share of your max ki tearing a block out costs. Holding it costs what telekinesis does.")
                    .defineInRange("kiCost", 0.06, 0.0, 1.0);
            rockThrowSpeed = b.comment("Blocks a tick a thrown rock flies.")
                    .defineInRange("throwSpeed", 2.0, 0.2, 4.0);
            rockDamage = b.comment("Share of your melee damage a rock deals when it hits at full speed.")
                    .defineInRange("damage", 0.75, 0.0, 5.0);
            rockCooldown = b.comment("Seconds after a throw before you can tear out another.")
                    .defineInRange("cooldownSeconds", 2, 0, 60);
            rockClusterBlocks = b.comment("Most blocks one lift holds. Keep the key down to pull more around the first. 1 is a single rock.")
                    .defineInRange("clusterBlocks", 20, 1, 40);
            rockClusterTicks = b.comment("Ticks between each extra block while you hold the key. 20 ticks is 1 second.")
                    .defineInRange("clusterTicks", 4, 1, 40);
            rockClusterRadius = b.comment("How far from the first block, in blocks, the others can come from.")
                    .defineInRange("clusterRadius", 3, 1, 5);
            rockClusterKiCost = b.comment("Share of your max ki each extra block costs.")
                    .defineInRange("clusterKiCost", 0.015, 0.0, 1.0);
            rockClusterDamage = b.comment("How many times harder a full cluster hits than one rock. Each mob is hit once a throw.")
                    .defineInRange("clusterDamage", 2.5, 1.0, 10.0);
            rockClusterPerTier = b.comment("Extra blocks one lift holds for each tier of the form you're in. 0 keeps every form at clusterBlocks.")
                    .defineInRange("clusterPerTier", 4, 0, 20);
            rockClusterMost = b.comment("Most blocks one lift ever holds, in any form.")
                    .defineInRange("clusterMost", 40, 1, 120);
            b.pop();

            b.push("telekineticWave");
            wave = b.comment("A Glind spell: shove every mob in front of you back. It deals no damage itself.")
                    .define("enabled", true);
            waveRange = b.comment("Blocks the wave reaches.")
                    .defineInRange("range", 8.0, 2.0, 24.0);
            waveAngle = b.comment("Degrees either side of where you look that the wave covers.")
                    .defineInRange("angle", 40.0, 5.0, 90.0);
            waveStrength = b.comment("Blocks a tick something right in front of you is shoved; half that at the edge of the range.")
                    .defineInRange("strength", 1.6, 0.2, 4.0);
            waveKiCost = b.comment("Share of your max ki a wave costs.")
                    .defineInRange("kiCost", 0.08, 0.0, 1.0);
            waveCooldown = b.comment("Seconds between waves.")
                    .defineInRange("cooldownSeconds", 4, 0, 60);
            b.pop();

            b.push("mend");
            mend = b.comment("A Glind spell: stand still and spend ki to repair the armor you're wearing.")
                    .define("enabled", true);
            mendSeconds = b.comment("Longest a mend lasts. It stops early once everything is repaired.")
                    .defineInRange("seconds", 4, 1, 30);
            mendShare = b.comment("Share of each piece's durability repaired every second.")
                    .defineInRange("repairShare", 0.25, 0.01, 1.0);
            mendKiPerSecond = b.comment("Share of your max ki each second of mending costs.")
                    .defineInRange("kiPerSecond", 0.04, 0.0, 1.0);
            mendFriends = b.comment("Mend the armor of the player you're looking at instead of your own, with your ki.")
                    .define("friends", true);
            mendFriendRange = b.comment("Blocks away a player can be to have their armor mended.")
                    .defineInRange("friendRange", 8.0, 1.0, 32.0);
            mendFriendsPartyOnly = b.comment("Only players in your DragonMineZ party can have their armor mended by you.")
                    .define("friendsPartyOnly", true);
            b.pop();
            b.pop();

            b.push("server");
            b.push("messages");
            newsRange = b.comment("Blocks within which bystanders also see duel news, first transformations and combined attacks. 0 is only those involved.")
                    .defineInRange("newsRange", 0, 0, 1024);
            b.pop();

            b.push("status");
            statusPermission = b.comment("Permission level needed for /dmzzero status. 2 is ops, 0 lets every player use it.")
                    .defineInRange("permission", 2, 0, 4);
            statusTiming = b.comment("Time each feature's work every server tick, for /dmzzero status.")
                    .define("timing", true);
            statusSeconds = b.comment("Seconds of server ticks each /dmzzero status report covers.")
                    .defineInRange("seconds", 60, 5, 600);
            b.pop();

            b.push("commands");
            for (ZeroCommand c : ZeroCommand.values()) {
                if (!c.configured()) continue;
                commandLevels.put(c, b.comment(CommandText.comment(c.summary(), c.ops()))
                        .defineInRange(c.key(), c.minLevel(), c.minLevel(), ZeroCommand.MOST));
            }
            b.pop();

            b.push("backups");
            backups = b.comment("Keeps copies of each player's DragonMineZ character. Ops restore one with /dmzzero backup.")
                    .define("enabled", true);
            backupKeep = b.comment("Copies kept per player.")
                    .defineInRange("keep", 5, 1, 50);
            backupMinutes = b.comment("Minutes between two copies while a player is online.")
                    .defineInRange("minutes", 60, 5, 1440);
            b.pop();

            b.push("characters");
            characterTransfers = b.comment("Ops can export a player to a file, import one, and reset parts of a player's DMZ Zero data.")
                    .define("enabled", true);
            b.pop();

            b.push("conditions");
            conditions = b.comment("Datapacks, advancements and loot tables can check DragonMineZ's race, form, Potential and battle power.")
                    .define("enabled", true);
            b.pop();
            b.pop();
        }

        private static Map<String, List<ForgeConfigSpec.DoubleValue>> ownPotentialChances(ForgeConfigSpec.Builder b, List<String> names,
                                                                                         String who, String unset) {
            Map<String, List<ForgeConfigSpec.DoubleValue>> table = new LinkedHashMap<>();
            for (String name : names) {
                b.push(name);
                List<ForgeConfigSpec.DoubleValue> own = new ArrayList<>();
                for (int p = Potential.MIN; p <= Potential.MAX; p++) {
                    own.add(b.comment("Percent chance " + who + " rolls Potential " + p + ". -1 " + unset + p + ".")
                            .defineInRange("chance" + p, Potential.SAME_AS_GENERAL, Potential.SAME_AS_GENERAL, 100.0));
                }
                table.put(name, own);
                b.pop();
            }
            return table;
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue shake;
        public final ForgeConfigSpec.DoubleValue shakeStrength;
        public final ForgeConfigSpec.BooleanValue flashes;
        public final ForgeConfigSpec.BooleanValue hairFlicker;
        public final ForgeConfigSpec.BooleanValue sky;
        public final ForgeConfigSpec.DoubleValue stormStrength;
        public final ForgeConfigSpec.BooleanValue senseMarker;
        public final ForgeConfigSpec.BooleanValue auraLight;
        public final ForgeConfigSpec.BooleanValue hideOtherAuras;
        public final ForgeConfigSpec.BooleanValue masteryBar;
        public final ForgeConfigSpec.EnumValue<MasteryPlace> masteryBarPlace;
        public final ForgeConfigSpec.DoubleValue masteryBarSize;
        public final ForgeConfigSpec.BooleanValue fusionBar;
        public final ForgeConfigSpec.EnumValue<MasteryPlace> fusionBarPlace;
        public final ForgeConfigSpec.DoubleValue fusionBarSize;
        public final ForgeConfigSpec.DoubleValue textSize;
        public final ForgeConfigSpec.BooleanValue hexagonFormColor;
        public final ForgeConfigSpec.BooleanValue pinTechniques;
        public final ForgeConfigSpec.BooleanValue potentialOdds;
        public final ForgeConfigSpec.BooleanValue partyPotential;
        public final ForgeConfigSpec.BooleanValue jeiMasters;
        public final ForgeConfigSpec.BooleanValue jeiWishes;
        public final ForgeConfigSpec.BooleanValue jeiKikono;
        public final ForgeConfigSpec.BooleanValue jeiBlocks;
        public final ForgeConfigSpec.BooleanValue perServer;
        public final ForgeConfigSpec.IntValue frameTarget;
        public final ForgeConfigSpec.BooleanValue auraTint;
        public final ForgeConfigSpec.BooleanValue pingLabels;
        public final ForgeConfigSpec.BooleanValue chargeLabels;
        public final ForgeConfigSpec.BooleanValue clashLabels;
        public final ForgeConfigSpec.BooleanValue chamberReadout;
        public final ForgeConfigSpec.BooleanValue cloudHoles;
        public final ForgeConfigSpec.BooleanValue callouts;
        public final ForgeConfigSpec.BooleanValue ownCallouts;
        public final ForgeConfigSpec.BooleanValue kiLight;
        public final ForgeConfigSpec.BooleanValue auraBreathing;
        public final ForgeConfigSpec.BooleanValue lightningLight;
        public final ForgeConfigSpec.BooleanValue explosionLight;
        public final ForgeConfigSpec.IntValue lightRange;
        public final ForgeConfigSpec.BooleanValue debugLines;
        public final ForgeConfigSpec.BooleanValue beamWake;
        public final ForgeConfigSpec.BooleanValue kiTrails;
        public final ForgeConfigSpec.BooleanValue nimbusTrails;
        public final ForgeConfigSpec.BooleanValue missingServerLine;
        public final ForgeConfigSpec.BooleanValue keyClashes;
        public final ForgeConfigSpec.EnumValue<UltraKeys> ultraKeys;
        public final ForgeConfigSpec.BooleanValue techniqueSetName;
        public final ForgeConfigSpec.BooleanValue effectHealth;
        public final ForgeConfigSpec.ConfigValue<String> poisonHealth;
        public final ForgeConfigSpec.ConfigValue<String> witherHealth;
        public final ForgeConfigSpec.BooleanValue kiBlast;
        public final ForgeConfigSpec.EnumValue<BlastTap> kiBlastTap;
        public final ForgeConfigSpec.EnumValue<BlastHold> kiBlastHold;
        public final ForgeConfigSpec.BooleanValue kiBlastOwnColors;
        public final ForgeConfigSpec.ConfigValue<String> kiBlastInside;
        public final ForgeConfigSpec.ConfigValue<String> kiBlastEdge;
        public final ForgeConfigSpec.BooleanValue watchMarkers;
        public final ForgeConfigSpec.BooleanValue chant;
        public final ForgeConfigSpec.IntValue chantTicks;
        public final ForgeConfigSpec.BooleanValue stackForms;
        public final ForgeConfigSpec.BooleanValue gather;
        public final ForgeConfigSpec.DoubleValue gatherAt;
        public final ForgeConfigSpec.BooleanValue landingCrouch;
        public final ForgeConfigSpec.BooleanValue waterRipples;
        public final ForgeConfigSpec.BooleanValue hoverRipples;
        public final ForgeConfigSpec.BooleanValue fightMusic;
        public final ForgeConfigSpec.EnumValue<FightTrack> fightTrack;
        public final ForgeConfigSpec.DoubleValue fightMusicVolume;
        public final ForgeConfigSpec.BooleanValue chamberClock;
        public final ForgeConfigSpec.BooleanValue pocketRadar;
        public final ForgeConfigSpec.BooleanValue radarBeep;
        public final ForgeConfigSpec.DoubleValue radarBeepVolume;
        public final ForgeConfigSpec.BooleanValue sleepBubble;
        public final ForgeConfigSpec.BooleanValue sleepFlat;
        public final ForgeConfigSpec.BooleanValue sleepBubblePop;
        public final ForgeConfigSpec.BooleanValue dragonEyes;
        public final ForgeConfigSpec.DoubleValue dragonEyeGlow;
        public final ForgeConfigSpec.DoubleValue othersKi;
        public final ForgeConfigSpec.BooleanValue kiSounds;
        public final Map<KiSound, ForgeConfigSpec.DoubleValue> kiSoundVolumes = new EnumMap<>(KiSound.class);

        Client(ForgeConfigSpec.Builder b) {
            ConfigHeader.define(b);
            b.push("fighting");
            b.push("impacts");
            shake = b.comment("Shake the camera when someone nearby transforms into a heavy form.").define("screenShake", true);
            shakeStrength = b.comment("Camera shake strength.").defineInRange("screenShakeStrength", 1.0, 0.0, 3.0);
            flashes = b.comment("Flash the screen when someone nearby reaches a bright or dark form.").define("screenFlashes", true);
            hairFlicker = b.comment("Hair and eyes flicker between colors while transforming, instead of fading.").define("hairFlicker", true);
            sky = b.comment("Clouds and storms gather around the strongest transformations. Your screen only.")
                    .define("skyReactions", true);
            stormStrength = b.comment("How heavy storms from transformations get. 1 is normal. From 1.5, Super Saiyan 3 brings a full storm too.")
                    .defineInRange("stormStrength", 1.0, 0.0, 3.0);
            landingCrouch = b.comment("Landing hard puts you in a crouch for a moment. Players around you see it too.")
                    .define("landingCrouch", true);
            waterRipples = b.comment("Charging ki over water sends rings across it. Your screen only.")
                    .define("waterRipples", true);
            hoverRipples = b.comment("Flying slowly a few blocks over water sends gentler rings across it. Your screen only.")
                    .define("hoverRipples", true);
            b.pop();

            b.push("fightMusic");
            fightMusic = b.comment("Your duels and Null Realm battles play one of DragonMineZ's music disc tracks. Your speakers only.")
                    .define("enabled", true);
            fightTrack = b.comment("The track your fights play. RANDOM picks a Dragon Ball one each time.")
                    .defineEnum("track", FightTrack.THE_SUPER_WARRIOR_CANT_REST);
            fightMusicVolume = b.comment("Fight music volume, on top of Minecraft's Music volume.")
                    .defineInRange("volume", 0.7, 0.0, 1.0);
            b.pop();

            b.push("callouts");
            callouts = b.comment("Show a technique's name over whoever fires it.").define("enabled", true);
            ownCallouts = b.comment("Show your own callouts in third person.").define("own", true);
            chant = b.comment("While a technique charges, its name builds up: Ka... me... ha... me... and HA! on release.")
                    .define("chant", true);
            chantTicks = b.comment("Ticks between chanted parts. 20 ticks is 1 second.")
                    .defineInRange("chantTicks", 8, 1, 40);
            stackForms = b.comment("A stacked form like Kaioken leads the callout: Kaioken x3 Kamehameha!")
                    .define("stackForms", true);
            b.pop();
            b.pop();

            b.push("beams");
            b.push("effects");
            cloudHoles = b.comment("A beam through the clouds leaves a hole that slowly closes. Not with Fabulous graphics or shaders.")
                    .define("cloudHoles", true);
            beamWake = b.comment("Low beams stir up water, plants and dust along their path. Your screen only.")
                    .define("wake", true);
            b.pop();
            b.pop();

            b.push("ki");
            b.push("auras");
            hideOtherAuras = b.comment("Don't draw other players' auras. Their lightning, hair and charge pose still show. Your screen only.")
                    .define("hideOthers", false);
            b.pop();

            b.push("light");
            auraLight = b.comment("Auras light up the area around them. Your screen only.")
                    .define("auraLight", true);
            kiLight = b.comment("Ki attacks light up the area as they fly. Your screen only.")
                    .define("kiLight", true);
            auraBreathing = b.comment("An aura's light dims a little and comes back every two seconds, like a breath. Your screen only.")
                    .define("breathe", true);
            lightningLight = b.comment("Lightning lights up the ground around it for the moment it strikes. Your screen only.")
                    .define("lightning", true);
            explosionLight = b.comment("A ki blast's explosion lights up the area for a moment. Your screen only.")
                    .define("explosions", true);
            lightRange = b.comment("How far away, in blocks, auras and ki light up the world. Less is lighter on a slow computer. Your screen only.")
                    .defineInRange("range", 96, 16, 96);
            b.pop();

            b.push("blast");
            kiBlast = b.comment("Use the choices below for the basic ki blast, and list Ki Blast in the Ki Attacks menu.")
                    .define("enabled", true);
            kiBlastTap = b.comment("What tapping the ki blast bind fires. An empty technique slot fires the ki blast.")
                    .defineEnum("tap", BlastTap.BLAST);
            kiBlastHold = b.comment("What holding the ki blast bind fires. An empty technique slot fires the volley.")
                    .defineEnum("hold", BlastHold.VOLLEY);
            kiBlastOwnColors = b.comment("Use the two colors below instead of your aura's.")
                    .define("ownColors", false);
            kiBlastInside = b.comment("Color inside the blast, like #33CCFF, or aura for your aura's color.")
                    .define("inside", BlastColor.AURA, BlastColor::valid);
            kiBlastEdge = b.comment("Color of the blast's edge, like #2BADD9, or aura for a darker shade of your aura's color.")
                    .define("edge", BlastColor.AURA, BlastColor::valid);
            b.pop();

            b.push("gathering");
            gather = b.comment("Overcharging a technique pulls DragonMineZ's ki specks and dust in toward the hands. Your screen only.")
                    .define("enabled", true);
            gatherAt = b.comment("Charge, in percent, where gathering starts. Overcharging starts past 100.")
                    .defineInRange("startAt", 100.0, 0.0, 175.0);
            b.pop();

            b.push("share");
            auraTint = b.comment("A player receiving ki has their aura tinted by the donors' colors.").define("auraTint", true);
            b.pop();

            b.push("powerSense");
            senseMarker = b.comment("A marker at the screen edge points to a much stronger power you feel.").define("marker", true);
            kiTrails = b.comment("With DMZ's ki sense on, fighters leave a trail where they flew in the last 5 seconds.")
                    .define("kiTrails", true);
            nimbusTrails = b.comment("With DMZ's ki sense on, a ridden Nimbus leaves a trail in its own color, yours included.")
                    .define("nimbusTrails", true);
            b.pop();

            b.push("kamiWatch");
            watchMarkers = b.comment("During Kami's watch, markers at the screen edge show each power and its distance.")
                    .define("markers", true);
            b.pop();

            b.push("scouters");
            pingLabels = b.comment("Show scouter pings and power spikes as labels, with an arrow when off screen.")
                    .define("pingLabels", true);
            chargeLabels = b.comment("Show what players nearby are charging while you wear a scouter.")
                    .define("chargeLabels", true);
            clashLabels = b.comment("Show how a beam clash nearby is going while you wear a scouter.")
                    .define("clashLabels", true);
            b.pop();
            b.pop();

            b.push("world");
            b.push("timeChamber");
            chamberReadout = b.comment("Show the Time Chamber depth's TP multiplier at the top of the screen.")
                    .define("readout", true);
            chamberClock = b.comment("Show the time you have left in the Time Chamber at the top of the screen.")
                    .define("clock", true);
            b.pop();

            b.push("radar");
            pocketRadar = b.comment("A Dragon Radar shows while it's anywhere on your hotbar, not only in your hands.")
                    .define("pocket", true);
            radarBeep = b.comment("The Dragon Radar beeps, faster the closer the nearest ball in range is, until you reach it.")
                    .define("beep", true);
            radarBeepVolume = b.comment("How loud the Dragon Radar's beep is, on top of Minecraft's Players volume.")
                    .defineInRange("beepVolume", 0.7, 0.0, 1.0);
            b.pop();

            b.push("sleep");
            sleepBubble = b.comment("A bubble swells and shrinks on the nose of sleeping players. Your screen only.")
                    .define("bubble", true);
            sleepFlat = b.comment("Players lie flat in bed, as in plain Minecraft, not in DragonMineZ's standing pose. Your screen only.")
                    .define("lieFlat", true);
            sleepBubblePop = b.comment("The bubble pops when its player wakes up or is hit. Your screen only.")
                    .define("pop", true);
            b.pop();

            b.push("dragons");
            dragonEyes = b.comment("A dragon's eyes flare red as it grants a wish. Your screen only.")
                    .define("eyes", true);
            dragonEyeGlow = b.comment("How far the glow round a dragon's eyes reaches. 1 is normal, 0 leaves only the red eyes.")
                    .defineInRange("eyeGlow", 1.0, 0.0, 3.0);
            b.pop();
            b.pop();

            b.push("hud");
            masteryBar = b.comment("A bar shows your current form's name and mastery, drawn like your DragonMineZ HUD. Your screen only.")
                    .define("masteryBar", false);
            masteryBarPlace = b.comment("Where the bar goes. It moves aside for DragonMineZ's own HUD.")
                    .defineEnum("masteryBarPlace", MasteryPlace.BOTTOM_RIGHT);
            masteryBarSize = b.comment("How big the bar is. 1 is the normal size.")
                    .defineInRange("masteryBarSize", 1.0, 0.5, 2.0);
            fusionBar = b.comment("While you're fused, a bar shows how long the fusion has left, drawn like your DragonMineZ HUD.")
                    .define("fusionBar", true);
            fusionBarPlace = b.comment("Where the fusion bar goes. It moves aside for DragonMineZ's own HUD and the mastery bar.")
                    .defineEnum("fusionBarPlace", MasteryPlace.BOTTOM_RIGHT);
            fusionBarSize = b.comment("How big the fusion bar is. 1 is the normal size.")
                    .defineInRange("fusionBarSize", 1.0, 0.5, 2.0);
            textSize = b.comment("How big DMZ Zero's text is: callouts, scouter labels, title cards, the Chamber readout, Kami's watch. 1 is normal.")
                    .defineInRange("textSize", 1.0, 0.5, 2.0);
            debugLines = b.comment("Add your Potential, form, gravity and Time Chamber state to the F3 screen.")
                    .define("debugLines", true);
            missingServerLine = b.comment("Say in chat when the server you join doesn't have DMZ Zero.")
                    .define("missingServerLine", true);
            keyClashes = b.comment("When you join a world, say in chat if one of DMZ Zero's keys is on the same key as another key in Controls.")
                    .define("keyClashes", true);
            ultraKeys = b.comment("DMZ Ultra's keys on K: MOVE takes them off it at the next start, once, then says MOVED. LEAVE doesn't touch them.")
                    .defineEnum("ultraKeys", UltraKeys.MOVE);
            techniqueSetName = b.comment("Show the name of the technique set in your slots in the bottom left corner.")
                    .define("techniqueSetName", true);
            effectHealth = b.comment("Your DragonMineZ health bar changes color while you're poisoned or withering, like Minecraft's hearts.")
                    .define("effectHealth", true);
            poisonHealth = b.comment("The health bar's color while you're poisoned, like #8FA32B.")
                    .define("poisonHealth", "#8FA32B", BlastColor::isHex);
            witherHealth = b.comment("The health bar's color while you're withering, like #958B9F.")
                    .define("witherHealth", "#958B9F", BlastColor::isHex);
            b.pop();

            b.push("sounds");
            othersKi = b.comment("How loud other players' ki sounds are, on top of DragonMineZ's ki volume. 1 changes nothing, 0 mutes them.")
                    .defineInRange("othersKi", 1.0, 0.0, 1.0);
            kiSounds = b.comment("Play the ki blast and form sounds below in place of DragonMineZ's. Your speakers only.")
                    .define("enabled", true);
            for (KiSound sound : KiSound.values()) {
                kiSoundVolumes.put(sound, b.comment(sound.comment()).defineInRange(sound.key(), 1.0, 0.0, 4.0));
            }
            b.pop();

            b.push("menus");
            hexagonFormColor = b.comment("Fill the hexagon stats view with your current form's aura color.")
                    .define("hexagonFormColor", true);
            pinTechniques = b.comment("Shift-click a technique in the skills menu to pin it to the top of the list.")
                    .define("pinTechniques", true);
            potentialOdds = b.comment("Show the server's Potential odds on DragonMineZ's race selection screen.")
                    .define("potentialOdds", true);
            partyPotential = b.comment("Show each party member's Potential in DragonMineZ's party menu.")
                    .define("partyPotential", true);
            jeiMasters = b.comment("List DragonMineZ's skills in JEI, with the masters who teach them and what they cost.")
                    .define("jeiMasters", true);
            jeiWishes = b.comment("List each dragon's wishes in JEI, with the items they give.")
                    .define("jeiWishes", true);
            jeiKikono = b.comment("JEI's + button fills a Kikono Station for you. On a server, JEI has to be installed there too.")
                    .define("jeiKikono", true);
            jeiBlocks = b.comment("Show in JEI what burns in the Fuel Generator, and pages on DragonMineZ's machines, Punch Machine and ores.")
                    .define("jeiBlocks", true);
            perServer = b.comment("Keep a separate copy of these settings for each server you join, and one for singleplayer.")
                    .define("perServer", false);
            b.pop();

            b.push("performance");
            frameTarget = b.comment("Below this many frames a second, DMZ Zero's own ki light and particles thin out until it recovers. 0 never does.")
                    .defineInRange("frameTarget", 30, 0, 240);
            b.pop();
        }
    }
}
