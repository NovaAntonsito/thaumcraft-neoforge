package thaumcraft.client.renderers.models.entity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedHost;
import thaumcraft.common.entities.monster.tainted.host.EntityTaintedSpider;

/** The spider with arms: the abdomen opens like a chest, hinged at the back, and four arms and a head come out. */
public class ModelTaintedSpider extends ModelTaintedHost<EntityTaintedSpider> {
    private static final int ARMS = 4;

    private final ModelPart all;
    private final ModelPart head;
    private final ModelPart belly;
    private final ModelPart lid;
    private final ModelPart[][] arms = new ModelPart[ARMS][];
    private final ModelPart neck;
    private final ModelPart face;
    private final ModelPart[] right = new ModelPart[4];
    private final ModelPart[] left = new ModelPart[4];

    public ModelTaintedSpider() {
        super(createLayer().bakeRoot());
        all = root.getChild("all");
        head = all.getChild("head");
        belly = all.getChild("belly");
        lid = belly.getChild("lid");
        for (int i = 0; i < ARMS; i++) {
            ModelPart upper = belly.getChild("arm" + i);
            arms[i] = new ModelPart[] { upper, upper.getChild("fore") };
        }
        neck = belly.getChild("neck");
        face = neck.getChild("face");
        for (int i = 0; i < 4; i++) {
            right[i] = all.getChild("right_leg" + i);
            left[i] = all.getChild("left_leg" + i);
        }
    }

