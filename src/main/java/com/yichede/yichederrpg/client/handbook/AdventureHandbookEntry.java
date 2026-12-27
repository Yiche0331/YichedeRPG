package com.yichede.yichederrpg.client.handbook;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

public record AdventureHandbookEntry(
        String id,
        String category,
        String title,
        String summary,
        String howToGet,
        List<String> details,
        List<String> keywords,
        ItemStack icon
) {
    public Component titleComponent() {
        return Component.literal(title);
    }

    public Component categoryComponent() {
        return Component.literal(category);
    }

    public boolean matches(String query) {
        if (query.isBlank()) {
            return true;
        }
        String normalized = query.toLowerCase(Locale.ROOT);
        if (contains(id, normalized)
                || contains(category, normalized)
                || contains(title, normalized)
                || contains(summary, normalized)
                || contains(howToGet, normalized)) {
            return true;
        }
        for (String detail : details) {
            if (contains(detail, normalized)) {
                return true;
            }
        }
        for (String keyword : keywords) {
            if (contains(keyword, normalized)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }
}
