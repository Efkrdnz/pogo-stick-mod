package com.efkrdnz.goofypogo;

import net.minecraft.world.entity.Entity;

import java.util.function.Predicate;

/**
 * Bridges common mixins to client-only code without loading client classes on a dedicated server.
 * The client sets {@link #isLocalPogoPlayer} during init.
 */
public final class PogoHooks {
    public static Predicate<Entity> isLocalPogoPlayer = e -> false;

    private PogoHooks() {}
}
