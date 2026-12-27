package com.yichede.yichederrpg.quest.client;

import com.yichede.yichederrpg.api.quest.Quest;
import java.util.ArrayList;
import java.util.List;

public class QuestClientData {
    private static volatile List<Quest> availableQuests = new ArrayList<>();
    private static volatile List<Quest> activeQuests = new ArrayList<>();
    private static volatile long lastRefreshTime = 0;
    private static volatile int dataVersion = 0;

    public static void update(List<Quest> available, List<Quest> active, long refreshTime) {
        availableQuests = available;
        activeQuests = active;
        lastRefreshTime = refreshTime;
        dataVersion++;
    }

    public static long getLastRefreshTime() {
        return lastRefreshTime;
    }
    
    public static int getDataVersion() {
        return dataVersion;
    }

    public static List<Quest> getAvailableQuests() {
        return availableQuests;
    }

    public static List<Quest> getActiveQuests() {
        return activeQuests;
    }
}
