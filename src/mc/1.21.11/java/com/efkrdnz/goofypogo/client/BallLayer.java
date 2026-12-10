package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.Compat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws the bouncy ball as a smooth sphere under its rider. */
public class BallLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier TEXTURE = Compat.id("textures/entity/bouncy_ball.png");

    public BallLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        float[] p = ((PogoPoseHolder) state).goofypogo$getPose();
        if (state.isInvisible || p == null || p[4] <= 0) return;
        int lit = p[6] > 0 ? LightTexture.FULL_BRIGHT : light;
        collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(TEXTURE), (pose, vc) ->
                BallMesh.emit((int) p[5], (x, y, z, argb, u, v, nx, ny, nz) -> vc.addVertex(pose, x, y, z)
                        .setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, 255).setUv(u, v)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(pose, nx, ny, nz)));
    }
}
