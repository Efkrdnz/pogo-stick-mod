package com.efkrdnz.goofypogo.mixin.client;

import com.efkrdnz.goofypogo.client.PogoHud;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.contextualbar.ContextualBarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hides the experience level number while riding. Vanilla (Fabric) draws it from renderHotbarAndDecorations;
 * NeoForge draws it from its own HUD layer, which the NeoForge entrypoint cancels instead, so this may find
 * nothing there.
 */
@Mixin(Gui.class)
public abstract class XpLevelMixin {
    @Redirect(method = "renderHotbarAndDecorations", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBarRenderer;renderExperienceLevel(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;I)V"))
    private void goofypogo$hideLevel(GuiGraphics graphics, Font font, int level) {
        if (!PogoHud.hidesXpBar()) ContextualBarRenderer.renderExperienceLevel(graphics, font, level);
    }
}
