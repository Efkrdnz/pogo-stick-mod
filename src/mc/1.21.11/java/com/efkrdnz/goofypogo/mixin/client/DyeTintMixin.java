package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.client.PogoClient;
import net.minecraft.client.color.item.Dye;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The bouncy ball's icon uses the vanilla dye tint; a ball named jeb_ cycles through the rainbow instead. */
@Mixin(Dye.class)
public abstract class DyeTintMixin {
    @Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
    private void goofypogo$rainbowBall(ItemStack stack, ClientLevel level, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if (GoofyPogo.isJeb(stack) && GoofyPogo.tierOf(stack) != null) cir.setReturnValue(0xFF000000 | PogoClient.ballTint(stack));
    }
}
