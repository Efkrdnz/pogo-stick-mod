package com.efkrdnz.goofypogo;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader-independent entry point. Loader modules call {@link #init()} and register {@link #createItem()}. */
public final class GoofyPogo {
    public static final String MOD_ID = "goofypogo";
    public static final String ITEM_NAME = "pogo_stick";
    public static final Logger LOG = LoggerFactory.getLogger("GoofyPogo");

    private static Item pogoStick;

    private GoofyPogo() {}

    public static void init() {
        PogoConfig.load();
        LOG.info("Goofy Pogo loaded. Boing.");
    }

    /** Creates the item exactly once; loaders register the returned instance. */
    public static Item createItem() {
        if (pogoStick == null) {
            pogoStick = Compat.createPogoStick();
        }
        return pogoStick;
    }

    public static Item pogoStick() {
        return pogoStick;
    }

    public static boolean isPogo(ItemStack stack) {
        return pogoStick != null && !stack.isEmpty() && stack.getItem() == pogoStick;
    }

    /** You are "on the pogo" while it is in either hand. */
    public static boolean isOnPogo(Player player) {
        if (player == null || pogoStick == null) return false;
        if (player.isSpectator() || player.isPassenger() || player.getAbilities().flying) return false;
        if (player.isInWater() || player.isInLava() || player.onClimbable() || player.isFallFlying()) return false;
        return isPogo(player.getItemInHand(InteractionHand.MAIN_HAND)) || isPogo(player.getItemInHand(InteractionHand.OFF_HAND));
    }
}
