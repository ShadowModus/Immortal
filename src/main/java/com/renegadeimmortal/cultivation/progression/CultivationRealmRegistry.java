package com.renegadeimmortal.cultivation.progression;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Канонический каталог основного пути культивации RENEGADE IMMORTAL.
 *
 * <p>Каталог описывает порядок и классификацию сфер, но сам по себе не
 * открывает их игроку и не означает, что механики уже реализованы.
 * Прогресс игрока пока продолжает обрабатываться существующей системой.</p>
 */
public final class CultivationRealmRegistry {
    private static final List<CultivationRealmDefinition> ORDERED = List.of(
            realm("qi_condensation", "Сгущение Ци", "凝气", "Ning Qi", CultivationPathStep.FIRST, true),
            realm("foundation_establishment", "Создание основы", "筑基", "Zhu Ji", CultivationPathStep.FIRST, true),
            realm("core_formation", "Формирование ядра", "结丹", "Jie Dan", CultivationPathStep.FIRST, false),
            realm("nascent_soul", "Зарождение души", "元婴", "Yuan Ying", CultivationPathStep.FIRST, false),
            realm("soul_formation", "Формирование духа", "化神", "Hua Shen", CultivationPathStep.FIRST, false),
            realm("soul_transformation", "Трансформация души", "婴变", "Ying Bian", CultivationPathStep.FIRST, false),
            realm("ascendant", "Вознесение", "问鼎", "Wen Ding", CultivationPathStep.FIRST, false),

            transition("illusory_yin", "Иллюзорный Инь", "阴虚", "Yin Xu", CultivationPathStep.SECOND),
            transition("corporeal_yang", "Телесный Ян", "阳实", "Yang Shi", CultivationPathStep.SECOND),

            realm("nirvana_scryer", "Постижение Нирваны", "窥涅", "Kui Nie", CultivationPathStep.SECOND, false),
            realm("nirvana_cleanser", "Очищение Нирваны", "净涅", "Jing Nie", CultivationPathStep.SECOND, false),
            realm("nirvana_shatterer", "Разрушение Нирваны", "碎涅", "Sui Nie", CultivationPathStep.SECOND, false),
            trial("five_heavenly_blights", "Пять упадков Небесного человека", "天人五衰", "Tian Ren Wu Shuai", CultivationPathStep.SECOND),

            realm("nirvana_void", "Пустотная Нирвана", "空涅", "Kong Nie", CultivationPathStep.THIRD, false),
            realm("spirit_void", "Духовная Пустота", "空灵", "Kong Ling", CultivationPathStep.THIRD, false),
            realm("arcane_void", "Таинственная Пустота", "空玄", "Kong Xuan", CultivationPathStep.THIRD, false),
            realm("void_tribulant", "Испытание Пустоты", "空劫", "Kong Jie", CultivationPathStep.THIRD, false),

            bridges("half_step_heaven_trampling", "Полушаг к Покорению Небес", "半步踏天", "Ban Bu Ta Tian", CultivationPathStep.FOURTH),
            realm("heaven_trampling", "Покорение Небес", "踏天", "Ta Tian", CultivationPathStep.FOURTH, false)
    );

    private static final Map<String, CultivationRealmDefinition> BY_ID;

    static {
        Map<String, CultivationRealmDefinition> index = new LinkedHashMap<>();
        for (CultivationRealmDefinition definition : ORDERED) {
            if (index.put(definition.id(), definition) != null) {
                throw new IllegalStateException("Duplicate cultivation realm id: " + definition.id());
            }
        }
        BY_ID = Collections.unmodifiableMap(index);
    }

    private CultivationRealmRegistry() {
    }

    public static List<CultivationRealmDefinition> all() {
        return ORDERED;
    }

    public static Optional<CultivationRealmDefinition> find(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static CultivationRealmDefinition require(String id) {
        return find(id).orElseThrow(() ->
                new IllegalArgumentException("Unknown cultivation realm id: " + id));
    }

    public static List<CultivationRealmDefinition> forStep(CultivationPathStep step) {
        return ORDERED.stream().filter(definition -> definition.pathStep() == step).toList();
    }

    private static CultivationRealmDefinition realm(String id, String name, String chinese, String pinyin,
                                                    CultivationPathStep step, boolean implemented) {
        return new CultivationRealmDefinition(id, name, chinese, pinyin, step,
                CultivationRealmDefinition.Kind.REALM, implemented);
    }

    private static CultivationRealmDefinition transition(String id, String name, String chinese, String pinyin,
                                                          CultivationPathStep step) {
        return new CultivationRealmDefinition(id, name, chinese, pinyin, step,
                CultivationRealmDefinition.Kind.TRANSITION, false);
    }

    private static CultivationRealmDefinition trial(String id, String name, String chinese, String pinyin,
                                                     CultivationPathStep step) {
        return new CultivationRealmDefinition(id, name, chinese, pinyin, step,
                CultivationRealmDefinition.Kind.TRIAL_SEQUENCE, false);
    }

    private static CultivationRealmDefinition bridges(String id, String name, String chinese, String pinyin,
                                                       CultivationPathStep step) {
        return new CultivationRealmDefinition(id, name, chinese, pinyin, step,
                CultivationRealmDefinition.Kind.BRIDGE_SEQUENCE, false);
    }
}
