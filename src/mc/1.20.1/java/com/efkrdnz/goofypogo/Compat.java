package com.efkrdnz.goofypogo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Everything that differs between Minecraft versions lives behind this class (1.20.1). */
public final class Compat {
    private Compat() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(GoofyPogo.MOD_ID, path);
    }

    public static ResourceKey<Item> pogoKey(PogoTier tier) {
        return ResourceKey.create(Registries.ITEM, id(tier.itemName));
    }

    public static Item createPogoStick(PogoTier tier) {
        Item.Properties properties = new Item.Properties().stacksTo(1);
        return tier.ball ? new BouncyBallItem(tier, properties) : new PogoStickItem(tier, properties);
    }

    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(id(name));
    }

    public static void stompDamage(LivingEntity victim, Player attacker, float amount) {
        victim.hurt(attacker.damageSources().playerAttack(attacker), amount);
    }

    /** The bouncy ball's colour: its dye, or green. */
    public static int ballColor(ItemStack stack) {
        return stack.getItem() instanceof BouncyBallItem ball ? ball.getColor(stack) : GoofyPogo.BALL_GREEN;
    }
}
