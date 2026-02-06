package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.ai.AdaptiveSkeletonBowGoal;
import com.trast.adaptivemobs.ai.AdaptiveSkeletonMeleeGoal;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;

public class SkeletonAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof AbstractSkeletonEntity skeleton)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(skeleton, profile, strength);
        }

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(skeleton, strength);
        }

        if (profile.usesJumpCritsFrequently()) {
            adaptTimingForJumpCrits(skeleton, strength);
        }

        adaptToMovementPattern(skeleton, profile, strength);
    }

    private void adaptAgainstMelee(AbstractSkeletonEntity skeleton, PlayerCombatProfile profile, double strength) {
        replaceBowGoal(skeleton, true, 1.0 + (0.2 * strength), strength);
    }

    private void adaptAgainstShield(AbstractSkeletonEntity skeleton, double strength) {
        replaceBowGoal(skeleton, false, 1.0, strength);
        addStrafeGoal(skeleton);
    }

    private void adaptTimingForJumpCrits(AbstractSkeletonEntity skeleton, double strength) {
        replaceBowGoal(skeleton, false, 1.0, strength);
    }

    private void adaptToMovementPattern(AbstractSkeletonEntity skeleton, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case AGGRESSIVE -> {
                double speedBonus = 0.02 * strength;
                var speedAttr = skeleton.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + speedBonus));
                }
            }
            case KITING -> {
                if (hasPlayerInMeleeRange(skeleton)) {
                    considerSwitchingToMelee(skeleton, strength);
                }
            }
            case CIRCLE_STRAFE -> {
                addStrafeGoal(skeleton);
            }
            default -> {}
        }
    }

    private boolean hasPlayerInMeleeRange(AbstractSkeletonEntity skeleton) {
        var target = skeleton.getTarget();
        if (target == null) return false;
        return skeleton.squaredDistanceTo(target) < 9.0;
    }

    private void considerSwitchingToMelee(AbstractSkeletonEntity skeleton, double strength) {
        Set<PrioritizedGoal> goals = skeleton.goalSelector.goals;

        boolean hasMeleeGoal = goals.stream()
                .anyMatch(pg -> pg.goal instanceof AdaptiveSkeletonMeleeGoal);

        if (!hasMeleeGoal) {
            skeleton.goalSelector.add(3, new AdaptiveSkeletonMeleeGoal(skeleton, 1.2, false, strength));
        }
    }

    private void addStrafeGoal(AbstractSkeletonEntity skeleton) {
        Set<PrioritizedGoal> goals = skeleton.goalSelector.goals;

        boolean hasStrafeGoal = goals.stream()
                .anyMatch(pg -> pg.goal instanceof LookAtEntityGoal);

        if (!hasStrafeGoal) {
            skeleton.goalSelector.add(6, new LookAtEntityGoal(skeleton, net.minecraft.entity.player.PlayerEntity.class, 8.0F));
        }
    }

    private void replaceBowGoal(AbstractSkeletonEntity skeleton, boolean keepDistance, double strafeSpeed, double strength) {
        Set<PrioritizedGoal> goals = skeleton.goalSelector.goals;

        PrioritizedGoal toRemove = null;
        int priority = 4;

        for (PrioritizedGoal pg : goals) {
            Goal goal = pg.goal;
            if (goal instanceof BowAttackGoal && !(goal instanceof AdaptiveSkeletonBowGoal)) {
                toRemove = pg;
                priority = pg.priority;
                break;
            }
        }

        if (toRemove != null) {
            goals.remove(toRemove);
            skeleton.goalSelector.add(priority, new AdaptiveSkeletonBowGoal<>(skeleton, strafeSpeed, 20, 15.0F, keepDistance, strength));
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof AbstractSkeletonEntity skeleton)) return;

        var speedAttr = skeleton.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.25);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof AbstractSkeletonEntity && mob.isAlive();
    }
}
