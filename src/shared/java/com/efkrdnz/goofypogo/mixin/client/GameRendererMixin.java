package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("RETURN"))
    private void goofypogo$tiltCamera(PoseStack pose, float partial, CallbackInfo ci) {
        PogoClient.tiltCamera(pose, partial);
    }
}
