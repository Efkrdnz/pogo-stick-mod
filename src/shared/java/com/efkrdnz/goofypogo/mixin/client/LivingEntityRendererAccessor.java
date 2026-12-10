package com.efkrdnz.goofypogo.mixin.client;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the player renderer mixin add the bouncy ball layer. */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererAccessor {
    @SuppressWarnings("rawtypes")
    @Invoker("addLayer")
    boolean goofypogo$addLayer(RenderLayer layer);
}
