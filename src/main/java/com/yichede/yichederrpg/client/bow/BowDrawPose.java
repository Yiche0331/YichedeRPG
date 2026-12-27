package com.yichede.yichederrpg.client.bow;

import com.geckolib.animation.state.BoneSnapshot;
import com.mojang.blaze3d.vertex.PoseStack;

/** Model-pixel coordinates: -Z is forward, +Z draws the string toward the player. */
public final class BowDrawPose {
    public static final float MAX_LIMB_ANGLE = .28F;
    private BowDrawPose() { }
    public static void applyView(PoseStack poses, boolean rightHand) {
        poses.translate(rightHand?.22:-.22,-.24,-.85);
        poses.scale(.65F,.65F,.65F);
    }
    public static float clamp(float progress) { return Float.isFinite(progress) ? Math.clamp(progress, 0, 1) : 0; }
    public static float[] tip(int side, float progress) {
        float a=side*MAX_LIMB_ANGLE*clamp(progress),y=side*9.5F;
        return new float[]{0,side*2.5F+y*(float)Math.cos(a)-2.5F*(float)Math.sin(a),y*(float)Math.sin(a)+2.5F*(float)Math.cos(a)};
    }
    public static float[] nock(float progress) { return new float[]{0,1.6F,2.5F+8.5F*clamp(progress)}; }
    public static void apply(String name, BoneSnapshot bone, float progress, boolean drawing) {
        float p=clamp(progress);
        switch(name) {
            case "upper" -> bone.setRotX(MAX_LIMB_ANGLE*p);
            case "lower" -> bone.setRotX(-MAX_LIMB_ANGLE*p);
            case "arrow" -> bone.setTranslateZ(8.5F*p).skipRender(!drawing);
            case "string_upper", "string_lower" -> {
                float[] tip=tip(name.equals("string_upper")?1:-1,p),nock=nock(p);
                float dy=tip[1]-nock[1],dz=tip[2]-nock[2];
                // A string has no direction: keep its rotation near zero, including a straight idle string.
                // Avoid a near-PI quaternion for the lower half, which loses precision in the render math.
                if(dy<0){dy=-dy;dz=-dz;}
                bone.setTranslation(0,(tip[1]+nock[1])/2,(tip[2]+nock[2])/2)
                    .setRotX((float)Math.atan2(dz,dy)).setScaleY((float)Math.hypot(dy,dz));
            }
            default -> { }
        }
    }
}
