package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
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
        if (!PogoConfig.get().cameraTilt) return;
        double[] t = PogoPhysics.viewTilt(partial, mc.player.getViewYRot(partial));
        float scale = (float) PogoConfig.get().cameraTiltScale;
        pose.mulPose(Axis.ZP.rotation((float) t[0] * scale));
        pose.mulPose(Axis.XP.rotation((float) -t[1] * scale * 0.35f));
    }

    /**
     * Third-person model: lean with the stick, squash on landing, flip on a bail. Your own lean comes from the
     * physics; other players' lean is guessed from how fast they move sideways.
     */
    public static void tiltModel(AbstractClientPlayer player, PoseStack pose, float partial) {
        if (!GoofyPogo.isOnPogo(player)) return;
        double tx, tz;
        Minecraft mc = Minecraft.getInstance();
        boolean local = player == mc.player && PogoPhysics.isActive();
        if (local) {
            double[] world = PogoPhysics.worldTilt(partial);
            tx = world[0];
            tz = world[1];
        } else {
            tx = Mth.clamp((player.getX() - player.xo) * 1.2, -0.7, 0.7);
            tz = Mth.clamp((player.getZ() - player.zo) * 1.2, -0.7, 0.7);
        }
        double angle = Math.hypot(tx, tz);
        if (angle > 1e-4) {
            // Rotating "up" about (tz, 0, -tx) tips the head toward (tx, tz).
            pose.mulPose(new Quaternionf().rotateAxis((float) angle, (float) (tz / angle), 0f, (float) (-tx / angle)));
        }
        if (local) {
            float spin = PogoPhysics.spinDegrees(partial);
            if (spin != 0f) {
                pose.translate(0, 0.9, 0);
                pose.mulPose(Axis.XP.rotationDegrees(spin));
                pose.translate(0, -0.9, 0);
            }
            int squash = PogoPhysics.squashTicks();
            if (squash > 0) {
                float k = (squash - partial) / 4f;
                float s = (float) Math.sin(Math.max(0, k) * Math.PI);
                pose.scale(1f + 0.18f * s, 1f - 0.28f * s, 1f + 0.18f * s);
            }
        }
    }
}
