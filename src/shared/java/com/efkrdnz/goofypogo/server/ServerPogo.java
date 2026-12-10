package com.efkrdnz.goofypogo.server;

import com.efkrdnz.goofypogo.Compat;
import com.efkrdnz.goofypogo.GoofyPogo;
import com.efkrdnz.goofypogo.PogoConfig;
import com.efkrdnz.goofypogo.PogoSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the pogo: other players hear your boings, mobs you land on get launched,
 * and fall damage stays off. The server only watches positions; it needs no packets from the client.
 */
public final class ServerPogo {
    public static final class State {
        double lastY = Double.NaN;
        double lastVy;
        int stompCooldown;
    }

    private ServerPogo() {}

    public static void tick(ServerPlayer player, State s) {
        double y = player.getY();
        double vy = Double.isNaN(s.lastY) ? 0 : y - s.lastY;
        s.lastY = y;
        if (!GoofyPogo.isOnPogo(player)) {
            s.lastVy = vy;
            return;
        }
        PogoConfig c = PogoConfig.get();
        ServerLevel level = (ServerLevel) player.level();
        RandomSource random = player.getRandom();
        if (c.noFallDamage) player.resetFallDistance();
        if (s.stompCooldown > 0) s.stompCooldown--;

        // Falling, then rising: that was a bounce. Everyone except the bouncer hears it
        // (the bouncer's own client already played it).
        if (s.lastVy < -0.05 && vy > 0.12) {
            level.playSound(player, player.getX(), y, player.getZ(), vy > 1.1 ? PogoSounds.BOING_BIG : PogoSounds.BOING,
                    SoundSource.PLAYERS, 0.8f, 0.8f + random.nextFloat() * 0.5f);
            level.sendParticles(ParticleTypes.POOF, player.getX(), y, player.getZ(), 4, 0.25, 0.05, 0.25, 0.02);
        }

        if (vy < -0.15 && s.stompCooldown == 0) stomp(player, level, random, c, vy, s);
        s.lastVy = vy;
    }

    private static void stomp(ServerPlayer player, ServerLevel level, RandomSource random, PogoConfig c, double vy, State s) {
        AABB bb = player.getBoundingBox();
        AABB feet = new AABB(bb.minX - 0.1, bb.minY + vy - 0.4, bb.minZ - 0.1, bb.maxX + 0.1, bb.minY + 0.4, bb.maxZ + 0.1);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, feet,
                e -> e != player && e.isAlive() && !e.isSpectator() && e.getBoundingBox().maxY <= bb.minY + 0.6)) {
            if (victim instanceof Player other && other.isCreative()) continue;
            Compat.stompDamage(victim, player, c.stompDamage);
            Vec3 v = victim.getDeltaMovement();
            victim.setDeltaMovement(v.x * 0.3 + (random.nextDouble() - 0.5) * 0.4,
                    c.stompLaunch + random.nextDouble() * 0.4,
                    v.z * 0.3 + (random.nextDouble() - 0.5) * 0.4);
            victim.hurtMarked = true;
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), PogoSounds.SQUEAK, SoundSource.PLAYERS,
                    1.0f, 0.8f + random.nextFloat() * 0.5f);
            level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), PogoSounds.WHEEE, SoundSource.NEUTRAL,
                    0.7f, 1.2f + random.nextFloat() * 0.4f);
            level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight(), victim.getZ(),
                    12, 0.3, 0.2, 0.3, 0.2);
            s.stompCooldown = 6;
        }
    }

    /** Right click: honk (the ball squeaks instead). Nearby mobs jump in surprise. */
    public static void honk(Player player, boolean ball) {
        if (!(player.level() instanceof ServerLevel level)) return;
        RandomSource random = player.getRandom();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ball ? PogoSounds.SQUEAK : PogoSounds.HONK, SoundSource.PLAYERS,
                1.0f, (ball ? 1.3f : 0.85f) + random.nextFloat() * 0.3f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5),
                e -> e != player && e.isAlive() && e.onGround())) {
            e.setDeltaMovement(e.getDeltaMovement().add(0, 0.45 + random.nextDouble() * 0.2, 0));
            e.hurtMarked = true;
            level.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + e.getBbHeight() + 0.5, e.getZ(), 1, 0, 0, 0, random.nextDouble());
        }
    }
}
