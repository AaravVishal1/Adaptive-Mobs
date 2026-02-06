package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.ai.AdaptiveCreeperSwellGoal;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.ai.goal.CreeperIgniteGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;

public class CreeperAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof CreeperEntity creeper)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(creeper, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(creeper, strength);
        }

        if (profile.usesEnvironmentalKills()) {
            adaptAgainstEnvironmental(creeper, strength);
        }

        adaptToMovementPattern(creeper, profile, strength);
    }

    private void adaptAgainstMelee(CreeperEntity creeper, double strength) {
        int baseFuseTime = 30;
        int reducedFuse = (int) Math.max(15, baseFuseTime - (5 * strength));

        replaceSwellGoal(creeper, reducedFuse, false, strength);
    }

    private void adaptAgainstRanged(CreeperEntity creeper, double strength) {
        var speedAttr = creeper.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.2;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.05 * strength));
        }

        replaceSwellGoal(creeper, 30, true, strength);
    }

    private void adaptAgainstEnvironmental(CreeperEntity creeper, double strength) {
        replaceSwellGoal(creeper, 30, false, strength);
    }

    private void adaptToMovementPattern(CreeperEntity creeper, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case KITING, CIRCLE_STRAFE -> {
                var speedAttr = creeper.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    double maxSpeed = baseSpeed * 1.15;
                    speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.03 * strength));
                }
            }
            case AGGRESSIVE -> {
                int baseFuseTime = 30;
                int extendedFuse = (int) Math.min(45, baseFuseTime + (5 * strength));
                replaceSwellGoal(creeper, extendedFuse, false, strength);
            }
            default -> {}
        }
    }

    private void replaceSwellGoal(CreeperEntity creeper, int fuseTime, boolean retreatWhenHit, double strength) {
        Set<PrioritizedGoal> goals = creeper.goalSelector.goals;

        PrioritizedGoal toRemove = null;
        int priority = 2;

        for (PrioritizedGoal pg : goals) {
            Goal goal = pg.goal;
            if (goal instanceof CreeperIgniteGoal && !(goal instanceof AdaptiveCreeperSwellGoal)) {
                toRemove = pg;
                priority = pg.priority;
                break;
            }
        }

        if (toRemove != null) {
            goals.remove(toRemove);
        }

        creeper.goalSelector.add(priority, new AdaptiveCreeperSwellGoal(creeper, fuseTime, retreatWhenHit, strength));
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof CreeperEntity creeper)) return;

        var speedAttr = creeper.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.25);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof CreeperEntity && mob.isAlive();
    }
}
