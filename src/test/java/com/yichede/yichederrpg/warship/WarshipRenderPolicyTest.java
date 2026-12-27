package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.warship.client.WarshipRenderPolicy;
import java.nio.file.*;
import java.util.*;

/** CPU scheduler simulation; no renderer/GPU, so timings are NOT game FPS predictions. */
public final class WarshipRenderPolicyTest {
    public static void main(String[] args) throws Exception {
        List<String> lines=new ArrayList<>(List.of("blocks,ships,frames,baseline_block_visits,scheduled_block_refreshes,opaque_submit_upper_bound,policy_ns"));
        for(int blocks:new int[]{8192,32768})for(int ships:new int[]{1,4}) {
            int sections=blocks/4096;
            long[][] last=new long[ships][sections];
            for(var times:last)Arrays.fill(times,Long.MIN_VALUE/2);
            var budgets=new WarshipRenderPolicy.Budget[ships];
            Arrays.setAll(budgets,i->new WarshipRenderPolicy.Budget());
            long refreshes=0,start=System.nanoTime();
            for(int frame=0;frame<360;frame++) {
                long tick=frame/3;
                for(int ship=0;ship<ships;ship++) {
                    Integer[] order=new Integer[sections];Arrays.setAll(order,i->i);
                    final long[] times=last[ship];
                    Arrays.sort(order,Comparator.comparingLong(i->times[i]));
                    int refreshed=0;
                    for(int section:order) if(WarshipRenderPolicy.due(tick,times[section])&&budgets[ship].take(tick,4096)) {
                        times[section]=tick;refreshes+=4096;refreshed+=4096;
                    }
                    if(refreshed>WarshipRenderPolicy.LIGHT_BLOCK_BUDGET_PER_SHIP_TICK)throw new AssertionError("budget exceeded");
                }
            }
            long ns=System.nanoTime()-start,baseline=(long)blocks*ships*360;
            if(refreshes>=baseline/2)throw new AssertionError("scheduler regression");
            for(var times:last)for(long tick:times)if(tick<114)throw new AssertionError("section starved");
            long submits=(long)sections*ships*2*360; // At most SOLID+CUTOUT, no translucent fallback.
            lines.add(blocks+","+ships+",360,"+baseline+","+refreshes+","+submits+","+ns);
        }
        for (int ships : new int[]{1,4,12}) {
            var lane = new WarshipRenderPolicy.FrameLane(WarshipRenderPolicy.BUILD_PER_FRAME);
            int[] last = new int[ships];
            Arrays.fill(last, -1);
            for (int frame = 0; frame < 80; frame++) {
                lane.begin();
                int total = 0;
                for (int ship = 0; ship < ships; ship++) {
                    // Worst case: earlier ships continuously ask for every section.
                    for (int section = 0; section < 8; section++) {
                        if (lane.take(ship, 4096)) {
                            last[ship] = frame;
                            total += 4096;
                        }
                    }
                }
                if (total > WarshipRenderPolicy.BUILD_PER_FRAME) throw new AssertionError("global build cap");
                for (int seen : last) if (frame - seen > ships + 1) throw new AssertionError("starved hull");
            }
        }
        // All eight sections dirty every frame; even the furthest must be rendered in four frames.
        var wait = new WarshipRenderPolicy.SectionWait();
        var builds = new WarshipRenderPolicy.FrameLane(WarshipRenderPolicy.BUILD_PER_FRAME);
        int[] seen = new int[8];
        for (int i = 1; i <= 120; i++) {
            builds.begin();
            var request = new ArrayList<>(List.of(0L,1L,2L,3L,4L,5L,6L,7L));
            request.sort(Comparator.comparingLong(wait::since));
            for (long key : request) {
                if (builds.take(9, 4096)) {
                    wait.completed(key);
                    seen[(int) key] = i;
                } else wait.deferred(key, i);
            }
            for (int last : seen) if (i - last >= 4) throw new AssertionError("distant section starved");
        }
        wait.retain(Set.of());
        for (long k = 0; k < 8; k++) if (wait.since(k) != Long.MAX_VALUE) throw new AssertionError("removed section retained");
        for(int yaw=0;yaw<360;yaw+=7){
            var bounds=WarshipRenderPolicy.worldBounds(-1,2,3,85,97,4.5,80,-7.2,yaw);
            double a=Math.toRadians(-yaw),c=Math.cos(a),s=Math.sin(a);
            for(int dx:new int[]{0,16})for(int dz:new int[]{0,16}){
                double x=-16+dx-85/2.0,z=48+dz-97/2.0;
                if(!bounds.contains(4.5+x*c-z*s,112,-7.2+x*s+z*c))throw new AssertionError("culling clipped rotated section");
            }
        }
        Files.createDirectories(Path.of("build/reports"));
        Files.write(Path.of("build/reports/warship-render-policy.csv"),lines);
        System.out.println("PASS: 8192/32768 blocks x 1/4 ships; 360-frame budgets, no starvation, rotated conservative bounds");
        lines.forEach(System.out::println);
    }
}
