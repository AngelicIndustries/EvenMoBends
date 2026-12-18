package net.gobbob.mobends.client.model.entity;

import net.gobbob.mobends.client.model.ModelBoxBends;
import net.gobbob.mobends.client.model.ModelRendererBends;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Et Futurum Requiem's zombie villager (its 1.14 look: the villager's taller head and nose, a deeper body under a
 * robe) on the zombie's rig, so it animates like any zombie. Arms and legs split at the elbow and knee as the zombie's
 * do, from the same texture layout as Et Futurum's own model. The robe is cut at the waist: below it, each half rides
 * its thigh, so the robe bends at the hips with the legs instead of sticking out behind a hunched zombie. Across the bend
 * the robe is stretched from the body's edge to each half's, so it closes without a gap.
 */
public class ModelBendsZombieVillagerEtFuturum
extends ModelBendsZombie {
    /** The robe's half width and depth around the body's pivot, in pixels. */
    private static final float ROBE_X = 4.5f, ROBE_Z = 3.5f;
    /** Each half's legs' pivot, off the middle. */
    private static final float LEG_X = 1.9f;
    /** The texture rows stretched across the bend: the robe's, around the waist. */
    private static final float BEND_V0 = 55.0f, BEND_V1 = 57.0f;

    public ModelBendsZombieVillagerEtFuturum() {
        this(0.0f);
    }

    public ModelBendsZombieVillagerEtFuturum(float scale) {
        super(scale, 0.0f, 64, 64);
        reshape(this.bipedHead, 0, 0, -4, -10, -4, 8, 10, 8, scale);
        ModelRendererBends nose = new ModelRendererBends(this, 24, 0);
        nose.addBox(-1.0f, -1.0f, -6.0f, 2, 4, 2, scale);
        nose.setRotationPoint(0.0f, -2.0f, 0.0f);
        this.bipedHead.addChild(nose);
        this.bipedHeadwear.isHidden = true;

        reshape(this.bipedBody, 16, 20, -4, -12, -3, 8, 12, 6, scale);
        // Et Futurum's 8 x 18 x 6 robe at (0, 38): the top 12 rows on the body, down to the waist.
        this.bipedBody.setTextureOffset(0, 38);
        this.bipedBody.addBox(-4.0f, -12.0f, -3.0f, 8, 12, 6, scale + 0.5f);
        ModelBoxBends robe = (ModelBoxBends)this.bipedBody.cubeList.get(this.bipedBody.cubeList.size() - 1);
        for (int i : new int[] {2, 3, 6, 7}) robe.vertices[i].vector3D.yCoord -= 0.5f + scale;
        // The bottom 6 rows, a half on each thigh.
        this.bipedRightLeg.addChild(robeHalf(true, scale));
        this.bipedLeftLeg.addChild(robeHalf(false, scale));

        arm(this.bipedRightArm, this.bipedRightForeArm, -3.0f, scale);
        arm(this.bipedLeftArm, this.bipedLeftForeArm, -1.0f, scale);
        leg(this.bipedRightLeg, this.bipedRightForeLeg, scale);
        leg(this.bipedLeftLeg, this.bipedLeftForeLeg, scale);
    }

    /**
     * One half of the robe below the waist, from the hip down, on that leg's frame (its pivot 1.9 px off the middle).
     * Its faces show the same texture as that half of Et Futurum's robe; the inner side, where the halves meet, shows
     * the robe's side.
     */
    private ModelRendererBends robeHalf(boolean right, float scale) {
        ModelRendererBends half = new ModelRendererBends(this, right ? 0 : 4, 50);
        half.addBox(right ? -2.1f : -1.9f, 0.0f, -3.0f, 4, 6, 6, scale + 0.5f);
        ModelBoxBends box = half.getBox();
        box.insetMinY(0.5f + scale);
        // The halves meet in the middle without overlapping.
        for (int i : right ? new int[] {1, 2, 5, 6} : new int[] {0, 3, 4, 7})
            box.vertices[i].vector3D.xCoord += right ? -(0.5f + scale) : 0.5f + scale;
        box.offsetTextureQuad(half, right ? 0 : 1, right ? 4.0f : -4.0f, 0.0f);
        if (right) box.offsetTextureQuad(half, ModelBoxBends.BACK, 8.0f, 0.0f);
        box.offsetTextureQuad(half, ModelBoxBends.TOP, 8.0f, -12.0f);
        box.offsetTextureQuad(half, ModelBoxBends.BOTTOM, 4.0f, -12.0f);
        return half;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSpeed, float age, float headYaw, float headPitch, float scale) {
        super.render(entity, limbSwing, limbSpeed, age, headYaw, headPitch, scale);
        if (this.bipedBody.isHidden || !this.bipedBody.showModel) return;
        GL11.glPushMatrix();
        try {
            // As ModelBendsZombie draws a child.
            if (this.isChild) {
                GL11.glScalef(0.5f, 0.5f, 0.5f);
                GL11.glTranslatef(0.0f, 24.0f * scale, 0.0f);
            }
            this.drawBend(scale);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /**
     * The robe across the hips: for each half, the four sides between the body's bottom edge and the half's top edge,
     * where the body and that leg turn apart. With both lined up, as at rest, they have no size.
     */
    private void drawBend(float scale) {
        Matrix4f body = this.geometry().transform("body", scale);
        Tessellator tessellator = Tessellator.instance;
        GL11.glDisable(GL11.GL_CULL_FACE);
        tessellator.startDrawingQuads();
        try {
            for (boolean right : new boolean[] {true, false}) {
                if (!this.showsLeg(right)) continue;
                Matrix4f leg = this.geometry().transform(right ? "rightLeg" : "leftLeg", scale);
                float outer = right ? -ROBE_X : ROBE_X, pivot = right ? -LEG_X : LEG_X;
                // The corners, front outer, front inner, back inner, back outer: on the body, then on the leg.
                float[][] corners = {{outer, -ROBE_Z}, {0.0f, -ROBE_Z}, {0.0f, ROBE_Z}, {outer, ROBE_Z}};
                Vector3f[] top = new Vector3f[4], bottom = new Vector3f[4];
                for (int i = 0; i < 4; i++) {
                    top[i] = body.transformPosition(new Vector3f(corners[i][0] * scale, 0.0f, corners[i][1] * scale));
                    bottom[i] = leg.transformPosition(new Vector3f((corners[i][0] - pivot) * scale, 0.0f, corners[i][1] * scale));
                }
                // Texture columns at each corner, as Et Futurum's robe lays out its front, inner side, back and outer side.
                float frontOuter = right ? 6.0f : 14.0f, back = right ? 28.0f : 20.0f, side = right ? 0.0f : 20.0f;
                quad(tessellator, top, bottom, 0, 1, frontOuter, 10.0f);
                quad(tessellator, top, bottom, 1, 2, right ? 14.0f : 6.0f, right ? 20.0f : 0.0f);
                quad(tessellator, top, bottom, 2, 3, 24.0f, back);
                quad(tessellator, top, bottom, 3, 0, side, right ? 6.0f : 14.0f);
            }
        } finally {
            tessellator.draw();
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }

    private boolean showsLeg(boolean right) {
        ModelRenderer leg = right ? this.bipedRightLeg : this.bipedLeftLeg;
        return leg.showModel && !leg.isHidden;
    }

    /** The side from corner {@code a} to {@code b}, between the body's edge and the leg's, from column u0 to u1. */
    private static void quad(Tessellator tessellator, Vector3f[] top, Vector3f[] bottom, int a, int b, float u0, float u1) {
        Vector3f normal = new Vector3f(top[b]).sub(top[a]).cross(new Vector3f(bottom[a]).sub(top[a]));
        if (normal.lengthSquared() < 1.0e-12f) normal = new Vector3f(bottom[b]).sub(bottom[a]).cross(new Vector3f(bottom[a]).sub(top[a]));
        if (normal.lengthSquared() > 1.0e-12f) {
            normal.normalize();
            tessellator.setNormal(normal.x, normal.y, normal.z);
        }
        vertex(tessellator, top[a], u0, BEND_V0);
        vertex(tessellator, top[b], u1, BEND_V0);
        vertex(tessellator, bottom[b], u1, BEND_V1);
        vertex(tessellator, bottom[a], u0, BEND_V1);
    }

    private static void vertex(Tessellator tessellator, Vector3f at, float u, float v) {
        tessellator.addVertexWithUV(at.x, at.y, at.z, u / 64.0f, v / 64.0f);
    }

    private static void reshape(ModelRenderer part, int u, int v, float x, float y, float z, int w, int h, int d, float scale) {
        part.cubeList.clear();
        part.setTextureOffset(u, v);
        part.addBox(x, y, z, w, h, d, scale);
    }

    /** An arm from Et Futurum's 4 x 12 x 4 arm texture at (44, 38), split at the elbow as the zombie's. */
    private static void arm(ModelRenderer upper, ModelRenderer lower, float x, float scale) {
        reshape(upper, 44, 38, x, -2.0f, -2.0f, 4, 6, 4, scale);
        joint(upper);
        reshape(lower, 44, 44, 0.0f, 0.0f, -4.0f, 4, 6, 4, scale);
        bottom(lower);
    }

    /** A leg from the 4 x 12 x 4 leg texture at (0, 22), split at the knee as the zombie's. */
    private static void leg(ModelRenderer upper, ModelRenderer lower, float scale) {
        reshape(upper, 0, 22, -2.0f, 0.0f, -2.0f, 4, 6, 4, scale);
        joint(upper);
        reshape(lower, 0, 28, -2.0f, 0.0f, 0.0f, 4, 6, 4, scale);
        bottom(lower);
    }

    /** Widened a hair against z-fighting where the halves meet, as the zombie's. */
    private static void joint(ModelRenderer upper) {
        ((ModelRendererBends)upper).offsetBox_Add(-0.01f, 0.0f, -0.01f).resizeBox(4.02f, 6.0f, 4.02f).updateVertices();
    }

    /** The lower half's bottom face shows the limb's real bottom, 6 px up the texture. */
    private static void bottom(ModelRenderer lower) {
        ((ModelRendererBends)lower).getBox().offsetTextureQuad(lower, 3, 0.0f, -6.0f);
    }
}
