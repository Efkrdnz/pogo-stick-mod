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
    private static final int CURRENT_VERSION = 2;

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
    /** How fast A and D turn you, in degrees per tick. */
    public double turnSpeed = 5.0;
    /** Share of an airborne turn that also turns your flight direction. */
    public double airSteer = 0.7;
    /** Self-centering of sideways wobble (you cannot lean sideways, only turn). */
    public double sideBalance = 0.03;
    /** How fast W and S tip the stick forward and back. */
    public double leanAcceleration = 0.0065;
    /** Inverted-pendulum wobble: how strongly a tilted stick wants to keep tipping over. */
    public double topple = 0.010;
    /** Angular damping per tick (1.0 = none). */
    public double leanDamping = 0.86;
    /** Forward/back self-righting when you let go of W and S. */
    public double autoBalance = 0.018;
    /** Random "the stick has a mind of its own" kick applied on every bounce. */
    public double veer = 0.018;
    /** Landing tilted further than this (radians, about 57 degrees) and you bail. */
    public double crashAngle = 1.0;
    /** The stick cannot tilt further than this. */
    public double maxTilt = 1.35;

    // --- Momentum ---
    /** Share of your horizontal speed kept through a bounce. */
    public double momentumKeep = 0.88;
    /** Share of horizontal speed kept per airborne tick. Vanilla air drag keeps 0.91, which kills all momentum. */
    public double airMomentum = 0.985;
    /** Horizontal steering while airborne. */
    public double airControl = 0.0035;
    /** Horizontal speed cap. */
    public double maxHorizontal = 1.6;
    /** Speed kept when you ricochet off a wall. */
    public double wallBounce = 0.75;

    // --- Goofiness ---
    /** Ticks your controls stay mirrored after a bail. */
    public int dizzyTicks = 50;
    /** How hard you get yeeted when you bail. */
    public double bailLaunch = 0.9;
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
            Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(path)) {
                GSON.toJson(instance, w);
            }
        } catch (Exception e) {
            GoofyPogo.LOG.warn("Could not read {}, using defaults: {}", path, e.toString());
        }
    }
}
