package com.efkrdnz.goofypogo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** Everything that differs between Minecraft versions lives behind this class (1.21.11). */
public final class Compat {
    private Compat() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(GoofyPogo.MOD_ID, path);
    }

    public static ResourceKey<Item> pogoKey() {
        return ResourceKey.create(Registries.ITEM, id(GoofyPogo.ITEM_NAME));
    }

    public static Item createPogoStick() {
        return new PogoStickItem(new Item.Properties().setId(pogoKey()).stacksTo(1));
    }

    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(id(name));
    }

    public static void stompDamage(LivingEntity victim, Player attacker, float amount) {
        if (victim.level() instanceof ServerLevel level) {
            victim.hurtServer(level, attacker.damageSources().playerAttack(attacker), amount);
        }
    }
}
