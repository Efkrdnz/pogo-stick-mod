package com.efkrdnz.goofypogo.client;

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
        return new float[] {(float) tx, (float) tz, squash, riderCharge(player), tier != null && tier.ball ? 1f : 0f};
    }

    /** How far the rider floats: on the stick's pegs, or on top of the ball. */
    public static final float RIDE_HEIGHT = 0.19f, BALL_HEIGHT = 0.75f;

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

    // Ball rider: right arm (holding the ball's item model) stuck straight out, left arm flailing.
    public static float ballArm = 1.2f;

    /** Puts a model's arms and legs in the riding pose. charge squashes the arms down a bit. */
    public static void poseRider(ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg, float charge, boolean ball, float age) {
        if (ball) {
            // The right arm carries the ball's model under the feet, so it must not move. The left one panics.
            rightArm.xRot = 0f;
            rightArm.yRot = 0f;
            rightArm.zRot = ballArm;
            leftArm.xRot = (float) Math.sin(age * 0.9f) * 0.5f;
            leftArm.yRot = 0f;
            leftArm.zRot = -ballArm - 0.3f - (float) Math.sin(age * 0.6f) * 0.6f;
            rightLeg.xRot = leftLeg.xRot = 0f;
            rightLeg.yRot = leftLeg.yRot = 0f;
            rightLeg.zRot = 0.02f;
            leftLeg.zRot = -0.02f;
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

    /** Charge used to pose a rider; only the local player has one. */
    public static float riderCharge(Player player) {
        return player == Minecraft.getInstance().player ? PogoPhysics.chargeFraction() : 0f;
    }
}
