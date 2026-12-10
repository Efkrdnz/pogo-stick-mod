package com.efkrdnz.goofypogo;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader-independent entry point. Loader modules call {@link #init()} and register {@link #createItem}. */
public final class GoofyPogo {
    public static final String MOD_ID = "goofypogo";
    /** The bouncy ball's colour until it is dyed. */
    public static final int BALL_RED = 0xE01F29;
    public static final Logger LOG = LoggerFactory.getLogger("GoofyPogo");

    private static final Map<PogoTier, Item> STICKS = new EnumMap<>(PogoTier.class);

    private GoofyPogo() {}

    public static void init() {
        PogoConfig.load();
        LOG.info("Goofy Pogo loaded. Boing.");
    }

    /** Creates each tier's item exactly once; loaders register the returned instance. */
    public static Item createItem(PogoTier tier) {
        return STICKS.computeIfAbsent(tier, Compat::createPogoStick);
    }

    public static Item pogoStick(PogoTier tier) {
        return STICKS.get(tier);
    }

    /** The iron (original) pogo stick. */
    public static Item pogoStick() {
        return pogoStick(PogoTier.IRON);
    }

    /** The tier of this stack, or null if it is not a pogo stick. */
    public static PogoTier tierOf(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof PogoStickItem pogo ? pogo.tier() : null;
    }

    public static boolean isPogo(ItemStack stack) {
        return tierOf(stack) != null;
    }

    /** The tier of the stick in the main hand, else the off hand, else null. */
    /** The pogo stick or ball the player holds (main hand first), or an empty stack. */
    public static ItemStack heldPogo(Player player) {
        ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (tierOf(main) != null) return main;
        ItemStack off = player.getItemInHand(InteractionHand.OFF_HAND);
        return tierOf(off) != null ? off : ItemStack.EMPTY;
    }

    public static PogoTier heldTier(Player player) {
        PogoTier tier = tierOf(player.getItemInHand(InteractionHand.MAIN_HAND));
        return tier != null ? tier : tierOf(player.getItemInHand(InteractionHand.OFF_HAND));
    }

    /** Tooltip lines: how hard this stick jumps and how fast it charges. */
    public static List<Component> tooltip(PogoTier tier) {
        int power = (int) Math.round(tier.power * 100);
        String charge = String.format(Locale.ROOT, "%.1f", tier.chargeTicks(PogoConfig.get().chargeTicks) / 20.0);
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("tooltip.goofypogo.power", power).withStyle(ChatFormatting.GRAY));
        if (tier.bounciness != 1.0) {
            int bounce = (int) Math.round(tier.bounciness * 100);
            lines.add(Component.translatable("tooltip.goofypogo.bounciness", bounce).withStyle(ChatFormatting.GRAY));
        }
        if (tier.chargeBoost != 1.0) {
            int boost = (int) Math.round(tier.chargeBoost * 100);
            lines.add(Component.translatable("tooltip.goofypogo.charge_boost", boost).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.goofypogo.charge", charge).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    /** You are "on the pogo" while one is in either hand. */
    public static boolean isOnPogo(Player player) {
        if (player == null) return false;
        if (player.isSpectator() || player.isPassenger() || player.getAbilities().flying) return false;
        if (player.isInWater() || player.isInLava() || player.onClimbable() || player.isFallFlying()) return false;
        return heldTier(player) != null;
    }

    /** The recipe serializer that makes a bouncy ball glow (glow ink sac) or stop glowing (paper). */
    private static Object ballGlowSerializer;

    @SuppressWarnings("unchecked")
    public static <T> T ballGlowSerializer() {
        if (ballGlowSerializer == null) ballGlowSerializer = Compat.createBallGlowSerializer();
        return (T) ballGlowSerializer;
    }

    /**
     * The glow recipe: one bouncy ball plus a glow ink sac makes it glow, one glowing ball plus paper makes it
     * stop. Anything else in the grid, or the wrong state, gives nothing. The ball keeps its dye and name.
     */
    public static ItemStack ballGlowResult(List<ItemStack> grid) {
        ItemStack ball = ItemStack.EMPTY;
        int ink = 0, paper = 0;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) continue;
            PogoTier tier = tierOf(stack);
            if (tier != null && tier.ball && ball.isEmpty()) ball = stack;
            else if (stack.is(Items.GLOW_INK_SAC)) ink++;
            else if (stack.is(Items.PAPER)) paper++;
            else return ItemStack.EMPTY;
        }
        if (ball.isEmpty() || ink + paper != 1) return ItemStack.EMPTY;
        boolean glowing = Compat.isBallGlowing(ball);
        if (ink == 1 && glowing || paper == 1 && !glowing) return ItemStack.EMPTY;
        ItemStack result = ball.copy();
        result.setCount(1);
        Compat.setBallGlowing(result, ink == 1);
        return result;
    }

    /** A ball named jeb_ cycles through the rainbow, like the sheep. */
    public static boolean isJeb(ItemStack stack) {
        return "jeb_".equals(stack.getHoverName().getString());
    }
}
