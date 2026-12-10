package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import com.efkrdnz.goofypogo.client.PogoPoseHolder;
import com.efkrdnz.goofypogo.client.BallLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Leans, squashes and flips the player model in third person. Since 1.21.9 renderers only see a render
 * state, so the pose is worked out during extraction and stored on the state.
 */
@Mixin(AvatarRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("RETURN"))
    private void goofypogo$capturePose(Avatar avatar, AvatarRenderState state, float partial, CallbackInfo ci) {
        ((PogoPoseHolder) state).goofypogo$setPose(avatar instanceof Player player ? PogoClient.modelPose(player, partial) : null);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("HEAD"))
    private void goofypogo$tiltModel(AvatarRenderState state, PoseStack pose, float bodyRot, float scale, CallbackInfo ci) {
        PogoClient.applyModelPose(pose, ((PogoPoseHolder) state).goofypogo$getPose());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "<init>", at = @At("RETURN"))
    private void goofypogo$addBallLayer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        ((LivingEntityRendererAccessor) this).goofypogo$addLayer(new BallLayer((AvatarRenderer) (Object) this));
    }
}
