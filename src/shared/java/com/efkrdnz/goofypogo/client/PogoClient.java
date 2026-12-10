package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.GoofyPogo;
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
        float spin = PogoPhysics.spinDegrees(partial);
        if (spin != 0f) pose.mulPose(Axis.ZP.rotationDegrees(spin));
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
        float spin = local ? PogoPhysics.spinDegrees(partial) : 0f;
        float squash = 0f;
        if (local && PogoPhysics.isCompressing()) {
            squash = 0.25f + 0.75f * PogoPhysics.chargeFraction();
        } else if (local && PogoPhysics.squashTicks() > 0) {
            float k = Math.max(0f, (PogoPhysics.squashTicks() - partial) / 4f);
            squash = (float) Math.sin(k * Math.PI);
        }
        return new float[] {(float) tx, (float) tz, spin, squash, riderCharge(player)};
    }

    /** Third-person model: lean with the stick, squash on landing, flip on a bail. */
    public static final float RIDE_HEIGHT = 0.19f;

    public static void applyModelPose(PoseStack pose, float[] p) {
        if (p == null) return;
        // Stand on the pegs: the stick's foot touches the ground, so the rider floats a little.
        pose.translate(0, RIDE_HEIGHT, 0);
        double angle = Math.hypot(p[0], p[1]);
        if (angle > 1e-4) {
            // Rotating "up" about (tz, 0, -tx) tips the head toward (tx, tz).
            pose.mulPose(new Quaternionf().rotateAxis((float) angle, (float) (p[1] / angle), 0f, (float) (-p[0] / angle)));
        }
        if (p[2] != 0f) {
            pose.translate(0, 0.9, 0);
            pose.mulPose(Axis.XP.rotationDegrees(p[2]));
            pose.translate(0, -0.9, 0);
        }
        if (p[3] > 0f) pose.scale(1f + 0.18f * p[3], 1f - 0.28f * p[3], 1f + 0.18f * p[3]);
    }

    public static void tiltModel(Player player, PoseStack pose, float partial) {
        applyModelPose(pose, modelPose(player, partial));
    }

    // Rider pose: both hands on the handlebar in front of the hips, legs straight on the foot pegs.
    public static float armPitch = -0.45f, armYaw = 0f, legSpread = 0.06f;

    /** Puts a model's arms on the handlebar and its feet on the pegs. charge squashes the arms down a bit. */
    public static void poseRider(ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg, float charge) {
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
