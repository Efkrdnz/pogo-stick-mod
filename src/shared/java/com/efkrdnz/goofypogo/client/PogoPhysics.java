package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

/**
 * The pogo itself. Runs on the client for the local player only, because Minecraft lets the client
 * own its player's movement. The server never has to agree with any of this.
 *
 * <p>Model: the stick is an inverted pendulum. Your lean keys push it, gravity tries to tip it over,
 * and every landing fires you along the stick's axis. Land tilted too far and you bail.
 */
public final class PogoPhysics {
    private static final Random RANDOM = new Random();

    // Stick tilt in world space (radians). The vector points the way the top of the stick leans,
    // which is also the way the next bounce throws you.
    static double tiltX, tiltZ, tiltVX, tiltVZ;
    static double prevTiltX, prevTiltZ;

    // Holding Space on the ground squashes the spring. You stay planted until you let go, or until it is
    // fully charged and lets go by itself.
    static boolean compressing;
    static int compressTicks;
    static double storedImpact;
    static Vec3 storedVel = Vec3.ZERO;

    static boolean active;
    static int airTicks;
    static Vec3 lastVel = Vec3.ZERO;

    static int combo, bestCombo;
    static double launchY, peakHeight, bestHeight;
    static int dizzy;
    static int crashLock;
    static int spinTicks, spinTotal;
    static float spinDir = 1f;
    static int squashTicks;
    static Level lastLevel;

    private PogoPhysics() {}

    public static void tick(LocalPlayer p) {
        prevTiltX = tiltX;
        prevTiltZ = tiltZ;
        if (spinTicks > 0) spinTicks--;
        if (squashTicks > 0) squashTicks--;
        PogoHud.tick();

        if (p.level() != lastLevel) {
            lastLevel = p.level();
            reset();
        }
        if (!GoofyPogo.isOnPogo(p)) {
            if (active) reset();
            return;
        }
        if (!active) {
            active = true;
            lastVel = p.getDeltaMovement();
            launchY = p.getY();
        }

        PogoConfig c = PogoConfig.get();
        Minecraft mc = Minecraft.getInstance();
        Options o = mc.options;
        boolean canControl = mc.screen == null && crashLock == 0;
        boolean ground = p.onGround();

        // ---- input: W/S lean, A/D turn ----
        double fwd = 0, turn = 0;
        if (canControl) {
            if (o.keyUp.isDown()) fwd++;
            if (o.keyDown.isDown()) fwd--;
            if (o.keyLeft.isDown()) turn--;
            if (o.keyRight.isDown()) turn++;
        }
        if (dizzy > 0) {
            dizzy--;
            fwd = -fwd;
            turn = -turn;
        }
        boolean jumpDown = canControl && o.keyJump.isDown();
        boolean dampen = canControl && o.keySprint.isDown();

        if (turn != 0) turn(p, c, turn * c.turnSpeed, ground && !compressing);

        // ---- the wobbly stick ----
        double yaw = Math.toRadians(p.getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);   // facing
        double lx = Math.cos(yaw), lz = Math.sin(yaw);    // left
        double forwardTilt = tiltX * fx + tiltZ * fz;
        double sideTilt = tiltX * lx + tiltZ * lz;
        // Planted on a squashed spring, the stick still wobbles, but slower.
        double topple = compressing ? c.topple * 0.5 : c.topple;
        tiltVX += fx * fwd * c.leanAcceleration + tiltX * topple - lx * sideTilt * c.sideBalance;
        tiltVZ += fz * fwd * c.leanAcceleration + tiltZ * topple - lz * sideTilt * c.sideBalance;
        if (fwd == 0) {
            tiltVX -= fx * forwardTilt * c.autoBalance;
            tiltVZ -= fz * forwardTilt * c.autoBalance;
        }
        tiltVX *= c.leanDamping;
        tiltVZ *= c.leanDamping;
        tiltX += tiltVX;
        tiltZ += tiltVZ;
        double tilt = Math.hypot(tiltX, tiltZ);
        if (tilt > c.maxTilt) {
            tiltX *= c.maxTilt / tilt;
            tiltZ *= c.maxTilt / tilt;
            tiltVX *= 0.5;
            tiltVZ *= 0.5;
        }

        if (crashLock > 0) crashLock--;

        Vec3 vel = p.getDeltaMovement();
        if (compressing) {
            compressTick(p, c, jumpDown, ground);
        } else if (ground) {
            if (crashLock == 0) land(p, c, Math.max(0, -lastVel.y), jumpDown, dampen);
            airTicks = 0;
        } else {
            airTicks++;
            peakHeight = Math.max(peakHeight, p.getY() - launchY);
            if (crashLock == 0) {
                // Undo vanilla's air drag (x0.91 per tick) so momentum carries from bounce to bounce.
                double undrag = c.airMomentum / 0.91;
                vel = new Vec3(vel.x * undrag + fx * fwd * c.airControl, vel.y, vel.z * undrag + fz * fwd * c.airControl);
                vel = ricochet(p, c, vel);
                p.setDeltaMovement(vel);
                if (vel.y < -0.15) stompCheck(p, c, vel);
            }
        }
        lastVel = p.getDeltaMovement();
    }

