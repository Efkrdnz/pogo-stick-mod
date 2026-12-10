package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoTier;
import com.efkrdnz.goofypogo.client.PogoClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands on the handlebar and feet on the pegs, or hugging the ball. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void goofypogo$riderPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player) || !GoofyPogo.isOnPogo(player)) return;
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        PogoTier tier = GoofyPogo.heldTier(player);
        PogoClient.poseRider(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, PogoClient.riderCharge(player), tier != null && tier.ball, age);
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }
}
