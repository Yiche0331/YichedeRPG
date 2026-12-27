package com.yichede.yichederrpg.machine;

import java.util.List;
import java.util.function.Predicate;

/** Completed, already-paid output. Never reroll a blocked batch. */
public final class PendingMachineBatch<T> {
    private List<T> results=List.of();
    private int retryTicks;
    public boolean isEmpty(){return results.isEmpty();}
    public List<T> results(){return results;}
    public void restore(List<T> values){results=List.copyOf(values);retryTicks=0;}
    public void complete(List<T> values){
        if(!isEmpty())throw new IllegalStateException("Unclaimed batch");
        if(values.isEmpty())throw new IllegalArgumentException("Empty completed batch");
        restore(values);
    }
    public boolean tryFlush(Predicate<List<T>> atomicInsertion){
        if(isEmpty())return false;
        if(retryTicks>0){retryTicks--;return false;}
        if(!atomicInsertion.test(results)){retryTicks=9;return false;}
        results=List.of();return true;
    }
    public List<T> drain(){List<T> result=results;results=List.of();retryTicks=0;return result;}
}
