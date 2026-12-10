package com.efkrdnz.goofypogo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Bouncy ball + glow ink sac = glowing ball; glowing ball + paper = plain ball again. */
public class BallGlowRecipe extends CustomRecipe {
    public BallGlowRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static List<ItemStack> grid(CraftingContainer container) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) items.add(container.getItem(i));
        return items;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return !GoofyPogo.ballGlowResult(grid(container)).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        return GoofyPogo.ballGlowResult(grid(container));
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GoofyPogo.ballGlowSerializer();
    }
}
