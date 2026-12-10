package com.efkrdnz.goofypogo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

/** Everything that differs between Minecraft versions lives behind this class (1.21.11). */
public final class Compat {
    private Compat() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(GoofyPogo.MOD_ID, path);
    }

    public static ResourceKey<Item> pogoKey(PogoTier tier) {
        return ResourceKey.create(Registries.ITEM, id(tier.itemName));
    }

    public static Item createPogoStick(PogoTier tier) {
        return new PogoStickItem(tier, new Item.Properties().setId(pogoKey(tier)).stacksTo(1));
    }

    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(id(name));
    }

    public static void stompDamage(LivingEntity victim, Player attacker, float amount) {
        if (victim.level() instanceof ServerLevel level) {
            victim.hurtServer(level, attacker.damageSources().playerAttack(attacker), amount);
        }
    }

    /** The bouncy ball's colour: its dye, or red. */
    public static int ballColor(ItemStack stack) {
        return DyedItemColor.getOrDefault(stack, GoofyPogo.BALL_RED) & 0xFFFFFF;
    }

    /** A glowing ball is marked by the enchantment glint, which is also how you spot one in the inventory. */
    public static boolean isBallGlowing(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE));
    }

    public static void setBallGlowing(ItemStack stack, boolean glowing) {
        if (glowing) stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        else stack.remove(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    public static Object createBallGlowSerializer() {
        return new net.minecraft.world.item.crafting.CustomRecipe.Serializer<>(BallGlowRecipe::new);
    }
}
