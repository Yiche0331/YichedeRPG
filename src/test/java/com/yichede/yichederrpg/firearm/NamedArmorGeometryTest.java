package com.yichede.yichederrpg.firearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.client.model.NamedArmorGeometry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Vector3f;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.regex.Pattern;

/** CPU bake and actual polygon export. Never creates Minecraft, a window or a world. */
public final class NamedArmorGeometryTest {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static void main(String[] args) throws Exception {
        var names = new ArrayList<String>();
        String source = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/equipment/FirstJobArmorSeries.java"));
        var matcher = Pattern.compile("PlayerClass\\.\\w+, \\d+, \\d+, \"([^\"]+)\"").matcher(source);
        while (matcher.find()) names.add(matcher.group(1));
        names.add("myriad_sovereign"); names.add("training");
        if (names.size() != 37 || new HashSet<>(names).size() != 37) throw new AssertionError("armor coverage changed");
        var output = new StringBuilder("[");
        var signatures = new HashSet<String>();
        int[] total = {0};
        for (String name : names) {
            if (output.length() > 1) output.append(',');
            output.append("{\"id\":\"").append(name).append("\",\"faces\":[");
            int start = output.length();
            int[] faces = {0};
            for (var slot : SLOTS) {
                BufferedImage texture = texture(name, slot);
                Model<?> model = NamedArmorGeometry.bake(name, slot);
                int[] cubes = {0};
                boolean[] blockedEyes = {false, false};
                model.root().visit(new PoseStack(), (pose, part, index, cube) -> {
                    if (cube.maxX <= cube.minX || cube.maxY <= cube.minY || cube.maxZ <= cube.minZ) return;
                    cubes[0]++; total[0]++;
                    if (slot == EquipmentSlot.HEAD && (part.equals("/head") || part.equals("/head/hat")))
                        throw new AssertionError("closed base helmet restored: " + name);
                    for (var polygon : cube.polygons) {
                        var pv = polygon.vertices();
                        var ab = new Vector3f(pv[1].x()-pv[0].x(),pv[1].y()-pv[0].y(),pv[1].z()-pv[0].z());
                        var ac = new Vector3f(pv[2].x()-pv[0].x(),pv[2].y()-pv[0].y(),pv[2].z()-pv[0].z());
                        var normal = ab.cross(ac).normalize();
                        if (!normal.isFinite() || Math.abs(normal.dot(polygon.normal())) < .999F
                                || Math.abs(polygon.normal().lengthSquared()-1) > .001F)
                            throw new AssertionError("incorrect face normal "+name+slot+part);
                        if (slot == EquipmentSlot.HEAD) {
                            var points = new Vector3f[4];
                            for(int i=0;i<4;i++) {
                                var v=polygon.vertices()[i];
                                points[i]=pose.pose().transformPosition(new Vector3f(v.worldX(),v.worldY(),v.worldZ())).mul(16);
                            }
                            for(int eye=0;eye<2;eye++) {
                                float x=eye==0?-1.8F:1.8F;
                                blockedEyes[eye] |= coversEye(points[0],points[1],points[2],x) || coversEye(points[0],points[2],points[3],x);
                            }
                        }
                        if (faces[0]++ > 0) output.append(',');
                        output.append("{\"slot\":\"").append(slot.getName()).append("\",\"part\":\"").append(part).append("\",\"vertices\":[");
                        int vertexIndex = 0;
                        for (var vertex : polygon.vertices()) {
                            var pos = pose.pose().transformPosition(new Vector3f(vertex.worldX(), vertex.worldY(), vertex.worldZ())).mul(16);
                            if (!pos.isFinite() || pos.length() > 55) throw new AssertionError("invalid bounds " + name + slot + part);
                            if (!Float.isFinite(vertex.u()) || !Float.isFinite(vertex.v()) || vertex.u() < 0 || vertex.u() > 1 || vertex.v() < 0 || vertex.v() > 1) {
                                throw new AssertionError("invalid UV " + name + slot + part);
                            }
                            if (texture != null && part.lastIndexOf('/') > 0 && !part.endsWith("/hat")) {
                                int tx = Math.min(texture.getWidth() - 1, (int)(vertex.u() * texture.getWidth()));
                                int ty = Math.min(texture.getHeight() - 1, (int)(vertex.v() * texture.getHeight()));
                                if ((texture.getRGB(tx, ty) >>> 24) < 250) throw new AssertionError("transparent detail material " + name + slot + part);
                            }
                            if (vertexIndex++ > 0) output.append(',');
                            output.append(String.format(Locale.ROOT,"[%.5f,%.5f,%.5f,%.6f,%.6f]",pos.x,-pos.y,pos.z,vertex.u(),vertex.v()));
                        }
                        output.append("]}");
                    }
                });
                if (cubes[0] < 1 || cubes[0] > 100) throw new AssertionError("unexpected cube budget " + name + slot + ": " + cubes[0]);
                if (blockedEyes[0] && blockedEyes[1]) throw new AssertionError("both eyes occluded by armor geometry: " + name);
                // Exercise walking/aiming transforms without requiring a game or renderer.
                var humanoid = (HumanoidModel<?>) model;
                humanoid.rightArm.xRot = -0.8F;
                humanoid.leftArm.xRot = -1.1F;
                humanoid.rightLeg.xRot = 0.6F;
                humanoid.leftLeg.xRot = -0.6F;
                int[] posed = {0};
                model.root().visit(new PoseStack(), (pose, part, index, cube) -> {
                    if (cube.maxX <= cube.minX || cube.maxY <= cube.minY || cube.maxZ <= cube.minZ) return;
                    posed[0]++;
                    for (var polygon : cube.polygons) for (var vertex : polygon.vertices()) {
                        var pos = pose.pose().transformPosition(new Vector3f(vertex.worldX(), vertex.worldY(), vertex.worldZ()));
                        if (!pos.isFinite()) throw new AssertionError("invalid posed mesh " + name + slot);
                    }
                });
                if (posed[0] != cubes[0]) throw new AssertionError("lost posed armor parts");
            }
            if (!signatures.add(output.substring(start))) throw new AssertionError("duplicate full-set geometry: " + name);
            output.append("]}");
        }
        for (var slot : SLOTS) {
            try { NamedArmorGeometry.bake("missing_profile", slot); throw new AssertionError("missing profile accepted"); }
            catch (IllegalArgumentException expected) { /* Unknown profiles must not silently reuse another set. */ }
        }
        output.append(']');
        Files.createDirectories(Path.of("build/reports"));
        Files.writeString(Path.of("build/reports/named-armor-geometry.json"), output);
        System.out.println("PASS: " + names.size() + " unique armor sets / " + names.size()*4 + " slot meshes / " + total[0] + " cuboids; UV, bounds and posed limbs checked without a client");
    }

