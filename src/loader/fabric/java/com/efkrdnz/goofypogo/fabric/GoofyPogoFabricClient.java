package com.efkrdnz.goofypogo.fabric;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.client.PogoClient;
import net.fabricmc.api.ClientModInitializer;

public class GoofyPogoFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PogoClient.init();
        if (Boolean.getBoolean("goofypogo.devtest")) {
            try {
                Class.forName("com.efkrdnz.goofypogo.dev.DevTest").getMethod("start").invoke(null);
            } catch (ReflectiveOperationException e) {
                GoofyPogo.LOG.error("Dev test harness not on the classpath (build with -Pdevtest)", e);
            }
        }
    }
}
