package com.efkrdnz.goofypogo.mixin.client;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import com.efkrdnz.goofypogo.client.PogoPoseHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements PogoPoseHolder {
    @Unique
    private float[] goofypogo$pose;

    @Override
    public float[] goofypogo$getPose() {
        return goofypogo$pose;
    }

    @Override
    public void goofypogo$setPose(float[] pose) {
        goofypogo$pose = pose;
    }
}