    /**
     * A/D spin you (and the stick with you). In the air, turning also bends your flight path.
     */
    private static void turn(LocalPlayer p, PogoConfig c, double degrees, boolean onGround) {
        double oldYaw = Math.toRadians(p.getYRot());
        p.setYRot(p.getYRot() + (float) degrees);
        double a = Math.toRadians(degrees);
        // The stick turns with you, so a forward lean stays a forward lean.
        double[] t = rotate(tiltX, tiltZ, a);
        tiltX = t[0];
        tiltZ = t[1];
        t = rotate(tiltVX, tiltVZ, a);
        tiltVX = t[0];
        tiltVZ = t[1];
        if (!onGround && !compressing) {
            Vec3 v = p.getDeltaMovement();
            double[] h = rotate(v.x, v.z, a * c.airSteer);
            p.setDeltaMovement(h[0], v.y, h[1]);
        }
    }

    /** Rotates a horizontal vector the same way a change of yaw rotates the view. */
    private static double[] rotate(double x, double z, double radians) {
        double cos = Math.cos(radians), sin = Math.sin(radians);
        return new double[] {x * cos - z * sin, x * sin + z * cos};
    }

    /** Touchdown: crash if leaning too far, squash the spring if Space is held, otherwise bounce. */
    private static void land(LocalPlayer p, PogoConfig c, double impact, boolean jumpDown, boolean dampen) {
        double tilt = Math.hypot(tiltX, tiltZ);
        if (tilt > c.crashAngle) {
            bail(p, c, tilt);
            return;
        }
        if (jumpDown && !dampen) {
            compressing = true;
            compressTicks = 0;
            storedImpact = impact;
            storedVel = new Vec3(lastVel.x, 0, lastVel.z);
            // A small downward push keeps the next move touching the ground; zero would read as airborne.
            p.setDeltaMovement(0, -0.08, 0);
            play(p, PogoSounds.CREAK, 0.7f, 0.7f);
            return;
        }
        double power = dampen ? c.dampenedBounce : Math.max(c.baseBounce, impact * c.restitution);
        launch(p, c, power, dampen ? 0.45 : c.momentumKeep, lastVel, false, true);
    }

