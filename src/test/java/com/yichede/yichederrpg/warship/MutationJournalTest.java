package com.yichede.yichederrpg.warship;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MutationJournalTest {
    record Before(int pos, String block, String inventory) {}
    public static void main(String[] args) {
        if ((WarshipShadowSpace.TRANSFER_FLAGS & net.minecraft.world.level.block.Block.UPDATE_SKIP_ALL_SIDEEFFECTS)
                != net.minecraft.world.level.block.Block.UPDATE_SKIP_ALL_SIDEEFFECTS)
            throw new AssertionError("transaction writes must suppress intermediate block side effects");
        int cases=0;
        for(int failAt=0;failAt<64;failAt++) {
            Map<Integer,String> blocks=new HashMap<>(), inventories=new HashMap<>();
            for(int i=0;i<65;i++){blocks.put(i,"chest");inventories.put(i,"items:"+i);}
            var originalBlocks=Map.copyOf(blocks);var originalItems=Map.copyOf(inventories);
            var journal=new MutationJournal<Before>();
            final int at=failAt;
            try {
                for(int i=0;i<64;i++) journal.mutate(new Before(i,blocks.get(i),inventories.get(i)), before->{
                    inventories.remove(before.pos());
                    if(before.pos()==at) throw new IllegalStateException("Injected failure after block entity removal");
                    blocks.remove(before.pos());
                });
                throw new AssertionError("failure not injected");
            } catch(IllegalStateException expected) {
                journal.rollback(b->{blocks.put(b.pos(),b.block());inventories.put(b.pos(),b.inventory());});
            }
            if(!blocks.equals(originalBlocks)||!inventories.equals(originalItems))throw new AssertionError("lost data at "+at);
            if(!"items:64".equals(inventories.get(64)))throw new AssertionError("unowned block touched");
            cases++;
        }
        var journal=new MutationJournal<Integer>();
        for(int i=0;i<4;i++)journal.mutate(i,n->{});
        List<Integer> attempted=new ArrayList<>();
        try {
            journal.rollback(n->{attempted.add(n);if(n==2)throw new IllegalStateException("bad adapter");});
            throw new AssertionError("partial rollback reported success");
        } catch(IllegalStateException expected) {
            if(expected.getSuppressed().length!=1)throw new AssertionError("lost rollback failure");
        }
        if(!attempted.equals(List.of(3,2,1,0)))throw new AssertionError("rollback stopped early");
        journal.commit();
        if(journal.size()!=0)throw new AssertionError("commit did not release snapshots");
        System.out.println("PASS: "+cases+" inventory fault injections, reverse rollback, continued recovery and commit");
    }
}
