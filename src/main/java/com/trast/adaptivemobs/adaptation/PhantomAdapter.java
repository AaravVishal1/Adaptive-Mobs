package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class PhantomAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof PhantomEntity phantom)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(phantom, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(phantom, strength);
        }

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(phantom, strength);
        }

        adaptToMovementPattern(phantom, profile, strength);
    }

    private void adaptAgainstMelee(PhantomEntity phantom, double strength) {
        var speedAttr = phantom.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.25;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.1 * strength));
        }
    }

    private void adaptAgainstRanged(PhantomEntity phantom, double strength) {
        var speedAttr = phantom.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.35;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.15 * strength));
        }
    }

    private void adaptAgainstShield(PhantomEntity phantom, double strength) {
        var speedAttr = phantom.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.08 * strength));
        }
    }

    private void adaptToMovementPattern(PhantomEntity phantom, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case KITING -> {
                var speedAttr = phantom.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.3, baseSpeed + 0.12 * strength));
                }
            }
            default -> {}
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof PhantomEntity phantom)) return;

        var speedAttr = phantom.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.7);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof PhantomEntity && mob.isAlive();
    }
}
