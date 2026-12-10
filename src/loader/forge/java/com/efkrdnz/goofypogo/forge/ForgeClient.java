package com.efkrdnz.goofypogo.forge;

import com.efkrdnz.goofypogo.client.PogoClient;
import com.efkrdnz.goofypogo.client.PogoHud;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;

/** Forge 1.20.1 replaces Gui.render with ForgeGui, so the HUD hooks the render event instead of a mixin. */
final class ForgeClient {
    private ForgeClient() {}

    static void init() {
        PogoClient.init();
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> PogoHud.render(event.getGuiGraphics(), event.getPartialTick()));
    }
}
