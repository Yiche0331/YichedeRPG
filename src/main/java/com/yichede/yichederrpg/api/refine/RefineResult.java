package com.yichede.yichederrpg.api.refine;

public record RefineResult(
    boolean success,
    int previousLevel,
    int newLevel,
    ResultType resultType
) {

    public static RefineResult success(int previousLevel, int newLevel) {
        return new RefineResult(true, previousLevel, newLevel, ResultType.SUCCESS);
    }

    public static RefineResult failDowngrade(int previousLevel, int newLevel) {
        return new RefineResult(false, previousLevel, newLevel, ResultType.DOWNGRADE);
    }

    public static RefineResult failStable(int level) {
        return new RefineResult(false, level, level, ResultType.STABLE);
    }

    public static RefineResult failBlessed(int level) {
        return new RefineResult(false, level, level, ResultType.BLESSED);
    }

    public static RefineResult failProtected(int level) {
        return new RefineResult(false, level, level, ResultType.PROTECTED);
    }

    public int getLevelChange() {
        return newLevel - previousLevel;
    }

    public enum ResultType {
        SUCCESS,
        DOWNGRADE,
        STABLE,
        BLESSED,
        PROTECTED
    }
}
