package com.efkrdnz.goofypogo;

import com.efkrdnz.goofypogo.server.ServerPogo;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Hold it to ride it. Right click to honk the little horn on the handlebars. */
public class PogoStickItem extends Item {
    public PogoStickItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) ServerPogo.honk(player);
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 12);
        return InteractionResult.SUCCESS;
    }
}
