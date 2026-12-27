package com.yichede.yichederrpg.progression;

/** Completed breakthroughs, not a title inferred from the current level. */
public enum LifeRank {
    MORTAL(1, 19), AWAKENED(20, 49), TRANSCENDENT(50, 99),
    ASCENDANT(100, 199), EXALTED(200, 299), ASTRAL(300, 399), ORIGIN(400, 500);

    public static final int MAX_LEVEL = 500;
    private final int first;
    private final int last;
    LifeRank(int first, int last) { this.first = first; this.last = last; }
    public int firstLevel() { return first; }
    public int lastLevel() { return last; }
    public boolean hasNext() { return this != ORIGIN; }
    public LifeRank next() { return hasNext() ? values()[ordinal() + 1] : this; }
    public String translationKey() { return "life_rank.yichederrpg." + name().toLowerCase(java.util.Locale.ROOT); }
    public static LifeRank byId(int id) { return values()[Math.max(0, Math.min(values().length - 1, id))]; }
}
