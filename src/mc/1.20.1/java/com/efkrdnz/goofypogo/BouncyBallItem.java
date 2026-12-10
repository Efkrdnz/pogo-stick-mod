package com.efkrdnz.goofypogo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;

/** The bouncy ball: dyeable like leather armour, red until dyed. */
public class BouncyBallItem extends PogoStickItem implements DyeableLeatherItem {
    public BouncyBallItem(PogoTier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return Compat.isBallGlowing(stack) || super.isFoil(stack);
    }

    @Override
    public int getColor(ItemStack stack) {
        CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, 99) ? display.getInt(TAG_COLOR) : GoofyPogo.BALL_RED;
    }
}
