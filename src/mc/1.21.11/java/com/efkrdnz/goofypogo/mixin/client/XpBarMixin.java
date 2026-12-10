package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.contextualbar.ExperienceBarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While riding, the pogo bar takes the experience bar's place. The level number is hidden in XpLevelMixin. */
@Mixin(ExperienceBarRenderer.class)
public abstract class XpBarMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void goofypogo$hideBack(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (PogoHud.hidesXpBar()) ci.cancel();
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void goofypogo$hideXp(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (PogoHud.hidesXpBar()) ci.cancel();
    }
}
