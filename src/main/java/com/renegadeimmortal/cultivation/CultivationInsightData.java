package com.renegadeimmortal.cultivation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/**
 * Server-authoritative insight practice. Progress is persistent and keyed by stable string IDs,
 * so future realm additions do not depend on enum ordinals or break existing saves.
 */
public final class CultivationInsightData {
    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String INSIGHT_KEY = "CultivationInsights";
    private static final String ACTIVE_KEY = "ActiveInsightPractice";
    private static final String PROGRESS_KEY = "PracticeProgress";
    private static final int REQUIRED_PROGRESS = 60;

    public static final String FOUNDATION_STABILITY = "foundation_stability";
    public static final String CORE_COMPRESSION = "core_compression";

    private CultivationInsightData() {
    }

    private static CompoundTag data(Player player) {
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            persistent.put(ROOT_KEY, new CompoundTag());
        }
        CompoundTag root = persistent.getCompound(ROOT_KEY);
        if (!root.contains(INSIGHT_KEY, Tag.TAG_COMPOUND)) {
            root.put(INSIGHT_KEY, new CompoundTag());
        }
        return root;
    }

    private static CompoundTag insights(Player player) {
        return data(player).getCompound(INSIGHT_KEY);
    }

    public static boolean isKnown(String id) {
        return FOUNDATION_STABILITY.equals(id) || CORE_COMPRESSION.equals(id);
    }

    public static String title(String id) {
        return switch (id) {
            case FOUNDATION_STABILITY -> "Устойчивость основы";
            case CORE_COMPRESSION -> "Контролируемое сжатие Ци";
            default -> "Неизвестный принцип";
        };
    }

    public static String description(String id) {
        return switch (id) {
            case FOUNDATION_STABILITY ->
                    "Научитесь проводить Ци по меридианам ровным потоком и удерживать целостность основы.";
            case CORE_COMPRESSION ->
                    "Научитесь постепенно уплотнять Ци, не допуская колебаний и распада потока.";
            default -> "";
        };
    }

    public static String requiredFor(Player player) {
        int realm = PlayerCultivationData.getRealmIndex(player);
        int level = PlayerCultivationData.getCultivationLevel(player);
        if (realm == 0 && level >= PlayerCultivationData.MAX_QI_CONDENSATION_LEVEL) {
            return FOUNDATION_STABILITY;
        }
        if (realm == 1 && level >= PlayerCultivationData.getMaxCultivationLevel(player)) {
            return CORE_COMPRESSION;
        }
        return "";
    }

    public static boolean isComplete(Player player, String id) {
        return isKnown(id) && insights(player).getBoolean("Complete_" + id);
    }

    public static boolean isReadyForNextBreakthrough(Player player) {
        String required = requiredFor(player);
        return required.isEmpty() || isComplete(player, required);
    }

    public static String getActivePractice(Player player) {
        return data(player).getString(ACTIVE_KEY);
    }

    public static int getProgress(Player player, String id) {
        if (!isKnown(id)) return 0;
        return Math.max(0, Math.min(REQUIRED_PROGRESS, insights(player).getInt(PROGRESS_KEY + "_" + id)));
    }

    public static boolean beginPractice(Player player, String id) {
        if (!isKnown(id) || isComplete(player, id) || !id.equals(requiredFor(player))) return false;
        CompoundTag root = data(player);
        root.putString(ACTIVE_KEY, id);
        return true;
    }

    public static void stopPractice(Player player) {
        data(player).putString(ACTIVE_KEY, "");
    }

    /** Called once per second while the player is meditating on the selected principle. */
    public static boolean tickPractice(Player player) {
        String id = getActivePractice(player);
        if (!isKnown(id) || isComplete(player, id) || !id.equals(requiredFor(player))) return false;
        if (!PlayerCultivationData.isMeditating(player)) return false;

        // Practice is deliberately gated by the character's condition; it is not passive AFK XP.
        int flow = MeridianData.getFlowEfficiencyPercent(player);
        int injury = PlayerCultivationData.getCultivationInjury(player);
        if (FOUNDATION_STABILITY.equals(id) && (flow < 70 || injury > 25)) return false;
        if (CORE_COMPRESSION.equals(id) && (flow < 80 || injury > 15)) return false;

        CompoundTag insights = insights(player);
        String key = PROGRESS_KEY + "_" + id;
        int progress = Math.min(REQUIRED_PROGRESS, insights.getInt(key) + 1);
        insights.putInt(key, progress);
        if (progress >= REQUIRED_PROGRESS) {
            insights.putBoolean("Ready_" + id, true);
            data(player).putString(ACTIVE_KEY, "");
            return true;
        }
        return false;
    }

    public static boolean confirm(Player player, String id) {
        if (!isKnown(id) || !id.equals(requiredFor(player))) return false;
        CompoundTag insights = insights(player);
        if (getProgress(player, id) < REQUIRED_PROGRESS) return false;
        insights.putBoolean("Complete_" + id, true);
        insights.putBoolean("Ready_" + id, false);
        stopPractice(player);
        return true;
    }

    public static int getRequiredProgress() {
        return REQUIRED_PROGRESS;
    }
}
