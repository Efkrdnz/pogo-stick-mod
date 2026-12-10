package com.efkrdnz.goofypogo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * All the tuning knobs, stored in config/goofypogo.json. Units are Minecraft's: blocks per tick and radians.
 * Delete the file to get the defaults back.
 */
public final class PogoConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PogoConfig instance = new PogoConfig();
    /** Bump when defaults change in a way old config files should not override. */
    private static final int CURRENT_VERSION = 7;

    /** Config format version. Files from an older version are backed up and replaced with the new defaults. */
    public int configVersion = CURRENT_VERSION;

    // --- Bouncing ---
    /** Upward speed of a plain bounce. A vanilla jump is 0.42. */
    public double baseBounce = 0.62;
    /** Fraction of your landing speed that you get back. 1.0 would be a perfect spring. */
    public double restitution = 0.82;
    /** Launch speed of a fully charged jump (hold Space on the ground for the whole charge time). */
    public double maxChargedBounce = 1.6;
    /** Ticks to reach a full charge; the spring lets go by itself at that point. 60 ticks = 3 seconds. */
    public int chargeTicks = 60;
    /** Bounce speed while holding sprint (Ctrl): the "slow jump" for careful hops. */
    public double dampenedBounce = 0.34;
    /** Multiplier for a PERFECT: land holding Space and release it almost immediately. */
    public double perfectMultiplier = 1.3;
    /** Release Space within this many ticks of landing for a PERFECT. */
    public int perfectWindow = 3;
    /** Hard cap on the bounce speed so you do not leave the atmosphere. Usually. */
    public double maxBounce = 2.4;

    // --- Leaning ---
    /** How fast W/A/S/D tip the stick forward, left, back and right. */
    public double leanAcceleration = 0.1;
    /** Inverted-pendulum wobble: how strongly a tilted stick wants to keep tipping over. */
    public double topple = 0.012;
    /** Angular damping per tick (1.0 = none). */
    public double leanDamping = 0.7;
    /** Self-righting when you let go of every lean key. */
    public double autoBalance = 0.08;
    /** Random "the stick has a mind of its own" kick applied on every bounce. */
    public double veer = 0.018;
    /** The stick cannot tilt further than this. */
    public double maxTilt = 1.0;

    // --- Momentum ---
    /** Share of your horizontal speed kept through a bounce. */
    public double momentumKeep = 0.88;
    /** Share of horizontal speed kept per airborne tick. Vanilla air drag keeps 0.91, which kills all momentum. */
    public double airMomentum = 0.985;
    /** Horizontal steering while airborne. */
    public double airControl = 0.0035;
    /** Horizontal speed cap. */
    public double maxHorizontal = 1.6;
    /** Wall jump: hit a wall while leaning away from it by at least this much (radians) and you kick off it. */
    public double wallJumpLean = 0.08;
    /** Upward speed of a wall jump. High enough to climb between two walls by zigzagging. */
    public double wallJumpUp = 0.95;
    /** Speed away from the wall on a wall jump. */
    public double wallJumpOut = 0.5;

    // --- Goofiness ---
    /** Camera roll follows the stick. Turn off if you get seasick. */
    public boolean cameraTilt = true;
    /** How much of the stick tilt is applied to the camera. */
    public double cameraTiltScale = 0.6;
    /** Upward launch given to mobs you land on. */
    public double stompLaunch = 1.25;
    /** Damage dealt by a stomp. */
    public float stompDamage = 2.0f;
    /** Your fall damage is cancelled while you are on the pogo. */
    public boolean noFallDamage = true;
    /** Show the HUD (lean bubble, charge bar, combo). */
    public boolean hud = true;
    /** The lean bubble and combo right of the hotbar. Left click with a pogo toggles it. */
    public boolean leanOverlay = true;

    public static PogoConfig get() {
        return instance;
    }

    public static void load() {
        Path path = Paths.get("config", GoofyPogo.MOD_ID + ".json");
        try {
            if (Files.exists(path)) {
                try (Reader r = Files.newBufferedReader(path)) {
                    PogoConfig loaded = GSON.fromJson(r, PogoConfig.class);
                    if (loaded != null && loaded.configVersion == CURRENT_VERSION) {
                        instance = loaded;
                    } else {
                        Files.copy(path, path.resolveSibling(path.getFileName() + ".old"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        GoofyPogo.LOG.info("Old pogo config backed up to {}.old; the physics defaults changed", path.getFileName());
                    }
                }
            }
            save();
        } catch (Exception e) {
            GoofyPogo.LOG.warn("Could not read {}, using defaults: {}", path, e.toString());
        }
    }

    public static void save() {
        Path path = Paths.get("config", GoofyPogo.MOD_ID + ".json");
        try {
            Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(path)) {
                GSON.toJson(instance, w);
            }
        } catch (Exception e) {
            GoofyPogo.LOG.warn("Could not write {}: {}", path, e.toString());
        }
    }
}
