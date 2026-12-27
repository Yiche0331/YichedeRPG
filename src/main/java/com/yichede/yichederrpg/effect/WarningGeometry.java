package com.yichede.yichederrpg.effect;

import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Horizontal boundary construction. Half widths/half extents match the server's actual hit tests. */
public final class WarningGeometry {
    public record Segment(Vec3 a, Vec3 b, boolean safe) {}
    public record Strip(List<Vec3> vertices, boolean safe) {}
    private WarningGeometry() {}
    /** Leash pipeline uses TRIANGLE_STRIP, not QUADS. Duplicate endpoints disconnect strips. */
    public static List<Vec3> stripQuad(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        return List.of(a, a, b, d, c, c);
    }
    public static Strip ribbon(Segment segment, double width) {
        Vec3 delta = segment.b.subtract(segment.a);
        Vec3 side = new Vec3(-delta.z, 0, delta.x).normalize().scale(width * .5);
        Vec3 a = segment.a.add(0,.07,0), b = segment.b.add(0,.07,0);
        return new Strip(stripQuad(a.add(side), b.add(side), b.subtract(side), a.subtract(side)), segment.safe);
    }
    public static List<Segment> edges(String shape, Vec3 center, Vec3 direction, double radius, double length) {
        List<Segment> out = new ArrayList<>();
        Vec3 forward = new Vec3(direction.x, 0, direction.z);
        forward = forward.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : forward.normalize();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        switch (shape) {
            case "box", "calamity" -> {
                polygon(out, center, List.of(new Vec3(-radius,0,-radius), new Vec3(radius,0,-radius),
                        new Vec3(radius,0,radius), new Vec3(-radius,0,radius)), false);
                if (shape.equals("calamity")) {
                    circle(out, center.add(7.5,0,7.5), length, true);
                    circle(out, center.add(-7.5,0,-7.5), length, true);
                }
            }
            case "line" -> polygon(out, center, List.of(side.scale(-radius), side.scale(radius),
                    forward.scale(length).add(side.scale(radius)), forward.scale(length).add(side.scale(-radius))), false);
            case "cone" -> {
                double half = Math.acos(Math.max(-1, Math.min(1, radius)));
                List<Vec3> points = new ArrayList<>(); points.add(Vec3.ZERO);
                for (int i=0;i<=48;i++) { double a=-half+2*half*i/48; points.add(forward.scale(Math.cos(a)*length).add(side.scale(Math.sin(a)*length))); }
                polygon(out, center, points, false);
            }
            case "ring" -> { circle(out, center, radius, false); circle(out, center, length, true); }
            case "cross" -> {
                double r=radius, l=length;
                List<Vec3> points = List.of(new Vec3(-r,0,-l),new Vec3(r,0,-l),new Vec3(r,0,-r),new Vec3(l,0,-r),
                        new Vec3(l,0,r),new Vec3(r,0,r),new Vec3(r,0,l),new Vec3(-r,0,l),new Vec3(-r,0,r),
                        new Vec3(-l,0,r),new Vec3(-l,0,-r),new Vec3(-r,0,-r));
                List<Vec3> oriented = new ArrayList<>();
                for (Vec3 p : points) oriented.add(forward.scale(p.z).add(side.scale(p.x)));
                polygon(out, center, oriented, false);
            }
            case "mark" -> polygon(out, center.add(0,2.2,0), List.of(new Vec3(0,0,-0.6),new Vec3(0.6,0,0),
                    new Vec3(0,0,0.6),new Vec3(-0.6,0,0)), false);
            default -> circle(out, center, radius, shape.equals("safe"));
        }
        return List.copyOf(out);
    }
    private static void circle(List<Segment> out, Vec3 center, double r, boolean safe) {
        List<Vec3> points = new ArrayList<>();
        for(int i=0;i<64;i++){double a=i*Math.PI/32;points.add(new Vec3(Math.cos(a)*r,0,Math.sin(a)*r));}
        polygon(out,center,points,safe);
    }
    private static void polygon(List<Segment> out, Vec3 center, List<Vec3> points, boolean safe) {
        for(int i=0;i<points.size();i++) out.add(new Segment(center.add(points.get(i)),center.add(points.get((i+1)%points.size())),safe));
    }
}
