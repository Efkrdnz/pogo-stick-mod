package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Draws the bouncy ball as a smooth sphere under its rider: in its dye (or rainbow), lit up if it glows. */
public class BallLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE = Compat.id("textures/entity/bouncy_ball.png");

    public BallLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        if (player.isInvisible() || !PogoClient.ridesBall(player)) return;
        ItemStack ball = GoofyPogo.heldPogo(player);
        int lit = Compat.isBallGlowing(ball) ? LightTexture.FULL_BRIGHT : light;
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        BallMesh.emit(PogoClient.ballTint(ball), (x, y, z, argb, u, v, nx, ny, nz) -> vc.addVertex(pose, x, y, z)
                .setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(pose, nx, ny, nz));
    }
}
