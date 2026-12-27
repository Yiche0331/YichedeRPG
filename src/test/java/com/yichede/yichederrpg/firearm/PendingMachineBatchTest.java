package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.machine.PendingMachineBatch;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.nio.file.*;

public final class PendingMachineBatchTest {
    public static void main(String[] args) throws Exception {
        var batch=new PendingMachineBatch<Integer>();var tries=new AtomicInteger();var delivered=new ArrayList<Integer>();
        batch.complete(List.of(3,7,11));
        for(int i=0;i<1000;i++)if(batch.tryFlush(v->{tries.incrementAndGet();return false;}))throw new AssertionError("blocked batch escaped");
        if(tries.get()!=100||!batch.results().equals(List.of(3,7,11)))throw new AssertionError("retry budget or reroll");
        var reloaded=new PendingMachineBatch<Integer>();reloaded.restore(new ArrayList<>(batch.results()));
        if(!reloaded.tryFlush(v->{delivered.addAll(v);return true;}))throw new AssertionError("reload flush");
        for(int i=0;i<100;i++)reloaded.tryFlush(v->{throw new AssertionError("duplicate delivery");});
        if(!delivered.equals(List.of(3,7,11)))throw new AssertionError("lost results");
        batch.drain();if(!batch.drain().isEmpty())throw new AssertionError("duplicate removal drop");
        var random=new Random(157);int expected=0,actual=0;
        for(int n=0;n<10000;n++){
            int produced=random.nextInt(1,20);expected+=produced;batch.complete(List.of(produced));
            for(int t=0;t<random.nextInt(30);t++)batch.tryFlush(v->false);
            var restored=new PendingMachineBatch<Integer>();restored.restore(batch.drain());
            if(random.nextBoolean())actual+=restored.drain().getFirst();
            else {var sum=new AtomicInteger();restored.tryFlush(v->{sum.addAndGet(v.getFirst());return true;});actual+=sum.get();}
            if(!restored.isEmpty())throw new AssertionError("unclaimed result");
        }
        if(expected!=actual)throw new AssertionError("conservation");
        String source=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/blockentity/SpiritOreWasherBlockEntity.java"));
        for(String token:new String[]{"pendingBatch.complete(rolled)","pendingBatch.tryFlush(this::insertPendingBatch)","input.read(\"CompletedBatch\", ItemStack.CODEC.listOf())","output.store(\"CompletedBatch\", ItemStack.CODEC.listOf(), pendingBatch.results())"})
            if(!source.contains(token))throw new AssertionError("missing live integration "+token);
        System.out.println("PASS: 1000 blocked ticks / 100 insertion attempts; 10000 completed-batch restore/drop/delivery conservation cases; persistence integration guards");
    }
}
