package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class GuardianAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof GuardianEntity guardian)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersMelee()) {
            adaptAgainstMelee(guardian, strength);
        }

        if (profile.prefersRanged()) {
            adaptAgainstRanged(guardian, strength);
        }

        adaptToMovementPattern(guardian, profile, strength);
    }

    private void adaptAgainstMelee(GuardianEntity guardian, double strength) {
        var speedAttr = guardian.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.25;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.03 * strength));
        }
    }

    private void adaptAgainstRanged(GuardianEntity guardian, double strength) {
        var speedAttr = guardian.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.15, baseSpeed + 0.02 * strength));
        }
    }

    private void adaptToMovementPattern(GuardianEntity guardian, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case AGGRESSIVE -> {
                var speedAttr = guardian.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.025 * strength));
                }
            }
            default -> {}
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof GuardianEntity guardian)) return;

        var speedAttr = guardian.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.5);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof GuardianEntity && mob.isAlive();
    }
}
