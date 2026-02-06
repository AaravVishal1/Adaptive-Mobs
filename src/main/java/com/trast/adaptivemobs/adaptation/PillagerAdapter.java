package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class PillagerAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof PillagerEntity pillager)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(pillager, strength);
        }

        if (profile.usesShieldFrequently()) {
            adaptAgainstShield(pillager, strength);
        }

        adaptToMovementPattern(pillager, profile, strength);
    }

    private void adaptAgainstMelee(PillagerEntity pillager, double strength) {
        var speedAttr = pillager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.2;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.04 * strength));
        }
    }

    private void adaptAgainstShield(PillagerEntity pillager, double strength) {
        var speedAttr = pillager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.02 * strength));
        }
    }

    private void adaptToMovementPattern(PillagerEntity pillager, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case AGGRESSIVE -> {
                var speedAttr = pillager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.02 * strength));
                }
            }
            case KITING -> {
            }
            default -> {}
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof PillagerEntity pillager)) return;

        var speedAttr = pillager.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.35);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof PillagerEntity && mob.isAlive();
    }
}
