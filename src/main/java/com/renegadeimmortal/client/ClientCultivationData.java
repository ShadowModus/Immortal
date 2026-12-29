package com.renegadeimmortal.client;

public final class ClientCultivationData {
    private static long qi;
    private static long maxQi = 600L;
    private static String stage = "Смертный";
    private static int level;
    private static int maxLevel = 15;
    private static int cultivationInjury;
    private static boolean meditating;
    private static int preparation;
    private static String insightId = "";
    private static String insightTitle = "";
    private static String insightDescription = "";
    private static int insightProgress;
    private static int insightRequiredProgress = 60;
    private static boolean insightComplete;
    private static boolean insightActive;

    private ClientCultivationData() {
    }

    public static void update(long newQi, long newMaxQi, String newStage, int newLevel, int newMaxLevel, int newCultivationInjury, boolean newMeditating, int newPreparation, String newInsightId, String newInsightTitle, String newInsightDescription, int newInsightProgress, int newInsightRequiredProgress, boolean newInsightComplete, boolean newInsightActive) {
        qi = Math.max(0L, newQi);
        maxQi = Math.max(1L, newMaxQi);
        stage = newStage == null || newStage.isBlank() ? "Смертный" : newStage;
        maxLevel = Math.max(1, Math.min(15, newMaxLevel));
        level = Math.max(0, Math.min(maxLevel, newLevel));
        cultivationInjury = Math.max(0, Math.min(100, newCultivationInjury));
        meditating = newMeditating;
        preparation = Math.max(0, Math.min(100, newPreparation));
        insightId = newInsightId == null ? "" : newInsightId;
        insightTitle = newInsightTitle == null ? "" : newInsightTitle;
        insightDescription = newInsightDescription == null ? "" : newInsightDescription;
        insightRequiredProgress = Math.max(1, newInsightRequiredProgress);
        insightProgress = Math.max(0, Math.min(insightRequiredProgress, newInsightProgress));
        insightComplete = newInsightComplete;
        insightActive = newInsightActive;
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
        boolean qiRealmTransition = maxLevel == 15 && level == 15;
        boolean coreRealmTransition = maxLevel == 3 && level == 3 && stage.startsWith("Создание основы");
        boolean realmTransition = qiRealmTransition || coreRealmTransition;
        int requiredPreparation = realmTransition ? 100 : 25;
        int requiredFlow = coreRealmTransition ? 80 : 70;
        int requiredInjury = coreRealmTransition ? 15 : 25;
        boolean hasNextStep = level < maxLevel || realmTransition;
        return qi >= maxQi && hasNextStep && (insightId.isEmpty() || insightComplete) && preparation >= requiredPreparation
                && (!realmTransition || (ClientMeridianData.getFlowEfficiency() >= requiredFlow
                && cultivationInjury <= requiredInjury));
    }

    public static int getCultivationInjury() {
        return cultivationInjury;
    }

    public static String getInsightId() { return insightId; }
    public static String getInsightTitle() { return insightTitle; }
    public static String getInsightDescription() { return insightDescription; }
    public static int getInsightProgress() { return insightProgress; }
    public static int getInsightRequiredProgress() { return insightRequiredProgress; }
    public static boolean isInsightComplete() { return insightComplete; }
    public static boolean isInsightActive() { return insightActive; }
    public static boolean hasRequiredInsight() { return !insightId.isEmpty(); }
}
