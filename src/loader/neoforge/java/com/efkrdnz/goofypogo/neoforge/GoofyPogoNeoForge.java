package com.efkrdnz.goofypogo.neoforge;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoTier;
import com.efkrdnz.goofypogo.client.PogoClient;
import com.efkrdnz.goofypogo.client.PogoHud;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(GoofyPogo.MOD_ID)
public class GoofyPogoNeoForge {
    private static final Set<String> XP_LAYERS = Set.of(
            "experience_bar", "experience_level", "contextual_info_bar", "contextual_info_bar_background");

    public GoofyPogoNeoForge(IEventBus modBus, Dist dist) {
        GoofyPogo.init();
        modBus.addListener(RegisterEvent.class, event ->
                event.register(Registries.ITEM, helper -> {
                    for (PogoTier tier : PogoTier.values()) helper.register(Compat.pogoKey(tier), GoofyPogo.createItem(tier));
                }));
        modBus.addListener(RegisterEvent.class, event ->
                event.register(Registries.RECIPE_SERIALIZER, helper -> helper.register(Compat.id("ball_glow"), GoofyPogo.ballGlowSerializer())));
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                for (PogoTier tier : PogoTier.values()) event.accept(GoofyPogo.pogoStick(tier));
            }
        });
        if (dist.isClient()) {
            PogoClient.init();
            // NeoForge draws the HUD in layers: hide the experience ones while the pogo bar replaces them.
            NeoForge.EVENT_BUS.addListener(RenderGuiLayerEvent.Pre.class, event -> {
                if (XP_LAYERS.contains(event.getName().getPath()) && PogoHud.hidesXpBar()) event.setCanceled(true);
            });
        }
    }
}
