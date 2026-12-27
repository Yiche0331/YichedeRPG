package com.yichede.yichederrpg.api.equipment;

public record AffixInstance(
    String affixId,
    double value,
    int equipmentLevel,
    int affixTier,
    double bonusPercent,
    boolean locked
) {
    
    public static AffixInstance of(String affixId, double value) {
        return new AffixInstance(affixId, value, 1, 0, 0.0, false);
    }
    
    public static AffixInstance of(String affixId, double value, int equipmentLevel,
                                   int affixTier, double bonusPercent, boolean locked) {
        return new AffixInstance(affixId, value, equipmentLevel, affixTier, bonusPercent, locked);
    }

    public static AffixInstance random(Affix affix) {
        return random(affix, 1, 0.0);
    }
    
    public static AffixInstance random(Affix affix, int equipmentLevel, double bonusPercent) {
        return new AffixInstance(
                affix.getStringId(),
                affix.generateRandomValue(),
                equipmentLevel,
                affix.getTier(),
                bonusPercent,
                false
        );
    }

    public double effectiveValue() {
        return value * (1.0 + Math.max(0.0, bonusPercent));
    }
}
