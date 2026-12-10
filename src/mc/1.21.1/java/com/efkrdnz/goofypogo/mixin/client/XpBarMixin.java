package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While riding, the pogo bar takes the experience bar's place (bar and level number). */
@Mixin(Gui.class)
public abstract class XpBarMixin {
    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void goofypogo$hideXp(GuiGraphics graphics, int x, CallbackInfo ci) {
        if (PogoHud.hidesXpBar()) ci.cancel();
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void goofypogo$hideLevel(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (PogoHud.hidesXpBar()) ci.cancel();
    }
}
