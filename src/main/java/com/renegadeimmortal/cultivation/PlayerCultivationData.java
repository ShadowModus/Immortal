package com.renegadeimmortal.cultivation;

import com.renegadeimmortal.config.ModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

public final class PlayerCultivationData {
    private static final String ROOT_KEY = "RenegadeImmortal";
    private static final String QI_KEY = "Qi";
    private static final String STAGE_KEY = "Stage";
    private static final String MEDITATING_KEY = "Meditating";
    private static final String INITIAL_STAGE = "Смертный";

    private PlayerCultivationData() {
    }

    private static CompoundTag getData(Player player) {
        CompoundTag persistentData = player.getPersistentData();
        if (!persistentData.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag data = new CompoundTag();
            data.putLong(QI_KEY, 0L);
            data.putString(STAGE_KEY, INITIAL_STAGE);
            data.putBoolean(MEDITATING_KEY, false);
            persistentData.put(ROOT_KEY, data);
        }
        return persistentData.getCompound(ROOT_KEY);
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

    public static String getStage(Player player) {
        String stage = getData(player).getString(STAGE_KEY);
        return stage.isBlank() ? INITIAL_STAGE : stage;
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

    public static void setStage(Player player, String stage) {
        if (stage == null || stage.isBlank()) return;
        getData(player).putString(STAGE_KEY, stage);
    }
}
