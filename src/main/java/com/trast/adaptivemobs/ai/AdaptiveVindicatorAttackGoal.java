package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.player.PlayerEntity;

public class AdaptiveVindicatorAttackGoal extends MeleeAttackGoal {
    private final VindicatorEntity vindicator;
    private final boolean disableShield;
    private final double adaptationStrength;
    private int attackDelayTicks;
    private int strafeDirection;
    private int strafeTicks;

    public AdaptiveVindicatorAttackGoal(VindicatorEntity vindicator, double speed, boolean pauseWhenMobIdle, boolean disableShield, double adaptationStrength) {
        super(vindicator, speed, pauseWhenMobIdle);
        this.vindicator = vindicator;
        this.disableShield = disableShield;
        this.adaptationStrength = adaptationStrength;
        this.attackDelayTicks = 0;
        this.strafeDirection = 1;
        this.strafeTicks = 0;
    }

    @Override
    public void tick() {
        LivingEntity target = vindicator.getTarget();
        if (target == null) {
            super.tick();
            return;
        }

        double distanceSq = vindicator.squaredDistanceTo(target);

        if (disableShield && target instanceof PlayerEntity player) {
            if (player.isBlocking() && distanceSq < 9.0) {
                performShieldCounterBehavior(player);
                return;
            }
        }

        if (strafeTicks > 0) {
            performStrafe(target);
            strafeTicks--;
        }

        super.tick();
    }

    private void performShieldCounterBehavior(PlayerEntity player) {
        if (attackDelayTicks > 0) {
            attackDelayTicks--;

            double strafeSpeed = 0.4 * adaptationStrength;
            strafeAround(player, strafeSpeed);
            return;
        }

        int delayVariation = (int) (8 + vindicator.getRandom().nextInt(15) / adaptationStrength);
        attackDelayTicks = delayVariation;

        strafeDirection = vindicator.getRandom().nextBoolean() ? 1 : -1;
        strafeTicks = (int) (12 + 8 * adaptationStrength);
    }

    private void performStrafe(LivingEntity target) {
        double dx = target.getX() - vindicator.getX();
        double dz = target.getZ() - vindicator.getZ();

        double perpX = -dz * strafeDirection;
        double perpZ = dx * strafeDirection;

        double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (length > 0) {
            perpX /= length;
            perpZ /= length;
        }

        double strafeSpeed = 0.5 * adaptationStrength;
        vindicator.getMoveControl().moveTo(
                vindicator.getX() + perpX * 2,
                vindicator.getY(),
                vindicator.getZ() + perpZ * 2,
                strafeSpeed + 1.0
        );

        vindicator.getLookControl().lookAt(target, 30.0F, 30.0F);
    }

    private void strafeAround(PlayerEntity player, double speed) {
        double dx = player.getX() - vindicator.getX();
        double dz = player.getZ() - vindicator.getZ();

        double perpX = -dz * strafeDirection;
        double perpZ = dx * strafeDirection;

        double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (length > 0) {
            perpX /= length;
            perpZ /= length;
        }

        vindicator.getMoveControl().moveTo(
                vindicator.getX() + perpX * 1.5,
                vindicator.getY(),
                vindicator.getZ() + perpZ * 1.5,
                speed + 1.1
        );

        vindicator.getLookControl().lookAt(player, 30.0F, 30.0F);
    }

    @Override
    protected void attack(LivingEntity target, double squaredDistance) {
        if (target instanceof PlayerEntity player && player.isBlocking() && disableShield) {
            if (attackDelayTicks <= 0 && squaredDistance < getSquaredMaxAttackDistance(target)) {
                player.disableShield(true);
                super.attack(target, squaredDistance);
            }
        } else {
            super.attack(target, squaredDistance);
        }
    }
}
