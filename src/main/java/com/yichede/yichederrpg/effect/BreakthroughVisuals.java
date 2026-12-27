package com.yichede.yichederrpg.effect;

import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.progression.LifeRank;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** One-shot, server-confirmed celebration. No rank inference from class or level snapshots. */
public final class BreakthroughVisuals {
    public static final String ID = "life_breakthrough";
    public static final int DURATION = 50;
    public static final int MAX_ACTIVE = 32;
    public enum Ink { SPIRIT, FLOW, RUNE, STAR, GOLD, RIFT }
    public enum Phase { GATHER, RELEASE, FADE, DONE }
    public record Sample(Ink ink, Vec3 offset, Vec3 velocity) {}
    public record BadgePixel(int x, int y, int color) {}
    private static final List<List<BadgePixel>> BADGES = Arrays.stream(LifeRank.values())
            .map(BreakthroughVisuals::buildBadge).toList();
    private BreakthroughVisuals() {}

    /** Called only after the server has committed a successful trial. Not a state-sync hook. */
    public static void play(ServerPlayer player, LifeRank completedRank) {
        if (completedRank == LifeRank.MORTAL) return;
        RpgNetworkBridge.sendToTrackingAndSelf(player, packet(player.getUUID(), player.getId(),
                player.level().dimension().identifier().toString(), player.position(), completedRank, player.level().getGameTime()));
    }
    public static RpgEffectPacket packet(UUID owner, int ownerId, String dimension, Vec3 pos, LifeRank rank, long now) {
        return new RpgEffectPacket(ID, pos.x, pos.y, pos.z, 0, 0, 0, 2, rank.ordinal(), DURATION,
                now, owner.toString(), dimension, now + DURATION, ownerId);
    }
    public static UUID owner(RpgEffectPacket p, String dimension, long now) {
        if (p == null || !EffectPolicy.valid(p) || !ID.equals(p.effectId()) || !dimension.equals(p.dimension())
                || p.ownerId() < 0 || p.durationTicks() != DURATION || p.endsAt() <= now
                || p.endsAt() - now > DURATION + 20 || p.scale() != (int)p.scale()
                || p.scale() < 1 || p.scale() > LifeRank.ORIGIN.ordinal()) return null;
        try {
            UUID owner = UUID.fromString(p.instanceKey());
            return owner.toString().equals(p.instanceKey()) ? owner : null;
        } catch (IllegalArgumentException ignored) { return null; }
    }
    public static Phase phase(int age) {
        if (age < 0 || age >= DURATION) return Phase.DONE;
        return age < 16 ? Phase.GATHER : age < 28 ? Phase.RELEASE : Phase.FADE;
    }
    public static Ink accent(LifeRank rank) {
        return switch (rank) {
            case MORTAL, AWAKENED -> Ink.SPIRIT;
            case TRANSCENDENT -> Ink.FLOW;
            case ASCENDANT -> Ink.RUNE;
            case EXALTED -> Ink.GOLD;
            case ASTRAL -> Ink.STAR;
            case ORIGIN -> Ink.RIFT;
        };
    }
    public static int color(LifeRank rank) {
        return switch (rank) {
            case MORTAL -> 0xFF8B9EA8; case AWAKENED -> 0xFF6FD5B3;
            case TRANSCENDENT -> 0xFF65CDDF; case ASCENDANT -> 0xFF86A9F0;
            case EXALTED -> 0xFFEAC779; case ASTRAL -> 0xFFAF9AEE; case ORIGIN -> 0xFFF1D9A2;
        };
    }
    /** Six rank notches around a central crystal. Static 16-pixel UI insignia, not world particles. */
    public static List<BadgePixel> badge(LifeRank rank) {
        return BADGES.get(rank.ordinal());
    }
    private static List<BadgePixel> buildBadge(LifeRank rank) {
        List<BadgePixel> pixels = new ArrayList<>();
        for (int y = 4; y <= 10; y++) {
            int half = 3 - Math.abs(y - 7);
            for (int x = 7 - half; x <= 7 + half; x++) pixels.add(new BadgePixel(x, y,
                    x == 7 - half || x == 7 + half ? color(rank) : 0xFFDEFAF3));
        }
        int[][] notches = {{6,0},{11,3},{11,10},{6,13},{1,10},{1,3}};
        for (int i = 0; i < rank.ordinal(); i++) {
            for (int dx = 0; dx < 2; dx++) for (int dy = 0; dy < 2; dy++)
                pixels.add(new BadgePixel(notches[i][0]+dx, notches[i][1]+dy, color(rank)));
        }
        return List.copyOf(pixels);
    }
    /** Same emission counts at every rank; identity comes from curved paths, glyphs and palette. */
    public static List<Sample> samples(LifeRank rank, int age) {
        List<Sample> out = new ArrayList<>();
        if (rank == LifeRank.MORTAL || phase(age) == Phase.DONE) return out;
        int tier = rank.ordinal();
        Ink accent = accent(rank);
        if (phase(age) == Phase.GATHER && age % 2 == 0) {
            double progress = age / 16.0;
            for (int i = 0; i < 12; i++) {
                double theta = i * Math.PI / 6 + progress * Math.PI * (1 + tier * .12);
                double radius = 1.35 - progress * .85;
                double height = .15 + progress * .6 + .10 * Math.sin(theta * (tier + 1));
                Vec3 offset = new Vec3(Math.cos(theta)*radius, height, Math.sin(theta)*radius);
                Vec3 inward = new Vec3(-offset.x*.055,.025,-offset.z*.055);
                out.add(new Sample(i % 3 == 0 ? accent : Ink.FLOW, offset, inward));
            }
        } else if (phase(age) == Phase.RELEASE && age % 4 == 0) {
            double progress = (age - 16) / 12.0;
            for (int i = 0; i < 24; i++) {
                double theta = i * Math.PI / 12;
                double petal = tier >= 3 ? .13 * Math.cos(theta * (tier + 1)) : 0;
                double radius = .65 + progress * 1.3 + petal;
                Vec3 offset = new Vec3(Math.cos(theta)*radius, .12 + (i%3)*.06, Math.sin(theta)*radius);
                Vec3 outward = new Vec3(Math.cos(theta)*.045,.012,Math.sin(theta)*.045);
                out.add(new Sample(i%4 == 0 ? Ink.RUNE : accent, offset, outward));
            }
        } else if (phase(age) == Phase.FADE && age <= 40 && age % 4 == 0) {
            double progress = (age - 28) / 22.0;
            for (int i = 0; i < 6; i++) {
                double theta = i * Math.PI / 3 + progress * (tier%2 == 0 ? -1 : 1);
                Vec3 offset = new Vec3(Math.cos(theta)*.72,.35 + progress*.65,Math.sin(theta)*.72);
                out.add(new Sample(i%2 == 0 ? accent : Ink.SPIRIT, offset, new Vec3(0,.014,0)));
            }
        }
        return out;
    }

