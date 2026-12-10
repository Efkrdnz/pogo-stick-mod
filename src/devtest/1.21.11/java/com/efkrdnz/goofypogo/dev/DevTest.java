package com.efkrdnz.goofypogo.dev;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoTier;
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
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Items;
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
    private static final java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> clicked = new java.util.HashMap<>();
    private static boolean overlayBefore;

    private static final boolean POSE = Boolean.getBoolean("goofypogo.posetest");

    private DevTest() {}

    /** Short run that only screenshots the rider pose and the item from every angle. */
    private static void pose(Minecraft mc, int t) {
        PogoPhysics.debugFreeze = true;
        if (t == 46 || t == 96) {
            pose46(mc, t);
            return;
        }
        int s = t > 46 ? t - 48 : t;              // second pass (the ball) repeats the same steps
        String sfx = t > 46 ? "_ball" : "";
        if (s == 4) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        if (s == 10) shot(mc, "pose_front" + sfx);
        if (s == 12) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (s == 18) shot(mc, "pose_back" + sfx);
        // Side view: the local player is never drawn from another entity's camera, so instead the
        // head (and camera) turns 90 degrees while the body is held still.
        if (s >= 20 && s < 28) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            var p = mc.player;
            p.setYRot(90f);
            p.yRotO = 90f;
            p.setYHeadRot(90f);
            p.yHeadRotO = 90f;
            p.setYBodyRot(0f);
            p.yBodyRotO = 0f;
        }
        if (s == 26) shot(mc, "pose_side" + sfx);
        if (s == 28) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setYRot(0f);
        }
        if (s == 34) shot(mc, "pose_firstperson" + sfx);
        if (s == 36) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        if (s == 42) shot(mc, "pose_inventory" + sfx);
    }

    private static void pose46(Minecraft mc, int s) {
        if (s == 46) {
            // Then the same shots riding the bouncy ball.
            onServer(mc, (server, sp) -> {
                sp.getInventory().setItem(0, new ItemStack(GoofyPogo.pogoStick(PogoTier.BOUNCY_BALL)));
                sp.getInventory().setItem(4, dyedBall());
            });
            mc.setScreen(null);
        }
        if (s == 96) {
            log.close();
            mc.stop();
        }
    }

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
        if (mc.screen != null && !(POSE && t >= 60 + 30)) mc.setScreen(null);
        t++;
        KeyMapping up = mc.options.keyUp, right = mc.options.keyRight, jump = mc.options.keyJump, sprint = mc.options.keySprint;

        if (t == 40) onServer(mc, (server, sp) -> {
            sp.getInventory().setSelectedSlot(0);
            sp.getInventory().setItem(0, new ItemStack(GoofyPogo.pogoStick()));
            sp.getInventory().setItem(1, new ItemStack(GoofyPogo.pogoStick(PogoTier.COPPER)));
            sp.getInventory().setItem(2, new ItemStack(GoofyPogo.pogoStick(PogoTier.GOLD)));
            sp.getInventory().setItem(3, new ItemStack(GoofyPogo.pogoStick(PogoTier.DIAMOND)));
            sp.getInventory().setItem(4, new ItemStack(GoofyPogo.pogoStick(PogoTier.BOUNCY_BALL)));
            sp.giveExperienceLevels(7); // the pogo bar must hide the green level number too
            server.overworld().setDayTime(6000);
            sp.setYRot(0);
            sp.setXRot(10);
        });
        if (t < 60) return;
        int s = t - 60;
        if (s == 0) open(mc);
        if (POSE) {
            pose(mc, s);
            return;
        }

        // Script (ticks after setup)
        KeyMapping left = mc.options.keyLeft;
        boolean compressing = PogoPhysics.isCompressing();
        up.setDown((s >= 80 && s < 84) || (s >= 420 && s < 470) || (s >= 540 && s < 546)); // W; long lean (tops out, no fall); into wall
        mc.options.keyDown.setDown(s >= 100 && s < 104);             // S
        // Zigzag bot in the corridor: always lean away from the wall you're flying at (A leans +x, D leans -x).
        boolean zig = s >= 626 && s < 760;
        double vxNow = mc.player.getDeltaMovement().x;
        right.setDown((s >= 130 && s < 134) || (zig && vxNow > 0.01));     // D
        left.setDown((s >= 150 && s < 154) || (s >= 600 && s < 604) || (zig && vxNow < -0.01)); // A
        jump.setDown((s >= 170 && s < 200)                           // short charge, manual release
                || (s >= 228 && s < 320)                             // hold past 3 s: auto release
                || (s >= 330 && s < 346 && !compressing)
                || (s >= 775 && s < 850)                             // golden stick: full charge comes sooner
                || (s >= 960 && s < 1040));                          // bouncy ball: a full charge adds little           // let go the instant it squashes: PERFECT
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
        if (s == 620) onServer(mc, (server, sp) -> {
            ServerLevel level = server.overworld();
            BlockPos base = BlockPos.containing(sp.getX(), -60, sp.getZ()); // a tall corridor, 3 wide along x
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y < 30; y++) {
                boolean wall = Math.abs(x) == 2;
                if (wall || y < 6) level.setBlockAndUpdate(base.offset(x, y, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            sp.teleportTo(base.getX() + 0.5, -60, base.getZ() + 0.5);
        });
        if (s == 765) onServer(mc, (server, sp) -> sp.getInventory().setItem(0, new ItemStack(GoofyPogo.pogoStick(PogoTier.GOLD))));
        // Left click with a pogo: toggles the lean overlay and never breaks the block you look at.
        if (s >= 866 && s < 902) mc.player.setXRot(80f);
        if (s == 870) {
            overlayBefore = PogoConfig.get().leanOverlay;
            KeyMapping.click(mc.options.keyAttack.getDefaultKey());
        }
        mc.options.keyAttack.setDown(s >= 872 && s < 900);
        if (s >= 872 && s < 900 && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            clicked.putIfAbsent(hit.getBlockPos(), mc.level.getBlockState(hit.getBlockPos()));
        }
        if (s == 902) {
            boolean kept = clicked.entrySet().stream().allMatch(e -> mc.level.getBlockState(e.getKey()) == e.getValue());
            System.out.println("POGOTEST leftclick overlayToggled=" + (PogoConfig.get().leanOverlay != overlayBefore)
                    + " blocksTargeted=" + clicked.size() + " allKept=" + kept);
            KeyMapping.click(mc.options.keyAttack.getDefaultKey()); // toggle it back on
        }
        if (s == 906) mc.player.setXRot(10f);
        if (s == 910) onServer(mc, (server, sp) -> sp.getInventory().setItem(0, partyBall(server)));
        if (s == 930) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (s == 945 || s == 965 || s == 985) System.out.println("POGOTEST jeb tint s=" + s + " rgb="
                + String.format("%06X", com.efkrdnz.goofypogo.client.PogoClient.ballTint(GoofyPogo.heldPogo(mc.player))));
        if (s == 860) onServer(mc, (server, sp) -> sp.getInventory().setItem(0, new ItemStack(GoofyPogo.pogoStick(PogoTier.DIAMOND))));
        if (s == 625) mc.player.setDeltaMovement(0.35, 0.6, 0); // shove toward the +x wall
        if (s == 250 || s == 590) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (s == 300 || s == 750) mc.options.setCameraType(CameraType.FIRST_PERSON);

        if (s == 30 || s == 86 || s == 106 || s == 136 || s == 156 || s == 190 || s == 265 || s == 285 || s == 440 || s == 458 || s == 466 || s == 560 || s == 607 || s == 680 || s == 740 || s == 885 || s == 940 || s == 1000) shot(mc, "s" + s);

        var p = mc.player;
        var v = p.getDeltaMovement();
        String popup = PogoHud.takePopup();
        log.printf(Locale.ROOT, "%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%b,%s,%s%n", s, p.getX(), p.getY(), p.getZ(), v.x, v.y, v.z,
                p.onGround(), PogoPhysics.debugState() + viewTilt(p.getYRot()), popup == null ? "" : popup);
        if (s == 1080) {
            log.close();
            mc.stop();
        }
    }

    private static String viewTilt(float yaw) {
        double[] t = PogoPhysics.viewTilt(1f, yaw);
        return String.format(Locale.ROOT, " right=%.2f fwd=%.2f", t[0], t[1]);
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

    /** A bouncy ball dyed blue through the same code the dye recipe uses. */
    private static ItemStack dyedBall() {
        ItemStack stack = DyedItemColor.applyDyes(new ItemStack(GoofyPogo.pogoStick(PogoTier.BOUNCY_BALL)), java.util.List.of((DyeItem) Items.BLUE_DYE));
        System.out.println("POGOTEST dye ball empty=" + stack.isEmpty()
                + " color=" + String.format("%06X", com.efkrdnz.goofypogo.Compat.ballColor(stack))
                + " undyed=" + String.format("%06X", com.efkrdnz.goofypogo.Compat.ballColor(new ItemStack(GoofyPogo.pogoStick(PogoTier.BOUNCY_BALL)))));
        return stack;
    }
    private static ItemStack craft(net.minecraft.server.MinecraftServer server, ItemStack a, ItemStack b) {
        net.minecraft.world.item.crafting.CraftingInput grid = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(a.copy(), b.copy()));
        return server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, server.overworld())
                .map(r -> r.value().assemble(grid, server.registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** The blue ball, made to glow through the real crafting recipe, named jeb_; also checks paper undoes the glow. */
    private static ItemStack partyBall(net.minecraft.server.MinecraftServer server) {
        ItemStack blue = dyedBall();
        ItemStack glowing = craft(server, blue, new ItemStack(Items.GLOW_INK_SAC));
        ItemStack plain = craft(server, glowing, new ItemStack(Items.PAPER));
        ItemStack twice = craft(server, glowing, new ItemStack(Items.GLOW_INK_SAC));
        System.out.println("POGOTEST glow crafted=" + !glowing.isEmpty()
                + " glowing=" + com.efkrdnz.goofypogo.Compat.isBallGlowing(glowing)
                + " keptDye=" + (com.efkrdnz.goofypogo.Compat.ballColor(glowing) == com.efkrdnz.goofypogo.Compat.ballColor(blue))
                + " paperUndoes=" + (!plain.isEmpty() && !com.efkrdnz.goofypogo.Compat.isBallGlowing(plain))
                + " noDoubleGlow=" + twice.isEmpty());
        ItemStack stack = glowing.isEmpty() ? blue : glowing;
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("jeb_"));
        System.out.println("POGOTEST jeb=" + GoofyPogo.isJeb(stack));
        return stack;
    }
}
