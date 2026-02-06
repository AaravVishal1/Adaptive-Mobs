package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class BlazeAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof BlazeEntity blaze)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(blaze, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(blaze, strength);
        }

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(blaze, strength);
        }

        adaptToMovementPattern(blaze, profile, strength);
    }

    private void adaptAgainstMelee(BlazeEntity blaze, double strength) {
        var speedAttr = blaze.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.3;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.1 * strength));
        }
    }

    private void adaptAgainstRanged(BlazeEntity blaze, double strength) {
        var speedAttr = blaze.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.05 * strength));
        }
    }

    private void adaptAgainstShield(BlazeEntity blaze, double strength) {
        var speedAttr = blaze.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.03 * strength));
        }
    }

    private void adaptToMovementPattern(BlazeEntity blaze, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case AGGRESSIVE -> {
                var speedAttr = blaze.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.05 * strength));
                }
            }
            case KITING -> {
            }
            default -> {}
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof BlazeEntity blaze)) return;

        var speedAttr = blaze.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.6);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof BlazeEntity && mob.isAlive();
    }
}
