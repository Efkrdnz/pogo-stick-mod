package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.efkrdnz.goofypogo.client.BallLayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leans, squashes and flips the player model in third person. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "setupRotations", at = @At("HEAD"))
    private void goofypogo$tiltModel(AbstractClientPlayer player, PoseStack pose, float bob, float bodyYaw, float partial, float scale, CallbackInfo ci) {
        PogoClient.tiltModel(player, pose, partial);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void goofypogo$addBallLayer(EntityRendererProvider.Context context, boolean slim, CallbackInfo ci) {
        ((LivingEntityRendererAccessor) this).goofypogo$addLayer(new BallLayer((PlayerRenderer) (Object) this));
    }
}
