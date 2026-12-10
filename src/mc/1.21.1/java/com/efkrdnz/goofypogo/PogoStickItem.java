package com.efkrdnz.goofypogo;

import java.util.List;

import com.efkrdnz.goofypogo.server.ServerPogo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) ServerPogo.honk(player, tier.ball);
        player.getCooldowns().addCooldown(this, 12);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.addAll(GoofyPogo.tooltip(tier));
    }
}