    private static Flesh f() {
        return new Flesh(64, 32);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition all = bone(mesh.getRoot(), "all", PartPose.offset(0.0f, 15.0f, 0.0f));

        PartDefinition head = bone(all, "head", PartPose.offset(0.0f, 0.0f, -3.0f));
        skin(head, CubeListBuilder.create().texOffs(32, 4).addBox(-4.0f, -4.0f, -8.0f, 8.0f, 8.0f, 8.0f));
        flesh(head, f().box(Mat.TAINT, -4.6f, -4.7f, -4.0f, 3.0f, 3.0f, 3.0f).box(Mat.BONE, -3.0f, 2.5f, -9.2f, 1.0f, 3.0f, 1.0f)
                .box(Mat.BONE, 2.0f, 2.5f, -9.2f, 1.0f, 3.0f, 1.0f));
        PartDefinition body = bone(all, "body", PartPose.ZERO);
        skin(body, CubeListBuilder.create().texOffs(0, 0).addBox(-3.0f, -3.0f, -3.0f, 6.0f, 6.0f, 6.0f));

        PartDefinition belly = bone(all, "belly", PartPose.offset(0.0f, 0.0f, 3.0f));
        skin(belly, CubeListBuilder.create().texOffs(0, 16).addBox(-5.0f, 0.0f, 0.0f, 10.0f, 4.0f, 12.0f));
        PartDefinition lid = bone(belly, "lid", PartPose.offset(0.0f, 0.0f, 12.0f));
        skin(lid, CubeListBuilder.create().texOffs(0, 12).addBox(-5.0f, -4.0f, -12.0f, 10.0f, 4.0f, 12.0f));
        Flesh low = f().box(Mat.MEAT, -4.6f, -0.3f, 0.4f, 9.2f, 0.6f, 11.2f);
        Flesh top = f().box(Mat.MEAT, -4.6f, -0.2f, -11.6f, 9.2f, 0.5f, 11.2f).box(Mat.TAINT, -3.0f, -5.4f, -9.0f, 4.0f, 2.0f, 4.0f)
                .box(Mat.TAINT, 0.5f, -4.8f, -5.0f, 3.0f, 1.0f, 3.0f).box(Mat.TAINT, 3.6f, -3.4f, -10.0f, 2.0f, 2.0f, 3.0f);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 4; i++) {
                low.box(Mat.BONE, s < 0 ? -5.2f : 4.2f, -2.4f, 0.8f + i * 2.8f, 1.0f, 3.0f, 1.0f);
                top.box(Mat.BONE, s < 0 ? -5.3f : 4.3f, -0.4f, -9.8f + i * 2.8f, 1.0f, 3.0f, 1.0f);
            }
        }
        for (int i = 0; i < 3; i++) {
            low.box(Mat.BONE, -3.0f + i * 2.6f, -2.4f, -0.3f, 1.0f, 3.0f, 1.0f);
            top.box(Mat.BONE, -4.2f + i * 2.6f, -0.4f, -12.4f, 1.0f, 3.0f, 1.0f);
        }
        flesh(belly, low);
        flesh(lid, top);

        for (int i = 0; i < ARMS; i++) {
            float s = i % 2 == 0 ? -1.0f : 1.0f;
            PartDefinition arm = bone(belly, "arm" + i, PartPose.offsetAndRotation(s * (i < 2 ? 3.0f : 1.6f), 0.0f, i < 2 ? 3.0f : 7.0f, 0.0f, 0.0f, 0.0f));
            flesh(arm, f().box(Mat.MEAT, -1.0f, -7.0f, -1.0f, 2.0f, 7.0f, 2.0f));
            PartDefinition fore = bone(arm, "fore", PartPose.offset(0.0f, -6.5f, 0.0f));
            flesh(fore, f().box(Mat.GREEN, -1.5f, -8.0f, -1.5f, 3.0f, 9.0f, 3.0f).box(Mat.GREEN, -1.6f, -10.0f, -1.5f, 1.0f, 2.0f, 1.0f)
                    .box(Mat.GREEN, 0.0f, -10.6f, -1.5f, 1.0f, 3.0f, 1.0f).box(Mat.GREEN, -0.8f, -10.2f, 0.4f, 1.0f, 2.4f, 1.0f));
        }
        PartDefinition neck = bone(belly, "neck", PartPose.offset(0.0f, 0.0f, 5.0f));
        flesh(neck, f().box(Mat.MEAT, -1.2f, -7.0f, -1.2f, 2.4f, 7.0f, 2.4f));
        PartDefinition face = bone(neck, "face", PartPose.offset(0.0f, -6.5f, 0.0f));
        flesh(face, f().box(Mat.GREEN, -3.0f, -5.5f, -3.5f, 6.0f, 6.0f, 6.0f).box(Mat.MEAT, -2.0f, -1.5f, -3.8f, 4.0f, 2.0f, 1.0f)
                .box(Mat.TAINT, 0.6f, -6.2f, -1.0f, 3.0f, 3.0f, 3.0f));
        glow(face, f().box(Mat.GLOW, -2.2f, -4.0f, -3.9f, 1.0f, 1.0f, 1.0f).box(Mat.GLOW, 1.0f, -4.0f, -3.9f, 1.0f, 1.0f, 1.0f));

        // Hind to front, like the vanilla legs.
        for (int i = 0; i < 4; i++) {
            PartDefinition leg = bone(all, "right_leg" + i, PartPose.offset(-4.0f, 0.0f, 2.0f - i));
            skin(leg, CubeListBuilder.create().texOffs(18, 0).addBox(-15.0f, -1.0f, -1.0f, 16.0f, 2.0f, 2.0f));
            flesh(leg, f().box(Mat.TAINT, -9.0f - i % 2 * 2.0f, -1.4f, -1.4f, 2.0f, 2.8f, 2.8f));
            leg = bone(all, "left_leg" + i, PartPose.offset(4.0f, 0.0f, 2.0f - i));
            skin(leg, CubeListBuilder.create().texOffs(18, 0).mirror().addBox(-1.0f, -1.0f, -1.0f, 16.0f, 2.0f, 2.0f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    protected void animate(EntityTaintedSpider entity, int phase, float time, float open, float swing, float swingAmount, float age, float headYaw,
            float headPitch) {
        float breath = Mth.sin(age * 0.13f);
        head.yRot = headYaw;
        head.xRot = headPitch;
        // The vanilla walk.
        float[] yaw = { Mth.PI / 4.0f, Mth.PI / 8.0f, -Mth.PI / 8.0f, -Mth.PI / 4.0f };
        float[] roll = { Mth.PI / 4.0f, 0.58119464f, 0.58119464f, Mth.PI / 4.0f };
        float[] phaseOf = { 0.0f, Mth.PI, Mth.HALF_PI, Mth.PI * 1.5f };
        for (int i = 0; i < 4; i++) {
            float fy = -Mth.cos(swing * 1.3324f + phaseOf[i]) * 0.4f * swingAmount;
            float fz = Math.abs(Mth.sin(swing * 0.6662f + phaseOf[i]) * 0.4f) * swingAmount;
            right[i].yRot = yaw[i] + fy;
            left[i].yRot = -yaw[i] - fy;
            right[i].zRot = -roll[i] + fz;
            left[i].zRot = roll[i] - fz;
        }
        belly.xRot = 0.06f + 0.03f * breath;
        lid.xRot = -1.15f * open - 0.03f * breath;

        float reach = 0.45f + 0.65f * open;
        for (int i = 0; i < ARMS; i++) {
            float s = i % 2 == 0 ? -1.0f : 1.0f;
            ModelPart upper = arms[i][0];
            ModelPart fore = arms[i][1];
            upper.xScale = upper.yScale = upper.zScale = reach;
            // At rest they hang over the rims of the mouth, feeling around.
            upper.zRot = s * (i < 2 ? 1.25f : 0.7f) * (1.0f - 0.55f * open) + 0.08f * Mth.sin(age * 0.2f + i * 1.7f);
            upper.xRot = 0.35f * open;
            fore.zRot = s * 0.75f * (1.0f - open) + 0.12f * Mth.sin(age * 0.25f + i * 2.3f);
        }
        float out = Mth.clamp(open * 1.6f - 0.5f, 0.0f, 1.0f);
        neck.visible = out > 0.05f;
        neck.xScale = neck.yScale = neck.zScale = Math.max(0.01f, out);
        neck.xRot = 0.3f + 0.1f * breath;
        face.xRot = -0.2f;
        face.zRot = 0.25f * Mth.sin(age * 0.17f);

        switch (phase) {
            case EntityTaintedHost.WARN -> {
                float k = ramp(time, 0.0f, 8.0f);
                float shake = 0.05f * k * Mth.sin(age * 2.8f);
                all.xRot = 0.16f * k;
                all.y += 1.5f * k;
                head.xRot = -0.3f * k + shake;
                for (int i = 2; i < 4; i++) {
                    float up = i == 3 ? 1.15f : 0.5f;
                    right[i].zRot += up * k + shake;
                    left[i].zRot -= up * k + shake;
                }
            }
            case EntityTaintedSpider.LEAP -> {
                float k = Mth.clamp(time / EntityTaintedSpider.LEAP_TICKS, 0.0f, 1.0f);
                all.xRot = Mth.lerp(k, -0.45f, 0.35f);
                for (int i = 0; i < 4; i++) {
                    right[i].zRot += 0.6f;
                    left[i].zRot -= 0.6f;
                }
                for (ModelPart[] arm : arms) {
                    arm[0].xRot = -0.3f;
                }
            }
            case EntityTaintedSpider.BEAT -> {
                all.y -= 1.5f;
                for (int i = 0; i < ARMS; i++) {
                    // Pairs take turns: down on the tick of the blow, up in between.
                    float beat = Mth.cos((time / EntityTaintedSpider.BEAT_EVERY + (i == 0 || i == 3 ? 0.0f : 1.0f)) * Mth.PI) * 0.5f + 0.5f;
                    arms[i][0].xRot = 0.5f + 0.95f * beat;
                    arms[i][1].xRot = -0.5f + 1.3f * beat;
                }
                neck.xRot = 0.8f;
                face.xRot = 0.3f + 0.2f * Mth.sin(age * 0.9f);
            }
            case EntityTaintedSpider.STAGGER -> {
                all.zRot = 0.08f * Mth.sin(age * 0.5f);
                all.y += 2.5f;
                head.xRot = 0.35f;
            }
            default -> {
            }
        }
    }
}
