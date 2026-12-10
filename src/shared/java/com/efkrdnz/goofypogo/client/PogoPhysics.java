package com.efkrdnz.goofypogo.client;

import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoSounds;
import com.efkrdnz.goofypogo.PogoTier;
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
 * and every landing fires you along the stick's axis. You can't fall over: the lean just stops at maxTilt.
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
    static int wallCooldown;
    static double lastPower;
    // The stick in hand this tick. Its material scales jump power and charge speed.
    static PogoTier tier = PogoTier.IRON;
    // The last wall you bumped (normal pointing away from it) and how many ticks you can still kick off it.
    static double wallNX, wallNZ;
    static int wallGrace;
    static int compressTicks;
    static double storedImpact;
    static Vec3 storedVel = Vec3.ZERO;

    static boolean active;
    static int airTicks;
    static Vec3 lastVel = Vec3.ZERO;

    static int combo, bestCombo;
    static double launchY, peakHeight, bestHeight;
    static int squashTicks;
    static Level lastLevel;

    /** Dev only: hold the rider still (no bouncing, no wobble) so poses can be screenshotted. */
    public static boolean debugFreeze;

    private PogoPhysics() {}

    public static void tick(LocalPlayer p) {
        prevTiltX = tiltX;
        prevTiltZ = tiltZ;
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
        tier = GoofyPogo.heldTier(p);
        if (!active) {
            active = true;
            lastVel = p.getDeltaMovement();
            launchY = p.getY();
        }

        if (debugFreeze) {
            tiltX = tiltZ = tiltVX = tiltVZ = 0;
            return;
        }
        PogoConfig c = PogoConfig.get();
        Minecraft mc = Minecraft.getInstance();
        Options o = mc.options;
        boolean canControl = mc.screen == null;
        boolean ground = p.onGround();

        // ---- input: W forward, S back, A left, D right (relative to where you look) ----
        double fwd = 0, side = 0;
        if (canControl) {
            if (o.keyUp.isDown()) fwd++;
            if (o.keyDown.isDown()) fwd--;
            if (o.keyLeft.isDown()) side++;
            if (o.keyRight.isDown()) side--;
        }
        boolean jumpDown = canControl && o.keyJump.isDown();
        boolean dampen = canControl && o.keySprint.isDown();

        double yaw = Math.toRadians(p.getYRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);   // forward
        double lx = Math.cos(yaw), lz = Math.sin(yaw);    // left
        double ix = fwd * fx + side * lx;
        double iz = fwd * fz + side * lz;
        double inputLen = Math.hypot(ix, iz);
        if (inputLen > 1) {
            ix /= inputLen;
            iz /= inputLen;
        }

        // ---- the wobbly stick ----
        // Planted on a squashed spring, the stick still wobbles, but slower.
        double topple = compressing ? c.topple * 0.5 : c.topple;
        // Pushing against the way the stick is leaning swings it back twice as hard, so you can flip fast.
        double accel = c.leanAcceleration * (ix * tiltX + iz * tiltZ < 0 ? 2.0 : 1.0);
        tiltVX += ix * accel + tiltX * topple;
        tiltVZ += iz * accel + tiltZ * topple;
        if (inputLen < 0.01) {
            tiltVX -= tiltX * c.autoBalance;
            tiltVZ -= tiltZ * c.autoBalance;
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

        if (wallCooldown > 0) wallCooldown--;

        // Bend away from a wall as you hit it to kick off it, in the air or on the landing tick.
        boolean kicked = !compressing && wallJump(p, c);

        Vec3 vel = p.getDeltaMovement();
        if (kicked) {
            airTicks = 0;
        } else if (compressing) {
            compressTick(p, c, jumpDown, ground);
        } else if (ground) {
            land(p, c, Math.max(0, -lastVel.y), jumpDown, dampen);
            airTicks = 0;
        } else {
            airTicks++;
            peakHeight = Math.max(peakHeight, p.getY() - launchY);
            // Undo vanilla's air drag (x0.91 per tick) so momentum carries from bounce to bounce.
            double undrag = c.airMomentum / 0.91;
            vel = new Vec3(vel.x * undrag + ix * c.airControl, vel.y, vel.z * undrag + iz * c.airControl);
            p.setDeltaMovement(vel);
            if (vel.y < -0.15) stompCheck(p, c, vel);
        }
        lastVel = p.getDeltaMovement();
    }

    /** Touchdown: squash the spring if Space is held, otherwise bounce. */
    private static void land(LocalPlayer p, PogoConfig c, double impact, boolean jumpDown, boolean dampen) {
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
        double power = dampen ? c.dampenedBounce : Math.max(c.baseBounce * tier.power, impact * tier.restitution(c.restitution));
        launch(p, c, power, dampen ? 0.45 : c.momentumKeep, lastVel, false, true);
    }

    /** Holding the squash. Released by letting go of Space, by a full charge, or by losing the ground. */
    private static void compressTick(LocalPlayer p, PogoConfig c, boolean jumpDown, boolean ground) {
        compressTicks++;
        p.setDeltaMovement(0, Math.min(-0.08, p.getDeltaMovement().y), 0);
        float frac = chargeFraction();
        if (compressTicks % 10 == 0 && frac < 1f) play(p, PogoSounds.CREAK, 0.5f + frac * 0.4f, 0.7f + frac * 0.9f);
        if (jumpDown && compressTicks < tier.chargeTicks(c.chargeTicks) && ground) return;

        compressing = false;
        boolean perfect = compressTicks <= c.perfectWindow && storedImpact > 0.25 && ground;
        double power = (c.baseBounce + (c.maxChargedBounce - c.baseBounce) * frac * tier.chargeBoost) * tier.power;
        if (perfect) power = Math.max(power, Math.max(c.baseBounce * tier.power, storedImpact * tier.restitution(c.restitution))) * c.perfectMultiplier;
        boolean full = compressTicks >= tier.chargeTicks(c.chargeTicks);
        launch(p, c, power, c.momentumKeep, storedVel, perfect, true);
        if (full) PogoHud.popup(pick("MAXIMUM BOING", "SPRING GO BRRR", "LIFTOFF", "YEET"), 0xFFFF55FF);
        compressTicks = 0;
    }

    /** Fires you along the stick's axis. */
    private static void launch(LocalPlayer p, PogoConfig c, double power, double keep, Vec3 momentum, boolean perfect, boolean useSurface) {
        lastPower = power;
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

    /**
     * Wall jump. Hitting a wall does nothing by itself: you only kick off it if you are leaning away from
     * it, so the stick's foot is the part that hits. Then you fly up and away, and leaning the other way
     * before the next wall lets you climb between two walls in a zigzag.
     */
    private static boolean wallJump(LocalPlayer p, PogoConfig c) {
        if (wallGrace > 0) wallGrace--;
        Vec3 vel = p.getDeltaMovement();
        if (p.horizontalCollision) {
            // The wall's normal (pointing away from it), from whichever axis just got stopped.
            double nx = 0, nz = 0;
            if (Math.abs(lastVel.x) > 0.03 && Math.abs(vel.x) < 1e-3) nx = -Math.signum(lastVel.x);
            if (Math.abs(lastVel.z) > 0.03 && Math.abs(vel.z) < 1e-3) nz = -Math.signum(lastVel.z);
            if (nx != 0 || nz != 0) {
                double len = Math.hypot(nx, nz);
                wallNX = nx / len;
                wallNZ = nz / len;
                wallGrace = 6; // bend away within ~0.3 s of the bump and it still counts
            }
        }
        if (wallGrace == 0 || wallCooldown > 0) return false;
        double nx = wallNX, nz = wallNZ;
        if (tiltX * nx + tiltZ * nz < c.wallJumpLean) return false; // not bending away from the wall: just bump
        // Still touching that wall?
        if (p.level().noCollision(p, p.getBoundingBox().move(-nx * 0.1, 0, -nz * 0.1))) {
            wallGrace = 0;
            return false;
        }

        wallGrace = 0;
        wallCooldown = 4;
        double vx = vel.x + nx * c.wallJumpOut * tier.power;
        double vz = vel.z + nz * c.wallJumpOut * tier.power;
        p.setDeltaMovement(vx, Math.max(vel.y, c.wallJumpUp * tier.power), vz);
        // The kick takes some of the lean out, so you can swing it the other way for the next wall.
        tiltX *= 0.3;
        tiltZ *= 0.3;
        tiltVX = 0;
        tiltVZ = 0;
        launchY = Math.min(launchY, p.getY());
        combo++;
        bestCombo = Math.max(bestCombo, combo);
        play(p, PogoSounds.RICOCHET, 0.9f, 0.9f + RANDOM.nextFloat() * 0.4f);
        play(p, PogoSounds.BOING, 0.8f, 1.1f + RANDOM.nextFloat() * 0.2f);
        puff(p, ParticleTypes.CRIT, 8, 0.3);
        PogoHud.popup(pick("WALL JUMP!", "PARKOUR!", "WALL BOING", "PINBALL MODE", "SPIDER-POGO"), 0xFFFFAA00);
        return true;
    }

    /** Landing on a mob counts as a bounce. The server launches the poor mob. */
    private static void stompCheck(LocalPlayer p, PogoConfig c, Vec3 vel) {
        AABB bb = p.getBoundingBox();
        AABB feet = new AABB(bb.minX, bb.minY + vel.y - 0.2, bb.minZ, bb.maxX, bb.minY + 0.3, bb.maxZ);
        List<Entity> hits = p.level().getEntities(p, feet,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e.getBoundingBox().maxY <= bb.minY + 0.6);
        if (hits.isEmpty()) return;
        launch(p, c, Math.max(c.baseBounce * tier.power * 1.35, -vel.y * tier.restitution(c.restitution)), c.momentumKeep, vel, false, false);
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
        wallGrace = wallCooldown = 0;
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

    /** How squashed the spring is, 0 to 1. */
    public static float chargeFraction() {
        return compressing ? Math.min(1f, compressTicks / (float) tier.chargeTicks(PogoConfig.get().chargeTicks)) : 0f;
    }

    /** Launch speed of the last bounce. */
    public static double lastLaunchPower() {
        return lastPower;
    }

    public static boolean isCompressing() {
        return compressing;
    }

    public static int combo() { return combo; }
    public static int bestCombo() { return bestCombo; }
    public static double peakHeight() { return peakHeight; }
    public static double bestHeight() { return bestHeight; }
    public static int squashTicks() { return squashTicks; }

    /** One line of state for logging and debugging. */
    public static String debugState() {
        return String.format(java.util.Locale.ROOT, "tilt=%.3f;%.3f charge=%d combo=%d air=%d",
                tiltX, tiltZ, compressing ? compressTicks : -1, combo, airTicks);
    }
}
