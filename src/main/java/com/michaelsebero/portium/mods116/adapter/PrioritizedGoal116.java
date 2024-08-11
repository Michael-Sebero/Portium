package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import net.minecraft.entity.ai.EntityAIBase;

/**
 * 1.16's {@code PrioritizedGoal}: a goal with its priority, itself a goal that does what the one it wraps does. 1.12's task
 * list keeps such pairs in an entry that isn't a goal; mods that build or hold 1.16's wrappers get this.
 */
public class PrioritizedGoal116 extends EntityAIBase {

    private final int priority;
    private final EntityAIBase goal;
    private boolean running;

    public PrioritizedGoal116(int priority, EntityAIBase goal) {
        this.priority = priority;
        this.goal = goal;
        setMutexBits(goal.getMutexBits());
    }

    @Srg("func_220770_h")
    public int getPriority116() {
        return this.priority;
    }

    @Srg("func_220772_j")
    public EntityAIBase getGoal116() {
        return this.goal;
    }

    @Srg("func_220773_g")
    public boolean isRunning116() {
        return this.running;
    }

    @Srg("func_220774_a")
    public void setRunning116(boolean running) {
        this.running = running;
    }

    @Override
    public boolean shouldExecute() {
        return this.goal.shouldExecute();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.goal.shouldContinueExecuting();
    }

    @Override
    public boolean isInterruptible() {
        return this.goal.isInterruptible();
    }

    @Override
    public void startExecuting() {
        this.goal.startExecuting();
    }

    @Override
    public void resetTask() {
        this.goal.resetTask();
    }

    @Override
    public void updateTask() {
        this.goal.updateTask();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof PrioritizedGoal116 && this.goal.equals(((PrioritizedGoal116) other).goal);
    }

    @Override
    public int hashCode() {
        return this.goal.hashCode();
    }
}
