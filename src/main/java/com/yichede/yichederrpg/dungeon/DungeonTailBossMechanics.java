package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Set;

/** One readable signature attack per regional boss; no terrain damage, unavoidable hit or new particles. */
public final class DungeonTailBossMechanics {
    private DungeonTailBossMechanics() {}
    public static boolean supported(String type) { return Set.of("plains", "desert", "ice", "nether").contains(type); }
    public static String name(String type) {
        return switch (type) { case "desert" -> "砂環守衛"; case "ice" -> "霜紋守衛"; case "nether" -> "熔脈守衛"; default -> "巡野戰斧"; };
    }
    public static String hint(String type) {
        return switch (type) { case "desert" -> "砂環收束：靠近中心或退到環外"; case "ice" -> "十字霜紋：離開鎖定十字";
            case "nether" -> "熔脈交叉：移向斜角安全區"; default -> "裂地斬：向側面閃避"; };
    }
    public static int warningTicks(int difficulty) { return 60 - Math.clamp(difficulty, 0, 2) * 10; }
    /** x/z relative to the locked origin, after rotation into the locked attack direction. */
    public static boolean hits(String type, double x, double y, double z) {
        if (Math.abs(y) > 2.5) return false;
        return switch (type) {
            case "desert" -> x * x + z * z >= 16 && x * x + z * z <= 49;
            case "ice" -> Math.abs(x) <= 1.1 && Math.abs(z) <= 6 || Math.abs(z) <= 1.1 && Math.abs(x) <= 6;
            case "nether" -> Math.abs(x) <= 1.4 && Math.abs(z) <= 9 || Math.abs(z) <= 1.4 && Math.abs(x) <= 9;
            default -> z >= 0 && z <= 12 && Math.abs(x) <= 1.4;
        };
    }
    public static List<ItemStack> rewards(String type, int difficulty) {
        int amount = 1 + Math.clamp(difficulty, 0, 2);
        return switch (type) {
            case "plains" -> List.of(new ItemStack(ModItems.REPAIR_STONE.get(), amount + 1), new ItemStack(ModItems.ENHANCEMENT_TICKET.get(), amount));
            case "desert" -> List.of(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), amount + 1));
            case "ice" -> List.of(new ItemStack(ModItems.SKILL_UPGRADE_POTION.get(), amount));
            case "nether" -> List.of(new ItemStack(ModItems.REFINE_STONE_ADVANCED.get(), amount + 1));
            default -> List.of();
        };
    }
    public static void tick(ServerLevel level, String type, Mob boss, CompoundTag session,
            List<ServerPlayer> members, int difficulty) {
        long now = level.getGameTime();
        if (com.yichede.yichederrpg.boss.BossControlRules.active(boss)) { session.remove("tailDue"); return; }
        if (session.getLongOr("retryAt", 0) > System.currentTimeMillis()) { session.remove("tailDue"); return; }
        long due = session.getLongOr("tailDue", 0);
        if (due == 0) {
            if (now < session.getLongOr("tailNext", 0)) return;
            ServerPlayer target = members.stream().filter(p -> p.isAlive() && !DungeonSessions.waiting(p)
                    && p.distanceToSqr(boss) <= 24 * 24).findFirst().orElse(null);
            if (target == null) return;
            Vec3 origin = type.equals("ice") ? target.position() : boss.position();
            Vec3 direction = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
            if (direction.lengthSqr() < .1) direction = new Vec3(0, 0, 1);
            session.putDouble("tailX", origin.x); session.putDouble("tailY", origin.y); session.putDouble("tailZ", origin.z);
            session.putDouble("tailDX", direction.x); session.putDouble("tailDZ", direction.z);
            due = now + warningTicks(difficulty); session.putLong("tailDue", due);
            members.forEach(player -> DungeonSessions.tell(player, hint(type)));
        }
        double ox = session.getDoubleOr("tailX", 0), oy = session.getDoubleOr("tailY", 0), oz = session.getDoubleOr("tailZ", 0);
        double dx = session.getDoubleOr("tailDX", 0), dz = session.getDoubleOr("tailDZ", 1);
        var particle = switch (type) {
            case "desert" -> ModParticles.RPG_SAND_DUST.get();
            case "ice" -> ModParticles.RPG_ICE_SHARD.get();
            case "nether" -> ModParticles.RPG_EMBER.get();
            default -> ModParticles.RPG_WIND_SLIVER.get();
        };
        // Draw the actual hit footprint; at most 64 packets per one-second combat update.
        int sent = 0;
        for (int x = -9; x <= 9 && sent < 64; x++) for (int z = -9; z <= 12 && sent < 64; z++) {
            if (!hits(type, x, 0, z) || (x + z) % 2 != 0) continue;
            level.sendParticles(particle, ox + x * dz + z * dx, oy + .15, oz - x * dx + z * dz, 1, .03, .03, .03, 0);
            sent++;
        }
        if (now < due) return;
        double attack = boss.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 4 : boss.getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (ServerPlayer player : members) {
            if (!player.isAlive() || DungeonSessions.waiting(player) || player.isSpectator()) continue;
            double px = player.getX() - ox, pz = player.getZ() - oz;
            if (hits(type, px * dz - pz * dx, player.getY() - oy, px * dx + pz * dz))
                RpgDamageBridge.hurt(player, RpgDamageBridge.mobAttack(boss), (float) Math.max(1, attack * .65));
        }
        session.remove("tailDue");
        session.putLong("tailNext", now + 160);
    }
}
