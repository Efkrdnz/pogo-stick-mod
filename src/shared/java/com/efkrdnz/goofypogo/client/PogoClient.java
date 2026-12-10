package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoTier;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Client entry point and the camera roll. */
public final class PogoClient {
    private PogoClient() {}

    public static void init() {
        PogoHooks.isLocalPogoPlayer = e -> e == Minecraft.getInstance().player && GoofyPogo.isOnPogo((Player) e);
        if (Boolean.getBoolean("goofypogo.devtest")) {
            try {
                Class.forName("com.efkrdnz.goofypogo.dev.DevTest").getMethod("start").invoke(null);
            } catch (ReflectiveOperationException e) {
                GoofyPogo.LOG.error("Dev playtest harness is not on the classpath (build with -Pdevtest)", e);
            }
        }
    }

    /** Called right after vanilla applies the hurt-shake to the view. Rolls the camera with the stick. */
    public static void tiltCamera(PoseStack pose, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !PogoPhysics.isActive() || !mc.options.getCameraType().isFirstPerson()) return;
        float charge = PogoPhysics.chargeFraction();
        if (charge > 0.6f) {
            // The spring is about to blow: the view trembles.
            float shake = (charge - 0.6f) * 2.5f;
            pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin((mc.player.tickCount + partial) * 2.7) * shake));
        }
        if (!PogoConfig.get().cameraTilt) return;
        double[] t = PogoPhysics.viewTilt(partial, mc.player.getViewYRot(partial));
        float scale = (float) PogoConfig.get().cameraTiltScale;
        pose.mulPose(Axis.ZP.rotation((float) t[0] * scale));
        pose.mulPose(Axis.XP.rotation((float) -t[1] * scale * 0.35f));
    }

    /** Pose of a pogo rider's model for one frame, or null if they are not on a pogo. */
    public static float[] modelPose(Player player, float partial) {
        if (!GoofyPogo.isOnPogo(player)) return null;
        double tx, tz;
        Minecraft mc = Minecraft.getInstance();
        boolean local = player == mc.player && PogoPhysics.isActive();
        if (local) {
            double[] world = PogoPhysics.worldTilt(partial);
            tx = world[0];
            tz = world[1];
        } else {
            // Other players: guess the lean from how fast they move sideways.
            tx = Mth.clamp((player.getX() - player.xo) * 1.2, -0.7, 0.7);
            tz = Mth.clamp((player.getZ() - player.zo) * 1.2, -0.7, 0.7);
        }
        float squash = 0f;
        if (local && PogoPhysics.isCompressing()) {
            squash = 0.25f + 0.75f * PogoPhysics.chargeFraction();
        } else if (local && PogoPhysics.squashTicks() > 0) {
            float k = Math.max(0f, (PogoPhysics.squashTicks() - partial) / 4f);
            squash = (float) Math.sin(k * Math.PI);
        }
        PogoTier tier = GoofyPogo.heldTier(player);
        return new float[] {(float) tx, (float) tz, squash, riderCharge(player), tier != null && tier.ball ? 1f : 0f,
                ballTint(GoofyPogo.heldPogo(player)), Compat.isBallGlowing(GoofyPogo.heldPogo(player)) ? 1f : 0f};
    }

    /** How far the rider floats: on the stick's pegs, or on top of the ball. */
    public static final float RIDE_HEIGHT = 0.19f, BALL_HEIGHT = 0.1875f;

    /** Third-person model: lean with the stick, squash on landing. */
    public static void applyModelPose(PoseStack pose, float[] p) {
        if (p == null) return;
        double angle = Math.hypot(p[0], p[1]);
        if (angle > 1e-4) {
            // Tip about the point touching the ground. Rotating "up" about (tz, 0, -tx) tips the head toward (tx, tz).
            pose.mulPose(new Quaternionf().rotateAxis((float) angle, (float) (p[1] / angle), 0f, (float) (-p[0] / angle)));
        }
        // Stand on the pegs (the stick's foot is on the ground) or on top of the ball.
        pose.translate(0, p[4] > 0f ? BALL_HEIGHT : RIDE_HEIGHT, 0);
        if (p[2] > 0f) pose.scale(1f + 0.18f * p[2], 1f - 0.28f * p[2], 1f + 0.18f * p[2]);
    }

    public static void tiltModel(Player player, PoseStack pose, float partial) {
        applyModelPose(pose, modelPose(player, partial));
    }

    // Rider pose: both hands on the handlebar in front of the hips, legs straight on the foot pegs.
    public static float armPitch = -0.45f, armYaw = 0f, legSpread = 0.06f;

    /** Puts a model in the riding pose: hands on the handlebar and feet on the pegs, or hugging the ball. */
    public static void poseRider(ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm,
                                 ModelPart rightLeg, ModelPart leftLeg, float charge, boolean ball, float age) {
        if (ball) {
            poseBallRider(head, body, rightArm, leftArm, rightLeg, leftLeg, charge, age);
            return;
        }
        float pitch = armPitch + charge * 0.25f;
        rightArm.xRot = pitch;
        rightArm.yRot = -armYaw;
        rightArm.zRot = 0f;
        leftArm.xRot = pitch;
        leftArm.yRot = armYaw;
        leftArm.zRot = 0f;
        rightLeg.xRot = 0f;
        rightLeg.yRot = 0f;
        rightLeg.zRot = legSpread;
        leftLeg.xRot = 0f;
        leftLeg.yRot = 0f;
        leftLeg.zRot = -legSpread;
    }

    /**
     * Ball rider: leaning forward over the big ball like a sneak, arms wrapped around its top, legs
     * straddling it. The right arm carries the ball's item model (solved in tools/gen_model.py), so its
     * angles must match BALL_DISPLAY there; the left arm mirrors it. Only the legs kick.
     */
    public static void poseBallRider(ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm,
                                     ModelPart rightLeg, ModelPart leftLeg, float charge, float age) {
        body.xRot = 0.5f;
        body.y = 3.2f;
        head.y = 4.2f;
        rightArm.y = leftArm.y = 5.2f;
        rightArm.xRot = leftArm.xRot = -0.8f;
        rightArm.yRot = leftArm.yRot = 0f;
        rightArm.zRot = 0.4f;
        leftArm.zRot = -0.4f;
        float kick = (float) Math.sin(age * 0.35f) * 0.12f;
        rightLeg.z = leftLeg.z = 4.0f;
        rightLeg.y = leftLeg.y = 12.2f;
        rightLeg.xRot = -0.35f - charge * 0.3f + kick;
        leftLeg.xRot = -0.35f - charge * 0.3f - kick;
        rightLeg.yRot = leftLeg.yRot = 0f;
        rightLeg.zRot = 1.05f;
        leftLeg.zRot = -1.05f;
    }

    /** The colour to draw a bouncy ball in right now: its dye, or a cycling rainbow if it is named jeb_. */
    public static int ballTint(ItemStack stack) {
        if (!GoofyPogo.isJeb(stack)) return Compat.ballColor(stack);
        float hue = (System.currentTimeMillis() % 3000L) / 3000f;
        return Mth.hsvToRgb(hue, 0.85f, 1f) & 0xFFFFFF;
    }

    /** True while this player rides the bouncy ball (its sphere is drawn by BallLayer). */
    public static boolean ridesBall(Player player) {
        if (!GoofyPogo.isOnPogo(player)) return false;
        PogoTier tier = GoofyPogo.heldTier(player);
        return tier != null && tier.ball;
    }

    /** Charge used to pose a rider; only the local player has one. */
    public static float riderCharge(Player player) {
        return player == Minecraft.getInstance().player ? PogoPhysics.chargeFraction() : 0f;
    }
}
