package com.efkrdnz.goofypogo.mixin;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** On the pogo, WASD leans the stick instead of walking. */
    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 goofypogo$noWalking(Vec3 input) {
        return PogoHooks.isLocalPogoPlayer.test((LivingEntity) (Object) this) ? Vec3.ZERO : input;
    }

    /** Space charges the spring rather than jumping. */
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void goofypogo$noJumping(CallbackInfo ci) {
        if (PogoHooks.isLocalPogoPlayer.test((LivingEntity) (Object) this)) ci.cancel();
    }

    /** The spring takes the hit. */
    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void goofypogo$noFallDamage(CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (self instanceof Player player && PogoConfig.get().noFallDamage && GoofyPogo.isOnPogo(player)) {
            cir.setReturnValue(false);
        }
    }
}
