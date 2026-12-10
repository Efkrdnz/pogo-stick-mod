package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoClient;
import com.efkrdnz.goofypogo.client.PogoPoseHolder;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands on the handlebar and feet on the pegs, or hugging the ball. Sleeves and pants are child parts here, so they follow. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
    private void goofypogo$riderPose(AvatarRenderState state, CallbackInfo ci) {
        float[] pose = ((PogoPoseHolder) state).goofypogo$getPose();
        if (pose == null) return;
        PlayerModel model = (PlayerModel) (Object) this;
        PogoClient.poseRider(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, pose[3], pose[4] > 0f, state.ageInTicks);
    }
}
