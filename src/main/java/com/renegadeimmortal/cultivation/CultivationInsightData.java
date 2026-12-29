package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.network.InsightVfxPacket;
import com.renegadeimmortal.network.NetworkHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/**
 * Server-authoritative insight practice. Progress is persistent and keyed by stable string IDs.
 * Each transition has its own profile; future profiles are registered before their realms are
 * playable, but are not exposed as requirements until the cultivation progression supports them.
 */
public final class CultivationInsightData {
    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String INSIGHT_KEY = "CultivationInsights";
    private static final String ACTIVE_KEY = "ActiveInsightPractice";
    private static final String PROGRESS_KEY = "PracticeProgress";
    private static final int FOUNDATION_PROGRESS = 60;
    private static final int CORE_PHASE_PROGRESS = 20;
    private static final int CORE_REQUIRED_PROGRESS = CORE_PHASE_PROGRESS * 3;

    public static final String FOUNDATION_STABILITY = "foundation_stability";
    public static final String CORE_COMPRESSION = "core_compression";

    // Stable IDs reserved for later stages. They are catalogued now, not yet active in gameplay.
    public static final String NASCENT_SOUL_NURTURE = "nascent_soul_nurture";
    public static final String SPIRIT_SENSE_FORMATION = "spirit_sense_formation";
    public static final String SOUL_TRANSFORMATION = "soul_transformation";
    public static final String ASCENDANT_INSIGHT = "ascendant_insight";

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
        return FOUNDATION_STABILITY.equals(id) || CORE_COMPRESSION.equals(id)
                || NASCENT_SOUL_NURTURE.equals(id) || SPIRIT_SENSE_FORMATION.equals(id)
                || SOUL_TRANSFORMATION.equals(id) || ASCENDANT_INSIGHT.equals(id);
    }

    public static String title(String id) {
        return switch (id) {
            case FOUNDATION_STABILITY -> "Устойчивость основы";
            case CORE_COMPRESSION -> "Контролируемое сжатие Ци";
            case NASCENT_SOUL_NURTURE -> "Взращивание зародыша души";
            case SPIRIT_SENSE_FORMATION -> "Формирование духовного чувства";
            case SOUL_TRANSFORMATION -> "Преображение души";
            case ASCENDANT_INSIGHT -> "Постижение собственного пути";
            default -> "Неизвестный принцип";
        };
    }

    public static String description(String id) {
        return switch (id) {
            case FOUNDATION_STABILITY ->
                    "Научитесь проводить Ци по меридианам ровным потоком и удерживать целостность основы.";
            case CORE_COMPRESSION ->
                    "Освойте три этапа: выравнивание потока, постепенное уплотнение и удержание сжатой Ци без распада.";
            case NASCENT_SOUL_NURTURE ->
                    "Будущий принцип: поддерживать зарождающуюся духовную сущность и сохранять её целостность.";
            case SPIRIT_SENSE_FORMATION ->
                    "Будущий принцип: развивать восприятие духовной энергии и осознанно различать её изменения.";
            case SOUL_TRANSFORMATION ->
                    "Будущий принцип: осмыслить изменение души и научиться сохранять собственную волю.";
            case ASCENDANT_INSIGHT ->
                    "Будущий принцип: соединить личный опыт, понимание мира и собственный путь культивации.";
            default -> "";
        };
    }

    /** Description for the currently active phase, suitable for the cultivation book. */
    public static String practiceDescription(Player player, String id) {
        if (!CORE_COMPRESSION.equals(id)) return description(id);
        int phase = Math.min(3, getProgress(player, id) / CORE_PHASE_PROGRESS + 1);
        return switch (phase) {
            case 1 -> "Этап 1/3 — выровняйте поток Ци. Нужны поток меридианов от 80% и травма не выше 15%.";
            case 2 -> "Этап 2/3 — уплотняйте Ци постепенно. Нужны поток от 85%, травма не выше 10% и запас Ци от 75%.";
            default -> "Этап 3/3 — удерживайте сжатую Ци. Нужны поток от 90%, травма не выше 5% и полный запас Ци.";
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

    public static int getRequiredProgress(String id) {
        return CORE_COMPRESSION.equals(id) ? CORE_REQUIRED_PROGRESS : FOUNDATION_PROGRESS;
    }

    public static int getProgress(Player player, String id) {
        if (!isKnown(id)) return 0;
        return Math.max(0, Math.min(getRequiredProgress(id),
                insights(player).getInt(PROGRESS_KEY + "_" + id)));
    }

    public static int getPhase(Player player, String id) {
        if (!CORE_COMPRESSION.equals(id)) return 1;
        return Math.min(3, getProgress(player, id) / CORE_PHASE_PROGRESS + 1);
    }

    /** Вид ауры: 0 — устойчивость основы, 1..3 — этапы сжатия Ци. */
    private static int vfxKind(Player player, String id) {
        return CORE_COMPRESSION.equals(id) ? getPhase(player, id) : 0;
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

        int flow = MeridianData.getFlowEfficiencyPercent(player);
        int injury = PlayerCultivationData.getCultivationInjury(player);
        if (FOUNDATION_STABILITY.equals(id)) {
            if (flow < 70 || injury > 25) return false;
        } else if (CORE_COMPRESSION.equals(id)) {
            int phase = getPhase(player, id);
            long qi = PlayerCultivationData.getQi(player);
            long maxQi = PlayerCultivationData.getMaxQi(player);
            if (phase == 1 && (flow < 80 || injury > 15)) return false;
            if (phase == 2 && (flow < 85 || injury > 10 || qi < maxQi - maxQi / 4L)) return false;
            if (phase == 3 && (flow < 90 || injury > 5 || qi < maxQi)) return false;
        } else {
            // Later profiles are intentionally unavailable until their realm mechanics are implemented.
            return false;
        }

        CompoundTag insights = insights(player);
        String key = PROGRESS_KEY + "_" + id;
        int progress = Math.min(getRequiredProgress(id), insights.getInt(key) + 1);
        insights.putInt(key, progress);
        if (player instanceof ServerPlayer serverPlayer) {
            boolean done = progress >= getRequiredProgress(id);
            NetworkHandler.broadcastInsightVfx(serverPlayer,
                    done ? InsightVfxPacket.Event.READY : InsightVfxPacket.Event.PRACTICE,
                    vfxKind(player, id), progress / (float) getRequiredProgress(id));
        }
        if (progress >= getRequiredProgress(id)) {
            insights.putBoolean("Ready_" + id, true);
            data(player).putString(ACTIVE_KEY, "");
            return true;
        }
        return false;
    }

    public static boolean confirm(Player player, String id) {
        if (!isKnown(id) || !id.equals(requiredFor(player))) return false;
        CompoundTag insights = insights(player);
        if (getProgress(player, id) < getRequiredProgress(id)) return false;
        // Повторное подтверждение не должно проигрывать эффект заново.
        if (!isComplete(player, id) && player instanceof ServerPlayer serverPlayer) {
            NetworkHandler.broadcastInsightVfx(serverPlayer, InsightVfxPacket.Event.CONFIRMED,
                    vfxKind(player, id), 1.0F);
            serverPlayer.serverLevel().playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6F, 0.7F);
            serverPlayer.serverLevel().playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
        insights.putBoolean("Complete_" + id, true);
        insights.putBoolean("Ready_" + id, false);
        stopPractice(player);
        return true;
    }
}
