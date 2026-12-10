package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Draws the bouncy ball as a smooth sphere under its rider. */
public class BallLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = Compat.id("textures/entity/bouncy_ball.png");

    public BallLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        if (player.isInvisible() || !PogoClient.ridesBall(player)) return;
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        BallMesh.emit(Compat.ballColor(GoofyPogo.heldPogo(player)), (x, y, z, argb, u, v, nx, ny, nz) -> vc.addVertex(pose, x, y, z)
                .setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz));
    }
}
