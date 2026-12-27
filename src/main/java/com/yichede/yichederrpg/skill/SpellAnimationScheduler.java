package com.yichede.yichederrpg.skill;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public class SpellAnimationScheduler {

    private static final Queue<ScheduledTask> TASKS = new PriorityQueue<>(
            Comparator.comparingInt(ScheduledTask::dueTick).thenComparingLong(ScheduledTask::sequence)
    );
    private static final AtomicLong NEXT_SEQUENCE = new AtomicLong();

    public static void schedule(MinecraftServer server, int delayTicks, Consumer<MinecraftServer> action) {
        synchronized (TASKS) {
            TASKS.add(new ScheduledTask(
                    server.getTickCount() + Math.max(0, delayTicks),
                    NEXT_SEQUENCE.getAndIncrement(),
                    action
            ));
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (TASKS.isEmpty()) {
            return;
        }

        int now = event.getServer().getTickCount();
        while (true) {
            ScheduledTask task;
            synchronized (TASKS) {
                task = TASKS.peek();
                if (task == null || task.dueTick() > now) {
                    return;
                }
                TASKS.poll();
            }
            task.action().accept(event.getServer());
        }
    }

    private record ScheduledTask(int dueTick, long sequence, Consumer<MinecraftServer> action) {
    }
}
