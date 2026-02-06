package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Set;

public class EndermanAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof EndermanEntity enderman)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(enderman, profile, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(enderman, strength);
        }

        if (profile.usesJumpCritsFrequently()) {
            adaptAgainstJumpCrits(enderman, strength);
        }

        if (profile.usesEnvironmentalKills()) {
            adaptAgainstEnvironmental(enderman, strength);
        }

        adaptToMovementPattern(enderman, profile, strength);
    }

    private void adaptAgainstMelee(EndermanEntity enderman, PlayerCombatProfile profile, double strength) {
        var speedAttr = enderman.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.1;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.02 * strength));
        }
    }

    private void adaptAgainstRanged(EndermanEntity enderman, double strength) {
        addTeleportBehavior(enderman, true, strength);
    }

    private void adaptAgainstJumpCrits(EndermanEntity enderman, double strength) {
        addTeleportBehavior(enderman, false, strength);
    }

    private void adaptAgainstEnvironmental(EndermanEntity enderman, double strength) {
        var speedAttr = enderman.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.1, baseSpeed + 0.01 * strength));
        }
    }

    private void adaptToMovementPattern(EndermanEntity enderman, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case KITING -> {
                addTeleportBehavior(enderman, true, strength * 1.2);
            }
            case CIRCLE_STRAFE -> {
                var speedAttr = enderman.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.1, baseSpeed + 0.02 * strength));
                }
            }
            case AGGRESSIVE -> {
                var speedAttr = enderman.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.03 * strength));
                }
            }
            default -> {}
        }
    }

    private void addTeleportBehavior(EndermanEntity enderman, boolean frequent, double strength) {
        Set<PrioritizedGoal> goals = enderman.goalSelector.goals;

        boolean hasWanderGoal = goals.stream()
                .anyMatch(pg -> pg.goal instanceof WanderAroundFarGoal);

        if (!hasWanderGoal) {
            double speed = 1.0 + (0.1 * strength);
            enderman.goalSelector.add(7, new WanderAroundFarGoal(enderman, speed, 0.0F));
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof EndermanEntity enderman)) return;

        var speedAttr = enderman.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.3);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof EndermanEntity && mob.isAlive();
    }
}
