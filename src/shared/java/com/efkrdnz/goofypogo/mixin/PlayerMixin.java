package com.efkrdnz.goofypogo.mixin;

import com.efkrdnz.goofypogo.server.ServerPogo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Unique
    private final ServerPogo.State goofypogo$state = new ServerPogo.State();

    @Inject(method = "tick", at = @At("TAIL"))
    private void goofypogo$serverTick(CallbackInfo ci) {
        Object self = this;
        if (self instanceof ServerPlayer player) ServerPogo.tick(player, goofypogo$state);
    }
}