    /** Holding the squash. Released by letting go of Space, by a full charge, or by losing the ground. */
    private static void compressTick(LocalPlayer p, PogoConfig c, boolean jumpDown, boolean ground) {
        compressTicks++;
        p.setDeltaMovement(0, Math.min(-0.08, p.getDeltaMovement().y), 0);
        double tilt = Math.hypot(tiltX, tiltZ);
        if (tilt > c.crashAngle) {
            compressing = false;
            bail(p, c, tilt);
            return;
        }
        float frac = chargeFraction();
        if (compressTicks % 10 == 0 && frac < 1f) play(p, PogoSounds.CREAK, 0.5f + frac * 0.4f, 0.7f + frac * 0.9f);
        if (jumpDown && compressTicks < c.chargeTicks && ground) return;

        compressing = false;
        boolean perfect = compressTicks <= c.perfectWindow && storedImpact > 0.25 && ground;
        double power = c.baseBounce + (c.maxChargedBounce - c.baseBounce) * frac;
        if (perfect) power = Math.max(power, Math.max(c.baseBounce, storedImpact * c.restitution)) * c.perfectMultiplier;
        boolean full = compressTicks >= c.chargeTicks;
        launch(p, c, power, c.momentumKeep, storedVel, perfect, true);
        if (full) PogoHud.popup(pick("MAXIMUM BOING", "SPRING GO BRRR", "LIFTOFF", "YEET"), 0xFFFF55FF);
        compressTicks = 0;
    }

    /** Fires you along the stick's axis. */
    private static void launch(LocalPlayer p, PogoConfig c, double power, double keep, Vec3 momentum, boolean perfect, boolean useSurface) {
        double tilt = Math.hypot(tiltX, tiltZ);
        BlockState below = p.level().getBlockState(BlockPos.containing(p.getX(), p.getY() - 0.25, p.getZ()));
        double surface = 1.0;
        String surfaceQuip = null;
        if (useSurface) {
            if (below.is(Blocks.SLIME_BLOCK)) { surface = 1.4; surfaceQuip = "SLIME TIME"; }
            else if (below.is(BlockTags.BEDS)) { surface = 1.55; surfaceQuip = "MOM SAID NO JUMPING ON THE BED"; }
            else if (below.is(Blocks.HONEY_BLOCK)) { surface = 0.45; surfaceQuip = "sticky..."; }
            else if (below.is(Blocks.HAY_BLOCK) || below.is(BlockTags.WOOL)) surface = 0.85;
        }
        power = Math.min(power * surface, c.maxBounce);

        double ax = 0, ay = 1, az = 0;
        if (tilt > 1e-4) {
            double s = Math.sin(tilt);
            ax = tiltX / tilt * s;
            az = tiltZ / tilt * s;
            ay = Math.cos(tilt);
        }
        double vx = ax * power + momentum.x * keep;
        double vz = az * power + momentum.z * keep;
        double h = Math.hypot(vx, vz);
        if (h > c.maxHorizontal) {
            vx *= c.maxHorizontal / h;
            vz *= c.maxHorizontal / h;
        }
        p.setDeltaMovement(vx, ay * power, vz);
        // Leave the ground now, or next tick's move gets ground friction and eats half the momentum.
        p.setOnGround(false);

        // The stick has opinions.
        tiltVX += (RANDOM.nextDouble() - 0.5) * 2 * c.veer;
        tiltVZ += (RANDOM.nextDouble() - 0.5) * 2 * c.veer;

        // Record the hop that just ended, then start a new one.
        bestHeight = Math.max(bestHeight, peakHeight);
        peakHeight = 0;
        launchY = p.getY();
        combo++;
        bestCombo = Math.max(bestCombo, combo);
        squashTicks = 4;

        boolean big = power > 1.1;
        float pitch = (float) Mth.clamp(1.45 - power * 0.45 + RANDOM.nextDouble() * 0.15, 0.5, 2.0);
        play(p, big ? PogoSounds.BOING_BIG : PogoSounds.BOING, 0.9f, pitch);
        puff(p, ParticleTypes.POOF, big ? 14 : 5, 0.15);
        if (perfect) {
            play(p, PogoSounds.PERFECT, 0.8f, 1.0f + Math.min(combo, 20) * 0.03f);
            puff(p, ParticleTypes.TOTEM_OF_UNDYING, 18, 0.35);
            PogoHud.popup(RANDOM.nextInt(6) == 0 ? "PERFECTION ACHIEVED (briefly)" : "PERFECT!", 0xFFFFD700);
        } else if (surfaceQuip != null) {
            PogoHud.popup(surfaceQuip, 0xFF7CFC00);
        } else if (big && RANDOM.nextInt(3) == 0) {
            PogoHud.popup(pick("BOING!", "SPROING!", "YAHOO!", "TO THE MOON", "AIRTIME!", "WHEEEE"), 0xFF66CCFF);
        }
        if (combo > 0 && combo % 25 == 0) {
            PogoHud.popup(combo + " BOINGS! UNSTOPPABLE!", 0xFFFF55FF);
            play(p, PogoSounds.WHEEE, 0.9f, 1.2f);
        }
    }

