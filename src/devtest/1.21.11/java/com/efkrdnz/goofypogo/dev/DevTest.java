package com.efkrdnz.goofypogo.dev;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.client.PogoHud;
import com.efkrdnz.goofypogo.client.PogoPhysics;
import com.efkrdnz.goofypogo.PogoHooks;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Automated playtest, only compiled with -Pdevtest and run with -Dgoofypogo.devtest=true.
 * Creates a flat world, hands you the pogo stick, presses keys on a script, logs every tick to
 * run/pogotest.csv and saves screenshots to run/screenshots.
 */
public final class DevTest {
    private static int t = -1;
    private static boolean worldRequested;
    private static PrintWriter log;

    private DevTest() {}

    public static void start() {
        PogoHooks.clientTick = () -> tick(Minecraft.getInstance());
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            if (!worldRequested && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                worldRequested = true;
                mc.options.pauseOnLostFocus = false;
                String name = "pogotest" + System.currentTimeMillis();
                LevelSettings settings = new LevelSettings(name, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                        new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(42L, false, false),
                        registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        new TitleScreen());
            }
            return;
        }
        if (mc.screen != null) mc.setScreen(null);
        t++;
        KeyMapping up = mc.options.keyUp, right = mc.options.keyRight, jump = mc.options.keyJump, sprint = mc.options.keySprint;

        if (t == 40) onServer(mc, (server, sp) -> {
            sp.getInventory().setSelectedSlot(0);
            sp.getInventory().setItem(0, new ItemStack(GoofyPogo.pogoStick()));
            server.overworld().setDayTime(6000);
            sp.setYRot(0);
            sp.setXRot(10);
        });
        if (t < 60) return;
        int s = t - 60;
        if (s == 0) open(mc);

        // Script (ticks after setup)
        KeyMapping left = mc.options.keyLeft;
        boolean compressing = PogoPhysics.isCompressing();
        up.setDown((s >= 80 && s < 86) || (s >= 420 && s < 470) || (s >= 540 && s < 556)); // lean; over-lean bail; into wall
        right.setDown(s >= 130 && s < 148);                          // turn right 90 degrees
        left.setDown(s >= 600 && s < 618);                           // turn back left in third person
        jump.setDown((s >= 170 && s < 200)                           // short charge, manual release
                || (s >= 228 && s < 320)                             // hold past 3 s: auto release
                || (s >= 330 && s < 346 && !compressing));           // let go the instant it squashes: PERFECT
        sprint.setDown(s >= 360 && s < 400);                         // careful Ctrl hops
        if (s == 380) onServer(mc, (server, sp) -> {
            ServerLevel level = server.overworld();
            var pig = EntityType.PIG.spawn(level, BlockPos.containing(sp.getX(), sp.getY(), sp.getZ()).atY(-60), EntitySpawnReason.COMMAND);
            if (pig != null) pig.snapTo(sp.getX(), -60, sp.getZ());
        });
        if (s == 520) onServer(mc, (server, sp) -> {
            ServerLevel level = server.overworld();
            BlockPos base = BlockPos.containing(sp.getX(), -60, sp.getZ()); // a pen around you: any lean hits a wall
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = 0; y < 6; y++)
                if (Math.abs(x) == 4 || Math.abs(z) == 4) level.setBlockAndUpdate(base.offset(x, y, z), Blocks.STONE.defaultBlockState());
        });
        if (s == 250 || s == 590) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (s == 300 || s == 640) mc.options.setCameraType(CameraType.FIRST_PERSON);

        if (s == 30 || s == 140 || s == 190 || s == 265 || s == 285 || s == 440 || s == 458 || s == 466 || s == 560 || s == 610) shot(mc, "s" + s);

        var p = mc.player;
        var v = p.getDeltaMovement();
        String popup = PogoHud.takePopup();
        log.printf(Locale.ROOT, "%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%b,%s,%s%n", s, p.getX(), p.getY(), p.getZ(), v.x, v.y, v.z,
                p.onGround(), PogoPhysics.debugState(), popup == null ? "" : popup);
        if (s == 700) {
            log.close();
            mc.stop();
        }
    }

    private interface ServerTask {
        void run(MinecraftServer server, ServerPlayer player);
    }

    private static void onServer(Minecraft mc, ServerTask task) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null) return;
        server.execute(() -> task.run(server, server.getPlayerList().getPlayers().get(0)));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "pogo_" + name + ".png", mc.getMainRenderTarget(), 1, msg -> {});
    }

    private static void open(Minecraft mc) {
        try {
            Path path = mc.gameDirectory.toPath().resolve("pogotest.csv");
            log = new PrintWriter(Files.newBufferedWriter(path));
            log.println("tick,x,y,z,vx,vy,vz,onGround,state,popup");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
