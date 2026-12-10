package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoHud;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HUD hook for loaders whose Gui.render runs to the end (Fabric, NeoForge). Forge 1.20.1 uses an event. */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void goofypogo$hud(GuiGraphics graphics, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        PogoHud.render(graphics, delta.getGameTimeDeltaPartialTick(false));
    }
}
