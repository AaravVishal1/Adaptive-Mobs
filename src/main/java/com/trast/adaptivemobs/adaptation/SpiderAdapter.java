package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.ai.AdaptiveSpiderAttackGoal;
import com.trast.adaptivemobs.ai.AdaptiveSpiderLeapGoal;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PounceAtTargetGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;

public class SpiderAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof SpiderEntity spider)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(spider, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(spider, strength);
        }

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(spider, strength);
        }

        if (profile.usesJumpCritsFrequently()) {
            adaptAgainstJumpCrits(spider, strength);
        }

        adaptToMovementPattern(spider, profile, strength);
    }

    private void adaptAgainstMelee(SpiderEntity spider, double strength) {
        enhanceLeaping(spider, strength);
    }

    private void adaptAgainstRanged(SpiderEntity spider, double strength) {
        var speedAttr = spider.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.2;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.05 * strength));
        }

        enhanceLeaping(spider, strength * 1.5);
    }

    private void adaptAgainstShield(SpiderEntity spider, double strength) {
        replaceAttackGoal(spider, true, strength);
    }

    private void adaptAgainstJumpCrits(SpiderEntity spider, double strength) {
        replaceAttackGoal(spider, false, strength);
    }

    private void adaptToMovementPattern(SpiderEntity spider, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case KITING -> {
                enhanceLeaping(spider, strength * 1.3);
                var speedAttr = spider.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.03 * strength));
                }
            }
            case CIRCLE_STRAFE -> {
                replaceAttackGoal(spider, false, strength);
            }
            default -> {}
        }
    }

    private void enhanceLeaping(SpiderEntity spider, double strength) {
        Set<PrioritizedGoal> goals = spider.goalSelector.goals;

        PrioritizedGoal toRemove = null;
        int priority = 3;

        for (PrioritizedGoal pg : goals) {
            Goal goal = pg.goal;
            if (goal instanceof PounceAtTargetGoal && !(goal instanceof AdaptiveSpiderLeapGoal)) {
                toRemove = pg;
                priority = pg.priority;
                break;
            }
        }

        if (toRemove != null) {
            goals.remove(toRemove);
        }

        float leapVelocity = (float) Math.min(0.6, 0.4 + 0.1 * strength);
        spider.goalSelector.add(priority, new AdaptiveSpiderLeapGoal(spider, leapVelocity, strength));
    }

    private void replaceAttackGoal(SpiderEntity spider, boolean flankAttack, double strength) {
        Set<PrioritizedGoal> goals = spider.goalSelector.goals;

        PrioritizedGoal toRemove = null;
        int priority = 4;

        for (PrioritizedGoal pg : goals) {
            Goal goal = pg.goal;
            if (goal instanceof MeleeAttackGoal && !(goal instanceof AdaptiveSpiderAttackGoal)) {
                toRemove = pg;
                priority = pg.priority;
                break;
            }
        }

        if (toRemove != null) {
            goals.remove(toRemove);
            spider.goalSelector.add(priority, new AdaptiveSpiderAttackGoal(spider, 1.0, true, flankAttack, strength));
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof SpiderEntity spider)) return;

        var speedAttr = spider.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.3);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof SpiderEntity && mob.isAlive();
    }
}
