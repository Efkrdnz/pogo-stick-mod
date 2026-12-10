package com.efkrdnz.goofypogo.fabric;

import com.efkrdnz.goofypogo.client.PogoClient;
import net.fabricmc.api.ClientModInitializer;

public class GoofyPogoFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PogoClient.init();
    }
}
