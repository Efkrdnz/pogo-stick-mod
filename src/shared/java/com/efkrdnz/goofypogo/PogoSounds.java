package com.efkrdnz.goofypogo;

import net.minecraft.sounds.SoundEvent;

/**
 * Sounds are not put in the registry: an unregistered SoundEvent is sent to clients by id
 * and resolved through assets/goofypogo/sounds.json, so no loader-specific registration is needed.
 */
public final class PogoSounds {
    public static final SoundEvent BOING = Compat.sound("boing");
    public static final SoundEvent BOING_BIG = Compat.sound("boing_big");
    public static final SoundEvent BONK = Compat.sound("bonk");
    public static final SoundEvent PERFECT = Compat.sound("perfect");
    public static final SoundEvent RICOCHET = Compat.sound("ricochet");
    public static final SoundEvent SQUEAK = Compat.sound("squeak");
    public static final SoundEvent HONK = Compat.sound("honk");
    public static final SoundEvent WHEEE = Compat.sound("wheee");
    public static final SoundEvent CREAK = Compat.sound("creak");

    private PogoSounds() {}
}