    private static void bail(LocalPlayer p, PogoConfig c, double tilt) {
        double dx = tiltX / tilt, dz = tiltZ / tilt;
        double side = (RANDOM.nextDouble() - 0.5) * 0.6;
        p.setDeltaMovement(
                dx * c.bailLaunch + dz * side,
                0.55 + RANDOM.nextDouble() * 0.25,
                dz * c.bailLaunch - dx * side);

        if (combo > 2) {
            p.displayClientMessage(Component.literal("§cBAILED§r after §e" + combo + "§r boings. Best: §a" + bestCombo), true);
        }
        PogoHud.popup(pick("BONK!", "OOF", "YEOWCH", "SKILL ISSUE", "FACEPLANT", "THE GROUND WON", "ow my everything",
                "that was on purpose", "gravity: 1, you: 0"), 0xFFFF4444);
        play(p, PogoSounds.BONK, 1.0f, 0.9f + RANDOM.nextFloat() * 0.3f);
        play(p, PogoSounds.WHEEE, 0.8f, 0.7f + RANDOM.nextFloat() * 0.2f);
        Level level = p.level();
        for (int i = 0; i < 12; i++) {
            double a = i / 12.0 * Math.PI * 2;
            level.addParticle(ParticleTypes.CRIT, p.getX() + Math.cos(a) * 0.6, p.getEyeY() + 0.3, p.getZ() + Math.sin(a) * 0.6, 0, 0.05, 0);
        }
        puff(p, ParticleTypes.POOF, 20, 0.3);

        combo = 0;
        compressing = false;
        compressTicks = 0;
        tiltX = tiltZ = tiltVX = tiltVZ = 0;
        dizzy = c.dizzyTicks;
        crashLock = 16;
        spinTicks = spinTotal = 22;
        spinDir = RANDOM.nextBoolean() ? 1f : -1f;
        peakHeight = 0;
    }

    /** Bonk into a wall while airborne and you bounce off it like a rubber ball. */
    private static Vec3 ricochet(LocalPlayer p, PogoConfig c, Vec3 vel) {
        if (!p.horizontalCollision) return vel;
        double vx = vel.x, vz = vel.z;
        boolean hit = false;
        if (Math.abs(lastVel.x) > 0.12 && Math.abs(vel.x) < 1e-3) {
            vx = -lastVel.x * c.wallBounce;
            tiltX = -tiltX * 0.6;
            tiltVX = -tiltVX * 0.5;
            hit = true;
        }
        if (Math.abs(lastVel.z) > 0.12 && Math.abs(vel.z) < 1e-3) {
            vz = -lastVel.z * c.wallBounce;
            tiltZ = -tiltZ * 0.6;
            tiltVZ = -tiltVZ * 0.5;
            hit = true;
        }
        if (!hit) return vel;
        play(p, PogoSounds.RICOCHET, 0.9f, 0.9f + RANDOM.nextFloat() * 0.4f);
        puff(p, ParticleTypes.CRIT, 8, 0.3);
        if (RANDOM.nextInt(2) == 0) PogoHud.popup(pick("RICOCHET!", "WALL BOING", "PINBALL MODE", "bonk (wall)"), 0xFFFFAA00);
        return new Vec3(vx, Math.max(vel.y, 0.0) + 0.18, vz);
    }

