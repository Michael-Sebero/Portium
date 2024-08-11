package com.michaelsebero.portium.entity;

import java.util.function.Consumer;

/**
 * 1.19's AnimationState: when an entity's keyframe animation started (in milliseconds of entity age) and how far it has
 * run since. Kept by the entity on the client; its model reads it each frame.
 */
public class AnimationState {

    private static final long STOPPED = Long.MAX_VALUE;
    private long lastTime = STOPPED;
    private long accumulatedTime;

    public void start(int tickCount) {
        this.lastTime = (long) tickCount * 1000L / 20L;
        this.accumulatedTime = 0L;
    }

    public void startIfStopped(int tickCount) {
        if (!this.isStarted()) this.start(tickCount);
    }

    public void animateWhen(boolean condition, int tickCount) {
        if (condition) {
            this.startIfStopped(tickCount);
        } else {
            this.stop();
        }
    }

    public void stop() {
        this.lastTime = STOPPED;
    }

    public void ifStarted(Consumer<AnimationState> action) {
        if (this.isStarted()) action.accept(this);
    }

    public void updateTime(float ageInTicks, float speed) {
        if (this.isStarted()) {
            long now = (long) Math.floor(ageInTicks * 1000.0F / 20.0F);
            this.accumulatedTime += (long) ((float) (now - this.lastTime) * speed);
            this.lastTime = now;
        }
    }

    public long getAccumulatedTime() {
        return this.accumulatedTime;
    }

    public boolean isStarted() {
        return this.lastTime != STOPPED;
    }
}
