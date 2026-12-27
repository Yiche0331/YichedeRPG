package com.yichede.yichederrpg.client.model;

import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/** Update lighting after vertex deformation; does not alter the accepted silhouette or UVs. */
public final class ArmorMeshNormals {
    private ArmorMeshNormals() {}
    public static void recalculate(ModelPart.Cube cube) {
        for (int i = 0; i < cube.polygons.length; i++) {
            var polygon = cube.polygons[i];
            var v = polygon.vertices();
            Vector3f ab = new Vector3f(v[1].x()-v[0].x(), v[1].y()-v[0].y(), v[1].z()-v[0].z());
            Vector3f ac = new Vector3f(v[2].x()-v[0].x(), v[2].y()-v[0].y(), v[2].z()-v[0].z());
            Vector3f normal = ab.cross(ac);
            if (normal.lengthSquared() < 1.0e-10F) continue;
            normal.normalize();
            if (normal.dot(polygon.normal()) < 0) normal.negate();
            cube.polygons[i] = new ModelPart.Polygon(v, normal);
        }
    }
}
