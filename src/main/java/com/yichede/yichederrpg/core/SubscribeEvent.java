package com.yichede.yichederrpg.core;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SubscribeEvent {
    
    RPGEventBus.EventPriority priority() default RPGEventBus.EventPriority.NORMAL;
    
    boolean receiveCancelled() default false;
}

