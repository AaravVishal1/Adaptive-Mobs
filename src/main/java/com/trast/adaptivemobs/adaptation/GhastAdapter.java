package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public class GhastAdapter implements MobAdapter {

    @Override
    public void adapt(MobEntity mob, ServerPlayerEntity player, PlayerCombatProfile profile) {
        if (!(mob instanceof GhastEntity ghast)) return;

        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        if (profile.prefersRanged()) {
            adaptAgainstRanged(ghast, strength);
        }

        if (profile.prefersMelee()) {
            adaptAgainstMelee(ghast, strength);
        }

        adaptToMovementPattern(ghast, profile, strength);
    }

    private void adaptAgainstRanged(GhastEntity ghast, double strength) {
        var speedAttr = ghast.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            double maxSpeed = baseSpeed * 1.4;
            speedAttr.setBaseValue(Math.min(maxSpeed, baseSpeed + 0.15 * strength));
        }
    }

    private void adaptAgainstMelee(GhastEntity ghast, double strength) {
        var speedAttr = ghast.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.05 * strength));
        }
    }

    private void adaptToMovementPattern(GhastEntity ghast, PlayerCombatProfile profile, double strength) {
        switch (profile.getDominantMovementPattern()) {
            case AGGRESSIVE -> {
                var speedAttr = ghast.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
                if (speedAttr != null) {
                    double baseSpeed = speedAttr.getBaseValue();
                    speedAttr.setBaseValue(Math.min(baseSpeed * 1.3, baseSpeed + 0.1 * strength));
                }
            }
            default -> {}
        }
    }

    @Override
    public void reset(MobEntity mob) {
        if (!(mob instanceof GhastEntity ghast)) return;

        var speedAttr = ghast.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FLYING_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.6);
        }
    }

    @Override
    public boolean canAdapt(MobEntity mob) {
        return mob instanceof GhastEntity && mob.isAlive();
    }
}
