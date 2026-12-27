package com.yichede.yichederrpg.util;

import net.minecraft.network.chat.Component;

import java.util.AbstractList;
import java.util.List;
import java.util.function.Consumer;

public final class TooltipListAdapter {
    private TooltipListAdapter() {
    }

    public static List<Component> wrap(Consumer<Component> consumer) {
        return new AbstractList<>() {
            @Override
            public Component get(int index) {
                throw new UnsupportedOperationException("Tooltip adapter is append-only");
            }

            @Override
            public int size() {
                return 0;
            }

            @Override
            public boolean add(Component component) {
                consumer.accept(component);
                return true;
            }
        };
    }
}
