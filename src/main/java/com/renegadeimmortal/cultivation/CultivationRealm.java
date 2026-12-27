package com.renegadeimmortal.cultivation;

/** Реализованные ступени. Новые великие царства подключаются по мере готовности их механик. */
public enum CultivationRealm {
    QI_CONDENSATION("Сгущение Ци", 15),
    FOUNDATION_ESTABLISHMENT("Создание основы", 3);

    private final String displayName;
    private final int substageCount;

    CultivationRealm(String displayName, int substageCount) {
        this.displayName = displayName;
        this.substageCount = substageCount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getSubstageCount() {
        return substageCount;
    }
}
