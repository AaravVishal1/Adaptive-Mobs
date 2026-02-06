package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.ai.AdaptiveZombieAttackGoal;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;

public class ZombieAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof ZombieEntity zombie)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(zombie, strength);
        }

        if (profile.usesJumpCritsFrequently()) {
            adaptAgainstJumpCrits(zombie, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(zombie, profile, strength);
        }

        adaptMovement(zombie, profile, strength);
    }

    private void adaptAgainstShield(ZombieEntity zombie, double strength) {
        replaceAttackGoal(zombie, true, strength);
    }

    private void adaptAgainstJumpCrits(ZombieEntity zombie, double strength) {
        zombie.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE);
    }

    private void adaptAgainstRanged(ZombieEntity zombie, PlayerCombatProfile profile, double strength) {
        double speedBonus = 0.05 * strength;
        var speedAttr = zombie.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.15;
            double newSpeed = Math.min(maxSpeed, baseSpeed + speedBonus);
            speedAttr.setBaseValue(newSpeed);
        }
    }

    private void adaptMovement(ZombieEntity zombie, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case KITING -> {
                var speedAttr = zombie.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    double maxSpeed = baseSpeed * 1.1;
                    speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.03 * strength));
                }
            }
            case CIRCLE_STRAFE -> {
                replaceAttackGoal(zombie, false, strength);
            }
            default -> {}
        }
    }

    private void replaceAttackGoal(ZombieEntity zombie, boolean disableShield, double strength) {
        Set<PrioritizedGoal> goals = zombie.goalSelector.goals;

        PrioritizedGoal toRemove = null;
        int priority = 2;

        for (PrioritizedGoal pg : goals) {
            Goal goal = pg.goal;
            if (goal instanceof MeleeAttackGoal && !(goal instanceof AdaptiveZombieAttackGoal)) {
                toRemove = pg;
                priority = pg.priority;
                break;
            }
        }

        if (toRemove != null) {
            goals.remove(toRemove);
            zombie.goalSelector.add(priority, new AdaptiveZombieAttackGoal(zombie, 1.0, false, disableShield, strength));
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof ZombieEntity zombie)) return;

        var speedAttr = zombie.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.23);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof ZombieEntity && mob.isAlive();
    }
}