    /** Tested independently from the client: bounded, one session per UUID, deadline-based replay rejection. */
    public static final class Sessions {
        private final Map<UUID, Session> active = new LinkedHashMap<>();
        public void clear() { active.clear(); }
        public Collection<Session> entries() { return active.values(); }
        public void expire(long now) { active.values().removeIf(s -> now >= s.packet.endsAt()); }
        public boolean receive(RpgEffectPacket p, String dimension, long now) {
            expire(now);
            UUID owner = owner(p, dimension, now);
            if (owner == null) return false;
            Session old = active.get(owner);
            if (old != null && old.packet.endsAt() >= p.endsAt()) return false;
            if (old == null && active.size() >= MAX_ACTIVE) active.remove(active.keySet().iterator().next());
            active.put(owner, new Session(owner, p));
            return true;
        }
    }
    public static final class Session {
        public final UUID owner;
        public final RpgEffectPacket packet;
        private boolean seen;
        private int lastAge = -1;
        private Session(UUID owner, RpgEffectPacket packet) { this.owner = owner; this.packet = packet; }
        public boolean ended(long now, boolean present, boolean alive, boolean matchesOwner) {
            return EffectPolicy.expired(now, packet.endsAt(), seen, present, alive) || present && !matchesOwner;
        }
        public int frame(long now, boolean present, boolean visible) {
            if (!present) return -1;
            seen = true;
            long elapsed = now - (packet.endsAt() - DURATION);
            if (elapsed < 0 || elapsed >= DURATION || elapsed <= lastAge) return -1;
            lastAge = (int)elapsed;
            return visible ? lastAge : -1;
        }
    }
}
