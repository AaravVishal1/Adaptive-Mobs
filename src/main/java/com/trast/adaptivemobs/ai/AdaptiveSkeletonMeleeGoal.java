package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.mob.AbstractSkeletonEntity;

public class AdaptiveSkeletonMeleeGoal extends MeleeAttackGoal {
    private final AbstractSkeletonEntity skeleton;
    private final double adaptationStrength;
    private int switchBackCooldown;

    public AdaptiveSkeletonMeleeGoal(AbstractSkeletonEntity skeleton, double speed, boolean pauseWhenMobIdle, double adaptationStrength) {
        super(skeleton, speed, pauseWhenMobIdle);
        this.skeleton = skeleton;
        this.adaptationStrength = adaptationStrength;
        this.switchBackCooldown = 0;
    }

    @Override
    public boolean canStart() {
        LivingEntity target = skeleton.getTarget();
        if (target == null) return false;

        double distanceSq = skeleton.squaredDistanceTo(target);
        return distanceSq < 16.0 && super.canStart();
    }

    @Override
    public boolean shouldContinue() {
        LivingEntity target = skeleton.getTarget();
        if (target == null) return false;

        double distanceSq = skeleton.squaredDistanceTo(target);

        if (distanceSq > 36.0) {
            switchBackCooldown++;
            if (switchBackCooldown > 40 / adaptationStrength) {
                return false;
            }
        } else {
            switchBackCooldown = 0;
        }

        return super.shouldContinue();
    }

    @Override
    public void tick() {
        LivingEntity target = skeleton.getTarget();
        if (target != null) {
            skeleton.getLookControl().lookAt(target, 30.0F, 30.0F);
        }
        super.tick();
    }
}
