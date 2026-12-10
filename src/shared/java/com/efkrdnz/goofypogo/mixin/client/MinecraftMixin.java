package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.PogoHooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void goofypogo$clientTick(CallbackInfo ci) {
        PogoHooks.clientTick.run();
    }
}
