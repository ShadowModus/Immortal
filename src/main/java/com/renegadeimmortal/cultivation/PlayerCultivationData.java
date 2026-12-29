package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.config.ModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PlayerCultivationData {
    public static final int MAX_QI_CONDENSATION_LEVEL = 15;

    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String QI_KEY = "Qi";
    private static final String LEVEL_KEY = "CultivationLevel";
    private static final String REALM_KEY = "CultivationRealm";
    private static final String MEDITATING_KEY = "Meditating";
    private static final String CULTIVATION_INJURY_KEY = "CultivationInjury";
    private static final String MEDITATION_TICKS_KEY = "MeditationTicks";
    private static final String MEDITATION_LAST_X_KEY = "MeditationLastX";
    private static final String MEDITATION_LAST_Y_KEY = "MeditationLastY";
    private static final String MEDITATION_LAST_Z_KEY = "MeditationLastZ";
    private static final String MEDITATION_POSITION_SET_KEY = "MeditationPositionSet";
    private static final String BREAKTHROUGH_PREPARATION_KEY = "BreakthroughPreparation";
    private static final String PREPARATION_MEDITATION_TICKS_KEY = "PreparationMeditationTicks";
    private static final String BREAKTHROUGH_LOCK_UNTIL_KEY = "BreakthroughLockUntil";
    public static final int MAX_BREAKTHROUGH_PREPARATION = 100;
    public static final int MIN_BREAKTHROUGH_PREPARATION = 25;

    public enum BreakthroughResult {
        SUCCESS,
        FAILURE,
        INSUFFICIENT_QI,
        INSUFFICIENT_PREPARATION,
        BREAKTHROUGH_IN_PROGRESS,
        CULTIVATION_LIMIT,
        INSUFFICIENT_MERIDIAN_QUALITY,
        INSIGHT_REQUIRED
    }

    private PlayerCultivationData() {
    }

    private static CompoundTag getData(Player player) {
        CompoundTag persistentData = player.getPersistentData();
        if (!persistentData.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            persistentData.put(ROOT_KEY, new CompoundTag());
        }

        CompoundTag data = persistentData.getCompound(ROOT_KEY);
        if (!data.contains(LEVEL_KEY, Tag.TAG_INT)) data.putInt(LEVEL_KEY, 0);
        if (!data.contains(REALM_KEY, Tag.TAG_INT)) data.putInt(REALM_KEY, 0);
        if (!data.contains(QI_KEY, Tag.TAG_LONG)) data.putLong(QI_KEY, 0L);
        if (!data.contains(CULTIVATION_INJURY_KEY, Tag.TAG_INT)) data.putInt(CULTIVATION_INJURY_KEY, 0);
        if (!data.contains(MEDITATION_TICKS_KEY, Tag.TAG_INT)) data.putInt(MEDITATION_TICKS_KEY, 0);
        if (!data.contains(BREAKTHROUGH_PREPARATION_KEY, Tag.TAG_INT)) data.putInt(BREAKTHROUGH_PREPARATION_KEY, 0);
        if (!data.contains(PREPARATION_MEDITATION_TICKS_KEY, Tag.TAG_INT)) data.putInt(PREPARATION_MEDITATION_TICKS_KEY, 0);
        return data;
    }

    public static long getQi(Player player) {
        return getData(player).getLong(QI_KEY);
    }

    public static void addQi(Player player, long amount) {
        if (amount <= 0) return;
        CompoundTag data = getData(player);
        long current = data.getLong(QI_KEY);
        long maximum = getMaxQi(player);
        long updated = current > maximum - amount ? maximum : current + amount;
        data.putLong(QI_KEY, Math.min(updated, maximum));
    }

    public static boolean spendQi(Player player, long amount) {
        if (amount <= 0L) return false;
        CompoundTag data = getData(player);
        long current = data.getLong(QI_KEY);
        if (current < amount) return false;
        data.putLong(QI_KEY, current - amount);
        return true;
    }

    public static int getRealmIndex(Player player) {
        return Math.max(0, Math.min(2, getData(player).getInt(REALM_KEY)));
    }

    public static int getCultivationLevel(Player player) {
        int max = getMaxCultivationLevel(player);
        return Math.max(0, Math.min(max, getData(player).getInt(LEVEL_KEY)));
    }

    public static int getMaxCultivationLevel(Player player) {
        return getRealmIndex(player) == 0 ? MAX_QI_CONDENSATION_LEVEL : 3;
    }

    public static long getMaxQi(Player player) {
        long base = ModConfig.MAX_QI.get();
        long multiplier = getRealmIndex(player) == 0 ? 1L : getRealmIndex(player) == 1 ? 3L : 9L;
        return base > Long.MAX_VALUE / multiplier ? Long.MAX_VALUE : base * multiplier;
    }

    public static String getStage(Player player) {
        int realm = getRealmIndex(player);
        int level = getCultivationLevel(player);
        if (realm == 0) return level == 0 ? "Смертный" : "Сгущение Ци — " + level + "-й уровень";
        String[] names = {"", "Начальная ступень", "Средняя ступень", "Поздняя ступень"};
        if (realm == 1) return "Создание основы — " + names[Math.max(1, Math.min(3, level))];
        return "Формирование ядра — " + names[Math.max(1, Math.min(3, level))];
    }

    public static double getCombatDamageMultiplier(Player player) {
        int realm = getRealmIndex(player);
        int level = getCultivationLevel(player);
        if (realm == 0) return 1.0D + level * 0.01D;
        if (realm == 1) return 1.15D + Math.max(0, level - 1) * 0.05D;
        return 1.35D + Math.max(0, level - 1) * 0.08D;
    }

    public static float getDamageReduction(Player player) {
        int realm = getRealmIndex(player);
        int level = getCultivationLevel(player);
        if (realm == 0) return Math.min(0.075F, level * 0.005F);
        if (realm == 1) return Math.min(0.16F, 0.10F + Math.max(0, level - 1) * 0.03F);
        return Math.min(0.22F, 0.16F + Math.max(0, level - 1) * 0.03F);
    }

    public static boolean isMeditating(Player player) {
        return getData(player).getBoolean(MEDITATING_KEY);
    }

    /** Meditation starts when the cultivator is alive, conscious, not mounted and outside fluids. */
    public static boolean canStartMeditation(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSleeping() || player.isInWater() || player.isInLava()) {
            return false;
        }
        // Do not rely on onGround()/isSprinting(): both can remain transiently out of sync
        // between client and integrated server even when the player is visibly standing still.
        return isNearlyStationary(player);
    }

    /** Any actual movement interrupts meditation, including walking and sprinting. */
    public static boolean canContinueMeditation(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSleeping() || player.isInWater() || player.isInLava()
                || player.isSprinting()) {
            return false;
        }

        CompoundTag data = getData(player);
        if (!data.getBoolean(MEDITATION_POSITION_SET_KEY)) {
            rememberMeditationPosition(player, data);
            return true;
        }

        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        double dx = x - data.getDouble(MEDITATION_LAST_X_KEY);
        double dy = y - data.getDouble(MEDITATION_LAST_Y_KEY);
        double dz = z - data.getDouble(MEDITATION_LAST_Z_KEY);

        // Update the baseline every server tick so even a short run is detected immediately.
        rememberMeditationPosition(player, data);

        net.minecraft.world.phys.Vec3 velocity = player.getDeltaMovement();
        boolean horizontalMovement = dx * dx + dz * dz > 0.0004D; // more than 0.02 blocks/tick
        boolean verticalMovement = Math.abs(dy) > 0.02D || Math.abs(velocity.y) > 0.08D;
        return !horizontalMovement && !verticalMovement;
    }

    private static void rememberMeditationPosition(Player player, CompoundTag data) {
        data.putDouble(MEDITATION_LAST_X_KEY, player.getX());
        data.putDouble(MEDITATION_LAST_Y_KEY, player.getY());
        data.putDouble(MEDITATION_LAST_Z_KEY, player.getZ());
        data.putBoolean(MEDITATION_POSITION_SET_KEY, true);
    }

    private static boolean isNearlyStationary(Player player) {
        net.minecraft.world.phys.Vec3 velocity = player.getDeltaMovement();
        return velocity.horizontalDistanceSqr() <= 0.01D && Math.abs(velocity.y) <= 0.08D;
    }

    public static void stopMeditation(Player player) {
        CompoundTag data = getData(player);
        data.putBoolean(MEDITATING_KEY, false);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        data.putBoolean(MEDITATION_POSITION_SET_KEY, false);
    }

    public static boolean toggleMeditation(Player player) {
        if (isMeditating(player)) {
            stopMeditation(player);
            return false;
        }
        if (!canStartMeditation(player)) return false;
        CompoundTag data = getData(player);
        data.putBoolean(MEDITATING_KEY, true);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        rememberMeditationPosition(player, data);
        return true;
    }

    public static int getCultivationInjury(Player player) {
        return Math.max(0, Math.min(100, getData(player).getInt(CULTIVATION_INJURY_KEY)));
    }

    public static void damageCultivation(Player player, int amount) {
        if (amount <= 0) return;
        CompoundTag data = getData(player);
        data.putInt(CULTIVATION_INJURY_KEY,
                Math.min(100, data.getInt(CULTIVATION_INJURY_KEY) + amount));
    }

    public static void healCultivation(Player player, int amount) {
        if (amount <= 0) return;
        CompoundTag data = getData(player);
        data.putInt(CULTIVATION_INJURY_KEY,
                Math.max(0, data.getInt(CULTIVATION_INJURY_KEY) - amount));
    }

    public static int getMeditationTicks(Player player) {
        return getData(player).getInt(MEDITATION_TICKS_KEY);
    }

    public static void setMeditationTicks(Player player, int ticks) {
        getData(player).putInt(MEDITATION_TICKS_KEY, Math.max(0, ticks));
    }

    public static int getBreakthroughPreparation(Player player) {
        return Math.max(0, Math.min(MAX_BREAKTHROUGH_PREPARATION,
                getData(player).getInt(BREAKTHROUGH_PREPARATION_KEY)));
    }

    public static boolean tickBreakthroughPreparation(Player player) {
        CompoundTag data = getData(player);
        if (getQi(player) < getMaxQi(player)) {
            data.putInt(PREPARATION_MEDITATION_TICKS_KEY, 0);
            return false;
        }
        int ticks = data.getInt(PREPARATION_MEDITATION_TICKS_KEY) + 20;
        if (ticks >= 100) {
            data.putInt(PREPARATION_MEDITATION_TICKS_KEY, 0);
            return true;
        }
        data.putInt(PREPARATION_MEDITATION_TICKS_KEY, ticks);
        return false;
    }

    public static void addBreakthroughPreparation(Player player, int amount) {
        if (amount <= 0) return;
        CompoundTag data = getData(player);
        data.putInt(BREAKTHROUGH_PREPARATION_KEY,
                Math.min(MAX_BREAKTHROUGH_PREPARATION, data.getInt(BREAKTHROUGH_PREPARATION_KEY) + amount));
    }

    private static void resetBreakthroughPreparation(Player player) {
        CompoundTag data = getData(player);
        data.putInt(BREAKTHROUGH_PREPARATION_KEY, 0);
        data.putInt(PREPARATION_MEDITATION_TICKS_KEY, 0);
    }

    public static BreakthroughResult attemptBreakthrough(Player player) {
        if (player instanceof ServerPlayer serverPlayer
                && getData(player).getLong(BREAKTHROUGH_LOCK_UNTIL_KEY) > serverPlayer.level().getGameTime()) {
            return BreakthroughResult.BREAKTHROUGH_IN_PROGRESS;
        }
        int realm = getRealmIndex(player);
        int level = getCultivationLevel(player);
        int maxLevel = getMaxCultivationLevel(player);
        if (realm >= 2 && level >= maxLevel) return BreakthroughResult.CULTIVATION_LIMIT;
        if (!CultivationInsightData.isReadyForNextBreakthrough(player)) return BreakthroughResult.INSIGHT_REQUIRED;

        long requiredQi = getMaxQi(player);
        if (getQi(player) < requiredQi) return BreakthroughResult.INSUFFICIENT_QI;
        boolean enteringRealm = (realm == 0 && level >= MAX_QI_CONDENSATION_LEVEL)
                || (realm == 1 && level >= 3);
        int requiredPreparation = enteringRealm ? MAX_BREAKTHROUGH_PREPARATION : MIN_BREAKTHROUGH_PREPARATION;
        if (getBreakthroughPreparation(player) < requiredPreparation) return BreakthroughResult.INSUFFICIENT_PREPARATION;

        int meridianHealth = MeridianData.getFlowEfficiencyPercent(player);
        if (enteringRealm && (meridianHealth < (realm == 0 ? 70 : 80)
                || getCultivationInjury(player) > (realm == 0 ? 25 : 15))) {
            return BreakthroughResult.INSUFFICIENT_MERIDIAN_QUALITY;
        }
        int injury = getCultivationInjury(player);
        int preparation = getBreakthroughPreparation(player);

        // Perfect preparation, full meridian flow and no cultivation injury give a 98% chance.
        // Preparation, meridian damage/blockages and cultivation injury lower the chance independently.
        double successChance = 98.0D
                - (MAX_BREAKTHROUGH_PREPARATION - preparation) * 0.35D
                - (100 - meridianHealth) * 0.25D
                - injury * 0.50D;
        successChance = Math.max(20.0D, Math.min(98.0D, successChance));

        CompoundTag data = getData(player);
        data.putBoolean(MEDITATING_KEY, false);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        data.putBoolean(MEDITATION_POSITION_SET_KEY, false);

        if (player.getRandom().nextDouble() < successChance / 100.0D) {
            data.putLong(QI_KEY, data.getLong(QI_KEY) - requiredQi);
            if (enteringRealm) {
                data.putInt(REALM_KEY, realm + 1);
                data.putInt(LEVEL_KEY, 1);
            } else {
                data.putInt(LEVEL_KEY, level + 1);
            }
            resetBreakthroughPreparation(player);
            if (player instanceof ServerPlayer serverPlayer) {
                // Блокировка длится столько же, сколько эффект у клиента.
                long durationTicks = enteringRealm ? (realm == 1 ? 360L : 190L) : 140L;
                data.putLong(BREAKTHROUGH_LOCK_UNTIL_KEY, serverPlayer.level().getGameTime() + durationTicks);
                BreakthroughEffects.start(serverPlayer, realm, level, enteringRealm, true);
            }
            return BreakthroughResult.SUCCESS;
        }

        // Failed breakthrough: lose only part of the stored Qi, then suffer backlash.
        long qiLoss = Math.max(1L, requiredQi * 30L / 100L);
        data.putLong(QI_KEY, Math.max(0L, data.getLong(QI_KEY) - qiLoss));
        damageCultivation(player, 10 + level);
        // Backlash is distributed independently: every section can suffer a different result.
        // Some sections may escape with minor strain while others receive severe damage or blockage.
        for (String channel : MeridianData.CHANNELS) {
            for (String segment : MeridianData.SEGMENTS) {
                int damage = 3 + player.getRandom().nextInt(8 + level / 2);
                int blockage = 1 + player.getRandom().nextInt(5 + level / 2);
                MeridianData.damageSegment(player, channel, segment, damage);
                MeridianData.addBlockage(player, channel, segment, blockage);
            }
        }
        resetBreakthroughPreparation(player);
        if (player instanceof ServerPlayer serverPlayer) {
            data.putLong(BREAKTHROUGH_LOCK_UNTIL_KEY, serverPlayer.level().getGameTime() + 90L);
            BreakthroughEffects.start(serverPlayer, realm, level, false, false);
        }
        return BreakthroughResult.FAILURE;
    }

    /**
     * Developer-only forced transition used to inspect the full realm-breakthrough VFX.
     * It intentionally skips Qi, preparation, meridian quality and chance checks.
     * No Qi is consumed; only cultivation realm/level and the normal visual cooldown change.
     */
    public static BreakthroughResult forceFoundationBreakthroughForTesting(ServerPlayer player) {
        CompoundTag data = getData(player);
        if (data.getLong(BREAKTHROUGH_LOCK_UNTIL_KEY) > player.level().getGameTime()) {
            return BreakthroughResult.BREAKTHROUGH_IN_PROGRESS;
        }

        data.putBoolean(MEDITATING_KEY, false);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        data.putBoolean(MEDITATION_POSITION_SET_KEY, false);
        data.putInt(REALM_KEY, 1);
        data.putInt(LEVEL_KEY, 1);
        resetBreakthroughPreparation(player);
        data.putLong(BREAKTHROUGH_LOCK_UNTIL_KEY, player.level().getGameTime() + 190L);
        BreakthroughEffects.start(player, 0, MAX_QI_CONDENSATION_LEVEL, true, true);
        return BreakthroughResult.SUCCESS;
    }

    /** Developer-only test setup: set Foundation Establishment to its final stage. */
    public static boolean forceFoundationThirdStageForTesting(ServerPlayer player) {
        CompoundTag data = getData(player);
        if (data.getLong(BREAKTHROUGH_LOCK_UNTIL_KEY) > player.level().getGameTime()) return false;
        if (getRealmIndex(player) != 1) return false;
        data.putBoolean(MEDITATING_KEY, false);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        data.putBoolean(MEDITATION_POSITION_SET_KEY, false);
        data.putInt(LEVEL_KEY, 3);
        resetBreakthroughPreparation(player);
        return true;
    }

    /** Developer-only test: force the Foundation Establishment -> Core Formation transition. */
    public static BreakthroughResult forceCoreFormationForTesting(ServerPlayer player) {
        CompoundTag data = getData(player);
        if (data.getLong(BREAKTHROUGH_LOCK_UNTIL_KEY) > player.level().getGameTime()) {
            return BreakthroughResult.BREAKTHROUGH_IN_PROGRESS;
        }
        if (getRealmIndex(player) != 1 || getCultivationLevel(player) < 3) {
            return BreakthroughResult.CULTIVATION_LIMIT;
        }
        data.putBoolean(MEDITATING_KEY, false);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        data.putBoolean(MEDITATION_POSITION_SET_KEY, false);
        data.putInt(REALM_KEY, 2);
        data.putInt(LEVEL_KEY, 1);
        resetBreakthroughPreparation(player);
        data.putLong(BREAKTHROUGH_LOCK_UNTIL_KEY, player.level().getGameTime() + 360L);
        BreakthroughEffects.start(player, 1, 3, true, true);
        return BreakthroughResult.SUCCESS;
    }

    /**
     * Developer-only test command: advances exactly one Qi Condensation micro-stage.
     * Skips Qi, preparation, insight, meridian and success-chance checks, but preserves
     * the normal breakthrough VFX and animation lock so each stage can be inspected.
     */
    public static BreakthroughResult forceMicroBreakthroughForTesting(ServerPlayer player) {
        CompoundTag data = getData(player);
        if (data.getLong(BREAKTHROUGH_LOCK_UNTIL_KEY) > player.level().getGameTime()) {
            return BreakthroughResult.BREAKTHROUGH_IN_PROGRESS;
        }
        if (getRealmIndex(player) != 0 || getCultivationLevel(player) >= MAX_QI_CONDENSATION_LEVEL) {
            return BreakthroughResult.CULTIVATION_LIMIT;
        }

        int currentLevel = getCultivationLevel(player);
        data.putBoolean(MEDITATING_KEY, false);
        data.putInt(MEDITATION_TICKS_KEY, 0);
        data.putBoolean(MEDITATION_POSITION_SET_KEY, false);
        data.putInt(LEVEL_KEY, currentLevel + 1);
        resetBreakthroughPreparation(player);
        data.putLong(BREAKTHROUGH_LOCK_UNTIL_KEY, player.level().getGameTime() + 140L);
        BreakthroughEffects.start(player, 0, currentLevel, false, true);
        return BreakthroughResult.SUCCESS;
    }

    public static long getMeditationQiGain(Player player, long baseGain) {
        if (baseGain <= 0) return 0L;
        int flow = MeridianData.getFlowEfficiencyPercent(player);
        int injuryPenalty = getCultivationInjury(player);
        // Higher cultivation realms can absorb Qi more efficiently. The configured rate
        // remains the baseline: Qi Condensation uses 1x, Foundation Establishment uses 3x.
        long realmMultiplier = getRealmIndex(player) == 0 ? 1L : getRealmIndex(player) == 1 ? 3L : 6L;
        long realmAdjustedGain = baseGain * realmMultiplier;
        long adjusted = realmAdjustedGain * flow * (100 - injuryPenalty) / 10000L;
        return Math.max(0L, adjusted);
    }
}
