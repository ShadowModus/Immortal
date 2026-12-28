package com.renegadeimmortal.cultivation.progression;

import java.util.Objects;

/**
 * Стабильное описание сферы или особого перехода.
 *
 * <p>Идентификатор является постоянным ключом данных. Нельзя заменять его
 * ordinal() enum: порядок отображения может меняться без изменения сохранений.</p>
 */
public record CultivationRealmDefinition(
        String id,
        String displayName,
        String chineseName,
        String pinyin,
        CultivationPathStep pathStep,
        Kind kind,
        boolean currentlyImplemented
) {
    public enum Kind {
        /** Обычная сфера духовной культивации. */
        REALM,
        /** Переходное состояние между большими сферами. */
        TRANSITION,
        /** Особая последовательность испытаний, а не обычная сфера. */
        TRIAL_SEQUENCE,
        /** Переходный путь, состоящий из отдельных великих испытаний. */
        BRIDGE_SEQUENCE
    }

    public CultivationRealmDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(chineseName, "chineseName");
        Objects.requireNonNull(pinyin, "pinyin");
        Objects.requireNonNull(pathStep, "pathStep");
        Objects.requireNonNull(kind, "kind");

        if (id.isBlank()) throw new IllegalArgumentException("Realm id cannot be blank");
        if (displayName.isBlank()) throw new IllegalArgumentException("Realm name cannot be blank");
    }
}
