package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.config.ModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

public final class PlayerCultivationData {
    public static final int MAX_QI_CONDENSATION_LEVEL = 15;

    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String QI_KEY = "Qi";
    private static final String LEGACY_STAGE_KEY = "Stage";
    private static final String LEVEL_KEY = "CultivationLevel";
    private static final String MEDITATING_KEY = "Meditating";

    private PlayerCultivationData() {
    }

    private static CompoundTag getData(Player player) {
        CompoundTag persistentData = player.getPersistentData();
        if (!persistentData.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag data = new CompoundTag();
            data.putLong(QI_KEY, 0L);
            data.putInt(LEVEL_KEY, 0);
            data.putBoolean(MEDITATING_KEY, false);
            persistentData.put(ROOT_KEY, data);
        }

        CompoundTag data = persistentData.getCompound(ROOT_KEY);
        // Migration for worlds created by the prototype, which stored only a stage name.
        if (!data.contains(LEVEL_KEY, Tag.TAG_INT)) {
            data.putInt(LEVEL_KEY, 0);
        }
        if (!data.contains(QI_KEY, Tag.TAG_LONG)) {
            data.putLong(QI_KEY, 0L);
        }
        return data;
    }

    public static long getQi(Player player) {
        return getData(player).getLong(QI_KEY);
    }

    public static void addQi(Player player, long amount) {
        if (amount <= 0) return;
        CompoundTag data = getData(player);
        long current = data.getLong(QI_KEY);
        long maximum = ModConfig.MAX_QI.get();
        long updated = current > maximum - amount ? maximum : current + amount;
        data.putLong(QI_KEY, Math.min(updated, maximum));
    }

    public static int getCultivationLevel(Player player) {
        return Math.max(0, Math.min(MAX_QI_CONDENSATION_LEVEL,
                getData(player).getInt(LEVEL_KEY)));
    }

    public static String getStage(Player player) {
        int level = getCultivationLevel(player);
        return level == 0 ? "Смертный" : "Сгущение Ци — " + level + "-й уровень";
    }

    public static boolean isMeditating(Player player) {
        return getData(player).getBoolean(MEDITATING_KEY);
    }

    public static boolean toggleMeditation(Player player) {
        CompoundTag data = getData(player);
        boolean next = !data.getBoolean(MEDITATING_KEY);
        data.putBoolean(MEDITATING_KEY, next);
        return next;
    }

    public static boolean canBreakthrough(Player player) {
        return getCultivationLevel(player) < MAX_QI_CONDENSATION_LEVEL
                && getQi(player) >= ModConfig.MAX_QI.get();
    }

    public static boolean performBreakthrough(Player player) {
        if (!canBreakthrough(player)) return false;

        CompoundTag data = getData(player);
        data.putLong(QI_KEY, data.getLong(QI_KEY) - ModConfig.MAX_QI.get());
        data.putInt(LEVEL_KEY, getCultivationLevel(player) + 1);
        data.putBoolean(MEDITATING_KEY, false);
        return true;
    }
}
