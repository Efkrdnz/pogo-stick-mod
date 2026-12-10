package com.efkrdnz.goofypogo;

import java.util.function.Consumer;

import com.efkrdnz.goofypogo.server.ServerPogo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A pogo stick or the bouncy ball. Hold it to ride it. Right click to honk (or squeak). */
public class PogoStickItem extends Item {
    private final PogoTier tier;

    public PogoStickItem(PogoTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public PogoTier tier() {
        return tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) ServerPogo.honk(player, tier.ball);
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 12);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        GoofyPogo.tooltip(tier).forEach(lines);
    }
}
