package com.efkrdnz.goofypogo.fabric;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoTier;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;

public class GoofyPogoFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        GoofyPogo.init();
        for (PogoTier tier : PogoTier.values()) Registry.register(BuiltInRegistries.ITEM, Compat.pogoKey(tier), GoofyPogo.createItem(tier));
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Compat.id("ball_glow"), GoofyPogo.ballGlowSerializer());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            for (PogoTier tier : PogoTier.values()) entries.accept(GoofyPogo.pogoStick(tier));
        });
    }
}
