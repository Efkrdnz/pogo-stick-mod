package com.efkrdnz.goofypogo.forge;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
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
                event.register(Registries.ITEM, helper -> helper.register(Compat.pogoKey().location(), GoofyPogo.createItem())));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(GoofyPogo.pogoStick());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) ForgeClient.init();
    }
}
