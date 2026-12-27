package com.renegadeimmortal.client;

public final class ClientCultivationData {
    private static long qi;
    private static long maxQi = 600L;
    private static String stage = "Смертный";
    private static int level;
    private static int maxLevel = 15;
    private static boolean meditating;
    private static int preparation;

    private ClientCultivationData() {
    }

    public static void update(long newQi, long newMaxQi, String newStage, int newLevel, int newMaxLevel, boolean newMeditating, int newPreparation) {
        qi = Math.max(0L, newQi);
        maxQi = Math.max(1L, newMaxQi);
        stage = newStage == null || newStage.isBlank() ? "Смертный" : newStage;
        maxLevel = Math.max(1, Math.min(15, newMaxLevel));
        level = Math.max(0, Math.min(maxLevel, newLevel));
        meditating = newMeditating;
        preparation = Math.max(0, Math.min(100, newPreparation));
    }

    public static long getQi() {
        return qi;
    }

    public static long getMaxQi() {
        return maxQi;
    }

    public static String getStage() {
        return stage;
    }

    public static int getLevel() {
        return level;
    }

    public static boolean isMeditating() {
        return meditating;
    }

    public static int getPreparation() {
        return preparation;
    }

    public static int getMaxLevel() {
        return maxLevel;
    }

    public static boolean canBreakthrough() {
        int requiredPreparation = maxLevel == 15 && level == 15 ? 100 : 25;
        return qi >= maxQi && level < maxLevel && preparation >= requiredPreparation;
    }
}