    /** Landing on a mob counts as a bounce. The server launches the poor mob. */
    private static void stompCheck(LocalPlayer p, PogoConfig c, Vec3 vel) {
        AABB bb = p.getBoundingBox();
        AABB feet = new AABB(bb.minX, bb.minY + vel.y - 0.2, bb.minZ, bb.maxX, bb.minY + 0.3, bb.maxZ);
        List<Entity> hits = p.level().getEntities(p, feet,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.getBoundingBox().maxY <= bb.minY + 0.6);
        if (hits.isEmpty()) return;
        launch(p, c, Math.max(c.baseBounce * 1.35, -vel.y * c.restitution), c.momentumKeep, vel, false, false);
        play(p, PogoSounds.SQUEAK, 1.0f, 0.8f + RANDOM.nextFloat() * 0.5f);
        PogoHud.popup(pick("STOMP!", "GOOMBA'D", "sorry!!", "SQUISH", "boing on a " + hits.get(0).getType().getDescription().getString()), 0xFFFF8800);
    }

    // ---------------------------------------------------------------- helpers

    private static void play(LocalPlayer p, SoundEvent sound, float volume, float pitch) {
        p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    private static void puff(LocalPlayer p, ParticleOptions type, int count, double spread) {
        for (int i = 0; i < count; i++) {
            p.level().addParticle(type,
                    p.getX() + (RANDOM.nextDouble() - 0.5) * spread * 4, p.getY() + 0.1, p.getZ() + (RANDOM.nextDouble() - 0.5) * spread * 4,
                    (RANDOM.nextDouble() - 0.5) * spread, RANDOM.nextDouble() * spread * 0.5, (RANDOM.nextDouble() - 0.5) * spread);
        }
    }

    private static String pick(String... options) {
        return options[RANDOM.nextInt(options.length)];
    }

    public static void reset() {
        active = false;
        tiltX = tiltZ = tiltVX = tiltVZ = prevTiltX = prevTiltZ = 0;
        compressing = false;
        compressTicks = 0;
        combo = 0;
        airTicks = 0;
        dizzy = 0;
        crashLock = 0;
        peakHeight = 0;
        lastVel = Vec3.ZERO;
    }

    // ---------------------------------------------------------------- read by HUD and camera

    public static boolean isActive() {
        return active;
    }

    /** Tilt in the view frame: x = to the right, y = forward. Interpolated. */
    public static double[] viewTilt(float partial, float yawDegrees) {
        double tx = Mth.lerp(partial, prevTiltX, tiltX);
        double tz = Mth.lerp(partial, prevTiltZ, tiltZ);
        double yaw = Math.toRadians(yawDegrees);
        double forward = tx * -Math.sin(yaw) + tz * Math.cos(yaw);
        double left = tx * Math.cos(yaw) + tz * Math.sin(yaw);
        return new double[] {-left, forward};
    }

    /** World-space tilt (x, z), interpolated. */
    public static double[] worldTilt(float partial) {
        return new double[] {Mth.lerp(partial, prevTiltX, tiltX), Mth.lerp(partial, prevTiltZ, tiltZ)};
    }

    public static float spinDegrees(float partial) {
        if (spinTicks <= 0 || spinTotal == 0) return 0f;
        float t = 1f - (spinTicks - partial) / spinTotal;
        float eased = 1f - (1f - t) * (1f - t);
        return spinDir * 360f * eased;
    }

    /** How squashed the spring is, 0 to 1. */
    public static float chargeFraction() {
        return compressing ? Math.min(1f, compressTicks / (float) Math.max(1, PogoConfig.get().chargeTicks)) : 0f;
    }

    public static boolean isCompressing() {
        return compressing;
    }

    public static int combo() { return combo; }
    public static int bestCombo() { return bestCombo; }
    public static double peakHeight() { return peakHeight; }
    public static double bestHeight() { return bestHeight; }
    public static boolean dizzy() { return dizzy > 0; }
    public static int squashTicks() { return squashTicks; }

    /** One line of state for logging and debugging. */
    public static String debugState() {
        return String.format(java.util.Locale.ROOT, "tilt=%.3f;%.3f charge=%d combo=%d air=%d dizzy=%d lock=%d",
                tiltX, tiltZ, compressing ? compressTicks : -1, combo, airTicks, dizzy, crashLock);
    }
}
