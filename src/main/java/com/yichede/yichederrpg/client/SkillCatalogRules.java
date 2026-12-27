package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.api.skill.SkillType;
import java.util.Locale;

/** Search/filter arithmetic is independent of live UI widgets and server authority. */
public final class SkillCatalogRules {
    public enum Type { ALL, ACTIVE, PASSIVE }
    public enum State { ALL, LEARNABLE, LEARNED, UNLEARNED, LOCKED }
    public enum Cost { ALL, MP, SP, FREE }
    private SkillCatalogRules() {}
    public static boolean matches(String query, String searchable, SkillType type, boolean learned, boolean learnable,
                                  int mana, int stamina, Type typeFilter, State stateFilter, Cost costFilter) {
        if (!searchable.toLowerCase(Locale.ROOT).contains(query.strip().toLowerCase(Locale.ROOT))) return false;
        if (typeFilter != Type.ALL && !typeFilter.name().equals(type.name())) return false;
        if (!switch (stateFilter) {
            case ALL -> true;
            case LEARNABLE -> learnable && !learned;
            case LEARNED -> learned;
            case UNLEARNED -> !learned;
            case LOCKED -> !learnable;
        }) return false;
        return switch (costFilter) {
            case ALL -> true;
            case MP -> mana > 0;
            case SP -> stamina > 0;
            case FREE -> mana <= 0 && stamina <= 0;
        };
    }
}
