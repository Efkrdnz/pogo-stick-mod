package com.efkrdnz.goofypogo.neoforge;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.client.PogoClient;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(GoofyPogo.MOD_ID)
public class GoofyPogoNeoForge {
    public GoofyPogoNeoForge(IEventBus modBus, Dist dist) {
        GoofyPogo.init();
        modBus.addListener(RegisterEvent.class, event ->
                event.register(Registries.ITEM, helper -> helper.register(Compat.pogoKey(), GoofyPogo.createItem())));
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(GoofyPogo.pogoStick());
        });
        if (dist.isClient()) PogoClient.init();
    }
}
