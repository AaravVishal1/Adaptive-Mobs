package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class WitchAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof WitchEntity witch)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(witch, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(witch, strength);
        }

        adaptToMovementPattern(witch, profile, strength);
    }

    private void adaptAgainstMelee(WitchEntity witch, double strength) {
        var speedAttr = witch.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.25;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.04 * strength));
        }
    }

    private void adaptAgainstRanged(WitchEntity witch, double strength) {
        var speedAttr = witch.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.02 * strength));
        }
    }

    private void adaptToMovementPattern(WitchEntity witch, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case AGGRESSIVE -> {
                var speedAttr = witch.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.03 * strength));
                }
            }
            case KITING, CIRCLE_STRAFE -> {
            }
            default -> {}
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof WitchEntity witch)) return;

        var speedAttr = witch.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.25);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof WitchEntity && mob.isAlive();
    }
}
