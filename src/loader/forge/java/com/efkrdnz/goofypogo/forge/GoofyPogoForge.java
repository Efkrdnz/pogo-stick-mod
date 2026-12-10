package com.efkrdnz.goofypogo.forge;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoTier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(GoofyPogo.MOD_ID)
public class GoofyPogoForge {
    public GoofyPogoForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        GoofyPogo.init();
        modBus.addListener((RegisterEvent event) ->
                event.register(Registries.ITEM, helper -> {
                    for (PogoTier tier : PogoTier.values()) helper.register(Compat.pogoKey(tier).location(), GoofyPogo.createItem(tier));
                }));
        modBus.addListener((RegisterEvent event) ->
                event.register(Registries.RECIPE_SERIALIZER, helper -> helper.register(Compat.id("ball_glow"), GoofyPogo.ballGlowSerializer())));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                for (PogoTier tier : PogoTier.values()) event.accept(GoofyPogo.pogoStick(tier));
            }
        });
        if (FMLEnvironment.dist == Dist.CLIENT) ForgeClient.init();
    }
}
