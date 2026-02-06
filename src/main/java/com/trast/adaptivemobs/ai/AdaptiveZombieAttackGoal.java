package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;

public class AdaptiveZombieAttackGoal extends MeleeAttackGoal {
    private final ZombieEntity zombie;
    private final boolean disableShield;
    private final double adaptationStrength;
    private int attackDelayTicks;
    private int strafeDirection;
    private int strafeTicks;

    public AdaptiveZombieAttackGoal(ZombieEntity zombie, double speed, boolean pauseWhenMobIdle, boolean disableShield, double adaptationStrength) {
        super(zombie, speed, pauseWhenMobIdle);
        this.zombie = zombie;
        this.disableShield = disableShield;
        this.adaptationStrength = adaptationStrength;
        this.attackDelayTicks = 0;
        this.strafeDirection = 1;
        this.strafeTicks = 0;
    }

    @Override
    public void tick() {
        LivingEntity target = zombie.getTarget();
        if (target == null) {
            super.tick();
            return;
        }

        double distanceSq = zombie.squaredDistanceTo(target);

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

            double strafeSpeed = 0.3 * adaptationStrength;
            strafeAround(player, strafeSpeed);
            return;
        }

        int delayVariation = (int) (10 + zombie.getRandom().nextInt(20) / adaptationStrength);
        attackDelayTicks = delayVariation;

        strafeDirection = zombie.getRandom().nextBoolean() ? 1 : -1;
        strafeTicks = (int) (15 + 10 * adaptationStrength);
    }

    private void performStrafe(LivingEntity target) {
        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();

        double perpX = -dz * strafeDirection;
        double perpZ = dx * strafeDirection;

        double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (length > 0) {
            perpX /= length;
            perpZ /= length;
        }

        double strafeSpeed = 0.4 * adaptationStrength;
        zombie.getMoveControl().moveTo(
                zombie.getX() + perpX * 2,
                zombie.getY(),
                zombie.getZ() + perpZ * 2,
                strafeSpeed + 0.8
        );

        zombie.getLookControl().lookAt(target, 30.0F, 30.0F);
    }

    private void strafeAround(PlayerEntity player, double speed) {
        double dx = player.getX() - zombie.getX();
        double dz = player.getZ() - zombie.getZ();

        double perpX = -dz * strafeDirection;
        double perpZ = dx * strafeDirection;

        double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (length > 0) {
            perpX /= length;
            perpZ /= length;
        }

        zombie.getMoveControl().moveTo(
                zombie.getX() + perpX * 1.5,
                zombie.getY(),
                zombie.getZ() + perpZ * 1.5,
                speed + 0.9
        );

        zombie.getLookControl().lookAt(player, 30.0F, 30.0F);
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
