package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.ai.AdaptiveVindicatorAttackGoal;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;

public class VindicatorAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof VindicatorEntity vindicator)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(vindicator, strength);
        }

        if (profile.usesJumpCritsFrequently()) {
            adaptAgainstJumpCrits(vindicator, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(vindicator, strength);
        }

        adaptToMovementPattern(vindicator, profile, strength);
    }

    private void adaptAgainstShield(VindicatorEntity vindicator, double strength) {
        replaceAttackGoal(vindicator, true, strength);
    }

    private void adaptAgainstJumpCrits(VindicatorEntity vindicator, double strength) {
        replaceAttackGoal(vindicator, false, strength);
    }

    private void adaptAgainstRanged(VindicatorEntity vindicator, double strength) {
        var speedAttr = vindicator.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.2;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.05 * strength));
        }
    }

    private void adaptToMovementPattern(VindicatorEntity vindicator, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case KITING -> {
                var speedAttr = vindicator.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.03 * strength));
                }
            }
            case CIRCLE_STRAFE -> {
                replaceAttackGoal(vindicator, false, strength);
            }
            default -> {}
        }
    }

    private void replaceAttackGoal(VindicatorEntity vindicator, boolean disableShield, double strength) {
        Set<PrioritizedGoal> goals = vindicator.goalSelector.goals;

        PrioritizedGoal toRemove = null;
        int priority = 2;

        for (PrioritizedGoal pg : goals) {
            Goal goal = pg.goal;
            if (goal instanceof MeleeAttackGoal && !(goal instanceof AdaptiveVindicatorAttackGoal)) {
                toRemove = pg;
                priority = pg.priority;
                break;
            }
        }

        if (toRemove != null) {
            goals.remove(toRemove);
            vindicator.goalSelector.add(priority, new AdaptiveVindicatorAttackGoal(vindicator, 1.0, false, disableShield, strength));
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof VindicatorEntity vindicator)) return;

        var speedAttr = vindicator.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.35);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof VindicatorEntity && mob.isAlive();
    }
}
