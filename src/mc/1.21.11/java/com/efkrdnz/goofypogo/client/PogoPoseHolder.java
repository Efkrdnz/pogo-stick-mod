package com.efkrdnz.goofypogo.client;

/** Added to AvatarRenderState: carries the pogo pose from extraction to rendering. */
public interface PogoPoseHolder {
    float[] goofypogo$getPose();

    void goofypogo$setPose(float[] pose);
}
