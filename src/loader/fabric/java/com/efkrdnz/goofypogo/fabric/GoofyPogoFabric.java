package com.efkrdnz.goofypogo.fabric;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;

public class GoofyPogoFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        GoofyPogo.init();
        Registry.register(BuiltInRegistries.ITEM, Compat.pogoKey(), GoofyPogo.createItem());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(GoofyPogo.pogoStick()));
    }
}
