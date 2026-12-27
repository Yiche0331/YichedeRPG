package com.yichede.yichederrpg.core;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.event.RPGEvent;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class RPGEventBus {
    
    private static final RPGEventBus INSTANCE = new RPGEventBus();
    
    private final Map<Class<? extends RPGEvent>, List<EventHandler<?>>> handlers = new ConcurrentHashMap<>();
    
    private RPGEventBus() {}
    
    public static RPGEventBus get() {
        return INSTANCE;
    }
    
    public <T extends RPGEvent> void register(Class<T> eventClass, Consumer<T> handler) {
        register(eventClass, handler, EventPriority.NORMAL);
    }
    
    public <T extends RPGEvent> void register(Class<T> eventClass, Consumer<T> handler, EventPriority priority) {
        handlers.computeIfAbsent(eventClass, k -> new ArrayList<>())
                .add(new EventHandler<>(handler, priority));
        
        // 按優先級排序
        handlers.get(eventClass).sort(Comparator.comparingInt(h -> h.priority.ordinal()));
    }
    
    public void register(Object listener) {
        for (Method method : listener.getClass().getDeclaredMethods()) {
            if (method.isAnnotationPresent(SubscribeEvent.class)) {
                if (method.getParameterCount() != 1) {
                    YiCheDeRPG.LOGGER.warn("事件處理方法 {} 參數數量不正確！", method.getName());
                    continue;
                }
                
                Class<?> paramType = method.getParameterTypes()[0];
                if (!RPGEvent.class.isAssignableFrom(paramType)) {
                    YiCheDeRPG.LOGGER.warn("事件處理方法 {} 參數類型不正確！", method.getName());
                    continue;
                }
                
                @SuppressWarnings("unchecked")
                Class<? extends RPGEvent> eventClass = (Class<? extends RPGEvent>) paramType;
                SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
                
                method.setAccessible(true);
                register(eventClass, event -> {
                    try {
                        method.invoke(listener, event);
                    } catch (Exception e) {
                        YiCheDeRPG.LOGGER.error("調用事件處理方法時發生錯誤！", e);
                    }
                }, annotation.priority());
            }
        }
    }
    
    @SuppressWarnings("unchecked")
    public <T extends RPGEvent> T post(T event) {
        List<EventHandler<?>> eventHandlers = handlers.get(event.getClass());
        if (eventHandlers == null || eventHandlers.isEmpty()) {
            return event;
        }
        
        for (EventHandler<?> handler : eventHandlers) {
            if (event.isCancelled() && !handler.receiveCancelled) {
                continue;
            }
            
            try {
                ((EventHandler<T>) handler).handler.accept(event);
            } catch (Exception e) {
                YiCheDeRPG.LOGGER.error("處理事件 {} 時發生錯誤！", event.getClass().getSimpleName(), e);
            }
        }
        
        return event;
    }
    
    private static class EventHandler<T extends RPGEvent> {
        final Consumer<T> handler;
        final EventPriority priority;
        final boolean receiveCancelled;
        
        EventHandler(Consumer<T> handler, EventPriority priority) {
            this(handler, priority, false);
        }
        
        EventHandler(Consumer<T> handler, EventPriority priority, boolean receiveCancelled) {
            this.handler = handler;
            this.priority = priority;
            this.receiveCancelled = receiveCancelled;
        }
    }
    
    public enum EventPriority {
        HIGHEST,
        HIGH,
        NORMAL,
        LOW,
        LOWEST
    }
}

