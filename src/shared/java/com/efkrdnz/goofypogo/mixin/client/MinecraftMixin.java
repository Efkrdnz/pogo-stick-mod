package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoHooks;
import com.efkrdnz.goofypogo.client.PogoHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    public LocalPlayer player;

    @Inject(method = "tick", at = @At("RETURN"))
    private void goofypogo$clientTick(CallbackInfo ci) {
        PogoHooks.clientTick.run();
    }

    /** Left click with a pogo in hand toggles the lean overlay instead of attacking or mining. */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void goofypogo$leftClick(CallbackInfoReturnable<Boolean> cir) {
        if (holdingPogo()) {
            PogoHud.toggleLeanOverlay();
            cir.setReturnValue(false);
        }
    }

    /** Holding left click with a pogo never breaks blocks. */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void goofypogo$holdLeft(boolean down, CallbackInfo ci) {
        if (holdingPogo()) ci.cancel();
    }

    private boolean holdingPogo() {
        return player != null && GoofyPogo.heldTier(player) != null;
    }
}
