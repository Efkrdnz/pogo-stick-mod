package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Client entry point and the camera roll. */
public final class PogoClient {
    private PogoClient() {}

    public static void init() {
        PogoHooks.isLocalPogoPlayer = e -> e == Minecraft.getInstance().player && GoofyPogo.isOnPogo((Player) e);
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
}