    /** Ray from in front of the face to a reference skin's eye row, using actual rotated triangles. */
    private static boolean coversEye(Vector3f a, Vector3f b, Vector3f c, float x) {
        float y=-4.7F;
        float area=(b.y-c.y)*(a.x-c.x)+(c.x-b.x)*(a.y-c.y);
        if(Math.abs(area)<1e-6F)return false;
        float u=((b.y-c.y)*(x-c.x)+(c.x-b.x)*(y-c.y))/area;
        float v=((c.y-a.y)*(x-c.x)+(a.x-c.x)*(y-c.y))/area;
        float w=1-u-v;
        float z=u*a.z+v*b.z+w*c.z;
        return u>=0 && v>=0 && w>=0 && z < -4.025F;
    }

    private static BufferedImage texture(String name, EquipmentSlot slot) throws Exception {
        if (name.equals("training")) return null; // Uses Minecraft's iron material, not a bundled mod texture.
        Path folder = Path.of("build/resources/main/assets/yichederrpg/textures/entity/equipment",
                slot == EquipmentSlot.LEGS ? "humanoid_leggings" : "humanoid");
        try (var files = Files.list(folder)) {
            Path file = files.filter(p -> name.equals("myriad_sovereign") ? p.getFileName().toString().equals("world_boss_myriad.png")
                    : p.getFileName().toString().endsWith("_" + name + ".png")).findFirst().orElseThrow();
            BufferedImage image = ImageIO.read(file.toFile());
            if (image == null || image.getWidth() != 64 || image.getHeight() != 32) throw new AssertionError("invalid armor atlas " + file);
            return image;
        }
    }
}
