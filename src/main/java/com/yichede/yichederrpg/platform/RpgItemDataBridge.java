package com.yichede.yichederrpg.platform;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public final class RpgItemDataBridge {
    private RpgItemDataBridge() {
    }

    public static <T> DataComponentType<T> type(Supplier<DataComponentType<T>> component) {
        return component == null ? null : component.get();
    }

    public static boolean has(ItemStack stack, DataComponentType<?> component) {
        return stack != null && !stack.isEmpty() && component != null && stack.has(component);
    }

    public static boolean has(ItemStack stack, Supplier<? extends DataComponentType<?>> component) {
        return component != null && has(stack, component.get());
    }

    public static <T> T get(ItemStack stack, DataComponentType<T> component) {
        return stack == null || component == null ? null : stack.get(component);
    }

    public static <T> T get(ItemStack stack, Supplier<DataComponentType<T>> component) {
        return component == null ? null : get(stack, component.get());
    }

    public static <T> T getOrDefault(ItemStack stack, DataComponentType<T> component, T fallback) {
        return stack == null || component == null ? fallback : stack.getOrDefault(component, fallback);
    }

    public static <T> T getOrDefault(ItemStack stack, Supplier<DataComponentType<T>> component, T fallback) {
        return component == null ? fallback : getOrDefault(stack, component.get(), fallback);
    }

    public static <T> T set(ItemStack stack, DataComponentType<T> component, T value) {
        return stack == null || component == null ? null : stack.set(component, value);
    }

    public static <T> T set(ItemStack stack, Supplier<DataComponentType<T>> component, T value) {
        return component == null ? null : set(stack, component.get(), value);
    }

    public static <T> T update(ItemStack stack, DataComponentType<T> component, T fallback, UnaryOperator<T> updater) {
        if (stack == null || component == null || updater == null) {
            return null;
        }
        return stack.update(component, fallback, updater);
    }

    public static <T> T update(ItemStack stack, Supplier<DataComponentType<T>> component, T fallback, UnaryOperator<T> updater) {
        return component == null ? null : update(stack, component.get(), fallback, updater);
    }

    public static <T> T remove(ItemStack stack, DataComponentType<T> component) {
        return stack == null || component == null ? null : stack.remove(component);
    }

    public static <T> T remove(ItemStack stack, Supplier<DataComponentType<T>> component) {
        return component == null ? null : remove(stack, component.get());
    }
}
